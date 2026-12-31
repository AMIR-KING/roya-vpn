package com.carbonvpn.app.domain.config

import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/**
 * On-device config decryptor/importer (vc69), Pantegnos-style.
 * Recognizes locked/special config files from other VPN/proxy apps and
 * extracts standard configs (share links, WireGuard .conf, sing-box /
 * Xray JSON) that Roya VPN can import directly. Everything runs on the
 * phone; nothing is uploaded. Formats that are locked with a private
 * in-app key or bound to an account yield no extractable config and the
 * caller shows a clear unsupported error — never a fake server.
 */
object ConfigDecryptor {
    val EXTENSIONS = setOf(
        "slip", "ehi", "dark", "hat", "npvt", "npvs", "nm", "happ", "bpf",
        "tls", "v2box", "zsx", "sip", "rkt", "conf", "json", "txt", "vpn", "yaml", "yml",
    )

    fun isSupportedName(name: String): Boolean =
        name.substringAfterLast('.', "").lowercase() in EXTENSIONS

    /** Returns standard config text ready for ConfigRepository.importText, or null. */
    @OptIn(ExperimentalEncodingApi::class)
    fun extract(bytes: ByteArray): String? {
        val texts = mutableListOf<String>()
        texts += bytes.decodeToString()
        // Printable-string scan for binary containers.
        texts += printableRuns(bytes)
        // Base64 layers (whole-file and embedded blobs), up to 3 deep.
        var layer = texts.toList()
        repeat(3) {
            val next = mutableListOf<String>()
            for (t in layer) {
                for (blob in BASE64_BLOB.findAll(t)) {
                    val raw = blob.value.replace('-', '+').replace('_', '/')
                    val padded = raw + "=".repeat((4 - raw.length % 4) % 4)
                    runCatching { Base64.decode(padded).decodeToString() }
                        .getOrNull()?.takeIf { it.isNotBlank() }?.let { next += it }
                }
            }
            if (next.isEmpty()) return@repeat
            texts += next
            layer = next
        }
        val found = linkedSetOf<String>()
        for (t in texts) {
            for (m in LINK.findAll(t)) found += m.value.trim().trimEnd('"', '\'', ',', ')', ']', '}')
            if (t.contains("[Interface]") && t.contains("PrivateKey")) found += t.trim()
            val trimmed = t.trim()
            if (trimmed.startsWith("{") && (trimmed.contains("\"outbounds\"") ||
                    trimmed.contains("\"protocol\"") || trimmed.contains("\"server\""))
            ) found += trimmed
        }
        return found.takeIf { it.isNotEmpty() }?.joinToString("\n")
    }

    private fun printableRuns(bytes: ByteArray): String {
        val out = StringBuilder()
        var run = StringBuilder()
        for (b in bytes) {
            val c = b.toInt() and 0xFF
            if (c in 32..126 || c == 10 || c == 13 || c == 9) run.append(c.toChar())
            else {
                if (run.length >= 24) out.append(run).append('\n')
                run = StringBuilder()
            }
        }
        if (run.length >= 24) out.append(run)
        return out.toString()
    }

    private val LINK = Regex(
        """(vless|vmess|trojan|ss|shadowsocks|socks5?|https?|wireguard|wg|awg|amneziawg|hysteria2?|hy2|masque|vpn)://[^\s"'<>]+""",
        RegexOption.IGNORE_CASE,
    )
    private val BASE64_BLOB = Regex("""[A-Za-z0-9+/=_-]{40,}""")
}
