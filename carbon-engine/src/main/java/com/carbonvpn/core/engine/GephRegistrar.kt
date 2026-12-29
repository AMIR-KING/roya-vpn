package com.carbonvpn.core.engine

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.ServerSocket
import java.net.Socket

/** Shared geph5-client YAML (official Geph broker config). Used for the real
 *  connection and for the short-lived registration instance. */
object GephYaml {
    fun build(
        gephDir: File,
        socksPort: Int,
        controlPort: Int,
        dryRun: Boolean,
        credentialsYaml: String,
    ): String = """
            socks5_listen: 127.0.0.1:$socksPort
            http_proxy_listen: 127.0.0.1:0
            pac_listen: 127.0.0.1:0
            control_listen: 127.0.0.1:$controlPort
            exit_constraint: auto
            allow_direct: false
            cache: ${File(gephDir, "cache").absolutePath}
            broker:
              priority_race:
                1500:
                  aws_lambda:
                    function_name: geph-lambda-bouncer
                    region: us-east-1
                    obfs_key: "855MJGAMB58MCPJBB97NADJ36D64WM2T:C4TN2M1H68VNMRVCCH57GDV2C5VN6V3RB8QMWP235D0P4RT2ACV7GVTRCHX3EC37"
                1000:
                  fronted:
                    front: https://gcore.com/
                    host: broker-gcore.geph.io
                0:
                  fronted:
                    front: https://fonts.bunny.net/
                    host: geph-broker-d5ff98b7.b-cdn.net
                500:
                  fronted:
                    front: https://www.cdn77.com/
                    host: 1826209743.rsc.cdn77.org
            tunneled_broker:
              direct: https://broker.geph.io
            broker_keys:
              master: 88c1d2d4197bed815b01a22cadfc6c35aa246dddb553682037a118aebfaa3954
              mizaru_free: 0558216cbab7a9c46f298f4c26e171add9af87d0694988b8a8fe52ee932aa754
              mizaru_plus: cf6f58868c6d9459b3a63bc2bd86165631b3e916bad7f62b578cd9614e0bcb3b
              mizaru_bw: 3082010a0282010100d0ae53a794ea37bf2e100cb3a872177ec6c11e8375fdcbf92960ce0293465674eb1426a1841b7622a58979a5ff3f8aa2301a621545e9b90bb39d1a6bfda19d6ca1aae74a3192ddfd2b9558eb652c3c2c22f42bdde272852fb67d93cae5846213512c474bf799844aee019bf718f6fa64223be06364459fc8dec66796b141d450d730c4fffe1cac7df8f05591560afa44bcf274f6c0e2303b39c21ab09d19b459ee594512b8341f3d407c026e2509f42c6d89f82f6a3a36fd5c05ad423cd99ad39089403eb9122ea60ef6648afff65438e8e26ce41fa55b9b18741965c77a627bae947bd38fc345e9adab42d6c458f6e194e4232cfd3f04924d5a5e932fe769610203010001
            port_forward: []
            spoof_dns: false
            passthrough_china: false
            dry_run: $dryRun
            credentials:
$credentialsYaml
            sess_metadata: {}
            task_limit: null
        """.trimIndent()

    fun secretCredentials(secret: String): String =
        "              secret: \"" + secret.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

    fun legacyCredentials(username: String, password: String): String {
        fun q(s: String) = "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
        return "              legacy_username_password:\n                username: " + q(username) +
            "\n                password: " + q(password)
    }
}

/**
 * Creates ONE free Geph account secret in-app, only on an explicit user tap,
 * through the bundled official geph5-client control RPC (start_registration /
 * poll_registration) — the same flow Geph's own clients use. The client solves
 * the broker proof-of-work itself; no fake/shared accounts, no auto-creation.
 * The secret is never logged.
 */
class GephRegistrar(
    private val gephBin: File,
    private val workDir: File,
    private val onLog: (String) -> Unit = {},
) {
    suspend fun register(onProgress: (Double) -> Unit): String = mutex.withLock {
        withContext(Dispatchers.IO) {
            if (!gephBin.isFile) throw IllegalStateException("Geph binary is missing")
            val dir = File(workDir, "geph-register").apply { mkdirs() }
            val port = ServerSocket(0).use { it.localPort }
            val cfg = File(dir, "geph-register.yaml")
            cfg.writeText(
                GephYaml.build(
                    gephDir = dir,
                    socksPort = 0,
                    controlPort = port,
                    dryRun = true,
                    credentialsYaml = GephYaml.secretCredentials("000000000000000000000000"), // dry-run: unused
                ),
            )
            val proc = ProcessBuilder(gephBin.absolutePath, "--config", cfg.absolutePath)
                .directory(dir)
                .redirectErrorStream(true)
                .apply {
                    environment()["HOME"] = dir.absolutePath
                    environment()["TMPDIR"] = dir.absolutePath
                }
                .start()
            Thread {
                runCatching {
                    proc.inputStream.bufferedReader().forEachLine { line ->
                        // Registration output must never carry the secret into logs.
                        if (!line.contains("secret", ignoreCase = true)) onLog("Roya/GephRegister: $line")
                    }
                }
            }.apply { isDaemon = true; start() }
            try {
                val rpc = Rpc(port, proc)
                rpc.awaitReady()
                val idx = rpc.call("start_registration", JSONArray()).let { unwrap(it) }
                    .let { (it as? Number)?.toInt() ?: throw IllegalStateException("Geph registration did not start") }
                val deadline = System.currentTimeMillis() + TIMEOUT_MS
                while (true) {
                    currentCoroutineContext().ensureActive()
                    if (!proc.isAlive) throw IllegalStateException("Geph engine stopped during registration")
                    if (System.currentTimeMillis() > deadline) {
                        throw IllegalStateException(
                            "Geph registration timed out. No automatic retry: if the account was " +
                                "created but its secret did not arrive, tap create again manually.",
                        )
                    }
                    val res = unwrap(rpc.call("poll_registration", JSONArray().put(idx)))
                    val obj = res as? JSONObject
                        ?: throw IllegalStateException("Geph registration: unexpected answer")
                    onProgress(obj.optDouble("progress", 0.0).coerceIn(0.0, 1.0))
                    val secret = obj.optString("secret").takeIf { it.isNotBlank() && it != "null" }
                    if (secret != null) {
                        onLog("Roya/GephRegister: account secret received (length ${secret.length})")
                        return@withContext secret
                    }
                    delay(500)
                }
                @Suppress("UNREACHABLE_CODE") throw IllegalStateException("unreachable")
            } catch (e: CancellationException) {
                throw e
            } finally {
                runCatching { proc.destroy() }
                runCatching { cfg.delete() }
            }
        }
    }

    /** nanorpc Result<T,E> may arrive bare or wrapped as {"Ok":T}/{"Err":E}; accept both. */
    private fun unwrap(v: Any?): Any? {
        if (v is JSONObject) {
            if (v.has("Ok")) return v.get("Ok")
            if (v.has("Err")) throw IllegalStateException("Geph: " + v.get("Err").toString().take(200))
        }
        return v
    }

    private inner class Rpc(private val port: Int, private val proc: Process) {
        private var id = 0

        fun awaitReady() {
            val deadline = System.currentTimeMillis() + 30_000
            while (System.currentTimeMillis() < deadline) {
                if (!proc.isAlive) throw IllegalStateException("Geph engine stopped before registration")
                val ok = runCatching { Socket("127.0.0.1", port).use { } }.isSuccess
                if (ok) return
                Thread.sleep(200)
            }
            throw IllegalStateException("Geph control port did not open")
        }

        fun call(method: String, params: JSONArray): Any? {
            Socket("127.0.0.1", port).use { socket ->
                socket.soTimeout = 30_000
                val req = JSONObject()
                    .put("jsonrpc", "2.0")
                    .put("method", method)
                    .put("params", params)
                    .put("id", ++id)
                val writer = OutputStreamWriter(socket.getOutputStream(), Charsets.UTF_8)
                writer.write(req.toString() + "\n")
                writer.flush()
                val line = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8)).readLine()
                    ?: throw IllegalStateException("Geph control RPC closed without an answer")
                val resp = JSONObject(line)
                resp.optJSONObject("error")?.let {
                    throw IllegalStateException("Geph: " + it.optString("message", it.toString()).take(200))
                }
                return if (resp.isNull("result")) null else resp.get("result")
            }
        }
    }

    private companion object {
        val mutex = Mutex()
        const val TIMEOUT_MS = 5 * 60 * 1000L
    }
}
