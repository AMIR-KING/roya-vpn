package com.carbonvpn.app.core

import android.content.Context
import android.net.VpnService
import com.carbonvpn.app.core.AppLog as Log
import ca.psiphon.PsiphonTunnel
import java.util.concurrent.atomic.AtomicBoolean

class PsiphonController(
    private val service: VpnService,
    private val configJson: String,
    private val onSocksPort: (Int) -> Unit,
    private val onEstablished: () -> Unit,
    private val onStopped: (String?) -> Unit,
) {
    private val active = AtomicBoolean(false)
    private var tunnel: PsiphonTunnel? = null
    @Volatile private var userStopped = false
    @Volatile private var restarts = 0

    val isRunning: Boolean get() = active.get()

    private val host: PsiphonTunnel.HostService = object : PsiphonTunnel.HostService {
        override fun getContext(): Context = service
        override fun getPsiphonConfig(): String = configJson

        override fun bindToDevice(fileDescriptor: Long) {
            if (!service.protect(fileDescriptor.toInt())) {
                throw IllegalStateException("VpnService.protect failed for fd $fileDescriptor")
            }
        }

        override fun onDiagnosticMessage(message: String) {
            Log.i(TAG, message)
        }

        override fun onListeningSocksProxyPort(port: Int) {
            Log.i(TAG, "socks proxy on $port")
            onSocksPort(port)
        }

        override fun onSocksProxyPortInUse(port: Int) = fail("socks port $port already in use")
        override fun onConnecting() { Log.i(TAG, "connecting") }
        override fun onConnected() {
            restarts = 0
            Log.i(TAG, "سایفون: تونل برقرار شد")
            onEstablished()
        }
        override fun onConnectedServerRegion(region: String) { Log.i(TAG, "region $region") }
        override fun onUpstreamProxyError(message: String) = fail("upstream proxy error: $message")
        override fun onInproxyMustUpgrade() = fail("this build cannot run the selected mode")
        override fun onExiting() {
            // Tunnel closed by the network (Amir phone log 2026-12-28):
            // restart with backoff instead of dying silently.
            if (userStopped || !active.get()) return
            if (restarts >= 5) {
                if (active.compareAndSet(true, false)) {
                    Log.e(TAG, "سایفون: تونل بسته شد و پس از 5 تلاش دوباره وصل نشد")
                    onStopped("سایفون پس از چند تلاش دوباره وصل نشد؛ سرور یا شبکه دیگری را امتحان کنید.")
                }
                return
            }
            restarts++
            val waitMs = minOf(2_000L shl (restarts - 1), 30_000L)
            Log.w(TAG, "سایفون: تونل بسته شد (شبکه)؛ تلاش دوباره $restarts از 5 پس از ${waitMs / 1000} ثانیه")
            Thread {
                Thread.sleep(waitMs)
                if (!userStopped && active.get()) {
                    runCatching { tunnel?.stop() }
                    val instance: PsiphonTunnel = PsiphonTunnel.newPsiphonTunnel(host)
                    tunnel = instance
                    instance.setVpnMode(true)
                    runCatching { instance.startTunneling(PsiphonServers.entries(service)) }
                        .onFailure { Log.e(TAG, "سایفون: شروع دوباره ناموفق: ${it.message}") }
                }
            }.start()
        }
    }

    @Synchronized
    fun start(): Boolean {
        userStopped = false
        restarts = 0
        if (active.get()) { active.set(false); runCatching { tunnel?.stop() }; tunnel = null }
        return try {
            val instance: PsiphonTunnel = PsiphonTunnel.newPsiphonTunnel(host)
            tunnel = instance
            instance.setVpnMode(true)
            active.set(true)
            instance.startTunneling(PsiphonServers.entries(service))
            true
        } catch (e: Exception) {
            active.set(false)
            tunnel = null
            Log.e(TAG, "start failed", e)
            onStopped(e.message ?: "psiphon failed to start")
            false
        }
    }

    @Synchronized
    fun stop() {
        userStopped = true
        val instance = tunnel ?: return
        active.set(false)
        tunnel = null
        runCatching { instance.stop() }
    }

    private fun fail(message: String) {
        if (active.compareAndSet(true, false)) {
            Log.e(TAG, message)
            onStopped(message)
        }
    }

    private companion object {
        const val TAG = "Psiphon"
    }
}
