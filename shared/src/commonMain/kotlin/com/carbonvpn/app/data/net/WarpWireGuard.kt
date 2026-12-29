package com.carbonvpn.app.data.net

import com.carbonvpn.app.domain.config.AwgConfig
import com.carbonvpn.app.domain.config.Protocol
import com.carbonvpn.app.domain.config.ServerConfig
import com.carbonvpn.app.platform.httpJson
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.security.KeyPairGenerator
import java.security.SecureRandom
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/**
 * Real free WARP WireGuard enrollment for the AWG scanner. Approach adapted
 * from openwarpkit/warpscout-android (MIT, see NOTICE): register a fresh
 * X25519 key with Cloudflare, then scan WARP endpoints for the fastest
 * handshake and generate an AmneziaWG profile. No GPL code copied.
 */
object WarpWireGuard {
    private const val REG_URL = "https://api.cloudflareclient.com/v0a4471/reg"
    private val HEADERS = mapOf(
        "User-Agent" to "WARP for Android",
        "CF-Client-Version" to "a-6.35-4471",
        "Content-Type" to "application/json; charset=UTF-8",
    )
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    /** Candidate WARP endpoints scanned for real handshake latency. */
    val ENDPOINTS: List<Pair<String, Int>> = listOf(
        "162.159.192.1" to 2408,
        "162.159.192.1" to 500,
        "162.159.193.1" to 2408,
        "162.159.195.1" to 2408,
        "188.114.96.1" to 2408,
        "188.114.97.1" to 2408,
        "162.159.192.1" to 1701,
        "162.159.192.1" to 4500,
        "162.159.192.1" to 4443,
        "162.159.192.1" to 8443,
        "188.114.98.1" to 2408,
        "188.114.99.1" to 2408,
    )

    @OptIn(ExperimentalEncodingApi::class)
    suspend fun registerAwg(endpointHost: String, endpointPort: Int, awg31: Boolean): ServerConfig {
        com.carbonvpn.app.core.LogBus.append(
            "I/roya WARP account registration (AWG${if (awg31) " 3.1" else ""}) for $endpointHost:$endpointPort",
        )
        val random = SecureRandom()
        val keys = KeyPairGenerator.getInstance("X25519").generateKeyPair()
        val privateRaw = keys.private.encoded.takeLast(32).toByteArray()
        val publicRaw = keys.public.encoded.takeLast(32).toByteArray()
        val serial = ByteArray(8).also { random.nextBytes(it) }
            .joinToString("") { (it.toInt() and 0xff).toString(16).padStart(2, '0') }
        val body = buildJsonObject {
            put("key", Base64.encode(publicRaw))
            put("install_id", "")
            put("fcm_token", "")
            put("tos", WarpMasque.cloudflareTime(System.currentTimeMillis()))
            put("model", "PC")
            put("serial_number", serial)
            put("os_version", "")
            put("key_type", "curve25519")
            put("tunnel_type", "wireguard")
            put("locale", "en_US")
        }
        val created = httpJson("POST", REG_URL, HEADERS, body.toString())
        if (created.code !in 200..299) {
            throw WarpRegistrationException("Cloudflare answered HTTP ${created.code}")
        }
        val account = runCatching { json.parseToJsonElement(created.body) as? JsonObject }.getOrNull()
            ?: throw WarpRegistrationException("Cloudflare sent an unreadable answer")
        val config = account["config"] as? JsonObject
            ?: throw WarpRegistrationException("Cloudflare sent no tunnel config")
        val peer = (config["peers"] as? JsonArray)?.firstOrNull() as? JsonObject
            ?: throw WarpRegistrationException("Cloudflare sent no peer")
        val peerPublicKey = peer.text("public_key")
            ?: throw WarpRegistrationException("Cloudflare sent no peer key")
        val addresses = (config["interface"] as? JsonObject)?.get("addresses") as? JsonObject
        val local = listOfNotNull(
            addresses?.text("v4")?.takeIf { it.isNotBlank() }?.let { if ('/' in it) it else "$it/32" },
            addresses?.text("v6")?.takeIf { it.isNotBlank() }?.let { if ('/' in it) it else "$it/128" },
        )
        if (local.isEmpty()) throw WarpRegistrationException("Cloudflare sent no tunnel address")
        val reserved = (config["client_id"] as? JsonPrimitive)?.content
            ?.let { runCatching { Base64.decode(it).joinToString(",") { b -> (b.toInt() and 0xff).toString() } }.getOrNull() }
        val awg = if (awg31) {
            AwgConfig(
                linkedMapOf(
                    "jc" to (4..6).random().toString(), "jmin" to "10", "jmax" to "50",
                    "s1" to "0", "s2" to "0", "s3" to "0", "s4" to "0",
                    "h1" to "1", "h2" to "2", "h3" to "3", "h4" to "4",
                    "i1" to "<b 0xc000000001><rc 8><t><r 16>",
                ),
            )
        } else {
            AwgConfig.amneziaDefaults()
        }
        return ServerConfig(
            protocol = Protocol.AMNEZIAWG,
            remark = if (awg31) "AWG 3.1 · WARP" else "AWG · WARP",
            address = endpointHost,
            port = endpointPort,
            secretKey = Base64.encode(privateRaw),
            peerPublicKey = peerPublicKey,
            localAddresses = local,
            reserved = reserved,
            wireguardMtu = 1280,
            wireguardKeepalive = 25,
            dnsServers = listOf("1.1.1.1", "1.0.0.1"),
            allowedIps = listOf("0.0.0.0/0", "::/0"),
            awg = awg,
        )
    }

    private fun JsonObject.text(key: String): String? =
        (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.content
}
