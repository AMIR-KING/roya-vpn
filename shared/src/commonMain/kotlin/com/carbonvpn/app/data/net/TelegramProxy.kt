package com.carbonvpn.app.data.net

import com.carbonvpn.app.platform.httpGetText
import com.carbonvpn.app.platform.httpJson
import com.carbonvpn.app.platform.secureRandomToken
import com.carbonvpn.app.platform.sha256
import com.carbonvpn.app.platform.tcpConnectMillis
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Telegram proxies, own implementation (no third-party app code copied):
 * 1) Ready MTProto proxies parsed live from public Telegram channels, each
 *    pinged with a real TCP connect, fastest first. Nothing is invented:
 *    a proxy only appears if a channel really posted it.
 * 2) A WEB proxy deployed as a Cloudflare Worker on the user's own account
 *    with their own API token / global key. The credential is only ever sent
 *    to api.cloudflare.com and stored only on this device by the UI layer.
 */
object TelegramProxy {
    data class MtProxy(
        val server: String,
        val port: Int,
        val secret: String,
        val pingMs: Long = -2L, // -2 = not tested yet, -1 = failed
    ) {
        val link: String get() = "tg://proxy?server=$server&port=$port&secret=$secret"
        val httpsLink: String get() = "https://t.me/proxy?server=$server&port=$port&secret=$secret"
    }

    val suggestedChannels = listOf("ProxyMTProto", "MTProxy", "TelMTProto")

    /** Bundled snapshot of real public proxies from @ProxyMTProto, taken
     *  2026-12-28. Shown (labeled with this date) only when every live
     *  route and the on-device cache fail, so the list is never empty. */
    const val SNAPSHOT_DATE = "2026-12-28"
    val snapshotProxies: List<MtProxy> = listOf(
        MtProxy("orchardloAf.com", 8443, "ee66d1339c057c608b2af321daef9ce6596d69737472696467652e76616c656e6361726f6173742e636f6d"),
        MtProxy("HarboRkiln.com", 8443, "ee66d1339c057c608b2af321daef9ce65962617972696467652e76616c656e6361726f6173742e636f6d"),
        MtProxy("pr.6ml.ir", 443, "ddf0eeb0bd9adc4fd4a93994ee3b2a216b"),
        MtProxy("broxy.saatchi.space", 443, "ddf0eeb0bd9adc4fd4a93994ee3b2a216b"),
        MtProxy("www.prxtg.top", 443, "ee4274afdce63c4c3a2b341bad09220a047777772e70727874672e746f70"),
        MtProxy("bo0ji.co.uk.", 443, "ddf0eeb0bd9adc4fd4a93994ee3b2a216b"),
        MtProxy("dota2top.shop", 443, "eeec15a78c3842e866c302c8526175a68c7975672d6c696e6b2e7275"),
        MtProxy("megaconnect.click", 443, "eeec15a78c3842e866c302c8526175a68c7975672d6c696e6b2e7275"),
        MtProxy("max.fastprx.top", 443, "eecfa453767a4b15622b61914eced57051706574726f766963682e7275"),
        MtProxy("pastrY.lanternloaf.com", 8443, "ee906edd65b59fa18ee8618b51ffa7e7ae6865617468706174682e646f726e61766f6c742e636f6d"),
        MtProxy("hArvEst.quincebarn.com", 8443, "ee906edd65b59fa18ee8618b51ffa7e7ae72697665722e6b657374726f627974652e636f6d"),
        MtProxy("tablEs.tamarwood.com", 8443, "ee28082c3f326f60a2559737e719b5afad616c646572706174682e6272656e6b746563682e636f6d"),
        MtProxy("meNu.cedarbakes.com", 8443, "ee28082c3f326f60a2559737e719b5afad6f616b2e74617276656e6c6f6769632e636f6d"),
        MtProxy("5-222-160-76.nip.io", 443, "eecb611365899bff3c03047be9d167394d352d3232322d3136302d37362e6e69702e696f"),
        MtProxy("catAlog.tamarwood.com", 8443, "eedbd5bef60e6d051f2b71cc546fa82ed0616c646572706174682e6272656e6b746563682e636f6d"),
        MtProxy("cAkeS.cedarbakes.com", 8443, "eedbd5bef60e6d051f2b71cc546fa82ed06f616b2e74617276656e6c6f6769632e636f6d"),
        MtProxy("138.199.216.233", 8443, "dd104462821249bd7ac519130220c25d09"),
        MtProxy("138.199.196.8", 8443, "dd104462821249bd7ac519130220c25d09"),
        MtProxy("138.199.220.230", 8443, "dd104462821249bd7ac519130220c25d09"),
        MtProxy("top.fastprx.top", 443, "ee2eaa3efe26957df17447871a78aa19b0786170692e6f7a6f6e2e7275"),
        MtProxy("k7.prxtg.top", 8443, "eeeda93dfc1ee9042481314271b1b3f53f6b372e70727874672e746f70"),
    )

    fun serializeProxies(list: List<MtProxy>): String =
        list.joinToString("\n") { "${it.server}|${it.port}|${it.secret}" }

    fun deserializeProxies(raw: String?): List<MtProxy> = raw.orEmpty().lines().mapNotNull { line ->
        val parts = line.split('|')
        if (parts.size != 3) null
        else parts[1].toIntOrNull()?.let { port -> MtProxy(parts[0], port, parts[2]) }
    }

    private val linkRegex = Regex(
        """(?:tg://proxy\?|https?://t\.me/proxy\?)([^\s"'<>\\]+)""",
        RegexOption.IGNORE_CASE,
    )
    private val hostRegex = Regex("""^[A-Za-z0-9._-]{1,253}$""")

    private fun percentDecode(s: String): String {
        val out = StringBuilder()
        var i = 0
        while (i < s.length) {
            val c = s[i]
            if (c == '%' && i + 2 < s.length) {
                val hex = s.substring(i + 1, i + 3).toIntOrNull(16)
                if (hex != null) {
                    out.append(hex.toChar()); i += 3; continue
                }
            }
            out.append(if (c == '+') ' ' else c); i++
        }
        return out.toString()
    }

    /** Parses every real proxy link in a channel preview page. */
    fun parseChannelPage(html: String): List<MtProxy> {
        val text = html.replace("&amp;", "&").replace("&#38;", "&").replace("\\/", "/")
        val found = LinkedHashMap<String, MtProxy>()
        for (m in linkRegex.findAll(text)) {
            val params = m.groupValues[1].split('&').mapNotNull { part ->
                val eq = part.indexOf('=')
                if (eq <= 0) null else part.substring(0, eq).lowercase() to percentDecode(part.substring(eq + 1))
            }.toMap()
            val server = params["server"]?.trim()?.trimEnd('.').orEmpty()
            val port = params["port"]?.trim()?.toIntOrNull() ?: continue
            val secret = params["secret"]?.trim().orEmpty()
            if (!hostRegex.matches(server) || port !in 1..65535) continue
            if (secret.length < 32 || secret.any { it.isWhitespace() }) continue
            val proxy = MtProxy(server, port, secret)
            found["$server:$port:$secret"] = proxy
        }
        return found.values.toList()
    }

    fun cleanChannelId(raw: String): String = raw.trim()
        .removePrefix("https://t.me/s/").removePrefix("https://t.me/")
        .removePrefix("http://t.me/s/").removePrefix("http://t.me/")
        .removePrefix("@").substringBefore('/').substringBefore('?')
        .filter { it.isLetterOrDigit() || it == '_' }

    /** Live fetch from a public channel preview; newest posts last in the page. */
    suspend fun fetchFromChannel(channelRaw: String): List<MtProxy> {
        val channel = cleanChannelId(channelRaw)
        if (channel.isBlank()) throw IllegalStateException("channel id is empty")
        var lastError: Throwable? = null
        // Amir 2026-12-29: live fetch root fix. t.me alone is closed on
        // some lines and answers bot-check pages to app user agents, so
        // try every public mirror of the same channel preview with a
        // browser user agent and a cache-busting query; every retry
        // really re-fetches. Only real posted proxy links are parsed.
        val bust = System.currentTimeMillis() / 60_000L
        for (url in listOf(
            "https://t.me/s/$channel?before=0&_=$bust",
            "https://telegram.me/s/$channel?_=$bust",
            "https://telegram.dog/s/$channel?_=$bust",
            "https://rsshub.app/telegram/channel/$channel",
            "https://tgstat.com/channel/@$channel",
            "https://t.me/$channel?_=$bust",
        )) {
            try {
                val html = withContext(Dispatchers.Default) {
                    httpGetText(
                        url,
                        "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0 Mobile Safari/537.36",
                        connectTimeoutMs = 15_000, readTimeoutMs = 25_000,
                    )
                }
                val proxies = parseChannelPage(html)
                if (proxies.isNotEmpty()) return proxies.takeLast(80).reversed()
                lastError = IllegalStateException("no proxy links in @$channel")
            } catch (t: Throwable) {
                lastError = t
            }
        }
        throw lastError ?: IllegalStateException("channel @$channel unavailable")
    }

    /** All hidden source channels merged + deduped (server:port:secret). */
    suspend fun fetchAllChannels(): List<MtProxy> {
        val merged = LinkedHashMap<String, MtProxy>()
        var lastError: Throwable? = null
        for (channel in suggestedChannels) {
            runCatching { fetchFromChannel(channel) }
                .onSuccess { list -> list.forEach { merged.putIfAbsent("${it.server}:${it.port}:${it.secret}", it) } }
                .onFailure { lastError = it }
        }
        if (merged.isEmpty()) throw lastError ?: IllegalStateException("no proxies")
        return merged.values.toList()
    }

    /** Real TCP-connect ping for every proxy, fastest first, failures last. */
    suspend fun pingAll(proxies: List<MtProxy>): List<MtProxy> = withContext(Dispatchers.Default) {
        val gate = Semaphore(16)
        proxies.map { proxy ->
            async {
                gate.withPermit {
                    val ms = runCatching { tcpConnectMillis(proxy.server, proxy.port, 3_000) }
                        .getOrDefault(-1L)
                    proxy.copy(pingMs = if (ms >= 0) ms else -1L)
                }
            }
        }.awaitAll().sortedWith(
            compareBy<MtProxy> { if (it.pingMs >= 0) 0 else 1 }.thenBy { it.pingMs },
        )
    }

    // ---- Cloudflare WEB proxy -------------------------------------------------

    data class CloudflareResult(
        val workerName: String,
        val host: String,
        val secretHex: String,
        val link: String,
        val accountName: String,
        val reachable: Boolean,
    )

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private const val CF_API = "https://api.cloudflare.com/client/v4"

    fun newSecretHex(): String =
        sha256(secureRandomToken(48).encodeToByteArray()).take(16)
            .joinToString("") { (it.toInt() and 0xff).toString(16).padStart(2, '0') }

    fun cleanWorkerName(raw: String): String {
        val cleaned = raw.trim().lowercase()
            .map { if (it.isLetterOrDigit() || it == '-') it else '-' }
            .joinToString("").trim('-').take(54)
        return cleaned.ifBlank { "roya-webproxy" }
    }

    private fun cfError(body: String, code: Int): String {
        val obj = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull()
        val messages = (obj?.get("errors") as? JsonArray)?.mapNotNull {
            runCatching { it.jsonObject["message"]?.jsonPrimitive?.contentOrNull }.getOrNull()
        }.orEmpty()
        return if (messages.isNotEmpty()) "Cloudflare: " + messages.joinToString("; ")
        else "Cloudflare HTTP $code: ${body.take(180)}"
    }

    private suspend fun cf(
        method: String,
        path: String,
        headers: Map<String, String>,
        body: String? = null,
        contentType: String = "application/json",
    ): JsonObject {
        val r = httpJson(
            method, CF_API + path,
            headers + ("Content-Type" to contentType) + ("User-Agent" to "RoyaVPN"),
            body, connectTimeoutMs = 20_000, readTimeoutMs = 60_000,
        )
        val obj = runCatching { json.parseToJsonElement(r.body).jsonObject }.getOrNull()
        val success = obj?.get("success")?.jsonPrimitive?.contentOrNull == "true"
        if (r.code !in 200..299 || !success) throw IllegalStateException(cfError(r.body, r.code))
        return obj ?: JsonObject(emptyMap())
    }

    /**
     * Validates the user's own Cloudflare credential, deploys the WEB-proxy
     * Worker on their account and enables its workers.dev address.
     * [email] is only for a Global API Key; leave blank for an API Token.
     */
    suspend fun deployCloudflareProxy(
        credential: String,
        email: String,
        workerNameRaw: String,
        secretHex: String,
        onStage: (String) -> Unit = {},
    ): CloudflareResult {
        val cred = credential.trim()
        if (cred.isBlank()) throw IllegalStateException("Cloudflare token/key is empty")
        val headers = if (email.isNotBlank()) {
            mapOf("X-Auth-Email" to email.trim(), "X-Auth-Key" to cred)
        } else {
            mapOf("Authorization" to "Bearer $cred")
        }
        onStage("verify")
        if (email.isNotBlank()) cf("GET", "/user", headers)
        else cf("GET", "/user/tokens/verify", headers)

        onStage("account")
        val accounts = cf("GET", "/accounts?per_page=50", headers)["result"] as? JsonArray
        val account = accounts?.firstOrNull()?.jsonObject
            ?: throw IllegalStateException("Cloudflare: no account on this credential")
        val accountId = account["id"]?.jsonPrimitive?.contentOrNull
            ?: throw IllegalStateException("Cloudflare: account id missing")
        val accountName = account["name"]?.jsonPrimitive?.contentOrNull.orEmpty()

        val workerName = cleanWorkerName(workerNameRaw)
        val secret = secretHex.lowercase().filter { it in '0'..'9' || it in 'a'..'f' }
            .takeIf { it.length == 32 } ?: newSecretHex()

        onStage("deploy")
        val boundary = "----RoyaVPN" + secureRandomToken(24).filter { it.isLetterOrDigit() }
        val metadata = """{"main_module":"worker.js","compatibility_date":"2025-04-01",""" +
            """"bindings":[{"type":"secret_text","name":"PROXY_SECRET","text":"$secret"},""" +
            """{"type":"durable_object_namespace","name":"RELAY","class_name":"Relay"}],""" +
            """"migrations":[{"tag":"v1","new_sqlite_classes":["Relay"]}]}"""
        val multipart = buildString {
            append("--").append(boundary).append("\r\n")
            append("Content-Disposition: form-data; name=\"metadata\"\r\n")
            append("Content-Type: application/json\r\n\r\n")
            append(metadata).append("\r\n")
            append("--").append(boundary).append("\r\n")
            append("Content-Disposition: form-data; name=\"worker.js\"; filename=\"worker.js\"\r\n")
            append("Content-Type: application/javascript+module\r\n\r\n")
            append(workerScript())
            append("\r\n--").append(boundary).append("--\r\n")
        }
        cf(
            "PUT", "/accounts/$accountId/workers/scripts/$workerName", headers,
            multipart, "multipart/form-data; boundary=$boundary",
        )

        onStage("subdomain")
        runCatching {
            cf(
                "POST",
                "/accounts/$accountId/workers/services/$workerName/environments/production/subdomain",
                headers, """{"enabled":true}""",
            )
        }
        val subdomain = cf("GET", "/accounts/$accountId/workers/subdomain", headers)["result"]
            ?.jsonObject?.get("subdomain")?.jsonPrimitive?.contentOrNull
            ?: throw IllegalStateException(
                "Cloudflare: worker deployed but no workers.dev subdomain; " +
                    "enable it in Workers & Pages settings",
            )
        val host = "$workerName.$subdomain.workers.dev"

        onStage("probe")
        val reachable = runCatching {
            withContext(Dispatchers.Default) {
                httpGetText("https://$host/", "RoyaVPN", connectTimeoutMs = 12_000, readTimeoutMs = 15_000)
            }
            true
        }.getOrDefault(false)

        return CloudflareResult(
            workerName = workerName,
            host = host,
            secretHex = secret,
            link = "tg://webproxy?server=$host&secret=dd$secret",
            accountName = accountName,
            reachable = reachable,
        )
    }
}
