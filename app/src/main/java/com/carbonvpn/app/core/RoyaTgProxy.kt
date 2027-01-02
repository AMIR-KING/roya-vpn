package com.carbonvpn.app.core

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import java.io.InputStream
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

/**
 * Roya TG local proxy (vc172), own implementation, Roya branding only.
 * Real local servers on 127.0.0.1: MTProto proxy on 1443 (dd secure
 * obfuscated2, ee FakeTLS) and SOCKS5 on 10818. Upstream modes:
 * Direct (TCP to Telegram DC:443), WsPool (WSS to Telegram web DC),
 * Worker (user's own Cloudflare Worker frame bridge). Metrics are
 * real counters; nothing is faked. No VPN permission is used.
 */
object RoyaTgProxy {
    const val MT_PORT = 1443
    const val SOCKS_PORT = 10818
    private val DC_IPS = mapOf(
        1 to "149.154.175.50", 2 to "149.154.167.51", 3 to "149.154.175.100",
        4 to "149.154.167.91", 5 to "149.154.171.5",
    )

    @Volatile private var running = false
    @Volatile private var mode = "auto"
    @Volatile private var chosenMode = ""
    @Volatile private var probeInfo = ""
    @Volatile private var vpnWarn = ""
    @Volatile private var secretHex = ""
    @Volatile private var workerHost = ""
    @Volatile private var startedAt = 0L
    @Volatile private var lastError = ""
    private val connections = AtomicLong(0)
    private val active = AtomicLong(0)
    private val bytesUp = AtomicLong(0)
    private val bytesDown = AtomicLong(0)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var jobs = mutableListOf<Job>()
    private val sockets = ConcurrentHashMap.newKeySet<Socket>()
    private val listeners = ConcurrentHashMap.newKeySet<ServerSocket>()
    private val random = SecureRandom()

    suspend fun handle(context: Context, action: String, arg: String): String {
        return when (action) {
            "start" -> {
                val o = runCatching { Json.parseToJsonElement(arg).jsonObject }.getOrNull()
                val rawSecret = o?.get("secret")?.jsonPrimitive?.contentOrNull.orEmpty().trim().lowercase()
                // Accept bare 32-hex, dd+32hex, ee+32hex+domainhex; store core 32.
                val core = when {
                    rawSecret.startsWith("dd") && rawSecret.length >= 34 -> rawSecret.substring(2, 34)
                    rawSecret.startsWith("ee") && rawSecret.length >= 34 -> rawSecret.substring(2, 34)
                    else -> rawSecret.filter { it in '0'..'9' || it in 'a'..'f' }
                }
                if (core.length != 32 || core.any { it !in '0'..'9' && it !in 'a'..'f' }) {
                    return statusJson("سکرت Roya TG معتبر نیست؛ باید 32 حرف hex یا با پیشوند ee/dd باشد. «سکرت تازه» را بزن")
                }
                val requested = (o?.get("mode")?.jsonPrimitive?.contentOrNull ?: "auto").lowercase()
                workerHost = normalizeWorkerHost(o?.get("workerHost")?.jsonPrimitive?.contentOrNull.orEmpty())
                if (requested == "worker" && workerHost.isBlank()) {
                    return statusJson("برای حالت Worker آدرس معتبر Worker خودت را وارد کن (مثل name.account.workers.dev)")
                }
                secretHex = core
                // vc174 root fix: never default to Direct on a blocked
                // network. Probe every layer for real first, pick the
                // first that actually connects, persist the choice.
                vpnWarn = detectVpnWarn(context)
                val picked = probeLayers(requested)
                if (picked == null) {
                    mode = requested; chosenMode = ""
                    return statusJson("هیچ‌کدام از لایه‌ها وصل نشد: $probeInfo — اینترنت یا VPN گوشی را چک کن، یا آدرس Worker خودت را وارد کن")
                }
                mode = picked; chosenMode = picked
                runCatching {
                    context.getSharedPreferences("roya_tg", Context.MODE_PRIVATE)
                        .edit().putString("chosenMode", picked).apply()
                }
                LogBus.append("I/RoyaTG probe picked=$picked ($probeInfo)")
                startServers()
                statusJson(if (vpnWarn.isNotBlank()) vpnWarn else lastError)
            }
            "stop" -> { stopServers(); statusJson("") }
            else -> statusJson(lastError)
        }
    }

    private fun statusJson(error: String): String = buildJsonObject {
        put("running", if (running) 1 else 0)
        put("mode", mode)
        put("chosenMode", chosenMode)
        put("probe", probeInfo)
        put("vpnWarn", vpnWarn)
        put("mtPort", MT_PORT)
        put("socksPort", SOCKS_PORT)
        put("connections", connections.get())
        put("active", active.get())
        put("bytesUp", bytesUp.get())
        put("bytesDown", bytesDown.get())
        put("uptimeSec", if (running) (System.currentTimeMillis() - startedAt) / 1000 else 0)
        put("error", error)
    }.toString()

    private fun normalizeWorkerHost(raw: String): String {
        var h = raw.trim().lowercase()
        h = h.removePrefix("https://").removePrefix("http://")
            .removePrefix("wss://").removePrefix("ws://")
        h = h.substringBefore("/").substringBefore("?").trim()
        if (h.isBlank()) return ""
        val ok = h.matches(Regex("""[a-z0-9]([a-z0-9-]*[a-z0-9])?(\.[a-z0-9]([a-z0-9-]*[a-z0-9])?)+(:[0-9]{1,5})?"""))
        return if (ok) h else ""
    }

    private fun detectVpnWarn(context: Context): String = runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val vpn = cm.allNetworks.any { n ->
            cm.getNetworkCapabilities(n)?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
        }
        if (vpn) "هشدار: یک VPN روی گوشی فعال است و ترافیک Roya TG از داخل آن رد می‌شود (تونل دوتایی)؛ اگر وصل نشد VPN را خاموش کن یا Roya VPN را از تونل مستثنا کن" else ""
    }.getOrDefault("")

    private fun persianError(e: Exception): String {
        val m = e.message.orEmpty()
        return when {
            m.contains("ECONNREFUSED") || m.contains("Connection refused") ->
                "اتصال به سرور تلگرام رد شد؛ این لایه روی شبکه تو بسته است، Roya TG را خاموش و دوباره روشن کن تا لایه بعدی تست شود"
            m.contains("timed out", true) || m.contains("timeout", true) ->
                "اتصال به تلگرام طول کشید و قطع شد؛ شبکه ضعیف یا فیلتر است، دوباره تلاش کن"
            m.contains("UnknownHost") || m.contains("Unable to resolve") ->
                "آدرس سرور تلگرام پیدا نشد؛ DNS یا اینترنت گوشی را چک کن"
            m.isNotBlank() && m.any { it in '\u0600'..'\u06FF' } -> m
            else -> "اتصال Roya TG ناموفق بود (${e.javaClass.simpleName})؛ دوباره تلاش کن"
        }
    }

    /** Real probe of Direct / WsPool / Worker; first working wins. */
    private suspend fun probeLayers(requested: String): String? = withContext(Dispatchers.IO) {
        val order = when (requested) {
            "worker" -> listOf("worker", "wspool", "direct")
            "wspool" -> listOf("wspool", "worker", "direct")
            "direct" -> listOf("direct", "wspool", "worker")
            else -> listOf("wspool", "direct", "worker") // auto: blocked-safe first
        }.filter { it != "worker" || workerHost.isNotBlank() }
        val results = mutableListOf<String>()
        for (layer in order) {
            val ok = try {
                when (layer) {
                    "direct" -> probeDirect()
                    "wspool" -> probeWsPool()
                    else -> probeWorker()
                }
            } catch (e: Exception) { false }
            results += "$layer=" + if (ok) "ok" else "fail"
            probeInfo = results.joinToString(" ")
            if (ok) return@withContext layer
        }
        null
    }

    private suspend fun probeDirect(): Boolean = coroutineScope {
        // DC1-5 x 443/80/5222 in parallel, real TCP connect.
        val jobs = DC_IPS.values.flatMap { ip -> listOf(443, 80, 5222).map { ip to it } }
            .map { (ip, port) -> async(Dispatchers.IO) {
                runCatching {
                    Socket().use { it.connect(InetSocketAddress(ip, port), 2500) }; true
                }.getOrDefault(false)
            } }
        jobs.awaitAll().any { it }
    }

    private fun probeWsPool(): Boolean {
        for (dc in listOf(2, 4, 1, 3, 5)) {
            val ok = runCatching { WsUpstream(dc).also { it.close() }; true }.getOrDefault(false)
            if (ok) return true
        }
        return false
    }

    private fun probeWorker(): Boolean {
        if (workerHost.isBlank()) return false
        val conn = java.net.URL("https://$workerHost/").openConnection() as java.net.HttpURLConnection
        conn.connectTimeout = 5000; conn.readTimeout = 8000
        conn.instanceFollowRedirects = false
        return try { conn.responseCode in 200..499 } finally { conn.disconnect() }
    }

    @Synchronized
    private fun startServers() {
        if (running) return
        lastError = ""
        running = true
        startedAt = System.currentTimeMillis()
        jobs += scope.launch { acceptLoop(MT_PORT) { handleMt(it) } }
        jobs += scope.launch { acceptLoop(SOCKS_PORT) { handleSocks(it) } }
        LogBus.append("I/RoyaTG local proxy started mt=$MT_PORT socks=$SOCKS_PORT mode=$mode")
    }

    @Synchronized
    private fun stopServers() {
        running = false
        jobs.forEach { it.cancel() }; jobs.clear()
        listeners.forEach { runCatching { it.close() } }; listeners.clear()
        sockets.forEach { runCatching { it.close() } }; sockets.clear()
        LogBus.append("I/RoyaTG local proxy stopped")
    }

    private fun acceptLoop(port: Int, handler: (Socket) -> Unit) {
        var server: ServerSocket? = null
        try {
            server = ServerSocket().apply {
                reuseAddress = true
                bind(InetSocketAddress("127.0.0.1", port))
            }
            listeners += server
            while (running) {
                val client = server.accept()
                sockets += client
                scope.launch {
                    active.incrementAndGet(); connections.incrementAndGet()
                    try { handler(client) } catch (e: Exception) {
                        lastError = persianError(e)
                        LogBus.append("E/RoyaTG ${e.javaClass.simpleName}: ${e.message}")
                    } finally {
                        active.decrementAndGet()
                        sockets -= client
                        runCatching { client.close() }
                    }
                }
            }
        } catch (e: Exception) {
            if (running) {
                lastError = "پورت $port باز نشد: ${e.message}"
                LogBus.append("E/RoyaTG listen $port failed: ${e.message}")
            }
        } finally {
            server?.let { listeners -= it }
            runCatching { server?.close() }
        }
    }

    // ---- AES-CTR obfuscated2 -------------------------------------

    private class Ctr(key: ByteArray, iv: ByteArray) {
        private val cipher = Cipher.getInstance("AES/CTR/NoPadding").apply {
            init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), IvParameterSpec(iv))
        }
        fun xor(data: ByteArray, off: Int = 0, len: Int = data.size - off): ByteArray =
            cipher.update(data, off, len) ?: ByteArray(0)
    }

    private fun sha256(vararg parts: ByteArray): ByteArray {
        val md = MessageDigest.getInstance("SHA-256")
        parts.forEach { md.update(it) }
        return md.digest()
    }

    private fun hexBytes(hex: String): ByteArray =
        ByteArray(hex.length / 2) { hex.substring(it * 2, it * 2 + 2).toInt(16).toByte() }

    private fun readFully(input: InputStream, n: Int): ByteArray? {
        val buf = ByteArray(n); var off = 0
        while (off < n) {
            val r = input.read(buf, off, n - off)
            if (r < 0) return null
            off += r
        }
        return buf
    }

    /** Upstream byte pipe abstraction for Direct/WsPool/Worker. */
    private interface Upstream {
        fun write(data: ByteArray)
        fun readLoop(onData: (ByteArray) -> Unit)
        fun close()
    }

    private class SocketUpstream(private val socket: Socket) : Upstream {
        override fun write(data: ByteArray) { socket.getOutputStream().write(data); socket.getOutputStream().flush() }
        override fun readLoop(onData: (ByteArray) -> Unit) {
            val input = socket.getInputStream(); val buf = ByteArray(16384)
            while (true) {
                val n = input.read(buf); if (n < 0) break
                onData(buf.copyOf(n))
            }
        }
        override fun close() { runCatching { socket.close() } }
    }

    private fun openUpstream(dc: Int, tag: Byte, dcBytes: ByteArray): Pair<Upstream, Pair<Ctr, Ctr>> {
        // Our own obfuscated2 init toward the DC (no secret on that leg).
        val init = ByteArray(64)
        do { random.nextBytes(init) } while (init[0] == 0xef.toByte())
        init[56] = tag; init[57] = tag; init[58] = tag; init[59] = tag
        init[60] = dcBytes[0]; init[61] = dcBytes[1]; init[62] = 0; init[63] = 0
        val outCtr = Ctr(init.copyOfRange(8, 40), init.copyOfRange(40, 56))
        val ks = outCtr.xor(ByteArray(64))
        val wire = init.copyOf()
        for (i in 0 until 8) wire[56 + i] = (init[56 + i].toInt() xor ks[56 + i].toInt()).toByte()
        val rev = init.copyOfRange(8, 56).reversedArray()
        val inCtr = Ctr(rev.copyOfRange(0, 32), rev.copyOfRange(32, 48))

        val upstream: Upstream = when (mode) {
            "wspool" -> WsUpstream(dc)
            else -> {
                // DC rotation: own DC first on 443/80/5222, then others.
                val own = DC_IPS[kotlin.math.abs(dc)] ?: DC_IPS[2]!!
                val candidates = (listOf(own) + DC_IPS.values.filter { it != own })
                    .flatMap { ip -> listOf(443, 80, 5222).map { ip to it } }
                var socket: Socket? = null
                var lastErr: Exception? = null
                for ((ip, port) in candidates) {
                    try {
                        val s = Socket()
                        s.connect(InetSocketAddress(ip, port), 4000)
                        s.tcpNoDelay = true
                        socket = s; break
                    } catch (e: Exception) { lastErr = e }
                }
                val connected = socket ?: throw IllegalStateException(
                    "Direct: هیچ دیتاسنتر تلگرام روی این شبکه جواب نداد؛ لایه WsPool یا Worker لازم است")
                sockets += connected
                SocketUpstream(connected)
            }
        }
        upstream.write(wire)
        return upstream to (outCtr to inCtr)
    }

    private fun handleMt(client: Socket) {
        client.tcpNoDelay = true
        val input = client.getInputStream()
        val output = client.getOutputStream()
        // Peek first byte: 0x16 = TLS ClientHello (ee FakeTLS).
        val first = input.read()
        if (first < 0) return
        val secret = hexBytes(secretHex)
        val init: ByteArray
        var fakeTls = false
        if (first == 0x16) {
            fakeTls = true
            init = fakeTlsHandshake(input, output, first, secret) ?: return
        } else {
            val rest = readFully(input, 63) ?: return
            init = byteArrayOf(first.toByte()) + rest
        }
        relayMt(client, input, output, init, secret, fakeTls)
    }

    private fun relayMt(
        client: Socket, rawInput: InputStream, rawOutput: OutputStream,
        init: ByteArray, secret: ByteArray, fakeTls: Boolean,
    ) {
        if (mode == "worker") {
            // The Worker performs the MTProto transform itself; pass the
            // client obfuscated stream through unchanged both ways.
            val upstream = WorkerUpstream(workerHost, secretHex)
            upstream.write(init)
            val downJob = scope.launch {
                try {
                    upstream.readLoop { chunk ->
                        synchronized(rawOutput) {
                            if (fakeTls) writeTlsRecord(rawOutput, chunk) else rawOutput.write(chunk)
                            rawOutput.flush()
                        }
                        bytesDown.addAndGet(chunk.size.toLong())
                    }
                } catch (_: Exception) {
                } finally { runCatching { client.close() } }
            }
            try {
                val buf = ByteArray(16384)
                while (true) {
                    val data: ByteArray = if (fakeTls) {
                        readTlsRecord(rawInput) ?: break
                    } else {
                        val n = rawInput.read(buf); if (n < 0) break
                        buf.copyOf(n)
                    }
                    if (data.isEmpty()) continue
                    bytesUp.addAndGet(data.size.toLong())
                    upstream.write(data)
                }
            } finally {
                downJob.cancel(); upstream.close()
            }
            return
        }
        val encKey = sha256(init.copyOfRange(8, 40), secret)
        val clientCtr = Ctr(encKey, init.copyOfRange(40, 56))
        val ks = clientCtr.xor(ByteArray(64))
        val tail = ByteArray(8) { (init[56 + it].toInt() xor ks[56 + it].toInt()).toByte() }
        val tag = tail[0]
        if (!(tag == 0xef.toByte() || tag == 0xee.toByte() || tag == 0xdd.toByte()) ||
            tail[1] != tag || tail[2] != tag || tail[3] != tag
        ) throw IllegalStateException("سکرت Roya TG با کلاینت تلگرام یکی نیست (برچسب MTProto نامعتبر)")
        var dc = (tail[4].toInt() and 0xff) or ((tail[5].toInt() and 0xff) shl 8)
        if (dc > 32767) dc -= 65536
        val rev = init.copyOfRange(8, 56).reversedArray()
        val serverCtr = Ctr(sha256(rev.copyOfRange(0, 32), secret), rev.copyOfRange(32, 48))

        val (upstream, ctrs) = openUpstream(dc, tag, tail.copyOfRange(4, 6))
        val (dcOut, dcIn) = ctrs
        LogBus.append("I/RoyaTG mtproto dc=$dc mode=$mode fakeTls=$fakeTls")

        val downJob = scope.launch {
            try {
                upstream.readLoop { chunk ->
                    val plain = dcIn.xor(chunk)
                    val enc = serverCtr.xor(plain)
                    synchronized(rawOutput) {
                        if (fakeTls) writeTlsRecord(rawOutput, enc) else rawOutput.write(enc)
                        rawOutput.flush()
                    }
                    bytesDown.addAndGet(chunk.size.toLong())
                }
            } catch (_: Exception) {
            } finally {
                runCatching { client.close() }
            }
        }
        try {
            val buf = ByteArray(16384)
            while (true) {
                val data: ByteArray = if (fakeTls) {
                    readTlsRecord(rawInput) ?: break
                } else {
                    val n = rawInput.read(buf); if (n < 0) break
                    buf.copyOf(n)
                }
                if (data.isEmpty()) continue
                bytesUp.addAndGet(data.size.toLong())
                val plain = clientCtr.xor(data)
                upstream.write(dcOut.xor(plain))
            }
        } finally {
            downJob.cancel()
            upstream.close()
        }
    }

    // ---- FakeTLS (ee) ---------------------------------------------
    // ClientHello with HMAC random; answer ServerHello+CCS+appdata
    // records, then MTProto obfuscated stream inside TLS records.

    private fun fakeTlsHandshake(
        input: InputStream, output: OutputStream, first: Int, secret: ByteArray,
    ): ByteArray? {
        val header = readFully(input, 4) ?: return null
        val len = ((header[2].toInt() and 0xff) shl 8) or (header[3].toInt() and 0xff)
        if (len !in 1..16384) throw IllegalStateException("FakeTLS: ClientHello نامعتبر")
        val helloBody = readFully(input, len) ?: return null
        val hello = byteArrayOf(first.toByte()) + header + helloBody
        // Verify HMAC: random at offset 11 (record5+handshake4+version2)
        if (hello.size < 43) throw IllegalStateException("FakeTLS: ClientHello کوتاه است")
        val clientRandom = hello.copyOfRange(11, 43)
        val zeroed = hello.copyOf()
        for (i in 11 until 43) zeroed[i] = 0
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(secret, "HmacSHA256"))
        val digest = mac.doFinal(zeroed)
        if (!MessageDigest.isEqual(digest.copyOfRange(0, 28), clientRandom.copyOfRange(0, 28))) {
            throw IllegalStateException("FakeTLS: سکرت ee با کلاینت یکی نیست")
        }
        // Session id
        var pos = 43
        if (pos >= hello.size) throw IllegalStateException("FakeTLS: session id نیست")
        val sidLen = hello[pos].toInt() and 0xff; pos++
        val sessionId = hello.copyOfRange(pos, minOf(pos + sidLen, hello.size))

        // ServerHello (TLS1.3, x25519 key share)
        val pub = ByteArray(32).also { random.nextBytes(it) }
        val extensions = buildList<Byte> {
            // supported_versions 002b 0002 0304
            addAll(listOf(0x00, 0x2b, 0x00, 0x02, 0x03, 0x04).map { it.toByte() })
            // key_share 0033 0024 001d 0020 <32>
            addAll(listOf(0x00, 0x33, 0x00, 0x24, 0x00, 0x1d, 0x00, 0x20).map { it.toByte() })
            addAll(pub.toList())
        }.toByteArray()
        val shBodyLen = 2 + 32 + 1 + sessionId.size + 2 + 1 + 2 + extensions.size
        val sh = ByteArray(5 + 4 + shBodyLen)
        var o = 0
        sh[o++] = 0x16; sh[o++] = 0x03; sh[o++] = 0x03
        val recLen = 4 + shBodyLen
        sh[o++] = (recLen shr 8).toByte(); sh[o++] = recLen.toByte()
        sh[o++] = 0x02
        sh[o++] = (shBodyLen shr 16).toByte(); sh[o++] = (shBodyLen shr 8).toByte(); sh[o++] = shBodyLen.toByte()
        sh[o++] = 0x03; sh[o++] = 0x03
        val randomOff = o; o += 32
        sh[o++] = sessionId.size.toByte()
        sessionId.copyInto(sh, o); o += sessionId.size
        sh[o++] = 0x13; sh[o++] = 0x01 // TLS_AES_128_GCM_SHA256
        sh[o++] = 0x00
        sh[o++] = (extensions.size shr 8).toByte(); sh[o++] = extensions.size.toByte()
        extensions.copyInto(sh, o)
        // Server random = HMAC(secret, clientRandom + serverHello zeroed)
        val mac2 = Mac.getInstance("HmacSHA256")
        mac2.init(SecretKeySpec(secret, "HmacSHA256"))
        mac2.update(clientRandom)
        val serverRandom = mac2.doFinal(sh)
        serverRandom.copyInto(sh, randomOff)
        synchronized(output) {
            output.write(sh)
            // ChangeCipherSpec
            output.write(byteArrayOf(0x14, 0x03, 0x03, 0x00, 0x01, 0x01))
            // EncryptedExtensions-ish appdata record (opaque to client)
            val app = ByteArray(64).also { random.nextBytes(it) }
            writeTlsRecord(output, app)
            output.flush()
        }
        // First appdata record carries the 64-byte obfuscated init.
        while (true) {
            val record = readTlsRecord(input) ?: return null
            if (record.size >= 64) return record.copyOfRange(0, 64)
            // Short records (CCS etc.) are skipped.
        }
    }

    private fun writeTlsRecord(output: OutputStream, data: ByteArray) {
        var off = 0
        while (off < data.size) {
            val n = minOf(16384, data.size - off)
            output.write(byteArrayOf(0x17, 0x03, 0x03, (n shr 8).toByte(), n.toByte()))
            output.write(data, off, n)
            off += n
        }
    }

    private fun readTlsRecord(input: InputStream): ByteArray? {
        while (true) {
            val header = readFully(input, 5) ?: return null
            val type = header[0].toInt() and 0xff
            val len = ((header[3].toInt() and 0xff) shl 8) or (header[4].toInt() and 0xff)
            if (len > 18432) throw IllegalStateException("FakeTLS: رکورد بزرگ‌تر از حد")
            val body = if (len == 0) ByteArray(0) else readFully(input, len) ?: return null
            if (type == 0x17) return body
            if (type == 0x15) return null // alert
            // CCS / handshake records are skipped.
        }
    }

    // ---- SOCKS5 ----------------------------------------------------

    private fun handleSocks(client: Socket) {
        client.tcpNoDelay = true
        val input = client.getInputStream(); val output = client.getOutputStream()
        val greet = readFully(input, 2) ?: return
        if ((greet[0].toInt() and 0xff) != 5) throw IllegalStateException("SOCKS5: نسخه نامعتبر")
        val methods = readFully(input, greet[1].toInt() and 0xff) ?: return
        output.write(byteArrayOf(5, 0)); output.flush()
        val req = readFully(input, 4) ?: return
        if ((req[1].toInt() and 0xff) != 1) {
            output.write(byteArrayOf(5, 7, 0, 1, 0, 0, 0, 0, 0, 0)); output.flush(); return
        }
        val host: String = when (req[3].toInt() and 0xff) {
            1 -> (readFully(input, 4) ?: return).joinToString(".") { (it.toInt() and 0xff).toString() }
            3 -> {
                val l = input.read(); if (l < 0) return
                (readFully(input, l) ?: return).decodeToString()
            }
            4 -> {
                val b = readFully(input, 16) ?: return
                java.net.InetAddress.getByAddress(b).hostAddress ?: return
            }
            else -> return
        }
        val portBytes = readFully(input, 2) ?: return
        val port = ((portBytes[0].toInt() and 0xff) shl 8) or (portBytes[1].toInt() and 0xff)
        val upstream = Socket()
        try {
            upstream.connect(InetSocketAddress(host, port), 10_000)
        } catch (e: Exception) {
            output.write(byteArrayOf(5, 5, 0, 1, 0, 0, 0, 0, 0, 0)); output.flush()
            throw IllegalStateException("SOCKS5: اتصال به $host:$port ناموفق بود")
        }
        sockets += upstream
        output.write(byteArrayOf(5, 0, 0, 1, 127, 0, 0, 1, (SOCKS_PORT shr 8).toByte(), SOCKS_PORT.toByte()))
        output.flush()
        val down = scope.launch {
            try {
                val buf = ByteArray(16384); val inp = upstream.getInputStream()
                while (true) {
                    val n = inp.read(buf); if (n < 0) break
                    synchronized(output) { output.write(buf, 0, n); output.flush() }
                    bytesDown.addAndGet(n.toLong())
                }
            } catch (_: Exception) {
            } finally { runCatching { client.close() } }
        }
        try {
            val buf = ByteArray(16384); val out = upstream.getOutputStream()
            while (true) {
                val n = input.read(buf); if (n < 0) break
                out.write(buf, 0, n); out.flush()
                bytesUp.addAndGet(n.toLong())
            }
        } finally {
            down.cancel(); runCatching { upstream.close() }
        }
    }

    // ---- WsPool upstream (Telegram web DC over WSS) ----------------

    private class WsUpstream(dc: Int) : Upstream {
        private val socket: Socket
        private val input: InputStream
        private val output: OutputStream
        private val sendLock = Any()

        init {
            // Real WSS to Telegram web DCs with rotation kws<dc>,2,4,1,3,5:
            // TLS with SNI/Host = kwsN.web.telegram.org, WS upgrade /apiws.
            val order = (listOf(kotlin.math.abs(dc).coerceIn(1, 5)) + listOf(2, 4, 1, 3, 5)).distinct()
            var connected: Triple<Socket, InputStream, OutputStream>? = null
            var lastErr: Exception? = null
            for (n in order) {
                try { connected = connectOne("kws$n.web.telegram.org"); break }
                catch (e: Exception) { lastErr = e }
            }
            val c = connected ?: throw IllegalStateException(
                "WsPool: هیچ‌کدام از kws1 تا kws5 تلگرام وب جواب نداد؛ لایه Worker یا VPN لازم است")
            socket = c.first; input = c.second; output = c.third
        }

        private fun connectOne(host: String): Triple<Socket, InputStream, OutputStream> {
            val raw = Socket()
            raw.connect(InetSocketAddress(host, 443), 6000)
            val ssl = (javax.net.ssl.SSLSocketFactory.getDefault()
                as javax.net.ssl.SSLSocketFactory)
                .createSocket(raw, host, 443, true) as javax.net.ssl.SSLSocket
            ssl.soTimeout = 8000
            ssl.startHandshake()
            val inp = ssl.inputStream; val out = ssl.outputStream
            val key = java.util.Base64.getEncoder().encodeToString(ByteArray(16).also { SecureRandom().nextBytes(it) })
            val handshake = "GET /apiws HTTP/1.1\r\nHost: $host\r\nUpgrade: websocket\r\n" +
                "Connection: Upgrade\r\nSec-WebSocket-Key: $key\r\nSec-WebSocket-Version: 13\r\n" +
                "Sec-WebSocket-Protocol: binary\r\nOrigin: https://web.telegram.org\r\n\r\n"
            out.write(handshake.encodeToByteArray()); out.flush()
            val head = StringBuilder()
            while (!head.endsWith("\r\n\r\n")) {
                val b = inp.read(); if (b < 0) break
                head.append(b.toChar())
                if (head.length > 8192) break
            }
            if (!head.contains("101")) {
                runCatching { ssl.close() }
                throw IllegalStateException("WsPool: $host اتصال را قبول نکرد")
            }
            ssl.soTimeout = 0
            return Triple(ssl, inp, out)
        }

        override fun write(data: ByteArray) {
            synchronized(sendLock) {
                val mask = ByteArray(4).also { SecureRandom().nextBytes(it) }
                val header = mutableListOf<Byte>(0x82.toByte())
                when {
                    data.size < 126 -> header += (0x80 or data.size).toByte()
                    data.size <= 65535 -> {
                        header += (0x80 or 126).toByte()
                        header += (data.size shr 8).toByte(); header += data.size.toByte()
                    }
                    else -> {
                        header += (0x80 or 127).toByte()
                        for (i in 7 downTo 0) header += (data.size.toLong() shr (i * 8)).toByte()
                    }
                }
                output.write(header.toByteArray()); output.write(mask)
                output.write(ByteArray(data.size) { (data[it].toInt() xor mask[it % 4].toInt()).toByte() })
                output.flush()
            }
        }

        override fun readLoop(onData: (ByteArray) -> Unit) {
            while (true) {
                val b0 = input.read(); if (b0 < 0) break
                val b1 = input.read(); if (b1 < 0) break
                val opcode = b0 and 0x0f
                var len = (b1 and 0x7f).toLong()
                if (len == 126L) {
                    val e = ByteArray(2); if (input.read(e) < 2) break
                    len = ((e[0].toInt() and 0xff) shl 8 or (e[1].toInt() and 0xff)).toLong()
                } else if (len == 127L) {
                    val e = ByteArray(8); if (input.read(e) < 8) break
                    len = 0; for (x in e) len = (len shl 8) or (x.toInt() and 0xff).toLong()
                }
                val masked = b1 and 0x80 != 0
                val mask = if (masked) ByteArray(4).also { if (input.read(it) < 4) return } else null
                if (len > 4 * 1024 * 1024) break
                val payload = ByteArray(len.toInt())
                var off = 0
                while (off < payload.size) {
                    val n = input.read(payload, off, payload.size - off)
                    if (n < 0) return
                    off += n
                }
                if (mask != null) for (i in payload.indices) {
                    payload[i] = (payload[i].toInt() xor mask[i % 4].toInt()).toByte()
                }
                when (opcode) {
                    2, 1, 0 -> onData(payload)
                    8 -> return
                    9 -> { /* ping: ignore, DC keeps stream */ }
                }
            }
        }

        override fun close() { runCatching { socket.close() } }
    }

    // ---- Worker upstream (own Cloudflare Worker frame bridge) ------

    private class WorkerUpstream(host: String, secretHex: String) : Upstream {
        private val base = "https://$host"
        private val secret = hexBytes(secretHex)
        @Volatile private var sessionToken = ""
        @Volatile private var closed = false
        private var seq = 0
        private var cursor = 0
        private val streamId = 1
        private val queue = java.util.concurrent.LinkedBlockingQueue<ByteArray>()

        init {
            // Capability like the Worker script: HMAC(dd+secret, msg)
            val key = byteArrayOf(0xdd.toByte()) + secret
            val mac = Mac.getInstance("HmacSHA256")
            mac.init(SecretKeySpec(key, "HmacSHA256"))
            val cap = java.util.Base64.getUrlEncoder().withoutPadding()
                .encodeToString(mac.doFinal("tdesktop-web-proxy-bridge-v1\n$host".encodeToByteArray()))
            // Bootstrap token is embedded in the bridge page; fetch it.
            val page = httpText("$base/?bridge=$cap")
            val boot = Regex("BOOT=\"([^\"]+)\"").find(page)?.groupValues?.get(1)
                ?: throw IllegalStateException("Worker: صفحه پل Roya TG پیدا نشد؛ آدرس Worker را چک کن")
            val hello = frame(16, 0, byteArrayOf(1))
            val (headers, _) = httpPost("$base/api/v1/session", boot, hello)
            sessionToken = headers["x-session-token"]
                ?: throw IllegalStateException("Worker: نشست ساخته نشد")
            cursor = headers["x-down-cursor"]?.toIntOrNull() ?: 0
            postFrames(listOf(frame(1, streamId, ByteArray(0))))
            scope.launch { downLoop() }
        }

        private fun frame(type: Int, id: Int, payload: ByteArray): ByteArray {
            val out = ByteArray(8 + payload.size)
            out[0] = type.toByte()
            out[1] = (id shr 16).toByte(); out[2] = (id shr 8).toByte(); out[3] = id.toByte()
            out[4] = (payload.size ushr 24).toByte(); out[5] = (payload.size shr 16).toByte()
            out[6] = (payload.size shr 8).toByte(); out[7] = payload.size.toByte()
            payload.copyInto(out, 8)
            return out
        }

        private fun httpText(url: String): String {
            val conn = java.net.URL(url).openConnection() as java.net.HttpURLConnection
            conn.connectTimeout = 10_000; conn.readTimeout = 20_000
            return conn.inputStream.readBytes().decodeToString()
        }

        private fun httpPost(url: String, token: String, body: ByteArray): Pair<Map<String, String>, ByteArray> {
            val conn = java.net.URL(url).openConnection() as java.net.HttpURLConnection
            conn.requestMethod = "POST"
            conn.connectTimeout = 10_000; conn.readTimeout = 30_000
            conn.setRequestProperty("Authorization", "Bearer $token")
            conn.setRequestProperty("Content-Type", "application/octet-stream")
            conn.doOutput = true
            conn.outputStream.use { it.write(body) }
            val code = conn.responseCode
            val headers = conn.headerFields.entries
                .mapNotNull { (k, v) -> if (k == null) null else k.lowercase() to (v.firstOrNull() ?: "") }
                .toMap()
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val bytes = stream?.readBytes() ?: ByteArray(0)
            if (code !in 200..299 && code != 204) {
                throw IllegalStateException("Worker: HTTP $code")
            }
            return headers to bytes
        }

        @Synchronized
        private fun postFrames(frames: List<ByteArray>) {
            seq++
            val body = frames.fold(ByteArray(0)) { acc, f -> acc + f }
            val conn = java.net.URL("$base/api/v1/up").openConnection() as java.net.HttpURLConnection
            conn.requestMethod = "POST"
            conn.connectTimeout = 10_000; conn.readTimeout = 30_000
            conn.setRequestProperty("Authorization", "Bearer $sessionToken")
            conn.setRequestProperty("X-Up-Seq", seq.toString())
            conn.setRequestProperty("Content-Type", "application/octet-stream")
            conn.doOutput = true
            conn.outputStream.use { it.write(body) }
            if (conn.responseCode !in 200..299) throw IllegalStateException("Worker: ارسال ناموفق HTTP ${conn.responseCode}")
        }

        private fun downLoop() {
            while (!closed) {
                try {
                    val conn = java.net.URL("$base/api/v1/down").openConnection() as java.net.HttpURLConnection
                    conn.requestMethod = "POST"
                    conn.connectTimeout = 10_000; conn.readTimeout = 35_000
                    conn.setRequestProperty("Authorization", "Bearer $sessionToken")
                    conn.setRequestProperty("X-Down-Cursor", cursor.toString())
                    conn.setRequestProperty("Content-Type", "application/octet-stream")
                    conn.doOutput = true
                    conn.outputStream.use { }
                    val code = conn.responseCode
                    cursor = conn.getHeaderField("X-Down-Cursor")?.toIntOrNull() ?: cursor
                    if (code == 200) {
                        val bytes = conn.inputStream.readBytes()
                        var off = 0
                        while (off + 8 <= bytes.size) {
                            val type = bytes[off].toInt() and 0xff
                            val n = ((bytes[off + 4].toInt() and 0xff) shl 24) or
                                ((bytes[off + 5].toInt() and 0xff) shl 16) or
                                ((bytes[off + 6].toInt() and 0xff) shl 8) or
                                (bytes[off + 7].toInt() and 0xff)
                            if (off + 8 + n > bytes.size) break
                            val payload = bytes.copyOfRange(off + 8, off + 8 + n)
                            if (type == 2) queue.put(payload)
                            if (type == 3) { closed = true; queue.put(ByteArray(0)) }
                            off += 8 + n
                        }
                    }
                } catch (_: Exception) {
                    if (!closed) Thread.sleep(1000)
                }
            }
        }

        override fun write(data: ByteArray) {
            // Worker MtStream expects the client obfuscated stream; our
            // DC init is sent as first DATA frame payload verbatim.
            postFrames(listOf(frame(2, streamId, data)))
        }

        override fun readLoop(onData: (ByteArray) -> Unit) {
            while (!closed) {
                val chunk = queue.poll(30, java.util.concurrent.TimeUnit.SECONDS) ?: continue
                if (chunk.isEmpty()) break
                onData(chunk)
            }
        }

        override fun close() {
            closed = true
            runCatching { postFrames(listOf(frame(3, streamId, ByteArray(0)))) }
        }
    }
}
