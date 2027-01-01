package com.carbonvpn.app.data.net

import com.carbonvpn.app.core.LogBus
import com.carbonvpn.app.core.LogSource
import com.carbonvpn.app.platform.httpJson
import com.carbonvpn.app.platform.secureRandomToken
import com.carbonvpn.app.platform.tcpConnectMillis
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

/**
 * Roya Free (vc172): real guest HTTPS-proxy locations, no account.
 * Measured live 2027-01-01: domain race -> POST /v3/launch/ (guest
 * token) -> GET /v3/location/extension/ (proxyType=0 is exactly the
 * 7 free locations NL/FR/GB/RU/SG/US-Virginia/US-Oregon) ->
 * POST /v3/server/list/ {region,type:0,protocol:"https"} returns
 * real proxy host/port/credentials; TLS CONNECT answered 200.
 * Credentials are returned to the UI only for encrypted on-phone
 * storage and the imported profile; never logged.
 */
object RoyaFree {
    data class Location(
        val id: String, val name: String, val countryCode: String,
        val region: String, val pingMs: Long = -2L,
    )
    data class ProxyServer(
        val host: String, val port: Int, val username: String, val password: String,
        val regionName: String, val pingMs: Long = -2L,
    ) {
        fun link(name: String): String {
            fun enc(v: String) = v.map { c ->
                if (c.isLetterOrDigit() || c in "-_.~") c.toString()
                else c.code.toString(16).uppercase().padStart(2, '0').let { "%$it" }
            }.joinToString("")
            return "https://${enc(username)}:${enc(password)}@$host:$port?security=tls&core=singbox#${enc(name)}"
        }
    }
    data class Guest(val token: String, val base: String, val udid: String) {
        fun encode(): String = buildJsonObject {
            put("token", token); put("base", base); put("udid", udid)
        }.toString()
        companion object {
            fun decode(text: String?): Guest? {
                if (text.isNullOrBlank()) return null
                val o = runCatching { Json.parseToJsonElement(text).jsonObject }.getOrNull() ?: return null
                fun s(k: String) = o[k]?.jsonPrimitive?.contentOrNull.orEmpty()
                if (s("token").isBlank() || s("base").isBlank()) return null
                return Guest(s("token"), s("base"), s("udid"))
            }
        }
    }

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    // Reserve domains from the public api.json config; raced live,
    // fastest /v3/available/ wins. DoH fallback lives in httpJson's
    // direct-IP path for account hosts; here the race itself is the
    // DNS/filtering fallback (6 independent domains).
    private val DOMAINS = listOf(
        "https://hibchr.com", "https://hisball.com", "https://bitphox.com",
        "https://freloop.com", "https://tronlit.com", "https://tronyza.com",
    )
    private const val UA = "Mozilla/5.0 (Linux; Android 14) RoyaVPN"

    private suspend fun raceDomain(): String = withContext(Dispatchers.Default) {
        val results = DOMAINS.map { base ->
            async {
                val t0 = System.currentTimeMillis()
                val ok = runCatching {
                    httpJson("GET", "$base/v3/available/", mapOf("User-Agent" to UA), null, 6_000, 8_000).code in 200..299
                }.getOrDefault(false)
                if (ok) base to (System.currentTimeMillis() - t0) else null
            }
        }.awaitAll().filterNotNull().sortedBy { it.second }
        val winner = results.firstOrNull()?.first
            ?: throw IllegalStateException("هیچ‌کدام از دامنه‌های Roya Free جواب ندادند؛ اینترنت یا فیلترینگ را چک کن و دوباره تلاش کن")
        LogBus.log(LogSource.App, 'I', "ROYA-LOG RoyaFree: domain race winner=${winner.removePrefix("https://")} alive=${results.size}/${DOMAINS.size}")
        winner
    }

    suspend fun guest(existing: Guest?): Guest {
        if (existing != null) {
            val ok = runCatching {
                httpJson("GET", existing.base + "/v3/user/",
                    mapOf("User-Agent" to UA, "Authorization" to "Bearer ${existing.token}"),
                    null, 8_000, 12_000).code in 200..299
            }.getOrDefault(false)
            if (ok) return existing
            LogBus.log(LogSource.App, 'W', "ROYA-LOG RoyaFree: stored guest token dead; minting a fresh guest")
        }
        val base = raceDomain()
        val udid = existing?.udid?.takeIf { it.isNotBlank() } ?: secureRandomToken(36)
        val body = buildJsonObject {
            put("udid", udid); put("appVersion", "5.0.3"); put("platform", "firefox")
            put("platformVersion", UA); put("timeZone", "Asia/Tehran"); put("deviceName", "Roya VPN")
        }
        val resp = httpJson("POST", "$base/v3/launch/",
            mapOf("User-Agent" to UA, "Content-Type" to "application/json"),
            body.toString(), 10_000, 20_000)
        val obj = runCatching { json.parseToJsonElement(resp.body).jsonObject }.getOrNull()
        val token = obj?.get("access")?.jsonPrimitive?.contentOrNull.orEmpty()
        if (resp.code !in 200..299 || token.isBlank()) {
            throw IllegalStateException("ساخت نشست مهمان Roya Free ناموفق بود (HTTP ${resp.code})؛ دوباره تلاش کن")
        }
        LogBus.log(LogSource.App, 'I', "ROYA-LOG RoyaFree: guest session ok host=${base.removePrefix("https://")}")
        return Guest(token, base, udid)
    }

    private suspend fun authedGet(guest: Guest, path: String): JsonObject {
        val resp = httpJson("GET", guest.base + path,
            mapOf("User-Agent" to UA, "Authorization" to "Bearer ${guest.token}"),
            null, 10_000, 25_000)
        if (resp.code == 401) throw IllegalStateException("نشست مهمان Roya Free منقضی شده؛ دوباره «دریافت سرورها» را بزن")
        if (resp.code !in 200..299) throw IllegalStateException("Roya Free خطا داد (HTTP ${resp.code})؛ دوباره تلاش کن")
        return runCatching { json.parseToJsonElement(resp.body).jsonObject }.getOrNull()
            ?: throw IllegalStateException("پاسخ Roya Free خوانا نبود؛ دوباره تلاش کن")
    }

    /** Exactly the free locations the API returns (proxyType=0). */
    suspend fun locations(guest: Guest): List<Location> {
        val root = authedGet(guest, "/v3/location/extension/")
        val arr = root["locations"] as? JsonArray ?: return emptyList()
        val out = arr.mapNotNull { el ->
            val o = el as? JsonObject ?: return@mapNotNull null
            if ((o["proxyType"]?.jsonPrimitive?.intOrNull ?: 1) != 0) return@mapNotNull null
            Location(
                id = o["id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                name = o["name"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                countryCode = o["countryCode"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                region = o["region"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            ).takeIf { it.region.isNotBlank() && it.name.isNotBlank() }
        }
        LogBus.log(LogSource.App, 'I', "ROYA-LOG RoyaFree: free locations=${out.size} regions=${out.joinToString(",") { it.region }}")
        return out
    }

    suspend fun servers(guest: Guest, location: Location): List<ProxyServer> {
        val body = buildJsonObject {
            put("region", location.region); put("type", 0); put("protocol", "https")
        }
        val resp = httpJson("POST", guest.base + "/v3/server/list/",
            mapOf("User-Agent" to UA, "Content-Type" to "application/json",
                "Authorization" to "Bearer ${guest.token}"),
            body.toString(), 10_000, 25_000)
        if (resp.code == 401) throw IllegalStateException("نشست مهمان Roya Free منقضی شده؛ دوباره «دریافت سرورها» را بزن")
        if (resp.code !in 200..299) throw IllegalStateException("گرفتن سرور ${location.name} ناموفق بود (HTTP ${resp.code})")
        val arr = runCatching { json.parseToJsonElement(resp.body).jsonArray }.getOrNull()
            ?: throw IllegalStateException("پاسخ سرورهای Roya Free خوانا نبود")
        val out = arr.mapNotNull { el ->
            val o = el as? JsonObject ?: return@mapNotNull null
            val host = (o["addresses"] as? JsonArray)?.firstOrNull()?.jsonPrimitive?.contentOrNull.orEmpty()
            val port = o["port"]?.jsonPrimitive?.intOrNull ?: 0
            val user = o["username"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val pass = o["password"]?.jsonPrimitive?.contentOrNull.orEmpty()
            if (host.isBlank() || port !in 1..65535 || user.isBlank() || pass.isBlank()) null
            else ProxyServer(host, port, user, pass,
                o["regionName"]?.jsonPrimitive?.contentOrNull.orEmpty())
        }
        if (out.isEmpty()) throw IllegalStateException("برای ${location.name} سرور فعالی برنگشت؛ یک لوکیشن دیگر را امتحان کن")
        LogBus.log(LogSource.App, 'I', "ROYA-LOG RoyaFree: servers region=${location.region} count=${out.size}")
        return out
    }

    /** Real TCP ping per location via its first real proxy host. */
    suspend fun pingLocations(guest: Guest, locations: List<Location>): List<Location> =
        withContext(Dispatchers.Default) {
            locations.map { loc ->
                async {
                    val ms = runCatching {
                        val first = servers(guest, loc).first()
                        tcpConnectMillis(first.host, first.port, 4_000)
                    }.getOrDefault(-1L)
                    loc.copy(pingMs = if (ms >= 0) ms else -1L)
                }
            }.awaitAll().sortedWith(
                compareBy<Location> { if (it.pingMs >= 0) 0 else 1 }.thenBy { it.pingMs },
            )
        }
}
