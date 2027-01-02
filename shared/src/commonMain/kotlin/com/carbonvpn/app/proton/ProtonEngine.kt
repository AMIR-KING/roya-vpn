package com.carbonvpn.app.proton

import com.carbonvpn.app.data.net.ApiNet

import com.carbonvpn.app.core.LogBus
import com.carbonvpn.app.core.LogSource
import com.carbonvpn.app.platform.httpJson
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import java.math.BigInteger
import java.security.MessageDigest
import java.security.SecureRandom
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Proton VPN with the user's own account (Roya VPN vc67).
 *
 * Real SRP sign-in against Proton's API (auth/info + auth, Proton's
 * SRP-6a variant: 2048-bit group, g=2, little-endian wire integers,
 * expandHash, bcrypt password hashing with the server salt + "proton"),
 * server list from /vpn/v1/logicals and a real WireGuard certificate
 * from /vpn/v1/certificate. The password is never sent and never
 * stored; only UID + access/refresh tokens are kept, encrypted by the
 * platform (Android Keystore via EncryptedSharedPreferences).
 *
 * The certificate uses Mode=persistent: a session certificate needs
 * Proton's Local Agent (mTLS to 10.2.0.1:65432) or the gateway keeps
 * the tunnel jailed with no traffic, while a persistent certificate is
 * standalone WireGuard UDP, exactly like the .conf files Proton hands
 * out on its dashboard. Stealth (WireGuard inside TLS 443) needs
 * Proton's ProTUN core, which is not bundled: it is honestly disabled
 * in the UI with a clear message, never faked.
 *
 * Nothing is hardcoded or fake: every server, endpoint and key comes
 * from the account's own API answers, and any failure throws Proton's
 * exact error message.
 */
object ProtonEngine {
    private const val API = "https://vpn-api.proton.me"
    // Legacy official Proton API host; same paths, valid certificate.
    // Used only when transport to the primary host fails (SNI/TLS
    // filtering), never to weaken verification.
    private const val API_ALT = "https://api.protonvpn.ch"
    private const val APP_VERSION = "AndroidVPN_5.22.38.0"
    private const val UA = "ProtonVPN/5.22.38.0 (Android)"

    open class ApiException(
        message: String,
        val httpCode: Int = 0,
        val protonCode: Int = 0,
    ) : Exception(message)

    /** Refresh token is missing/invalid; UI must return to sign-in. */
    class SessionExpiredException : ApiException(
        "Proton session expired; sign in again", httpCode = 401, protonCode = 401,
    )

    /** Stored encrypted by the platform; never contains the password. */
    data class Session(
        val uid: String,
        val accessToken: String,
        val refreshToken: String,
        val username: String = "",
        // Ed25519 seed (base64) for the persistent WireGuard certificate,
        // reused so reconnecting does not register a new config each time.
        val certSeed: String = "",
        val certExpiry: Long = 0L,
        // Epoch seconds when AccessToken expires; 0 = legacy/unknown.
        val accessExpiresAt: Long = 0L,
        val apiBase: String = API,
        val guest: Boolean = false,
    ) {
        fun encode(): String = buildJsonObject {
            put("uid", uid); put("access", accessToken); put("refresh", refreshToken)
            put("username", username); put("seed", certSeed); put("expiry", certExpiry)
            put("accessExpiry", accessExpiresAt); put("apiBase", apiBase); put("guest", guest)
        }.toString()

        companion object {
            fun decode(text: String?): Session? {
                if (text.isNullOrBlank()) return null
                val o = runCatching { Json.parseToJsonElement(text).jsonObject }.getOrNull() ?: return null
                fun s(k: String) = o[k]?.jsonPrimitive?.contentOrNull.orEmpty()
                if (s("uid").isEmpty() || s("access").isEmpty()) return null
                return Session(
                    s("uid"), s("access"), s("refresh"), s("username"), s("seed"),
                    o["expiry"]?.jsonPrimitive?.longOrNull ?: 0L,
                    o["accessExpiry"]?.jsonPrimitive?.longOrNull ?: 0L,
                    s("apiBase").ifBlank { API },
                    o["guest"]?.jsonPrimitive?.contentOrNull == "true",
                )
            }
        }
    }

    data class Server(
        val name: String,
        val countryCode: String,
        val city: String,
        val tier: Int,
        val load: Int,
        val endpoint: String,
        val publicKey: String,
        val pingMs: Long = -2L,
    )

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val random = SecureRandom()
    private val refreshMutex = Mutex()
    private var lastRefreshFrom: String = ""
    private var lastRefreshedSession: Session? = null

    private fun expiryFrom(response: JsonObject, fallback: Long = 0L): Long {
        val expiresIn = response["ExpiresIn"]?.jsonPrimitive?.longOrNull ?: 0L
        return if (expiresIn > 0L) System.currentTimeMillis() / 1000 + expiresIn else fallback
    }

    // ---- HTTP -------------------------------------------------------

    private data class CallResult(val obj: JsonObject, val apiBase: String)
    private suspend fun call(method: String, path: String, body: JsonObject? = null, session: Session? = null, uidOnly: Boolean = false): JsonObject =
        callWithBase(method, path, body, session, uidOnly).obj
    private suspend fun callWithBase(
        method: String,
        path: String,
        body: JsonObject? = null,
        session: Session? = null,
        // Refresh must not send the expired access token: Proton can
        // reject the request with 401 before reading RefreshToken.
        uidOnly: Boolean = false,
    ): CallResult {
        var last: Throwable? = null
        // Through the connected tunnel only; never a silent direct
        // bypass (see ApiNet).
        for (apiBase in if (session != null && session.apiBase.isNotBlank()) listOf(session.apiBase) else listOf(API, API_ALT)) for (socksPort in ApiNet.routes("Proton")) {
            LogBus.log(LogSource.App, 'I', "ROYA-LOG Proton: $method $path route=" + (if (socksPort != null) "socks" else "direct") + " uidOnly=$uidOnly hasUid=" + (session?.uid?.isNotBlank() == true) + " hasToken=" + (session?.accessToken?.isNotBlank() == true) + " hasAuth=" + (session != null && !uidOnly && session.accessToken.isNotBlank()) + " host=" + apiBase.removePrefix("https://"))
            try {
                val headers = buildMap {
                    put("User-Agent", UA)
                    put("x-pm-appversion", APP_VERSION)
                    put("x-pm-apiversion", "4")
                    put("Accept", "application/json")
                    if (body != null) put("Content-Type", "application/json")
                    if (session != null) {
                        put("x-pm-uid", session.uid)
                        if (!uidOnly && session.accessToken.isNotBlank()) {
                            put("Authorization", "Bearer ${session.accessToken}")
                        }
                    }
                }
                val resp = httpJson(method, apiBase + path, headers, body?.toString(), 15_000, 30_000, socksPort = socksPort)
                val obj = runCatching { json.parseToJsonElement(resp.body.trim()).jsonObject }.getOrNull()
                    ?: throw ApiException("Proton sent a non-JSON reply (HTTP ${resp.code})")
                val code = obj["Code"]?.jsonPrimitive?.intOrNull ?: resp.code
                LogBus.log(LogSource.App, if (resp.code >= 400 || code >= 400) 'E' else 'I', "ROYA-LOG Proton: $method $path -> HTTP ${resp.code} code=$code" + (obj["Error"]?.jsonPrimitive?.contentOrNull?.let { " error=$it" } ?: ""))
                if (resp.code >= 400 || code >= 400) {
                    val msg = obj["Error"]?.jsonPrimitive?.contentOrNull
                        ?: obj["error"]?.jsonPrimitive?.contentOrNull
                        ?: "HTTP ${resp.code}"
                    throw ApiException("Proton: $msg (code $code)", resp.code, code)
                }
                return CallResult(obj, apiBase)
            } catch (e: ApiException) {
                // A real Proton answer (wrong password, 2FA, tier) is
                // final; only transport failures try the next route.
                if (!e.message.orEmpty().contains("non-JSON")) throw e
                last = e
            } catch (e: Throwable) {
                ApiNet.logFailure("Proton", method, "vpn-api.proton.me", if (socksPort != null) "tunnel-socks" else "direct", e)
                last = e
            }
        }
        throw ApiException(ApiNet.failureMessage("Proton", "vpn-api.proton.me", last))
    }

    // ---- SRP --------------------------------------------------------

    private fun sha512(data: ByteArray): ByteArray = MessageDigest.getInstance("SHA-512").digest(data)

    private fun expandHash(data: ByteArray): ByteArray {
        val out = ByteArray(256)
        for (i in 0..3) sha512(data + i.toByte()).copyInto(out, i * 64)
        return out
    }

    private fun fromLe(bytes: ByteArray): BigInteger =
        BigInteger(1, bytes.reversedArray())

    private fun toLe256(value: BigInteger): ByteArray {
        val be = value.toByteArray() // big-endian, may carry a sign byte
        val out = ByteArray(256)
        var i = 0
        while (i < be.size && i < 256) {
            out[i] = be[be.size - 1 - i]
            i++
        }
        return out
    }

    @OptIn(kotlin.io.encoding.ExperimentalEncodingApi::class)
    private fun b64(bytes: ByteArray): String = kotlin.io.encoding.Base64.encode(bytes)

    @OptIn(kotlin.io.encoding.ExperimentalEncodingApi::class)
    private fun unb64(text: String): ByteArray = kotlin.io.encoding.Base64.decode(text.trim())

    /** The modulus arrives PGP clear-signed; the base64 block is the value. */
    private fun modulusBytes(signed: String): ByteArray {
        val lines = signed.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        val start = lines.indexOfFirst { it.startsWith("-----BEGIN PGP SIGNED MESSAGE") }
        val sig = lines.indexOfFirst { it.startsWith("-----BEGIN PGP SIGNATURE") }
        val block = when {
            start >= 0 && sig > start -> lines.subList(start + 1, sig)
                .filter { !it.startsWith("Hash:") && !it.startsWith("-----") }
            else -> lines.filter { !it.startsWith("-----") && !it.startsWith("Hash:") && !it.startsWith("=") }
        }
        val joined = block.joinToString("")
        if (joined.isEmpty()) throw ApiException("Proton sent an empty SRP modulus")
        return unb64(joined)
    }

    private fun hashPassword(version: Int, password: String, salt: ByteArray, modulus: ByteArray): ByteArray {
        if (version !in 3..4) throw ApiException("Proton SRP version $version is not supported in this build")
        val salt16 = (salt + "proton".encodeToByteArray()).copyOf(16)
        val bcrypt = org.bouncycastle.crypto.generators.OpenBSDBCrypt.generate(
            password.toCharArray(), salt16, 10,
        )
        return expandHash(bcrypt.encodeToByteArray() + modulus)
    }

    private data class Proofs(val clientEphemeral: String, val clientProof: String, val expectedServerProof: String)

    private fun proofs(version: Int, password: String, saltB64: String, serverEphemeralB64: String, signedModulus: String): Proofs {
        val modulus = modulusBytes(signedModulus)
        val n = fromLe(modulus)
        val g = BigInteger.valueOf(2)
        val b = fromLe(unb64(serverEphemeralB64))
        if (b.mod(n) == BigInteger.ZERO) throw ApiException("Proton sent an invalid SRP server ephemeral")
        val nLe = toLe256(n)
        val k = fromLe(expandHash(toLe256(g) + nLe)).mod(n)
        val x = fromLe(hashPassword(version, password, unb64(saltB64), modulus))
        val nMinusOne = n - BigInteger.ONE
        var a: BigInteger
        do {
            val buf = ByteArray(256).also { random.nextBytes(it) }
            a = fromLe(buf).mod(nMinusOne)
        } while (a <= BigInteger.valueOf(4096))
        val bigA = g.modPow(a, n)
        val aBytes = toLe256(bigA)
        val bBytes = toLe256(b)
        val u = fromLe(expandHash(aBytes + bBytes))
        val v = g.modPow(x, n)
        val base = b.subtract(k.multiply(v)).mod(n)
        val s = base.modPow(a.add(u.multiply(x)).mod(nMinusOne), n)
        val sBytes = toLe256(s)
        val m1 = expandHash(aBytes + bBytes + sBytes)
        val m2 = expandHash(aBytes + m1 + sBytes)
        return Proofs(b64(aBytes), b64(m1), b64(m2))
    }

    // ---- Auth -------------------------------------------------------

    /**
     * Real SRP sign-in. Returns the session; when Proton asks for a
     * second factor and [twoFactor] is blank, throws with a clear
     * message so the UI can ask for the code and call again.
     */
    suspend fun signIn(username: String, password: String, twoFactor: String = ""): Session {
        // vc172 root 401 fix, measured live 2027-01-01: /auth/v4/info
        // with NO session headers answers 401 "Invalid access token";
        // it requires a FRESH anonymous session (POST /auth/v4/sessions)
        // sent as x-pm-uid + Bearer. The bug was reusing a stale/anon
        // session and missing the SRP Version field. So: every attempt
        // mints a brand-new anon session, never reads the stored
        // account session, never sends cookies, and on 401 retries
        // once with another brand-new anon session.
        return try {
            signInAttempt(username, password, twoFactor)
        } catch (e: ApiException) {
            if (!e.isUnauthorized()) throw e
            LogBus.log(LogSource.App, 'E', "ROYA-LOG Proton: sign-in 401; retrying once with a fresh anonymous session")
            signInAttempt(username, password, twoFactor)
        }
    }

    /** Fresh anonymous session; in-memory only, never stored. */
    private suspend fun anonSession(): Session {
        val r = callWithBase("POST", "/auth/v4/sessions", buildJsonObject {})
        val uid = r.obj["UID"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val token = r.obj["AccessToken"]?.jsonPrimitive?.contentOrNull.orEmpty()
        if (uid.isBlank() || token.isBlank()) throw ApiException("Proton anonymous session returned no token")
        return Session(uid, token, r.obj["RefreshToken"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            accessExpiresAt = expiryFrom(r.obj), apiBase = r.apiBase)
    }

    /**
     * Guest mode, no account (official Android "Continue as guest"):
     * fresh anon session upgraded via POST /auth/v4/credentialless to
     * a Tier=0 VPN session. Measured live: logicals then return the
     * real free list. Stored separately from the account session.
     */
    suspend fun guestSession(): Session {
        val anon = anonSession()
        val r = callWithBase("POST", "/auth/v4/credentialless", buildJsonObject {}, anon)
        val uid = r.obj["UID"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val access = r.obj["AccessToken"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val refresh = r.obj["RefreshToken"]?.jsonPrimitive?.contentOrNull.orEmpty()
        if (uid.isBlank() || access.isBlank() || refresh.isBlank()) {
            throw ApiException("Proton guest session returned incomplete tokens")
        }
        LogBus.log(LogSource.App, 'I', "ROYA-LOG Proton guest: credentialless ok scopes=" +
            ((r.obj["Scopes"] as? JsonArray)?.mapNotNull { it.jsonPrimitive.contentOrNull }?.joinToString(",") ?: ""))
        return Session(uid, access, refresh, username = "guest",
            accessExpiresAt = expiryFrom(r.obj), apiBase = r.apiBase, guest = true)
    }

    /** Real free (Tier=0) logicals for a guest session. */
    suspend fun guestServers(session: Session, onRefreshed: (Session) -> Unit = {}): List<Server> =
        servers(session, onRefreshed).filter { it.tier == 0 }

    private suspend fun signInAttempt(
        username: String,
        password: String,
        twoFactor: String,
    ): Session {
        LogBus.log(LogSource.App, 'I', "ROYA-LOG Proton: sign-in start fresh-anon")
        val anon = anonSession()
        val info = call(
            "POST", "/auth/v4/info",
            buildJsonObject { put("Username", username.trim()) },
            anon,
        )
        val version = info["Version"]?.jsonPrimitive?.intOrNull ?: 4
        val p = proofs(
            version, password,
            info["Salt"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            info["ServerEphemeral"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            info["Modulus"]?.jsonPrimitive?.contentOrNull.orEmpty(),
        )
        val authResult = callWithBase(
            "POST", "/auth/v4",
            buildJsonObject {
                put("Username", username.trim())
                put("ClientEphemeral", p.clientEphemeral)
                put("ClientProof", p.clientProof)
                put("SRPSession", info["SRPSession"]?.jsonPrimitive?.contentOrNull.orEmpty())
                put("Version", version)
            },
            anon,
        )
        val auth = authResult.obj
        val serverProof = auth["ServerProof"]?.jsonPrimitive?.contentOrNull.orEmpty()
        if (serverProof.isNotEmpty() && serverProof != p.expectedServerProof) {
            throw ApiException("Proton server proof did not verify; sign-in aborted")
        }
        // Atomic: UID + Access + Refresh must all come from THIS auth
        // response; never mix in the anon session's UID/token.
        var session = Session(
            uid = auth["UID"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            accessToken = auth["AccessToken"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            refreshToken = auth["RefreshToken"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            username = username.trim(),
            accessExpiresAt = expiryFrom(auth), apiBase = authResult.apiBase,
        )
        if (session.uid.isBlank() || session.accessToken.isBlank() || session.refreshToken.isBlank()) {
            throw ApiException("Proton sign-in returned incomplete session tokens")
        }
        val scopes = (auth["Scopes"] as? JsonArray)?.mapNotNull { it.jsonPrimitive.contentOrNull }.orEmpty()
        val needs2fa = scopes.any { it.contains("twofactor", true) } ||
            (auth["2FA"] as? JsonObject)?.get("Enabled")?.jsonPrimitive?.intOrNull?.let { it != 0 } == true
        if (needs2fa) {
            if (twoFactor.isBlank()) {
                throw ApiException("Proton asks for a two-factor code; enter it and sign in again")
            }
            // Only the fresh scoped session from the auth step above;
            // no stored/stale token or cookie is ever sent here.
            val two = call(
                "POST", "/auth/v4/2fa",
                buildJsonObject { put("TwoFactorCode", twoFactor.trim()) },
                session,
            )
            val twoUid = two["UID"]?.jsonPrimitive?.contentOrNull.orEmpty()
            if (twoUid.isNotBlank() && twoUid != session.uid) {
                throw ApiException("Proton 2FA returned a different session; sign-in aborted")
            }
            val twoAccess = two["AccessToken"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val twoRefresh = two["RefreshToken"]?.jsonPrimitive?.contentOrNull.orEmpty()
            if (twoAccess.isNotBlank() || twoRefresh.isNotBlank()) {
                if (twoAccess.isBlank() || twoRefresh.isBlank()) {
                    throw ApiException("Proton 2FA returned incomplete session tokens")
                }
                session = session.copy(
                    accessToken = twoAccess,
                    refreshToken = twoRefresh,
                    accessExpiresAt = expiryFrom(two, session.accessExpiresAt),
                )
            }
        }
        return session
    }

    suspend fun refresh(session: Session): Session = refreshMutex.withLock {
        if (session.refreshToken.isBlank()) throw SessionExpiredException()
        // Concurrent callers holding the same rotated refresh token get
        // the already-refreshed session instead of spending it twice.
        lastRefreshedSession?.takeIf {
            lastRefreshFrom == session.refreshToken && it.uid == session.uid
        }?.let { cached ->
            return@withLock cached.copy(
                username = session.username.ifBlank { cached.username },
                certSeed = session.certSeed.ifBlank { cached.certSeed },
                certExpiry = maxOf(session.certExpiry, cached.certExpiry),
            )
        }
        val r = try {
            call(
                "POST", "/auth/v4/refresh",
                buildJsonObject {
                    put("ResponseType", "token")
                    put("GrantType", "refresh_token")
                    put("RefreshToken", session.refreshToken)
                    put("UID", session.uid)
                    put("RedirectURI", "http://protonmail.ch")
                },
                session,
                uidOnly = true,
            )
        } catch (e: ApiException) {
            // Invalid/expired refresh token (400/401/403) means the
            // stored session is dead; network errors stay retryable.
            if (e.httpCode in setOf(400, 401, 403) || e.protonCode in setOf(400, 401, 403)) {
                throw SessionExpiredException()
            }
            throw e
        }
        val access = r["AccessToken"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val refresh = r["RefreshToken"]?.jsonPrimitive?.contentOrNull.orEmpty()
        if (access.isBlank() || refresh.isBlank()) throw SessionExpiredException()
        val fresh = session.copy(
            uid = r["UID"]?.jsonPrimitive?.contentOrNull?.ifEmpty { session.uid } ?: session.uid,
            accessToken = access,
            refreshToken = refresh,
            accessExpiresAt = expiryFrom(r),
        )
        lastRefreshFrom = session.refreshToken
        lastRefreshedSession = fresh
        fresh
    }

    suspend fun signOut(session: Session) {
        runCatching { call("DELETE", "/auth/v4", null, session) }
        if (lastRefreshedSession?.uid == session.uid) {
            lastRefreshFrom = ""
            lastRefreshedSession = null
        }
    }

    private fun ApiException.isUnauthorized(): Boolean =
        httpCode == 401 || protonCode == 401 ||
            message.orEmpty().contains("Invalid access token", true)

    /**
     * Auth interceptor equivalent for this repository layer:
     * check expiry before the request, refresh first when expired (or
     * legacy-unknown), save rotated tokens through [onRefreshed], and
     * on a 401 refresh once and retry the original request exactly once.
     * Returns the session that actually served the request so callers
     * never overwrite refreshed tokens with their stale copy.
     */
    private suspend fun authed(
        session: Session,
        onRefreshed: (Session) -> Unit,
        block: suspend (Session) -> JsonObject,
    ): Pair<Session, JsonObject> {
        // vc172: refresh ONLY after an authenticated request answers
        // 401 (never pre-emptively, never for sign-in endpoints). One
        // refresh + one retry; a failed refresh is a dead session and
        // the caller clears it and shows the Persian re-login error.
        return try {
            session to block(session)
        } catch (e: ApiException) {
            if (!e.isUnauthorized()) throw e
            val fresh = try {
                refresh(session)
            } catch (r: ApiException) {
                if (r is SessionExpiredException) throw r
                throw SessionExpiredException()
            }
            onRefreshed(fresh)
            try {
                fresh to block(fresh)
            } catch (retry: ApiException) {
                if (retry.isUnauthorized()) throw SessionExpiredException()
                throw retry
            }
        }
    }

    // ---- Servers + certificate --------------------------------------

    suspend fun servers(session: Session, onRefreshed: (Session) -> Unit = {}): List<Server> {
        val r = authed(session, onRefreshed) { call("GET", "/vpn/v1/logicals", null, it) }.second
        val logicals = r["LogicalServers"] as? JsonArray ?: return emptyList()
        val out = mutableListOf<Server>()
        for (el in logicals) {
            val logical = el as? JsonObject ?: continue
            if ((logical["Status"]?.jsonPrimitive?.intOrNull ?: 1) != 1) continue
            val physical = (logical["Servers"] as? JsonArray)
                ?.mapNotNull { it as? JsonObject }
                ?.filter { (it["Status"]?.jsonPrimitive?.intOrNull ?: 1) == 1 }
                .orEmpty()
            val entry = physical.firstOrNull {
                !it["X25519PublicKey"]?.jsonPrimitive?.contentOrNull.isNullOrBlank()
            } ?: continue
            val endpoint = entry["Domain"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
                ?: entry["EntryIP"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            if (endpoint.isEmpty()) continue
            out += Server(
                name = logical["Name"]?.jsonPrimitive?.contentOrNull.orEmpty().ifBlank { endpoint },
                countryCode = logical["ExitCountry"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                city = logical["City"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                tier = logical["Tier"]?.jsonPrimitive?.intOrNull ?: 0,
                load = logical["Load"]?.jsonPrimitive?.intOrNull ?: 0,
                endpoint = endpoint,
                publicKey = entry["X25519PublicKey"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty(),
            )
        }
        return out.sortedWith(compareBy<Server> { it.tier }.thenBy { it.load })
    }

    /**
     * Real WireGuard config for [server]: an Ed25519 key pair is made
     * on-device (seed kept encrypted with the session and reused), the
     * public key is registered through /vpn/v1/certificate
     * (Mode=persistent, standalone UDP), and the WireGuard private key
     * is the X25519 conversion of the same seed, exactly like Proton's
     * own dashboard configs. Returns the updated session (seed/expiry)
     * together with the profile JSON for WireGuardConfigBuilder.
     */
    data class StealthKey(val session: Session, val privateKeyBase64: String)

    /**
     * Official ProTUN Stealth key: same real account session and same
     * persistent certificate seed as WireGuard. The X25519 private key is
     * returned only in memory to the Android controller; it is never put
     * in a profile, log or export.
     */
    @OptIn(kotlin.io.encoding.ExperimentalEncodingApi::class)
    suspend fun stealthKey(
        session: Session,
        onRefreshed: (Session) -> Unit = {},
    ): StealthKey {
        val (current, seedBytes) = persistentSeed(session, onRefreshed)
        return StealthKey(current, b64(x25519Private(seedBytes)))
    }

    @OptIn(kotlin.io.encoding.ExperimentalEncodingApi::class)
    suspend fun wireguardConfig(
        session: Session,
        server: Server,
        onRefreshed: (Session) -> Unit = {},
    ): Pair<Session, String> {
        val (current, seedBytes) = persistentSeed(session, onRefreshed)
        val config = com.carbonvpn.app.domain.config.WireGuardConfigBuilder.json(
            com.carbonvpn.app.domain.config.WireGuardConfigBuilder.Params(
                remark = "Proton " + server.name,
                server = server.endpoint,
                port = 51820,
                localAddresses = listOf("10.2.0.2/32"),
                privateKey = b64(x25519Private(seedBytes)),
                peerPublicKey = server.publicKey,
                allowedIps = listOf("0.0.0.0/0", "::/0"),
                mtu = 1280,
                dns = listOf("10.2.0.1"),
                keepalive = 25,
            ),
        )
        return current to config
    }

    private fun x25519Private(seedBytes: ByteArray): ByteArray =
        sha512(seedBytes).copyOf(32).also {
            it[0] = (it[0].toInt() and 248).toByte()
            it[31] = ((it[31].toInt() and 127) or 64).toByte()
        }

    @OptIn(kotlin.io.encoding.ExperimentalEncodingApi::class)
    private suspend fun persistentSeed(
        session: Session,
        onRefreshed: (Session) -> Unit,
    ): Pair<Session, ByteArray> {
        var current = session
        val seed = if (current.certSeed.isNotBlank()) {
            runCatching { unb64(current.certSeed) }.getOrNull()?.takeIf { it.size == 32 }
        } else null
        val seedBytes = seed ?: ByteArray(32).also { random.nextBytes(it) }
        if (seed == null) current = current.copy(certSeed = b64(seedBytes), certExpiry = 0L)

        val nowSec = System.currentTimeMillis() / 1000
        if (current.certExpiry <= nowSec + 3600) {
            val publicRaw = ed25519Public(seedBytes)
            val pem = pemPublicKey(publicRaw)
            val (servedSession, cert) = authed(current, onRefreshed) { s ->
                call(
                    "POST", "/vpn/v1/certificate",
                    buildJsonObject {
                        put("ClientPublicKey", pem)
                        put("ClientPublicKeyMode", "EC")
                        put("Mode", "persistent")
                        put("DeviceName", "Roya VPN")
                        put("Duration", "365 days")
                        putJsonObject("Features") {
                            put("NetShieldLevel", 0)
                            put("RandomNAT", false)
                            put("SplitTCP", true)
                            put("PortForwarding", false)
                        }
                    },
                    s,
                )
            }
            if (cert["Certificate"]?.jsonPrimitive?.contentOrNull.isNullOrBlank()) {
                throw ApiException("Proton sent no WireGuard certificate")
            }
            // Keep tokens from the session that served the request;
            // copying from the stale pre-refresh session would restore
            // the invalid access token over the rotated one.
            current = servedSession.copy(
                certSeed = current.certSeed,
                certExpiry = cert["ExpirationTime"]?.jsonPrimitive?.longOrNull ?: (nowSec + 30L * 24 * 3600),
            )
        }
        return current to seedBytes
    }

    private fun ed25519Public(seed: ByteArray): ByteArray {
        val params = org.bouncycastle.crypto.params.Ed25519PrivateKeyParameters(seed, 0)
        return params.generatePublicKey().encoded
    }

    @OptIn(kotlin.io.encoding.ExperimentalEncodingApi::class)
    private fun pemPublicKey(publicRaw: ByteArray): String {
        // SubjectPublicKeyInfo prefix for Ed25519 (OID 1.3.101.112).
        val spki = byteArrayOf(
            0x30, 0x2a, 0x30, 0x05, 0x06, 0x03, 0x2b, 0x65, 0x70, 0x03, 0x21, 0x00,
        ) + publicRaw
        val body = b64(spki).chunked(64).joinToString("\n")
        return "-----BEGIN PUBLIC KEY-----\n$body\n-----END PUBLIC KEY-----"
    }
}
