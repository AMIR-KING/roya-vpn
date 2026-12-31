package com.carbonvpn.app.core

import android.content.Context
import com.carbonvpn.app.data.assets.GeoAssetsRepository
import com.carbonvpn.app.domain.config.LocalPorts
import com.carbonvpn.app.domain.config.MihomoConfigBuilder
import java.io.File
import java.net.HttpURLConnection
import java.net.ServerSocket
import java.net.URL
import java.security.SecureRandom
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Official MetaCubeX Mihomo core (v1.19.36, GPL-3.0), shipped unmodified as
 * libmihomo.so and run as a child process like Tor. Roya's VpnService TUN
 * and hev bridge carry device traffic to Mihomo's loopback mixed port;
 * per-app rules, DNS and routing therefore stay in the existing service.
 */
class MihomoController(
    private val context: Context,
    private val yaml: String,
    private val enableIpv6: Boolean,
    private val onReady: (Int) -> Unit,
    private val onStopped: (String?) -> Unit,
) {
    private val active = AtomicBoolean(false)
    private var process: Process? = null
    private var reader: Thread? = null

    fun start(): Boolean {
        if (active.get()) stop()
        return try {
            val home = File(context.filesDir, "mihomo").apply { mkdirs() }
            copyGeo(home)
            val mixedPort = freePort(LocalPorts.MIHOMO)
            val controllerPort = freePort(LocalPorts.MIHOMO_API)
            val secret = ByteArray(24).also { SecureRandom().nextBytes(it) }
                .joinToString("") { "%02x".format(it) }
            val config = File(home, "config.json").apply {
                writeText(
                    MihomoConfigBuilder.build(
                        yaml = yaml,
                        mixedPort = mixedPort,
                        controllerPort = controllerPort,
                        secret = secret,
                        enableIpv6 = enableIpv6,
                    ),
                )
                setReadable(false, false); setReadable(true, true)
                setWritable(false, false); setWritable(true, true)
            }
            val binary = File(context.applicationInfo.nativeLibraryDir, "libmihomo.so")
            check(binary.isFile) { "Mihomo core is missing from this build" }

            val test = ProcessBuilder(binary.absolutePath, "-t", "-d", home.absolutePath, "-f", config.absolutePath)
                .redirectErrorStream(true)
                .apply { environment()["LD_LIBRARY_PATH"] = context.applicationInfo.nativeLibraryDir }
                .start()
            val testOutput = test.inputStream.bufferedReader().readText()
            val testCode = test.waitFor()
            testOutput.lineSequence().filter { it.isNotBlank() }.forEach { LogBus.append("I/Roya/Mihomo $it") }
            check(testCode == 0) {
                "Mihomo config test failed: " + testOutput.lineSequence().lastOrNull { it.isNotBlank() }.orEmpty().take(240)
            }

            val p = ProcessBuilder(binary.absolutePath, "-d", home.absolutePath, "-f", config.absolutePath)
                .redirectErrorStream(true)
                .apply { environment()["LD_LIBRARY_PATH"] = context.applicationInfo.nativeLibraryDir }
                .start()
            process = p
            active.set(true)
            LogBus.append("I/Roya/Mihomo official core v1.19.36 starting mixedPort=$mixedPort")
            reader = Thread {
                var ready = false
                val watcher = Thread {
                    val deadline = System.currentTimeMillis() + 20_000
                    while (active.get() && System.currentTimeMillis() < deadline) {
                        if (controllerReady(controllerPort, secret)) {
                            ready = true
                            LogBus.append("I/Roya/Mihomo controller ready")
                            runCatching { onReady(mixedPort) }
                            return@Thread
                        }
                        Thread.sleep(250)
                    }
                    if (active.get() && !ready) {
                        LogBus.append("E/Roya/Mihomo controller did not become ready")
                        stop()
                        onStopped("Mihomo آماده نشد؛ لاگ Roya/Mihomo را ببین")
                    }
                }.apply { isDaemon = true; start() }
                runCatching {
                    p.inputStream.bufferedReader().forEachLine { line ->
                        if (line.isNotBlank()) LogBus.append("I/Roya/Mihomo $line")
                    }
                }
                if (active.compareAndSet(true, false)) {
                    val code = runCatching { p.waitFor() }.getOrDefault(-1)
                    LogBus.append("E/Roya/Mihomo exited ($code)")
                    onStopped(if (ready) "Mihomo بسته شد" else "Mihomo قبل از اتصال بسته شد")
                }
            }.apply { isDaemon = true; start() }
            true
        } catch (e: Exception) {
            active.set(false)
            LogBus.append("E/Roya/Mihomo start failed: ${e.message}")
            onStopped(e.message ?: "Mihomo failed to start")
            false
        }
    }

    fun stop() {
        active.set(false)
        runCatching { process?.destroy() }
        process = null
        reader = null
    }

    private fun copyGeo(home: File) {
        val source = GeoAssetsRepository(context).assetDir
        listOf("geoip.dat", "geosite.dat").forEach { name ->
            val from = File(source, name)
            val to = File(home, name)
            if (from.isFile && (!to.isFile || to.length() != from.length())) {
                runCatching { from.copyTo(to, overwrite = true) }
            }
        }
    }

    private fun controllerReady(port: Int, secret: String): Boolean = runCatching {
        val conn = URL("http://127.0.0.1:$port/version").openConnection() as HttpURLConnection
        conn.connectTimeout = 700
        conn.readTimeout = 700
        conn.setRequestProperty("Authorization", "Bearer $secret")
        conn.responseCode == 200
    }.getOrDefault(false)

    private fun freePort(preferred: Int): Int {
        for (port in preferred..preferred + 20) {
            runCatching { ServerSocket(port).use { return port } }
        }
        return ServerSocket(0).use { it.localPort }
    }
}
