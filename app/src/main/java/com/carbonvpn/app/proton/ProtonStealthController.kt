package com.carbonvpn.app.proton

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.core.app.NotificationCompat
import com.carbonvpn.app.R
import com.carbonvpn.app.core.CarbonVpnService
import com.carbonvpn.app.core.IranBypass
import com.carbonvpn.app.core.LogBus
import com.carbonvpn.app.core.VpnNotifications
import com.carbonvpn.app.core.VpnManager
import com.carbonvpn.app.proton.ProtonEngine
import com.carbonvpn.app.domain.config.ProtonStealthProfile
import com.carbonvpn.app.domain.model.AppSettings
import com.carbonvpn.app.platform.AndroidPlatform
import java.net.InetAddress
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import me.proton.vpn.core.api.AppTrigger
import me.proton.vpn.core.api.ConnectionMode
import me.proton.vpn.core.api.Dependencies
import me.proton.vpn.core.api.ForegroundServiceNotificationFactory
import me.proton.vpn.core.api.InitialConfig
import me.proton.vpn.core.api.InterfaceConfig
import me.proton.vpn.core.api.Logger
import me.proton.vpn.core.api.Peer
import me.proton.vpn.core.api.PersistentCacheCipher
import me.proton.vpn.core.api.ProtonVpnCore
import me.proton.vpn.core.api.SniStrategy
import me.proton.vpn.core.api.SplitTunnelAppsConfig
import me.proton.vpn.core.api.SplitTunnelMode
import me.proton.vpn.core.api.SystemEventHandler
import me.proton.vpn.core.api.VpnConnectionEvent
import me.proton.vpn.core.api.VpnConnectionState
import me.proton.vpn.core.api.VpnErrorEvent
import me.proton.vpn.core.api.VpnProtocol
import me.proton.vpn.core.api.VpnState
import uniffi.protun.LogLevel

/**
 * Official Proton ProTUN core (me.proton.vpn:vpn-core-internal
 * 6.0.2-1.0.64, GPL-3.0; native libandroidvpnrust.so contains
 * libpvpnclient). Stealth is WireGuard over TLS on TCP 443 only.
 *
 * NoLocalAgent + the account's persistent certificate is used first:
 * the same encrypted session/seed as Proton WireGuard, refreshed through
 * ProtonEngine.authed before the certificate is touched. The private key is
 * held only in memory and never written to a profile or log.
 *
 * ProTUN owns its TUN (ProTunVpnService in the AAR). Roya maps its real
 * DNS, IPv6, MTU and per-app settings into InterfaceConfig instead of
 * establishing a second Carbon TUN.
 */
object ProtonProTun {
    @Volatile private var core: ProtonVpnCore? = null
    @Volatile var remark: String = "Proton Stealth"

    fun init(context: Context): ProtonVpnCore {
        core?.let { return it }
        synchronized(this) {
            core?.let { return it }
            val app = context.applicationContext
            val created = ProtonVpnCore.create(
                context = app,
                logger = RedactedLogger,
                persistentCacheCipher = KeystoreCipher,
                includeNativeLogs = true,
                nativeLogLevel = LogLevel.INFO,
            ) {
                Dependencies(
                    notificationFactory = RoyaNotificationFactory(app),
                    systemEventHandler = RoyaSystemEventHandler,
                )
            }
            core = created
            LogBus.append("I/Roya/Proton official ProTUN core initialized (vpn-core-internal 6.0.2-1.0.64)")
            return created
        }
    }

    fun manager(context: Context) = init(context).connectionManager

    private object RedactedLogger : Logger {
        override fun log(level: LogLevel, message: String) {
            val clean = redact(message).take(500)
            if (clean.isBlank()) return
            val prefix = when (level) {
                LogLevel.ERROR -> "E"
                LogLevel.WARN -> "W"
                else -> "I"
            }
            LogBus.append("$prefix/Roya/Proton $clean")
        }
    }

    fun redact(raw: String): String = raw
        .replace(Regex("""\b(?:\d{1,3}\.){3}\d{1,3}\b"""), "(ip)")
        .replace(Regex("""\b[0-9a-fA-F]{0,4}(?::[0-9a-fA-F]{0,4}){2,}\b"""), "(ip)")
        .replace(Regex("""\b[A-Za-z0-9+/]{32,}={0,2}\b"""), "(key)")
        .replace(Regex("""(?i)\b(?:[a-z0-9-]+\.)+(?:proton\.me|protonvpn\.ch|proton\.vpn)\b"""), "(proton-host)")
        .replace(Regex("""(?i)(token|password|secret|authorization|cookie|selector)(["'\s:=]+)[^\s,"']+"""), "$1$2(hidden)")

    /** AES-256-GCM in Android Keystore for ProTUN's persistent cache. */
    private object KeystoreCipher : PersistentCacheCipher {
        private const val ALIAS = "roya_proton_protun_cache"
        private fun key(): SecretKey {
            val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            (store.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
            val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
            generator.init(
                KeyGenParameterSpec.Builder(
                    ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build(),
            )
            return generator.generateKey()
        }

        override fun encrypt(data: ByteArray): Result<ByteArray> = runCatching {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key())
            cipher.iv + cipher.doFinal(data)
        }

        override fun decrypt(data: ByteArray): Result<ByteArray> = runCatching {
            require(data.size > 12) { "ProTUN cache is corrupt" }
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, data.copyOfRange(0, 12)))
            cipher.doFinal(data.copyOfRange(12, data.size))
        }
    }

    private class RoyaNotificationFactory(private val app: Context) :
        ForegroundServiceNotificationFactory {
        override val notificationId: Int = VpnNotifications.NOTIFICATION_ID

        override fun buildNotification(context: Context, state: VpnState): Notification {
            val connected = state.connectionState is VpnConnectionState.Connected
            val title = if (connected) "Roya VPN متصل است" else "Roya VPN در حال اتصال"
            val text = remark.ifBlank { "Proton Stealth" } +
                if (connected) " · Proton Stealth" else " · Proton Stealth TLS 443"
            val open = PendingIntent.getActivity(
                app,
                0,
                app.packageManager.getLaunchIntentForPackage(app.packageName),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            val stopIntent = Intent(app, CarbonVpnService::class.java)
                .putExtra(VpnManager.EXTRA_COMMAND, VpnManager.CMD_STOP)
            val stop = PendingIntent.getService(
                app,
                1,
                stopIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            return NotificationCompat.Builder(app, VpnNotifications.CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_qs_roya)
                .setContentTitle(title)
                .setContentText(text)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setSilent(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setCategory(NotificationCompat.CATEGORY_SERVICE)
                .setContentIntent(open)
                .addAction(R.drawable.ic_close, "قطع اتصال", stop)
                .build()
        }
    }

    private object RoyaSystemEventHandler : SystemEventHandler {
        override fun onProcessRestored() {
            // CarbonVpnService owns restart policy; never reconnect a
            // stale Proton profile without the user's active selection.
            LogBus.append("I/Roya/Proton process restored; waiting for Roya service")
        }

        override fun onAlwaysOnEnabled() {
            LogBus.append("I/Roya/Proton always-on enabled; Roya service will start active profile")
        }
    }
}

class ProtonStealthController(
    private val context: Context,
    private val profile: ProtonStealthProfile,
    private val settings: AppSettings,
    private val remark: String,
    private val onProven: () -> Unit,
    private val onFailed: (String) -> Unit,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var jobs = mutableListOf<Job>()
    @Volatile private var stopped = false
    @Volatile private var proven = false
    @Volatile var receivedBytes: Long = 0
        private set
    @Volatile var sentBytes: Long = 0
        private set

    fun start() {
        ProtonProTun.remark = remark
        jobs += scope.launch {
            try {
                val platform = AndroidPlatform(context, filePicker = { null })
                val account = ProtonEngine.Session.decode(platform.protonSession())
                val stored = account ?: ProtonEngine.Session.decode(platform.protonGuestSession())
                    ?: throw IllegalStateException("نشست Proton نیست؛ اول در صفحه Proton وارد شو یا سرور مهمان بگیر")
                LogBus.append("I/Roya/Proton Stealth stage=session/certificate guest=${stored.guest}")
                val save: (ProtonEngine.Session) -> Unit = { updated ->
                    if (stored.guest) platform.setProtonGuestSession(updated.encode())
                    else platform.setProtonSession(updated.encode())
                }
                val key = ProtonEngine.stealthKey(stored, save)
                save(key.session)

                LogBus.append("I/Roya/Proton Stealth stage=resolve endpoint")
                val addresses = InetAddress.getAllByName(profile.endpoint)
                    .filter { settings.enableIpv6 || it is java.net.Inet4Address }
                    .ifEmpty { InetAddress.getAllByName(profile.endpoint).toList() }
                val address = addresses.firstOrNull()
                    ?: throw IllegalStateException("آدرس سرور Proton پیدا نشد")

                val manager = ProtonProTun.manager(context)
                watch(manager)
                val config = InitialConfig(
                    interfaceConfig = interfaceConfig(),
                    peers = listOf(
                        Peer(
                            address = address,
                            ports = mapOf(VpnProtocol.Stealth to listOf(443)),
                            publicKeyX25519Base64 = profile.publicKey,
                            priority = 0,
                            id = profile.endpoint,
                            exitLabel = null,
                            serverName = profile.serverName.ifBlank { profile.endpoint },
                        ),
                    ),
                    packetCaptureInfo = null,
                    captivePortalCanary = null,
                    mode = ConnectionMode.NoLocalAgent(key.privateKeyBase64),
                    sniStrategy = SniStrategy.Random,
                )
                LogBus.append(
                    "I/Roya/Proton Stealth stage=connect protocol=Stealth port=443 " +
                        "dns=${dnsServers().size} perApp=${settings.perAppProxyEnabled} ipv6=${settings.enableIpv6}",
                )
                manager.connect(config, trigger = AppTrigger(System.currentTimeMillis(), emptyMap(), false), invalidateRequest = null)
                armDeadline(manager)
            } catch (e: ProtonEngine.SessionExpiredException) {
                fail("نشست Proton منقضی شده؛ دوباره در صفحه Proton وارد شو")
            } catch (e: Exception) {
                if (!stopped) fail("Proton Stealth: ${ProtonProTun.redact(e.message ?: e.javaClass.simpleName)}")
            }
        }
    }

    private fun watch(manager: me.proton.vpn.core.api.ProtonVpnConnectionManager) {
        jobs += scope.launch {
            manager.state.collect { state ->
                if (stopped) return@collect
                when (val connection = state.connectionState) {
                    is VpnConnectionState.Connected -> {
                        LogBus.append("I/Roya/Proton Stealth stage=connected-waiting-data rx=$receivedBytes tx=$sentBytes")
                        maybeProve()
                    }
                    is VpnConnectionState.Connecting ->
                        LogBus.append("I/Roya/Proton Stealth stage=connecting peers=${connection.connections.size}")
                    is VpnConnectionState.ConnectingToLocalAgent ->
                        LogBus.append("I/Roya/Proton Stealth stage=local-agent")
                    is VpnConnectionState.Loading ->
                        LogBus.append("I/Roya/Proton Stealth stage=loading")
                    is VpnConnectionState.Disconnected -> {
                        val error = connection.error
                        if (error != null && !stopped) {
                            fail("Proton Stealth قطع شد: ${error.javaClass.simpleName}")
                        }
                    }
                }
            }
        }
        jobs += scope.launch {
            manager.connectionStats.collect { stats ->
                receivedBytes = stats.receivedBytes.toLong()
                sentBytes = stats.sentBytes.toLong()
                if (receivedBytes > 0) {
                    LogBus.append("I/Roya/Proton Stealth stage=data rx=$receivedBytes tx=$sentBytes")
                    maybeProve()
                }
            }
        }
        jobs += scope.launch {
            manager.events.collect { event ->
                if (stopped) return@collect
                if (event is VpnConnectionEvent.Error) {
                    when (val error = event.error) {
                        is VpnErrorEvent.ForkSelectorNeeded ->
                            fail("Proton Stealth به LocalAgent نیاز دارد؛ نشست فعلی برای داده کافی نبود")
                        is VpnErrorEvent.ApiError ->
                            fail("Proton Stealth خطای API داد؛ دوباره وارد حسابت شو")
                        is VpnErrorEvent.CertificateRefreshFatalError ->
                            fail("گواهی Proton تازه نشد؛ دوباره وارد حسابت شو")
                        is VpnErrorEvent.LocalAgentSettingPolicyRefused ->
                            fail("Proton تنظیم LocalAgent را رد کرد")
                        else -> LogBus.append("W/Roya/Proton event=${error.javaClass.simpleName}")
                    }
                } else {
                    LogBus.append("I/Roya/Proton event=${event.javaClass.simpleName}")
                }
            }
        }
    }

    private fun maybeProve() {
        if (stopped || proven || receivedBytes <= 0) return
        val state = ProtonProTun.manager(context).state.value.connectionState
        if (state !is VpnConnectionState.Connected) return
        proven = true
        LogBus.append("I/Roya/Proton Stealth proven connected+rx rx=$receivedBytes tx=$sentBytes")
        onProven()
    }

    private fun armDeadline(manager: me.proton.vpn.core.api.ProtonVpnConnectionManager) {
        jobs += scope.launch {
            delay(45_000)
            if (stopped || proven) return@launch
            val state = manager.state.value.connectionState.javaClass.simpleName
            fail(
                "Proton Stealth در 45 ثانیه داده نگرفت (مرحله=$state، دریافت=$receivedBytes بایت). " +
                    "سرور یا شبکه دیگری را امتحان کن؛ اتصال جعلی اعلام نشد.",
            )
        }
    }

    private fun dnsServers(): List<String> {
        val custom = if (settings.remoteDnsMode == "custom") {
            listOf(settings.remoteDnsPrimary, settings.remoteDnsFallback)
        } else {
            listOf(settings.vpnDns)
        }
        return custom.map { it.trim() }
            .filter { it.isNotEmpty() && runCatching { InetAddress.getByName(it) }.isSuccess }
            .distinct()
            .ifEmpty { listOf("10.2.0.1") }
    }

    private fun interfaceConfig(): InterfaceConfig {
        val self = context.packageName
        val iranApps = if (settings.bypassIranApps) {
            IranBypass.installedPackages(context, excludeSelf = self)
        } else emptySet()
        val split = when {
            !settings.perAppProxyEnabled || settings.perAppPackages.isEmpty() -> {
                val excluded = (iranApps + self).toList()
                if (excluded.isEmpty()) null
                else SplitTunnelAppsConfig(SplitTunnelMode.Exclude, excluded)
            }
            settings.perAppBypassMode -> SplitTunnelAppsConfig(
                SplitTunnelMode.Exclude,
                (settings.perAppPackages + iranApps + self).toList(),
            )
            else -> SplitTunnelAppsConfig(
                SplitTunnelMode.Include,
                settings.perAppPackages.filter { it != self }.toList(),
            )
        }
        return InterfaceConfig(
            supportInTunnelIPv6 = settings.enableIpv6,
            customDns = dnsServers(),
            routes = InterfaceConfig.defaultRoutes(settings.enableIpv6),
            splitTunnelAppsConfig = split,
            mtu = 1420,
        )
    }

    private fun fail(reason: String) {
        if (stopped) return
        stopped = true
        LogBus.append("E/Roya/Proton Stealth failed: $reason")
        runCatching { ProtonProTun.manager(context).disconnect(trigger = AppTrigger(System.currentTimeMillis(), emptyMap(), false), error = null) }
        onFailed(reason)
    }

    fun stop() {
        if (stopped) {
            jobs.forEach { it.cancel() }
            scope.cancel()
            return
        }
        stopped = true
        runCatching { ProtonProTun.manager(context).disconnect(trigger = AppTrigger(System.currentTimeMillis(), emptyMap(), false), error = null) }
        jobs.forEach { it.cancel() }
        scope.cancel()
        LogBus.append("I/Roya/Proton Stealth stopped rx=$receivedBytes tx=$sentBytes")
    }
}
