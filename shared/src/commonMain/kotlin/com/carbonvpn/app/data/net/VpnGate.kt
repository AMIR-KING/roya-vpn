package com.carbonvpn.app.data.net

import com.carbonvpn.app.core.LogBus
import com.carbonvpn.app.core.LogSource
import com.carbonvpn.app.domain.config.ConfigParser
import com.carbonvpn.app.platform.httpGetText
import com.carbonvpn.app.platform.httpJson
import com.carbonvpn.app.shared.resources.Res
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * VPN Gate (University of Tsukuba academic project): public volunteer OpenVPN
 * relays, no account. The official list API returns CSV with each server's
 * country, ping, line speed and its OpenVPN config (base64). Volunteer
 * servers: speed/stability vary and operators may keep logs — the UI says so.
 *
 * Fetch is multi-route because DNS filtering can resolve the API domain to a
 * fake address: official HTTPS first, then DNS-over-HTTPS to the real IP
 * with the correct Host, then plain HTTP, then the last-good cached list,
 * then a bundled snapshot (2026-12-27) so the list never comes up empty.
 * A live refresh replaces cache and snapshot.
 */
object VpnGate {
    data class Server(
        val host: String,
        val ip: String,
        val pingMs: Int,
        val speedBps: Long,
        val country: String,
        val countryShort: String,
        val sessions: Int,
        val configText: String,
    ) {
        val speedMbps: Double get() = speedBps / 1_000_000.0
    }

    enum class Source { LIVE, CACHE, SNAPSHOT }

    data class FetchResult(
        val servers: List<Server>,
        val source: Source,
        val liveCsv: String? = null,
    )

    const val SNAPSHOT_DATE = "2026-12-27"

    private const val API_HOST = "www.vpngate.net"
    private const val API_PATH = "/api/iphone/"
    private val DOH_SERVERS = listOf(
        "https://cloudflare-dns.com/dns-query",
        "https://dns.google/dns-query",
        "https://doh.dns.sb/dns-query",
    )

    private fun isPrivateOrFake(ip: String): Boolean {
        val p = ip.split('.').mapNotNull { it.toIntOrNull() }
        if (p.size != 4) return true
        return p[0] == 10 || p[0] == 127 || (p[0] == 172 && p[1] in 16..31) ||
            (p[0] == 192 && p[1] == 168) || (p[0] == 169 && p[1] == 254) || p[0] == 0
    }

    private suspend fun dohResolve(): List<String> {
        for (server in DOH_SERVERS) {
            val result = runCatching { DohProbe.resolve(server, API_HOST, timeoutMs = 6_000) }
                .getOrNull()?.getOrNull().orEmpty()
            val real = result.filter { !isPrivateOrFake(it) }
            if (real.isNotEmpty()) return real
        }
        return emptyList()
    }

    /** Trimmed CSV kept on device as the last-good list (top servers only). */
    fun trimCsv(csv: String, maxServers: Int = 40): String {
        val lines = csv.lineSequence().toList()
        val head = lines.filter { it.startsWith("*") || it.startsWith("#") }
        val rows = lines.filter { it.isNotBlank() && !it.startsWith("*") && !it.startsWith("#") }
        return (head + rows.take(maxServers)).joinToString("\n")
    }

    suspend fun fetch(cachedCsv: String? = null): FetchResult = withContext(Dispatchers.Default) {
        val errors = ArrayList<String>()

        suspend fun tryBody(label: String, block: suspend () -> String): FetchResult? {
            return try {
                val body = block()
                val servers = parse(body)
                if (servers.isNotEmpty()) {
                    LogBus.log(LogSource.App, 'I', "VPN Gate: live list OK via $label (${servers.size} servers) / لیست زنده از مسیر $label آمد")
                    FetchResult(servers, Source.LIVE, trimCsv(body))
                } else {
                    errors += "$label: empty list"
                    LogBus.log(LogSource.App, 'W', "VPN Gate: route $label returned an empty list / مسیر $label لیست خالی داد")
                    null
                }
            } catch (t: Throwable) {
                errors += "$label: ${t.message ?: t.toString()}"
                LogBus.log(LogSource.App, 'W', "VPN Gate: route $label failed: ${t.message ?: t.toString()} / مسیر $label ناموفق بود")
                null
            }
        }

        // 1) Official API over HTTPS (short timeout: filtered DNS fails fast).
        tryBody("https") {
            httpGetText(
                "https://$API_HOST$API_PATH", "RoyaVPN",
                connectTimeoutMs = 8_000, readTimeoutMs = 20_000,
            )
        }?.let { return@withContext it }

        // 2) DNS-over-HTTPS to the real IP, correct Host header (bypasses
        //    filtered local DNS that returns a fake private address).
        val ips = dohResolve()
        LogBus.log(LogSource.App, 'I', "VPN Gate: DoH resolved ${ips.size} real IP(s) / تعداد آی‌پی واقعی از DoH: ${ips.size}")
        for (ip in ips.take(4)) {
            tryBody("doh-ip") {
                val r = httpJson(
                    "GET", "http://$ip$API_PATH",
                    mapOf("Host" to API_HOST, "User-Agent" to "RoyaVPN"),
                    null, connectTimeoutMs = 8_000, readTimeoutMs = 20_000,
                )
                if (r.code !in 200..299) throw IllegalStateException("HTTP ${r.code}")
                r.body
            }?.let { return@withContext it }
        }

        // 3) Plain HTTP on the domain (some networks only filter HTTPS/DNS).
        tryBody("http") {
            httpGetText(
                "http://$API_HOST$API_PATH", "RoyaVPN",
                connectTimeoutMs = 8_000, readTimeoutMs = 20_000,
            )
        }?.let { return@withContext it }

        // 4) Bare official domain, HTTPS then HTTP (different DNS answer
        //    and certificate path than the www host on some filters).
        for (url in listOf("https://vpngate.net$API_PATH", "http://vpngate.net$API_PATH")) {
            tryBody(url.substringBefore(":")) {
                httpGetText(url, "RoyaVPN", connectTimeoutMs = 8_000, readTimeoutMs = 20_000)
            }?.let { return@withContext it }
        }

        // 5) Last-good cached list from a previous live fetch.
        if (!cachedCsv.isNullOrBlank()) {
            val servers = parse(cachedCsv)
            if (servers.isNotEmpty()) return@withContext FetchResult(servers, Source.CACHE)
        }

        // 6) Bundled snapshot, clearly labeled with its date in the UI.
        val snapshot = runCatching {
            Res.readBytes("files/vpngate/snapshot.csv").decodeToString()
        }.getOrNull()
        if (!snapshot.isNullOrBlank()) {
            val servers = parse(snapshot)
            if (servers.isNotEmpty()) return@withContext FetchResult(servers, Source.SNAPSHOT)
        }

        throw IllegalStateException(errors.joinToString(" | ").ifBlank { "VPN Gate list unavailable" })
    }

    fun parse(csv: String): List<Server> {
        val out = ArrayList<Server>()
        for (line in csv.lineSequence()) {
            val row = line.trim()
            if (row.isEmpty() || row.startsWith("*") || row.startsWith("#") ||
                row.startsWith("HostName,")
            ) continue
            // Last field is the base64 OpenVPN config (no commas inside it);
            // free-text fields before it may contain commas, so split from both ends.
            val configB64 = row.substringAfterLast(',').trim()
            if (configB64.length < 100) continue
            val head = row.substringBeforeLast(',').split(',')
            if (head.size < 8) continue
            val config = runCatching { ConfigParser.decodeBase64Utf8(configB64) }.getOrNull() ?: continue
            if (!config.contains("remote", ignoreCase = true)) continue
            out += Server(
                host = head[0].trim(),
                ip = head[1].trim(),
                pingMs = head[3].trim().toIntOrNull() ?: -1,
                speedBps = head[4].trim().toLongOrNull() ?: 0L,
                country = head[5].trim(),
                countryShort = head[6].trim(),
                sessions = head[7].trim().toIntOrNull() ?: 0,
                configText = config,
            )
        }
        return out
    }
}
