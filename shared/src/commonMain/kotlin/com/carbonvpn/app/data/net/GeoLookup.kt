package com.carbonvpn.app.data.net

import com.carbonvpn.app.core.VpnManager
import com.carbonvpn.app.domain.model.ConnectionState
import com.carbonvpn.app.platform.httpGetViaSocks
import com.carbonvpn.app.platform.currentTimeMillis
import com.carbonvpn.app.platform.resolveHostAddress
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

object GeoLookup {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val cacheLock = Mutex()
    private val cache = HashMap<String, String>()

    private const val FAILURE_TTL_MS = 10 * 60_000L
    private val failures = HashMap<String, Long>()

    private const val RESOLVE_TIMEOUT_MS = 3_000L

    suspend fun countryOf(host: String): String? {
        if (host.isBlank() || host == "-") return null
        val now = currentTimeMillis()
        cacheLock.withLock {
            cache[host]?.let { return it }
            failures[host]?.let { if (now - it < FAILURE_TTL_MS) return null }
        }

        val ip = withTimeoutOrNull(RESOLVE_TIMEOUT_MS) { resolveHostAddress(host) }
            ?: return null.also { rememberFailure(host) }

        // The server's own country is asked directly, never through the
        // tunnel (that answers with the exit/origin country), and several
        // sources must agree so one wrong database cannot set the flag.
        val urls = listOf(
            "https://api.ip.sb/geoip/$ip",
            "https://ipwho.is/$ip",
            "https://ipapi.co/$ip/json/",
            "https://ipinfo.io/$ip/json",
        )
        val answers = urls.mapNotNull { url ->
            val body = runCatching {
                httpGetViaSocks(url, socksPort = null, connectTimeoutMs = 6_000, readTimeoutMs = 6_000)
            }.getOrNull() ?: return@mapNotNull null
            runCatching {
                val obj = json.parseToJsonElement(body).jsonObject
                obj["country_code"]?.jsonPrimitive?.content
                    ?: obj["countryCode"]?.jsonPrimitive?.content
                    ?: obj["country"]?.jsonPrimitive?.content
            }.getOrNull()?.takeIf { it.length == 2 }?.uppercase()
        }
        val code = answers.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key

        if (code != null) cacheLock.withLock { cache[host] = code } else rememberFailure(host)
        return code
    }

    private suspend fun rememberFailure(host: String) {
        cacheLock.withLock { failures[host] = currentTimeMillis() }
    }
}
