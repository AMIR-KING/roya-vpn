package com.carbonvpn.app.domain.config

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/**
 * The one WireGuard builder (vc65), separate from SingBoxLinks (which
 * only handles link schemes). Every WireGuard profile — a real provider
 * account/server (Windscribe) and a user .conf file ([Interface]/[Peer])
 * — is built through here, so validation and the sing-box endpoint are
 * identical on both paths. Nothing is hardcoded or fake: every field
 * comes from the account/server response or the user's own file, and a
 * missing field is an exact error, never a guessed default server/key.
 *
 * Profile JSON shape:
 * {"type":"wireguard","server":...,"port":...,"local_address":[...],
 *  "private_key":...,"peer_public_key":...,"preshared_key":...,
 *  "allowed_ips":[...],"mtu":...,"dns":[...],"keepalive":...}
 */
object WireGuardConfigBuilder {
    data class Params(
        val remark: String = "",
        val server: String,
        val port: Int,
        val localAddresses: List<String>,
        val privateKey: String,
        val peerPublicKey: String,
        val presharedKey: String? = null,
        val allowedIps: List<String> = listOf("0.0.0.0/0", "::/0"),
        val mtu: Int? = null,
        val dns: List<String> = emptyList(),
        val keepalive: Int? = null,
        val reserved: String? = null,
        val awg: AwgConfig = AwgConfig(),
        val listenPort: Int? = null,
        val wgPorts: List<Int> = emptyList(),
    )

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    fun build(p: Params): ServerConfig {
        if (p.server.isBlank()) throw ConfigParseException("WireGuard config is missing server endpoint")
        if (p.port !in 1..65535) throw ConfigParseException("WireGuard config has invalid port ${p.port}")
        if (p.privateKey.isBlank()) throw ConfigParseException("WireGuard config is missing private_key")
        if (p.peerPublicKey.isBlank()) throw ConfigParseException("WireGuard config is missing peer_public_key")
        if (p.localAddresses.isEmpty()) throw ConfigParseException("WireGuard config is missing local_address")
        return ServerConfig(
            protocol = if (p.awg.isEmpty) Protocol.WIREGUARD else Protocol.AMNEZIAWG,
            remark = p.remark.ifBlank { p.server },
            address = p.server.trim(),
            port = p.port,
            secretKey = p.privateKey.trim(),
            peerPublicKey = p.peerPublicKey.trim(),
            preSharedKey = p.presharedKey?.trim()?.takeIf { it.isNotEmpty() },
            localAddresses = p.localAddresses.map { it.trim() }.filter { it.isNotEmpty() },
            dnsServers = p.dns.map { it.trim() }.filter { it.isNotEmpty() },
            wireguardMtu = p.mtu,
            wireguardKeepalive = p.keepalive?.takeIf { it > 0 },
            allowedIps = p.allowedIps.map { it.trim() }.filter { it.isNotEmpty() },
            reserved = p.reserved?.trim()?.takeIf { it.isNotEmpty() },
            awg = p.awg,
            listenPort = p.listenPort,
            wgPorts = p.wgPorts,
        )
    }

    fun paramsOf(s: ServerConfig): Params = Params(
        remark = s.remark,
        server = s.address,
        port = s.port,
        localAddresses = s.localAddresses,
        privateKey = s.secretKey,
        peerPublicKey = s.peerPublicKey,
        presharedKey = s.preSharedKey,
        allowedIps = s.allowedIps.ifEmpty { listOf("0.0.0.0/0", "::/0") },
        mtu = s.wireguardMtu,
        dns = s.dnsServers,
        keepalive = s.wireguardKeepalive,
        reserved = s.reserved,
        awg = s.awg,
        listenPort = s.listenPort,
        wgPorts = s.wgPorts,
    )

    /** Exact profile JSON: type/server/port/local_address/private_key/peer_public_key/mtu/dns. */
    fun json(p: Params): String = SingBoxJson.encode(buildJsonObject {
        put("type", "wireguard")
        if (p.remark.isNotBlank()) put("remark", p.remark)
        put("server", p.server.trim())
        put("port", p.port)
        putJsonArray("local_address") { p.localAddresses.forEach { add(it.trim()) } }
        put("private_key", p.privateKey.trim())
        put("peer_public_key", p.peerPublicKey.trim())
        p.presharedKey?.trim()?.takeIf { it.isNotEmpty() }?.let { put("preshared_key", it) }
        putJsonArray("allowed_ips") { p.allowedIps.forEach { add(it.trim()) } }
        put("mtu", p.mtu ?: DEFAULT_WIREGUARD_MTU)
        putJsonArray("dns") { p.dns.forEach { add(it.trim()) } }
        p.keepalive?.takeIf { it > 0 }?.let { put("keepalive", it) }
        p.reserved?.trim()?.takeIf { it.isNotEmpty() }?.let { put("reserved", it) }
        p.listenPort?.let { put("listen_port", it) }
        if (p.wgPorts.isNotEmpty()) putJsonArray("wg_ports") { p.wgPorts.forEach { add(it) } }
        // Every AWG field, including 3.1, unchanged (vc96: these were
        // silently dropped here, so imported AWG lost its obfuscation).
        p.awg.entries.forEach { (k, v) -> put(k, v) }
    })

    fun isBuilderJson(text: String): Boolean {
        val t = text.trim()
        if (!t.startsWith("{")) return false
        val obj = runCatching { json.parseToJsonElement(t) as? JsonObject }.getOrNull() ?: return false
        return obj["type"]?.jsonPrimitive?.contentOrNull == "wireguard" &&
            obj.containsKey("peer_public_key") && obj.containsKey("private_key")
    }

    fun parseJson(text: String): ServerConfig {
        val obj = runCatching { json.parseToJsonElement(text.trim()) as? JsonObject }.getOrNull()
            ?: throw ConfigParseException("Invalid WireGuard JSON")
        fun str(key: String) = obj[key]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        fun list(key: String): List<String> = when (val v = obj[key]) {
            is JsonArray -> v.mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { s -> s.isNotEmpty() } }
            is JsonPrimitive -> v.contentOrNull.orEmpty().split(",").map { it.trim() }.filter { it.isNotEmpty() }
            else -> emptyList()
        }
        return build(
            Params(
                remark = str("remark"),
                server = str("server"),
                port = obj["port"]?.jsonPrimitive?.intOrNull
                    ?: str("port").toIntOrNull()
                    ?: throw ConfigParseException("WireGuard JSON is missing port"),
                localAddresses = list("local_address"),
                privateKey = str("private_key"),
                peerPublicKey = str("peer_public_key"),
                presharedKey = str("preshared_key").takeIf { it.isNotEmpty() },
                allowedIps = list("allowed_ips").ifEmpty { listOf("0.0.0.0/0", "::/0") },
                mtu = obj["mtu"]?.jsonPrimitive?.intOrNull ?: str("mtu").toIntOrNull(),
                dns = list("dns"),
                keepalive = obj["keepalive"]?.jsonPrimitive?.intOrNull ?: str("keepalive").toIntOrNull(),
                reserved = str("reserved").takeIf { it.isNotEmpty() },
                awg = AwgConfig.from(
                    AwgConfig.KEYS.mapNotNull { k -> str(k).takeIf { it.isNotEmpty() }?.let { k to it } }.toMap(),
                ),
                listenPort = obj["listen_port"]?.jsonPrimitive?.intOrNull,
                wgPorts = (obj["wg_ports"] as? JsonArray)
                    ?.mapNotNull { (it as? JsonPrimitive)?.intOrNull } ?: emptyList(),
            ),
        )
    }

    /**
     * Real sing-box WireGuard endpoint (the schema the bundled core
     * accepts): address/private_key at the top, one peer with
     * address/port/public_key/pre_shared_key/allowed_ips.
     */
    fun singBoxEndpoint(p: Params, tag: String): JsonObject {
        build(p) // exact validation, same as every other path
        return buildJsonObject {
            put("type", "wireguard")
            put("tag", tag)
            put("mtu", p.mtu ?: DEFAULT_WIREGUARD_MTU)
            putJsonArray("address") {
                p.localAddresses.forEach { add(SingBoxConvert.prefixOf(it.trim()) ?: it.trim()) }
            }
            put("private_key", p.privateKey.trim())
            putJsonArray("peers") {
                add(buildJsonObject {
                    put("address", p.server.trim())
                    put("port", p.port)
                    put("public_key", p.peerPublicKey.trim())
                    p.presharedKey?.trim()?.takeIf { it.isNotEmpty() }?.let { put("pre_shared_key", it) }
                    putJsonArray("allowed_ips") {
                        p.allowedIps.ifEmpty { listOf("0.0.0.0/0", "::/0") }.forEach {
                            add(SingBoxConvert.prefixOf(it.trim()) ?: it.trim())
                        }
                    }
                    p.keepalive?.takeIf { it > 0 }?.let { put("persistent_keepalive_interval", it) }
                    p.reserved?.trim()?.takeIf { it.isNotEmpty() }
                        ?.let { SingBoxConvert.reservedOf(it) }
                        ?.takeIf { bytes -> bytes.any { it != 0 } }
                        ?.let { bytes -> putJsonArray("reserved") { bytes.forEach { add(it) } } }
                })
            }
        }
    }

    /** User .conf ([Interface]/[Peer]) through the same builder. */
    fun parseConf(text: String, remark: String = ""): ServerConfig {
        var section = ""
        var peers = 0
        val iface = LinkedHashMap<String, String>()
        val peer = LinkedHashMap<String, String>()
        text.lineSequence().forEach { rawLine ->
            val trimmedLine = rawLine.trim()
            val keyPart = trimmedLine.substringBefore('=', "").trim().lowercase()
            // I1-I5 special-junk values may contain '#' or ';' — never
            // strip inside them; other lines keep comment stripping.
            val line = if (keyPart in setOf("i1", "i2", "i3", "i4", "i5")) trimmedLine
                else rawLine.substringBefore('#').substringBefore(';').trim()
            when {
                line.isEmpty() -> Unit
                line.startsWith("[") && line.endsWith("]") -> {
                    section = line.trim('[', ']').lowercase()
                    if (section == "peer") peers++
                }
                else -> {
                    val k = line.substringBefore('=', "").trim().lowercase()
                    val v = line.substringAfter('=', "").trim()
                    if (k.isNotEmpty() && v.isNotEmpty() && !(section == "peer" && peers > 1)) {
                        val target = if (section == "peer") peer else iface
                        val previous = target[k]
                        target[k] = if (previous != null && k in REPEATABLE_KEYS) "$previous, $v" else v
                    }
                }
            }
        }
        val endpoint = peer["endpoint"].orEmpty()
        if (endpoint.isBlank()) throw ConfigParseException("WireGuard config is missing [Peer] Endpoint (نشانی سرور در فایل نیست)")
        if (iface["privatekey"].isNullOrBlank()) throw ConfigParseException("WireGuard config is missing [Interface] PrivateKey (کلید خصوصی در فایل نیست)")
        if (peer["publickey"].isNullOrBlank()) throw ConfigParseException("WireGuard config is missing [Peer] PublicKey (کلید عمومی سرور در فایل نیست)")
        if (iface["address"].isNullOrBlank()) throw ConfigParseException("WireGuard config is missing [Interface] Address (آدرس داخلی در فایل نیست)")
        val host: String
        val portText: String
        if (endpoint.startsWith("[")) {
            host = endpoint.substringAfter('[').substringBefore(']')
            portText = endpoint.substringAfterLast(':', "")
        } else {
            host = endpoint.substringBeforeLast(':', endpoint)
            portText = endpoint.substringAfterLast(':', "")
        }
        if (host.isBlank()) throw ConfigParseException("Config has an invalid Endpoint")
        if (peers > 1) {
            throw ConfigParseException("این فایل چند [Peer] دارد و فعلاً فقط یک Peer پشتیبانی می‌شود")
        }
        val awg = AwgConfig.from(iface + peer)
        for (k in listOf("jc", "jmin", "jmax", "s1", "s2", "s3", "s4")) {
            val v = awg[k]
            if (v.isNotBlank() && (v.toIntOrNull() == null || v.toInt() < 0)) {
                throw ConfigParseException("فایل AmneziaWG خراب است: مقدار ${AwgConfig.CONF_NAME[k]} باید عدد باشد")
            }
        }
        val jmin = awg["jmin"].toIntOrNull(); val jmax = awg["jmax"].toIntOrNull()
        if (jmin != null && jmax != null && jmin > jmax) {
            throw ConfigParseException("فایل AmneziaWG خراب است: Jmin نباید از Jmax بزرگ‌تر باشد")
        }
        fun split(v: String?) = v?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()
        return build(
            Params(
                remark = remark.ifBlank { ConfigParser.wireguardConfName(text) }.ifBlank { host },
                server = host,
                port = portText.toIntOrNull() ?: 51820,
                localAddresses = split(iface["address"]),
                privateKey = iface["privatekey"].orEmpty(),
                peerPublicKey = peer["publickey"].orEmpty(),
                presharedKey = peer["presharedkey"]?.takeIf { it.isNotBlank() },
                // vc97: Reserved (WARP client_id) lives in [Peer] in .conf
                // files (some generators put it in [Interface]); it was
                // silently dropped here, so .conf AWG handshakes carried
                // zero reserved bytes and the peer never answered with
                // data, while vpn:// profiles (no Reserved needed) worked.
                reserved = (peer["reserved"] ?: iface["reserved"])
                    ?.replace(" ", "")?.takeIf { it.isNotBlank() },
                allowedIps = split(peer["allowedips"]).ifEmpty { listOf("0.0.0.0/0", "::/0") },
                mtu = iface["mtu"]?.toIntOrNull(),
                dns = split(iface["dns"]),
                keepalive = ConfigParser.keepaliveSeconds(peer["persistentkeepalive"]),
                awg = awg,
                listenPort = iface["listenport"]?.toIntOrNull(),
            ),
        )
    }

    private val REPEATABLE_KEYS = setOf("address", "allowedips", "dns")
}
