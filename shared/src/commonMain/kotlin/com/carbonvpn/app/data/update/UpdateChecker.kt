package com.carbonvpn.app.data.update

import com.carbonvpn.app.platform.AppInfo
import com.carbonvpn.app.platform.httpGetViaSocks
import com.carbonvpn.app.platform.httpJson
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

object PlayStore {
    const val PACKAGE = "com.royavpn.android"

    const val MARKET_URL = "market://details?id=$PACKAGE"
    const val WEB_URL = "https://play.google.com/store/apps/details?id=$PACKAGE"

    fun listingUrl(lang: String): String = "$WEB_URL&hl=$lang"

    const val SIGNING_CERT_SHA256 = "4a54234609158a2cbb07b30f024751c236dbcf55242aed7b0fd1cd3a7d0d98ec"
}

enum class Distribution { PlayStore, GitHub }

object GitHubReleases {
    // Roya VPN only: Amir-controlled public manifest in the Roya repo.
    const val REPO = "AMIR-KING/roya-vpn"
    const val PROJECT_URL = "https://github.com/AMIR-KING/roya-vpn"
    const val LATEST_URL = "https://raw.githubusercontent.com/AMIR-KING/roya-vpn/main/latest.json"
    const val FALLBACK_URL = "https://raw.githubusercontent.com/AMIR-KING/roya-vpn/main/update.json"
    const val LATEST_API = LATEST_URL
}

data class UpdateInfo(
    val versionName: String,
    val versionCode: Int = 0,
    val releaseNotes: String,
    val downloadUrl: String? = null,
    val assets: Map<String, String> = emptyMap(),
    val sha256: String = "",
    val apkUrls: List<String> = emptyList(),
    val critical: Boolean = false,
    val minSupportedVersionCode: Int = 0,
    val sizeBytes: Long = 0,
)

object UpdateChecker {
    private const val BROWSER_UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) " +
            "Chrome/124.0.0.0 Safari/537.36"

    private val VERSION_ANCHOR = Regex("""\[\[\["([0-9][0-9A-Za-z._\- ]{0,31})"]],\[\[\[""")

    private const val NOTES_ANCHOR = "[null,[null,\""

    private const val NOTES_WINDOW = 8_000

    // Roya VPN only manifest; fail safely, never offer another app.
    suspend fun fetchLatest(
        distribution: Distribution,
        abis: List<String>,
        socksPort: Int?,
        lang: String,
    ): UpdateInfo? {
        // vc136 root fix: equal version is "up to date", not a failed check.
        // Try direct first, then the tunnel SOCKS route; no IDs sent.
        for (manifestUrl in listOf(GitHubReleases.LATEST_URL, GitHubReleases.FALLBACK_URL)) {
          for (route in listOf(null, socksPort).distinct()) {
            val info = runCatching {
                val resp = httpJson("GET", manifestUrl, mapOf("Accept" to "application/json", "Cache-Control" to "no-cache", "User-Agent" to AppInfo.userAgent), null, 10_000, 20_000, socksPort = route)
                if (resp.code !in 200..299) return@runCatching null
                val o = Json.parseToJsonElement(resp.body) as? JsonObject ?: return@runCatching null
                fun str(k: String) = (o[k] as? JsonPrimitive)?.content.orEmpty()
                fun int(k: String) = str(k).toIntOrNull() ?: 0
                fun bool(k: String) = str(k).equals("true", true)
                val pkg = str("packageName"); val code = int("versionCode"); val name = str("versionName")
                val urls = ((o["apkUrls"] as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.content } ?: emptyList())
                    .filter { it.startsWith("https://") }
                    .ifEmpty { listOf(str("apkUrl")).filter { it.startsWith("https://") } }
                com.carbonvpn.app.core.LogBus.append("D/roya update source=$manifestUrl remoteCode=$code localCode=${AppInfo.versionCode} packageOk=${pkg == "com.royavpn.android"}")
                if (pkg != "com.royavpn.android" || code <= 0 || name.isBlank() || urls.isEmpty()) return@runCatching null
                val notes = ((o["changelog"] as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.content }
                    ?.joinToString("\n") { "• $it" }.orEmpty())
                    .ifBlank { str("changelog") }.ifBlank { str("releaseNotes") }
                UpdateInfo(
                    name, code, notes, urls.first(),
                    mapOf("arm64-v8a" to urls.first()),
                    sha256 = str("sha256").lowercase(),
                    apkUrls = urls,
                    critical = bool("critical") || bool("mandatory"),
                    minSupportedVersionCode = int("minSupportedVersionCode"),
                    sizeBytes = str("sizeBytes").toLongOrNull() ?: 0,
                )
            }.getOrNull()
            if (info != null) return info
          }
        }
        return null
    }

    /** The lines of [notes] in the reader's language: a release says everything twice, in Persian and in English. */
    fun notesIn(notes: String, persian: Boolean): List<String> {
        val lines = notes.lines().map { it.trim().removePrefix("•").removePrefix("-").trim() }.filter { it.isNotEmpty() }
        val own = lines.filter { line -> line.any { it in '\u0600'..'\u06FF' } == persian }
        return own.ifEmpty { lines }
    }

    fun releaseNotesFrom(markdown: String): String {
        val start = markdown.indexOf(WHATS_NEW)
        if (start < 0) return ""
        val section = markdown.substring(start + WHATS_NEW.length).substringBefore("\n<sub>").substringBefore("\n### ")
        return section.lines()
            .map { line ->
                line.trim()
                    .replace(Regex("""\[([^\]]+)]\([^)]*\)"""), "$1")
                    .replace("**", "")
                    .replace("`", "")
                    .replace(Regex("<[^>]*>"), "")
                    .let { if (it.startsWith("- ") || it.startsWith("* ")) "• " + it.substring(2) else it }
            }
            .joinToString("\n")
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()
    }

    private const val WHATS_NEW = "### What's new"

    fun compareVersions(a: String, b: String): Int {
        val x = numericSegments(a)
        val y = numericSegments(b)
        for (i in 0 until maxOf(x.size, y.size)) {
            val d = x.getOrElse(i) { 0 }.compareTo(y.getOrElse(i) { 0 })
            if (d != 0) return d
        }
        return 0
    }

    private fun numericSegments(v: String): List<Int> =
        Regex("\\d+").findAll(v).map { it.value.toIntOrNull() ?: 0 }.toList()

    private fun readJsString(s: String, start: Int): String {
        val out = StringBuilder()
        var i = start
        while (i < s.length) {
            val c = s[i]
            if (c == '"') break
            if (c != '\\' || i + 1 >= s.length) {
                out.append(c)
                i++
                continue
            }
            when (val esc = s[i + 1]) {
                'u' -> {
                    val code = if (i + 6 <= s.length) s.substring(i + 2, i + 6).toIntOrNull(16) else null
                    if (code != null) {
                        out.append(code.toChar())
                        i += 6
                    } else {
                        out.append(esc)
                        i += 2
                    }
                }
                'n' -> { out.append('\n'); i += 2 }
                't' -> { out.append('\t'); i += 2 }
                'r' -> i += 2
                else -> { out.append(esc); i += 2 }
            }
        }
        return out.toString()
    }

    private fun htmlToPlainText(raw: String): String = raw
        .replace(Regex("(?i)<br\\s*/?>"), "\n")
        .replace(Regex("(?i)</(p|div|li)>"), "\n")
        .replace(Regex("(?i)<li[^>]*>"), "• ")
        .replace(Regex("<[^>]*>"), "")
        .replace("&nbsp;", " ")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&amp;", "&")
        .replace(Regex("[ \t]+\n"), "\n")
        .replace(Regex("\n{3,}"), "\n\n")
        .trim()
}

object NudgePolicy {
    const val UPDATE_CHECK_INTERVAL_MS = 6L * 60 * 60 * 1000 // vc124 auto check 6h foreground

    const val UPDATE_DISMISS_SNOOZE_MS = 24L * 60 * 60 * 1000

    const val RATE_INTERVAL_MS = 24L * 60 * 60 * 1000

    const val RATE_MIN_CONNECTIONS = 5

    const val STAR_MIN_CONNECTIONS = 5
    const val STAR_AFTER_OFFER_MS = 30L * 60 * 1000
}
