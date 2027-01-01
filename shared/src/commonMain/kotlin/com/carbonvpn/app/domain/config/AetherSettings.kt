package com.carbonvpn.app.domain.config

import kotlinx.serialization.Serializable

/**
 * Full Aether customization, PattNG-style (Amir 2026-12-28). Every field maps
 * to a real flag of the bundled libaether (verified against its --help), or
 * to a real app-level chain (Psiphon / exit-node Xray). Defaults reproduce
 * the current working Turbo path: MASQUE H2 + fragment + turbo scan + dual.
 */
@Serializable
data class AetherSettings(
    /** masque | wg | wiw (WARP-in-WARP) | mim (MASQUE-in-MASQUE) | wg-masque */
    val protocol: String = "masque",
    /** turbo | balanced | thorough | verified | ironclad */
    val scan: String = "thorough",
    /** auto | off | light | firewall | balanced | gfw | aggressive */
    val noize: String = "auto",
    /** freedom | custom */
    val exitNode: String = "freedom",
    val exitNodeName: String = "",
    /** vless/vmess/trojan/ss link of the custom exit node. */
    val exitNodeLink: String = "",
    /** default | tlshello-0-len | tlshello | udp-noise | merge | raw JSON */
    val finalMask: String = "default",
    val finalMaskJson: String = "",
    /** default | oob.0 | oob.0,0 | ttl.10 | Decoy222.auto.chatgpt.com */
    val dialMode: String = "default",
    /** off | warp-psiphon | psiphon-warp | psiphon-only */
    val psiphonChain: String = "off",
    /** "" | direct | cdn (libaether --psiphon-mode) */
    val psiphonMode: String = "",
    /** libaether --psiphon-region, e.g. US */
    val psiphonRegion: String = "",
    /** off | warp-tor | tor-warp | tor-only */
    val torChain: String = "off",
    val address: String = "",
    val port: String = "",
    /** v4 | v6 | both */
    val ipVersion: String = "both",
    // Other settings
    /** h2 | h3 (MASQUE-family transport) */
    val transport: String = "h2",
    val fragment: Boolean = true,
    val quickReconnect: Boolean = true,
    val keepalive: String = "",
    val dns: String = "",
    val masqueSni: String = "www.aparat.ir",
    val exitLoc: String = "",
    /** "" | error | warn | info | debug */
    val logLevel: String = "",
    val stats: Boolean = false,
    val ech: Boolean = false,
) {
    val isCustomized: Boolean get() = this != AetherSettings()

    fun endpoint(): String {
        val host = address.trim()
        if (host.isEmpty()) return ""
        val p = port.trim().toIntOrNull()?.takeIf { it in 1..65535 } ?: 443
        return when {
            host.startsWith("[") -> if (host.contains("]:")) host else "$host:$p"
            host.count { it == ':' } > 1 -> "[$host]:$p"
            host.contains(":") -> host
            else -> "$host:$p"
        }
    }

    /** finalMask JSON for the exit-node outbound, or null for default. */
    fun finalMaskObject(): String? = when (finalMask) {
        "tlshello-0-len" -> """{"tcp":[{"type":"fragment","settings":{"packets":"tlshello","length":"0-104","delay":"1-0"}}]}"""
        "tlshello" -> """{"tcp":[{"type":"fragment","settings":{"packets":"tlshello","length":"6-98","delay":"1-0"}}]}"""
        "udp-noise" -> """{"udp":[{"type":"noise","settings":{"rand":"24-1200","delay":"1230"}}]}"""
        "merge" -> finalMaskJson.trim().takeIf { it.startsWith("{") }
        else -> finalMaskJson.trim().takeIf { finalMask == "raw" && it.startsWith("{") }
    }
}

/** Builds the exact libaether argument list (preview + driver share this). */
object AetherCommand {
    fun args(s: AetherSettings, socksPort: Int, upstreamSocksPort: Int? = null): List<String> {
        val cmd = mutableListOf<String>()
        when (s.protocol) {
            "wg" -> cmd += "--wg"
            "wiw" -> cmd += "--gool-classic"
            "mim" -> { cmd += "--mim"; cmd += if (s.transport == "h3") "--h3" else "--h2" }
            "wg-masque" -> {
                cmd += "--gool"; cmd += if (s.transport == "h3") "--h3" else "--h2"
                cmd += listOf("--gool-peer", "162.159.192.1:2408")
            }
            else -> { cmd += "--masque"; cmd += if (s.transport == "h3") "--h3" else "--h2" }
        }
        if (s.fragment && s.protocol in setOf("masque", "mim", "wg-masque")) cmd += "--fragment"
        if (s.transport == "h3" && s.protocol != "wg" && s.protocol != "wiw") cmd += listOf("--opener", "stun")
        if (s.noize != "auto") cmd += listOf("--noize", s.noize)
        cmd += listOf("--scan", s.scan)
        cmd += when (s.ipVersion) { "v4" -> "-4"; "v6" -> "-6"; else -> "--dual" }
        val endpoint = s.endpoint()
        if (endpoint.isNotEmpty()) {
            cmd += when (s.protocol) {
                "mim" -> listOf("--mim-outer", endpoint)
                "wiw" -> listOf("--wiw-outer", endpoint)
                else -> listOf("--peer", endpoint)
            }
        }
        when (s.psiphonChain) {
            "warp-psiphon" -> cmd += "--psiphon"
            "psiphon-warp" -> cmd += "--psiphon-reverse"
            "psiphon-only" -> cmd += "--psiphon-only"
        }
        if (s.psiphonChain != "off") {
            s.psiphonMode.trim().takeIf { it in setOf("direct", "cdn") }?.let { cmd += listOf("--psiphon-mode", it) }
            s.psiphonRegion.trim().uppercase().takeIf { it.length == 2 }?.let { cmd += listOf("--psiphon-region", it) }
        }
        when (s.torChain) {
            "warp-tor" -> cmd += "--tor"
            "tor-warp" -> cmd += "--tor-reverse"
            "tor-only" -> cmd += "--tor-only"
        }
        if (upstreamSocksPort != null) cmd += listOf("--upstream", "socks5://127.0.0.1:$upstreamSocksPort")
        s.keepalive.trim().toIntOrNull()?.takeIf { it in 0..3600 }?.let { cmd += listOf("--keepalive", it.toString()) }
        s.dns.trim().takeIf { it.isNotEmpty() }?.let { cmd += listOf("--dns", it) }
        if (s.protocol in setOf("masque", "mim", "wg-masque")) {
            s.masqueSni.trim().takeIf { it.isNotEmpty() }?.let { cmd += listOf("--masque-sni", it) }
        }
        s.exitLoc.trim().takeIf { it.isNotEmpty() }?.let { cmd += listOf("--exit-loc", it) }
        s.logLevel.trim().takeIf { it.isNotEmpty() }?.let { cmd += listOf("--log-level", it) }
        if (s.stats) cmd += "--stats"
        if (s.ech && s.protocol in setOf("masque", "mim", "wg-masque")) cmd += listOf("--ech", "auto")
        cmd += listOf("--bind", "127.0.0.1:$socksPort")
        cmd += if (s.quickReconnect) "--quick-reconnect" else "--no-quick-reconnect"
        return cmd
    }

    fun preview(s: AetherSettings, socksPort: Int = 10819): String =
        (listOf("aether") + args(s, socksPort)).joinToString(" ")
}
