package com.carbonvpn.app.core

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import java.io.File
import kotlin.concurrent.thread
import org.amnezia.awg.backend.GoBackend
import org.amnezia.awg.backend.Tunnel
import org.amnezia.awg.config.BadConfigException
import org.amnezia.awg.config.Config

/**
 * Roya vc58 AmneziaWG engine: the official amnezia-vpn/amneziawg-android tunnel (vendored :amneziawg-tunnel, amneziawg-go v3.1.20261221) GoBackend
 * only. AWG never runs on sing-box or Xray. This service runs in the
 * separate :awg process (manifest) together with the library's own
 * VpnService, parses the FULL .conf with Config.parse (no field
 * removed), and reports handshake + real rx/tx through a state file.
 * Connected is claimed by the caller only after latestHandshake > 0
 * AND real received traffic > 0.
 */
class AwgService : Service() {
    @Volatile private var running = false
    // vc97: every start/stop bumps the generation; a stale tunnel thread
    // from a previous .conf attempt can no longer overwrite the state
    // file or stopSelf() the service under a fresh attempt.
    @Volatile private var generation = 0
    private var backend: GoBackend? = null
    private var tunnel: Tunnel? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopTunnel()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }
        val remark = intent?.getStringExtra(EXTRA_REMARK).orEmpty()
        val fullConf = intent?.getStringExtra(EXTRA_CONF).orEmpty()
        val notifications = VpnNotifications(this).also { it.createChannel() }
        runCatching {
            val n = notifications.build(
                server = remark,
                phase = VpnNotifications.Phase.Connecting(VpnNotifications.Stage.Engine),
                protocolLabel = "AmneziaWG",
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(VpnNotifications.NOTIFICATION_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            } else {
                startForeground(VpnNotifications.NOTIFICATION_ID, n)
            }
        }
        // vc97: a new config always replaces the old tunnel. Returning
        // early while running ignored the new .conf entirely and left
        // the state file at handshake=0/rx=0 (CONNECTING, no data).
        if (running) stopTunnel()
        running = true
        val gen = ++generation
        thread(name = "roya-awg") { runTunnel(gen, remark, fullConf, notifications) }
        return START_STICKY
    }

    private fun runTunnel(gen: Int, remark: String, fullConf: String, notifications: VpnNotifications) {
        val state = AwgEngine.stateFile(this)
        fun write(handshake: Long, rx: Long, tx: Long, error: String = "") {
            if (gen != generation) return
            runCatching {
                state.writeText("handshake=$handshake\nrx=$rx\ntx=$tx\nerror=$error\n")
            }
        }
        write(0, 0, 0)
        try {
            require(fullConf.isNotBlank()) { "AWG full config Intent extra is empty" }
            // Full conf via Intent extra, exactly as built from the user profile.
            val config = Config.parse(fullConf.byteInputStream())
            val tun = object : Tunnel {
                override fun getName(): String = "royaawg"
                override fun onStateChange(newState: Tunnel.State) {
                    Log.i(TAG, "AWG tunnel state=$newState")
                }
            }
            val be: GoBackend
            synchronized(this@AwgService) {
                if (gen != generation) return
                tunnel = tun
                be = GoBackend(applicationContext)
                backend = be
                Log.d(TAG, "AWG core version=${runCatching { be.version }.getOrNull()} starting")
                be.setState(tun, Tunnel.State.UP, config)
            }
            var proven = false
            var lastRx = 0L
            var lastTx = 0L
            var lastAt = System.currentTimeMillis()
            while (running && gen == generation) {
                val stats = runCatching { be.getStatistics(tun) }.getOrNull()
                val handshake = stats?.peers()?.maxOfOrNull {
                    stats.peer(it)?.latestHandshakeEpochMillis() ?: 0L
                } ?: 0L
                val rx = stats?.totalRx() ?: 0L
                val tx = stats?.totalTx() ?: 0L
                write(handshake, rx, tx)
                if (!proven && handshake > 0 && rx > 0) {
                    proven = true
                    Log.d(TAG, "AWG handshake+traffic proven handshake=$handshake rx=$rx tx=$tx")
                    // One real request through the tunnel as extra proof.
                    thread(name = "roya-awg-probe") {
                        runCatching {
                            val c = java.net.URL("https://1.1.1.1/cdn-cgi/trace")
                                .openConnection() as java.net.HttpURLConnection
                            c.connectTimeout = 8000
                            c.readTimeout = 8000
                            val body = c.inputStream.bufferedReader().readText()
                            Log.i(TAG, "AWG probe ok loc=${body.lineSequence().firstOrNull { it.startsWith("loc=") }}")
                        }.onFailure { Log.w(TAG, "AWG probe failed: ${it.message}") }
                    }
                }
                if (proven) {
                    val now = System.currentTimeMillis()
                    val dt = ((now - lastAt) / 1000.0).coerceAtLeast(0.001)
                    val down = ((rx - lastRx).coerceAtLeast(0) / dt).toLong()
                    val up = ((tx - lastTx).coerceAtLeast(0) / dt).toLong()
                    runCatching {
                        val nm = getSystemService(android.app.NotificationManager::class.java)
                        nm?.notify(
                            VpnNotifications.NOTIFICATION_ID,
                            notifications.build(
                                server = remark,
                                phase = VpnNotifications.Phase.Connected,
                                protocolLabel = "AmneziaWG",
                                downBps = down,
                                upBps = up,
                                totalDown = rx,
                                totalUp = tx,
                            ),
                        )
                    }
                    lastRx = rx; lastTx = tx; lastAt = now
                }
                Thread.sleep(1000)
            }
        } catch (e: BadConfigException) {
            val rawText = e.text?.toString().orEmpty()
            val keyLocation = e.location.name in setOf("PRIVATE_KEY", "PUBLIC_KEY", "PRE_SHARED_KEY", "HEADER_PROTECTION_KEY")
            val safeText = if (keyLocation || rawText.matches(Regex("[A-Za-z0-9+/]{43}="))) "<redacted>" else rawText
            val exact = "BadConfigException section=${e.section} location=${e.location} reason=${e.reason} text=$safeText"
            Log.d(TAG, "AWG $exact")
            Log.e(TAG, "AWG failed: $exact")
            write(0, 0, 0, exact.replace("\n", " "))
            if (gen == generation) {
                running = false
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        } catch (e: Exception) {
            val exact = "${e.javaClass.simpleName}: ${e.message}"
            Log.d(TAG, "AWG exact error: $exact")
            Log.e(TAG, "AWG failed: $exact", e)
            write(0, 0, 0, exact.replace("\n", " "))
            if (gen == generation) {
                running = false
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
    }

    @Synchronized
    private fun stopTunnel() {
        generation++
        running = false
        val be = backend
        val tun = tunnel
        if (be != null && tun != null) {
            runCatching { be.setState(tun, Tunnel.State.DOWN, null) }
        }
        backend = null
        tunnel = null
        runCatching { AwgEngine.confFile(this).delete() }
    }

    override fun onDestroy() {
        stopTunnel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "Roya/AWG"
        const val ACTION_STOP = "com.carbonvpn.app.awg.STOP"
        const val EXTRA_REMARK = "awg.remark"
        const val EXTRA_CONF = "awg.fullConf"
    }
}

object AwgEngine {
    fun confFile(ctx: Context): File = File(ctx.filesDir, "awg-full.conf")
    fun stateFile(ctx: Context): File = File(ctx.filesDir, "awg-state.properties")

    fun start(ctx: Context, fullConf: String, remark: String) {
        stateFile(ctx).writeText("handshake=0\nrx=0\ntx=0\nerror=\n")
        val intent = Intent(ctx, AwgService::class.java)
            .putExtra(AwgService.EXTRA_REMARK, remark)
            .putExtra(AwgService.EXTRA_CONF, fullConf)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ctx.startForegroundService(intent)
        } else {
            ctx.startService(intent)
        }
    }

    fun stop(ctx: Context) {
        runCatching {
            ctx.startService(
                Intent(ctx, AwgService::class.java).setAction(AwgService.ACTION_STOP),
            )
        }
        runCatching { confFile(ctx).delete() }
    }

    data class State(val handshake: Long, val rx: Long, val tx: Long, val error: String)

    fun readState(ctx: Context): State {
        val map = runCatching {
            stateFile(ctx).readLines().mapNotNull {
                val i = it.indexOf('=')
                if (i <= 0) null else it.substring(0, i) to it.substring(i + 1)
            }.toMap()
        }.getOrDefault(emptyMap())
        return State(
            handshake = map["handshake"]?.toLongOrNull() ?: 0L,
            rx = map["rx"]?.toLongOrNull() ?: 0L,
            tx = map["tx"]?.toLongOrNull() ?: 0L,
            error = map["error"].orEmpty(),
        )
    }
}

