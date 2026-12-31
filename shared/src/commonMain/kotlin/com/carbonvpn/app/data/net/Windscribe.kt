package com.carbonvpn.app.data.net

import com.carbonvpn.app.core.LogBus
import com.carbonvpn.app.platform.currentTimeMillis
import com.carbonvpn.app.platform.httpJson
import com.carbonvpn.app.platform.md5
import com.carbonvpn.app.platform.sha256
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Windscribe with the user's own account (Roya VPN vc61).
 *
 * Written for Roya VPN from the public behaviour of the Windscribe client
 * API, using rasool-mrr/windbro-android (GPL-3.0-or-later) and
 * acylicide/access as references for the endpoints and signing scheme;
 * no WindBro code, UI or assets are copied. Roya VPN itself is AGPL-3.0,
 * the licence and NOTICE ship inside the APK, and the corresponding
 * source is in the private AMIR-KING/roya-vpn repository.
 *
 * The password is only sent to Windscribe over TLS during sign-in and is
 * never stored; only the session hash is kept, encrypted by the platform
 * (Android Keystore via EncryptedSharedPreferences). vc64: the tunnel is
 * real WireGuard (sing-box wireguard endpoint, UDP passes): the server
 * list carries each group's wg_pubkey and node endpoints, a fresh X25519
 * key is registered via WgConfigs/init (preshared key) and
 * WgConfigs/connect (tunnel address + DNS), and the dynamic config is
 * built from those real values only — nothing hardcoded or fake.
 */
object Windscribe {
    private const val CLIENT_SALT = "952b4412f002315aa50751032fcaab03"
    private const val TOKEN_SALT = "if_you_copy_this_you_might_die_a_painful_death"
    private const val UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
        "(KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    class ApiException(message: String) : Exception(message)

    data class Captcha(val top: Int, val backgroundB64: String, val sliderB64: String)
    data class AuthStep(val token: String?, val captcha: Captcha?)
    data class Account(val sessionHash: String, val premium: Boolean, val locHash: String, val alc: List<String>)
    data class Credentials(val username: String, val password: String)
    data class Server(
        val name: String,
        val countryCode: String,
        val proOnly: Boolean,
        val hosts: List<String>,
        val wgPublicKey: String = "",
        val pingMs: Long = -2L,
    )

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private var domain = "windscribe.com"

    private fun hex(bytes: ByteArray) = bytes.joinToString("") { it.toInt().and(0xff).toString(16).padStart(2, '0') }
    private fun md5Hex(s: String) = hex(md5(s.encodeToByteArray()))
    private fun sha256Hex(s: String) = hex(sha256(s.encodeToByteArray()))

    private fun signedPath(path: String, authenticated: Boolean): String {
        val time = currentTimeMillis() / 1000
        var p = "$path?platform=chrome&time=$time"
        if (!authenticated) p += "&client_auth_hash=" + md5Hex(CLIENT_SALT + time)
        return p
    }

    private suspend fun call(
        method: String,
        path: String,
        body: JsonObject? = null,
        bearer: String? = null,
        assets: Boolean = false,
    ): kotlinx.serialization.json.JsonElement {
        var last: Throwable? = null
        // Through the connected tunnel only; never a silent direct
        // bypass (see ApiNet). A TLS/parse failure still falls through
        // to the next API domain on the same route.
        val routes = ApiNet.routes("Windscribe")
        for (socksPort in routes) {
        for (candidate in listOf(domain, "windscribe.com", "totallyacdn.com").distinct()) {
            val host = (if (assets) "assets." else "api.") + candidate
            try {
                val headers = buildMap {
                    put("User-Agent", UA)
                    if (bearer != null) put("Authorization", "Bearer $bearer")
                    if (body != null) put("Content-Type", "text/plain;charset=UTF-8")
                }
                val resp = httpJson(method, "https://$host/$path", headers, body?.toString(), 15_000, 20_000, socksPort = socksPort)
                val text = resp.body.trim()
                val parsed = when {
                    text.startsWith("{") -> json.parseToJsonElement(text).jsonObject
                    text.startsWith("[") -> json.parseToJsonElement(text).jsonArray
                    else -> throw IllegalStateException("non-JSON reply (HTTP ${resp.code}) from $host")
                }
                if (parsed is JsonObject && parsed.containsKey("errorCode")) {
                    throw ApiException(parsed["errorMessage"]?.jsonPrimitive?.contentOrNull ?: "Windscribe error")
                }
                if (resp.code >= 400) throw ApiException("HTTP ${resp.code} from $host")
                domain = candidate
                return if (parsed is JsonObject && parsed.containsKey("data")) parsed.getValue("data") else parsed
            } catch (e: ApiException) {
                // Real Windscribe errors (wrong password, 2FA, captcha)
                // are final; transport/TLS/parse failures retry elsewhere.
                if (e.message?.startsWith("HTTP ") != true) throw e
                last = e
            } catch (e: Throwable) {
                ApiNet.logFailure("Windscribe", method, host, if (socksPort != null) "tunnel-socks" else "direct", e)
                last = e
            }
        }
        }
        throw ApiException(ApiNet.failureMessage("Windscribe", "api.$domain", last))
    }

    private fun bodyOf(vararg pairs: Pair<String, Any?>): JsonObject =
        JsonObject(pairs.mapNotNull { (k, v) ->
            when (v) {
                null -> null
                is String -> k to kotlinx.serialization.json.JsonPrimitive(v)
                is Int -> k to kotlinx.serialization.json.JsonPrimitive(v)
                is JsonObject -> k to v
                is JsonArray -> k to v
                else -> k to kotlinx.serialization.json.JsonPrimitive(v.toString())
            }
        }.toMap())

    /** Step 1 of sign-in: may return a slider captcha the user must solve. */
    suspend fun requestAuth(username: String, password: String): AuthStep {
        val d = call(
            "POST", signedPath("AuthToken/login", false),
            bodyOf("username" to username, "password" to password),
        ).jsonObject
        val c = d["captcha"] as? JsonObject
        return AuthStep(
            token = d["token"]?.jsonPrimitive?.contentOrNull,
            captcha = c?.let {
                Captcha(
                    top = it["top"]?.jsonPrimitive?.intOrNull ?: 0,
                    backgroundB64 = it["background"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    sliderB64 = it["slider"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                )
            },
        )
    }

    /** Step 2: create the session. [solution]/trails come from the user dragging the captcha piece. */
    suspend fun createSession(
        username: String,
        password: String,
        token: String?,
        solution: Int? = null,
        trailX: List<Int>? = null,
        trailY: List<Int>? = null,
        twoFactor: String? = null,
    ): Account {
        val pairs = mutableListOf<Pair<String, Any?>>(
            "username" to username,
            "password" to password,
            "session_type_id" to 2,
        )
        if (token != null) {
            pairs += "secure_token" to token
            pairs += "secure_token_sig" to sha256Hex(token + TOKEN_SALT)
        }
        if (solution != null) pairs += "captcha_solution" to solution
        if (trailX != null && trailY != null) {
            pairs += "captcha_trail" to bodyOf(
                "x" to JsonArray(trailX.map { kotlinx.serialization.json.JsonPrimitive(it) }),
                "y" to JsonArray(trailY.map { kotlinx.serialization.json.JsonPrimitive(it) }),
            )
        }
        if (!twoFactor.isNullOrBlank()) pairs += "2fa_code" to twoFactor.trim()
        // Debug only: keys/status, never password or token values.
        println("Roya/Windscribe login keys=" + pairs.map { it.first } +
            " hasToken=" + (token != null) + " solution=" + solution +
            " ratio=" + (solution?.let { it / 221f }) +
            " trail=" + (trailX?.size ?: 0))
        return accountOf(call("POST", signedPath("Session", false), bodyOf(*pairs.toTypedArray())).jsonObject, "")
    }

    suspend fun account(sessionHash: String): Account =
        accountOf(call("GET", signedPath("Session", true), bearer = sessionHash).jsonObject, sessionHash)

    suspend fun signOut(sessionHash: String) {
        runCatching {
            call("DELETE", signedPath("Session", true), bodyOf("session_type_id" to 2), bearer = sessionHash)
        }
    }

    suspend fun credentials(sessionHash: String): Credentials {
        val d = call("GET", signedPath("ServerCredentials", true), bearer = sessionHash).jsonObject
        fun dec(key: String): String {
            val raw = d[key]?.jsonPrimitive?.contentOrNull.orEmpty()
            return runCatching {
                @OptIn(kotlin.io.encoding.ExperimentalEncodingApi::class)
                kotlin.io.encoding.Base64.decode(raw).decodeToString()
            }.getOrDefault(raw)
        }
        return Credentials(dec("username"), dec("password"))
    }

    suspend fun servers(account: Account): List<Server> {
        var path = "serverlist/mob-v2/${if (account.premium) 1 else 0}/${account.locHash}"
        if (account.alc.isNotEmpty()) path += "?alc=" + account.alc.joinToString(",")
        val locations = call("GET", path, assets = true) as? JsonArray ?: return emptyList()
        val out = mutableListOf<Server>()
        for (locEl in locations) {
            val loc = locEl as? JsonObject ?: continue
            val groups = loc["groups"] as? JsonArray ?: continue
            for (gEl in groups) {
                val g = gEl as? JsonObject ?: continue
                val nodes = (g["nodes"] as? JsonArray)?.mapNotNull { it as? JsonObject }.orEmpty()
                val hosts = (nodes.ifEmpty {
                    (g["hosts"] as? JsonArray)?.mapNotNull { it as? JsonObject }.orEmpty()
                })
                    .sortedByDescending { it["weight"]?.jsonPrimitive?.intOrNull ?: 1 }
                    .mapNotNull { node ->
                        listOf("ip3", "hostname", "ip", "ip2").firstNotNullOfOrNull { key ->
                            node[key]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { h -> h.isNotEmpty() }
                        }
                    }
                    .distinct()
                    .take(4)
                if (hosts.isEmpty()) continue
                val name = listOf(
                    loc["name"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    g["city"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    g["nick"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                ).filter { it.isNotBlank() }.joinToString(" · ")
                out += Server(
                    name = name.ifBlank { hosts.first() },
                    countryCode = loc["country_code"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    proOnly = (g["pro"]?.jsonPrimitive?.intOrNull ?: 0) != 0,
                    hosts = hosts,
                    wgPublicKey = g["wg_pubkey"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty(),
                )
            }
        }
        return out
    }

    private fun accountOf(d: JsonObject, fallbackHash: String): Account {
        val alc = (d["alc"] as? JsonArray)?.mapNotNull { it.jsonPrimitive.contentOrNull }.orEmpty()
        return Account(
            sessionHash = d["session_auth_hash"]?.jsonPrimitive?.contentOrNull?.ifEmpty { fallbackHash } ?: fallbackHash,
            premium = (d["is_premium"]?.jsonPrimitive?.intOrNull ?: 0) != 0,
            locHash = d["loc_hash"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            alc = alc,
        )
    }

    /**
     * Real Windscribe WireGuard config (vc64): generate a fresh X25519
     * key pair on-device, register the public key with the account
     * (WgConfigs/init -> preshared key), ask Windscribe for this node's
     * tunnel address/DNS (WgConfigs/connect), and build a standard
     * WireGuard config from the server's real endpoint + wg_pubkey.
     * Any API failure throws with Windscribe's exact message.
     */
    @OptIn(kotlin.io.encoding.ExperimentalEncodingApi::class)
    suspend fun wireguardConfig(sessionHash: String, server: Server): String {
        val host = server.hosts.firstOrNull()
            ?: throw ApiException("Windscribe sent no endpoint for ${server.name}")
        if (server.wgPublicKey.isBlank()) {
            throw ApiException("Windscribe sent no WireGuard public key for ${server.name}; refresh the server list")
        }
        val keys = java.security.KeyPairGenerator.getInstance("X25519").generateKeyPair()
        val privateRaw = keys.private.encoded.takeLast(32).toByteArray()
        val publicRaw = keys.public.encoded.takeLast(32).toByteArray()
        val privateKey = kotlin.io.encoding.Base64.encode(privateRaw)
        val publicKey = kotlin.io.encoding.Base64.encode(publicRaw)
        // Verify: public key derived from our private key (X25519 with
        // the base point) must equal the one we register below.
        val derived = runCatching {
            val kf = java.security.KeyFactory.getInstance("X25519")
            val priv = kf.generatePrivate(
                java.security.spec.XECPrivateKeySpec(
                    java.security.spec.NamedParameterSpec("X25519"), privateRaw,
                ),
            )
            val base = kf.generatePublic(
                java.security.spec.XECPublicKeySpec(
                    java.security.spec.NamedParameterSpec("X25519"),
                    java.math.BigInteger.valueOf(9),
                ),
            )
            val agreement = javax.crypto.KeyAgreement.getInstance("X25519")
            agreement.init(priv)
            agreement.doPhase(base, true)
            kotlin.io.encoding.Base64.encode(agreement.generateSecret())
        }.getOrNull()
        LogBus.append(
            "ROYA-LOG Windscribe: wg public-key derived-from-private match=" + (derived == publicKey),
        )
        if (derived != null && derived != publicKey) {
            throw ApiException("کلید عمومی Windscribe با کلید خصوصی ساخته‌شده یکی نیست؛ دوباره تلاش کن")
        }
        val init = call(
            "POST", signedPath("WgConfigs/init", true),
            bodyOf(
                "session_auth_hash" to sessionHash,
                "session_type_id" to 2,
                "wg_pubkey" to publicKey,
                "force_init" to 1,
            ),
            bearer = sessionHash,
        ).jsonObject
        val initConfig = init["config"] as? JsonObject ?: init
        val preshared = initConfig["PresharedKey"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        if (preshared.isEmpty()) throw ApiException("Windscribe WgConfigs/init sent no preshared key")
        val conn = call(
            "POST", signedPath("WgConfigs/connect", true),
            bodyOf(
                "session_auth_hash" to sessionHash,
                "session_type_id" to 2,
                "wg_pubkey" to publicKey,
                "hostname" to host,
            ),
            bearer = sessionHash,
        ).jsonObject
        val connConfig = conn["config"] as? JsonObject ?: conn
        val address = connConfig["Address"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        val dns = connConfig["DNS"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        // Endpoint host/port from the SAME connect response (vc96: the
        // old code ignored it and hardcoded port 443 on the list host).
        val endpoint = connConfig["Endpoint"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        val endpointHost = endpoint.substringBeforeLast(':', "").trim('[', ']')
            .takeIf { it.isNotEmpty() } ?: host
        val endpointPort = endpoint.substringAfterLast(':', "").toIntOrNull()
        val apiPorts = listOf("Port", "port", "wg_port", "WgPort")
            .mapNotNull { connConfig[it]?.jsonPrimitive?.contentOrNull?.toIntOrNull() }
        val ports = (listOfNotNull(endpointPort) + apiPorts +
            listOf(443, 123, 53, 1194, 65142)).distinct()
        LogBus.append(
            "ROYA-LOG Windscribe: wg host=" + host + " endpointHost=" + endpointHost +
                " endpointPort=" + endpointPort + " tryPorts=" + ports +
                " initKeys=" + initConfig.keys + " connKeys=" + connConfig.keys +
                " sameResponse address=" + address.isNotEmpty() +
                " preshared=" + preshared.isNotEmpty() +
                " peerKeyFromServerList=" + server.wgPublicKey.isNotBlank(),
        )
        if (address.isEmpty()) throw ApiException("Windscribe WgConfigs/connect sent no tunnel address for $host")
        return com.carbonvpn.app.domain.config.WireGuardConfigBuilder.json(
            com.carbonvpn.app.domain.config.WireGuardConfigBuilder.Params(
                remark = "Windscribe " + server.name,
                server = endpointHost,
                port = ports.first(),
                localAddresses = address.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                privateKey = privateKey,
                peerPublicKey = server.wgPublicKey,
                presharedKey = preshared,
                allowedIps = listOf("0.0.0.0/0", "::/0"),
                mtu = 1280,
                dns = dns.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                keepalive = 25,
                // Client-side junk only (standard WG server): Jc/Jmin/
                // Jmax, S=0, default H — through the AWG core.
                awg = com.carbonvpn.app.domain.config.AwgConfig.amneziaDefaults(),
                wgPorts = ports,
            ),
        )
    }
}
