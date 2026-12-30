package com.carbonvpn.app.data.net

import com.carbonvpn.app.domain.config.Protocol
import com.carbonvpn.app.domain.config.SecurityConfig
import com.carbonvpn.app.domain.config.ServerConfig
import com.carbonvpn.app.domain.config.TransportConfig
import com.carbonvpn.app.domain.config.XrayJsonBuilder
import com.carbonvpn.app.platform.httpJson
import com.carbonvpn.app.platform.httpPatchJson
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.security.KeyPairGenerator
import java.security.SecureRandom
import java.security.spec.ECGenParameterSpec
import java.util.TimeZone
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

class WarpRegistrationException(message: String) : Exception(message)

object WarpMasque {
    private const val REG_URL = "https://api.cloudflareclient.com/v0a4471/reg"
    private const val PORT = 443
    // Cloudflare returns the HTTP/3 endpoint in config.peers[0].endpoint.
    // HTTP/2 uses its own endpoint (usque endpoint_h2_v4 default); pairing
    // the H3 endpoint with ALPN h2 resets CONNECT-IP and the endpoint
    // certificate key then fails Xray's publicKey pin check.
    private const val H2_ENDPOINT = "162.159.198.2"
    const val NAME = "Cloudflare WARP"

    private val HEADERS = mapOf(
        "User-Agent" to "WARP for Android",
        "CF-Client-Version" to "a-6.35-4471",
        "Content-Type" to "application/json; charset=UTF-8",
    )

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    data class Registration(val h2: ServerConfig, val h3: ServerConfig) {
        fun forAlpn(alpn: String?): ServerConfig = if (alpn == "h3") h3 else h2
    }

    suspend fun register(socksPort: Int? = null): ServerConfig = registerPair(socksPort).h2

    @OptIn(ExperimentalEncodingApi::class)
    suspend fun registerPair(socksPort: Int? = null): Registration {
        com.carbonvpn.app.core.LogBus.append("I/roya ثبت اکانت WARP MASQUE با مسیر TCP/HTTP2؛ اگر UDP بسته باشد هم ترافیک رد می‌شود")
        val random = SecureRandom()
        val keys = KeyPairGenerator.getInstance("EC").apply {
            initialize(ECGenParameterSpec("secp256r1"), random)
        }.generateKeyPair()

        val placeholderKey = ByteArray(32).also { random.nextBytes(it) }
        val serial = ByteArray(8).also { random.nextBytes(it) }.joinToString("") { (it.toInt() and 0xff).toString(16).padStart(2, '0') }
        val registration = buildJsonObject {
            put("key", Base64.encode(placeholderKey))
            put("install_id", "")
            put("fcm_token", "")
            put("tos", cloudflareTime(System.currentTimeMillis()))
            put("model", "PC")
            put("serial_number", serial)
            put("os_version", "")
            put("key_type", "curve25519")
            put("tunnel_type", "wireguard")
            put("locale", "en_US")
        }
        val created = httpJson("POST", REG_URL, HEADERS, registration.toString(), socksPort = socksPort)
        if (created.code !in 200..299) throw WarpRegistrationException(errorOf(created.code, created.body))
        val account = parse(created.body)
        val id = account.text("id") ?: throw WarpRegistrationException("Cloudflare sent no device id")
        val token = account.text("token") ?: throw WarpRegistrationException("Cloudflare sent no device token")

        val enrollment = buildJsonObject {
            put("key", Base64.encode(keys.public.encoded))
            put("key_type", "secp256r1")
            put("tunnel_type", "masque")
            put("name", "Roya VPN")
        }
        val enrolled = httpPatchJson(
            "$REG_URL/$id",
            HEADERS + ("Authorization" to "Bearer $token"),
            enrollment.toString(),
            socksPort = socksPort,
        )
        if (enrolled.code !in 200..299) throw WarpRegistrationException(errorOf(enrolled.code, enrolled.body))
        val accountJson = parse(enrolled.body)
        val privateKey = Base64.encode(keys.private.encoded)
        return Registration(
            h2 = serverFrom(accountJson, privateKey, "h2"),
            h3 = serverFrom(accountJson, privateKey, "h3"),
        )
    }

    fun serverFrom(account: JsonObject, privateKey: String, alpn: String = "h2"): ServerConfig {
        val config = account["config"] as? JsonObject ?: throw WarpRegistrationException("Cloudflare sent no tunnel config")
        val peer = (config["peers"] as? JsonArray)?.firstOrNull() as? JsonObject
            ?: throw WarpRegistrationException("Cloudflare sent no MASQUE endpoint")
        val publicKey = peer.text("public_key")?.let(::pemBody)
            ?: throw WarpRegistrationException("Cloudflare sent no endpoint key")
        if (!isValidEcPublicKey(publicKey)) {
            throw WarpRegistrationException("Cloudflare sent an endpoint key that is not P-256")
        }
        val endpoint = peer["endpoint"] as? JsonObject
        val enrolledHost = endpoint?.text("v4")?.let(::hostOf)
            ?: endpoint?.text("v6")?.let(::hostOf)
            ?: throw WarpRegistrationException("Cloudflare sent no endpoint address")
        // The enrolled endpoint is the H3 endpoint. H2 must dial the H2
        // endpoint while keeping the same enrolled device key, endpoint
        // public key and tunnel addresses from this registration.
        val host = if (alpn == "h3") enrolledHost else
            endpoint?.text("h2_v4")?.let(::hostOf) ?: H2_ENDPOINT
        val addresses = (config["interface"] as? JsonObject)?.get("addresses") as? JsonObject
        val local = listOfNotNull(
            addresses?.text("v4")?.takeIf { it.isNotBlank() }?.let { if ('/' in it) it else "$it/32" },
            addresses?.text("v6")?.takeIf { it.isNotBlank() }?.let { if ('/' in it) it else "$it/128" },
        )
        if (local.isEmpty()) throw WarpRegistrationException("Cloudflare sent no tunnel address")
        return ServerConfig(
            protocol = Protocol.MASQUE,
            remark = NAME,
            address = host,
            port = PORT,
            secretKey = privateKey,
            peerPublicKey = publicKey,
            localAddresses = local,
            transport = TransportConfig(network = "masque"),
            tls = SecurityConfig(
                security = "tls",
                sni = XrayJsonBuilder.WARP_MASQUE_SNI,
                alpn = alpn,
                fingerprint = if (alpn == "h2") "chrome" else null,
            ),
        )
    }

    fun hostOf(endpoint: String): String? {
        val value = endpoint.trim()
        if (value.isEmpty()) return null
        if (value.startsWith("[")) return value.substringAfter('[').substringBefore(']').takeIf { it.isNotEmpty() }
        return if (value.count { it == ':' } == 1) value.substringBefore(':') else value
    }

    /** usque account files carry a SEC1 EC private key; the Xray MASQUE
     *  warp block expects PKCS8 (as registration stores). Wrap SEC1. */
    @OptIn(ExperimentalEncodingApi::class)
    fun pkcs8EcKey(base64: String): String {
        val der = decodeEcKey(base64) ?: return pemBody(base64)
        return when (ecKeyKind(der)) {
            "pkcs8" -> Base64.encode(der)
            "sec1" -> {
                val alg = byteArrayOf(0x30, 0x13, 0x06, 0x07, 0x2A, 0x86.toByte(), 0x48, 0xCE.toByte(), 0x3D, 0x02, 0x01, 0x06, 0x08, 0x2A, 0x86.toByte(), 0x48, 0xCE.toByte(), 0x3D, 0x03, 0x01, 0x07)
                fun derLen(n: Int): ByteArray =
                    if (n < 128) byteArrayOf(n.toByte()) else byteArrayOf(0x81.toByte(), n.toByte())
                val octet = byteArrayOf(0x04) + derLen(der.size) + der
                val body = byteArrayOf(0x02, 0x01, 0x00) + alg + octet
                Base64.encode(byteArrayOf(0x30) + derLen(body.size) + body)
            }
            else -> pemBody(base64)
        }
    }

    /** True only for a real ECDSA P-256 private key (PKCS8 or SEC1 DER).
     *  A 32-byte WireGuard key is NOT one and can never be converted.
     *  DER lengths >= 128 use long form (30 81 ..), which the old
     *  fixed-offset check rejected, so every fresh Java PKCS8 key was
     *  wrongly treated as broken and re-registered on each start. */
    fun isValidEcPrivateKey(raw: String): Boolean =
        decodeEcKey(raw)?.let { ecKeyKind(it) != null } == true

    /** True only for an ECDSA P-256 SubjectPublicKeyInfo DER key, the exact
     *  form Xray compares with the endpoint certificate. A WireGuard
     *  Curve25519 peer key (32 raw bytes) is rejected. */
    fun isValidEcPublicKey(raw: String): Boolean {
        val der = decodeEcKey(raw) ?: return false
        val outer = DerReader(der)
        val (outerTag, content) = outer.read() ?: return false
        if (outerTag != 0x30 || !outer.done) return false
        val reader = DerReader(content)
        val (algTag, alg) = reader.read() ?: return false
        val p256Alg = byteArrayOf(
            0x06, 0x07, 0x2A, 0x86.toByte(), 0x48, 0xCE.toByte(), 0x3D, 0x02, 0x01,
            0x06, 0x08, 0x2A, 0x86.toByte(), 0x48, 0xCE.toByte(), 0x3D, 0x03, 0x01, 0x07,
        )
        val (keyTag, key) = reader.read() ?: return false
        return algTag == 0x30 && alg.contentEquals(p256Alg) &&
            keyTag == 0x03 && key.size == 66 && key[0].toInt() == 0 && key[1].toInt() == 4 &&
            reader.done
    }

    @OptIn(ExperimentalEncodingApi::class)
    private fun decodeEcKey(raw: String): ByteArray? {
        val body = pemBody(raw).replace('-', '+').replace('_', '/')
        val padded = when (body.length % 4) {
            2 -> "$body=="
            3 -> "$body="
            else -> body
        }
        return runCatching { Base64.decode(padded) }.getOrNull()
    }

    private class DerReader(private val bytes: ByteArray) {
        var pos = 0
        val done: Boolean get() = pos == bytes.size
        fun read(): Pair<Int, ByteArray>? {
            if (pos + 2 > bytes.size) return null
            val tag = bytes[pos++].toInt() and 0xff
            var len = bytes[pos++].toInt() and 0xff
            if (len and 0x80 != 0) {
                val count = len and 0x7f
                if (count == 0 || count > 2 || pos + count > bytes.size) return null
                len = 0
                repeat(count) { len = (len shl 8) or (bytes[pos++].toInt() and 0xff) }
            }
            if (len < 0 || pos + len > bytes.size) return null
            val content = bytes.copyOfRange(pos, pos + len)
            pos += len
            return tag to content
        }
    }

    private fun ecKeyKind(der: ByteArray): String? {
        val outer = DerReader(der)
        val (outerTag, content) = outer.read() ?: return null
        if (outerTag != 0x30 || !outer.done) return null
        val reader = DerReader(content)
        val (versionTag, version) = reader.read() ?: return null
        if (versionTag != 0x02 || version.size != 1) return null
        return when (version[0].toInt()) {
            1 -> {
                val (keyTag, key) = reader.read() ?: return null
                if (keyTag == 0x04 && key.size == 32) "sec1" else null
            }
            0 -> {
                val (algTag, alg) = reader.read() ?: return null
                val p256Alg = byteArrayOf(
                    0x06, 0x07, 0x2A, 0x86.toByte(), 0x48, 0xCE.toByte(), 0x3D, 0x02, 0x01,
                    0x06, 0x08, 0x2A, 0x86.toByte(), 0x48, 0xCE.toByte(), 0x3D, 0x03, 0x01, 0x07,
                )
                val (keyTag, key) = reader.read() ?: return null
                if (algTag == 0x30 && alg.contentEquals(p256Alg) &&
                    keyTag == 0x04 && ecKeyKind(key) == "sec1" && reader.done
                ) "pkcs8" else null
            }
            else -> null
        }
    }

    fun pemBody(pem: String): String =
        pem.replace("\\r\\n", "\n").replace("\\n", "\n").replace("\\r", "\n")
            .lineSequence()
            .map { it.trim().trim('"') }
            .filterNot { it.startsWith("-----") }
            .joinToString("")
            .filterNot { it.isWhitespace() }

    fun cloudflareTime(millis: Long): String {
        val zone = TimeZone.getDefault()
        val offsetMinutes = zone.getOffset(millis) / 60_000
        val format = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS", java.util.Locale.US).apply { timeZone = zone }
        val sign = if (offsetMinutes < 0) "-" else "+"
        val abs = kotlin.math.abs(offsetMinutes)
        return format.format(java.util.Date(millis)) + sign + (abs / 60).toString().padStart(2, '0') + ":" + (abs % 60).toString().padStart(2, '0')
    }

    private fun parse(body: String): JsonObject =
        runCatching { json.parseToJsonElement(body) as? JsonObject }.getOrNull()
            ?: throw WarpRegistrationException("Cloudflare sent an unreadable answer")

    private fun JsonObject.text(key: String): String? = (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.content

    private fun errorOf(code: Int, body: String): String {
        val message = runCatching {
            val obj = json.parseToJsonElement(body) as? JsonObject
            ((obj?.get("errors") as? JsonArray)?.firstOrNull() as? JsonObject)?.text("message")
        }.getOrNull()
        return if (message.isNullOrBlank()) "Cloudflare answered HTTP $code" else "Cloudflare: $message"
    }

    /**
     * A flat WARP account JSON file (access_token, endpoint_h2_v4, endpoint_pub_key,
     * endpoint_v4, endpoint_v6, id, ipv4, ipv6, private_key) is a MASQUE HTTP/2
     * account, not WireGuard. Builds one MASQUE H2 profile per distinct endpoint,
     * H2 endpoint first; the token/id are account management data and are not
     * needed (or stored) for the tunnel itself.
     */
    fun serversFromAccountJson(text: String): List<ServerConfig>? {
        val account = runCatching { json.parseToJsonElement(text.trim()) as? JsonObject }.getOrNull()
            ?: return null
        val privateKey = account.text("private_key")?.let(::pemBody)?.takeIf { it.isNotBlank() }?.let(::pkcs8EcKey)
            ?: return null
        val publicKey = account.text("endpoint_pub_key")?.let(::pemBody)?.takeIf { it.isNotBlank() }
            ?: return null
        // endpoint_h2_v4 is the HTTP/2 endpoint; endpoint_v4/v6 are the
        // HTTP/3 endpoints. ALPN must match the endpoint: forcing h2 on an
        // h3 endpoint (or the reverse) brings the tunnel up with no data.
        val endpoints = listOf("endpoint_h2_v4" to "h2", "endpoint_v4" to "h3", "endpoint_v6" to "h3")
            .mapNotNull { (key, alpn) ->
                account.text(key)?.trim()?.takeIf { v -> v.isNotBlank() }?.let { it to alpn }
            }
            .distinctBy { it.first }
        if (endpoints.isEmpty()) return null
        val local = listOfNotNull(
            account.text("ipv4")?.trim()?.takeIf { it.isNotBlank() }
                ?.let { if ('/' in it) it else "$it/32" },
            account.text("ipv6")?.trim()?.takeIf { it.isNotBlank() }
                ?.let { if ('/' in it) it else "$it/128" },
        )
        if (local.isEmpty()) return null
        return endpoints.mapNotNull { (endpoint, alpn) ->
            val host = hostOf(endpoint) ?: return@mapNotNull null
            val port = endpoint.substringAfterLast(':', "")
                .takeIf { endpoint.count { c -> c == ':' } == 1 }
                ?.toIntOrNull()?.takeIf { it in 1..65535 } ?: PORT
            ServerConfig(
                protocol = Protocol.MASQUE,
                remark = "$NAME MASQUE ${alpn.uppercase()}",
                address = host,
                port = port,
                secretKey = privateKey,
                peerPublicKey = publicKey,
                localAddresses = local,
                // No dnsServers: Carbon's built-in WARP profile carries
                // none, so no remoteDNS/serverDns is forced into the
                // generated config; DNS follows the app settings.
                transport = TransportConfig(network = "masque"),
                tls = SecurityConfig(
                    security = "tls",
                    sni = XrayJsonBuilder.WARP_MASQUE_SNI,
                    alpn = alpn,
                    fingerprint = if (alpn == "h2") "chrome" else null,
                ),
            )
        }.takeIf { it.isNotEmpty() }
    }
}
