package com.carbonvpn.app.ui.platform

import androidx.compose.runtime.staticCompositionLocalOf
import com.carbonvpn.app.data.assets.GeoAssets
import com.carbonvpn.app.data.update.Distribution
import com.carbonvpn.app.data.update.GitHubReleases

data class LiveStats(

    val cpuPercent: Float? = null,

    val coreCount: Int = 1,

    val memoryBytes: Long? = null,

    val threads: Int? = null,

    val tempC: Float? = null,

    val thermalHeadroom: Float? = null,

    val batteryPercent: Int? = null,
    val charging: Boolean = false,

    val currentMilliAmps: Int? = null,

    val thermalStatus: Int? = null,

    val processUptimeMs: Long? = null,
)

interface Platform {
    fun copyToClipboard(text: String)
    fun readClipboard(): String?
    fun shareText(text: String)
    fun openUri(url: String)

    /** Official provider pages (signup/config download): a browser Custom Tab where
     *  available, so the real domain is visible and credentials never pass through Roya VPN. */
    fun openOfficialPage(url: String) = openUri(url)

    val supportsGephRegistration: Boolean get() = false


    /** Creates one free Geph account secret in-app (explicit user tap only). */
    suspend fun registerGephAccount(onProgress: (Double) -> Unit): String =
        throw UnsupportedOperationException("Geph registration is not available on this platform")

    /** Re-enrolls fresh WARP identities in libaether; returns a log tail. */
    suspend fun aetherNewWarpKeys(): String =
        throw UnsupportedOperationException("Aether is not available on this platform")

    /** Really scans with libaether; returns "host:port" of the gateway it used. */
    suspend fun aetherScanEndpoint(protocol: String, scan: String, ipVersion: String): String =
        throw UnsupportedOperationException("Aether is not available on this platform")

    /** Real Telegram reachability: TCP connect to api.telegram.org:443. */
    suspend fun telegramReachable(): String =
        throw UnsupportedOperationException("Not available on this platform")

    /** Loopback-only SOCKS server (127.0.0.1) via the bundled engine. */
    suspend fun localSocksServer(enabled: Boolean, args: List<String>): String =
        throw UnsupportedOperationException("Not available on this platform")

    /** Proton session (UID + tokens, never the password), stored
     *  encrypted where the platform can (Android Keystore). */
    fun protonSession(): String? = null

    fun setProtonSession(value: String?) {}

    /** URnetwork official SDK bridge (Android): account/quota/locations/settings as JSON. */
    suspend fun urnetwork(action: String, arg: String = ""): String =
        throw UnsupportedOperationException("URnetwork is not available on this platform")

    fun urnetworkSecure(enabled: Boolean) {}

    fun toast(message: String)

    fun shareFiles(files: List<Pair<String, ByteArray>>) {}

    /** Shares the real installed app file (APK). */
    fun shareAppApk() {}

    fun saveFile(name: String, mime: String, bytes: ByteArray) {}

    fun liveStats(): LiveStats = LiveStats()

    val isComputer: Boolean get() = false

    fun cryptoAcceleration(): String = ""

    fun installedApps(): List<InstalledApp> = emptyList()

    fun appIcon(packageName: String): ByteArray? = null

    fun scanQrCode(onResult: (String?) -> Unit) { onResult(null) }

    fun scanQrFromImage(onResult: (String?) -> Unit) { onResult(null) }

    val supportsQrScan: Boolean get() = false

    val supportsSystemProxy: Boolean get() = false

    val supportsSniSpoof: Boolean get() = true

    val supportsTun: Boolean get() = true

    val choosesTunEngine: Boolean get() = true

    val isMac: Boolean get() = false

    val supportsNetworkTypeRules: Boolean get() = false

    val automaticRendering: AutomaticRendering? get() = null

    fun lanIpv4Addresses(): List<String> = emptyList()

    val supportsPerAppProxy: Boolean get() = false

    val adminAccess: AdminAccess? get() = null

    val supportsDynamicColor: Boolean get() = false

    val hasStatusNotification: Boolean get() = false

    val simCountry: String? get() = null

    val mobileNetworkCountry: String? get() = null

    val geoAssets: GeoAssets? get() = null

    suspend fun pickFileBytes(): FilePick? = null

    val droppedFiles: kotlinx.coroutines.flow.StateFlow<List<FilePick>> get() = noDrops

    fun takeDroppedFiles(): List<FilePick> = emptyList()

    suspend fun pickProgram(): String? = null

    val dnsScanner: com.carbonvpn.app.scan.ScanBackend? get() = null

    val rootScanner: com.carbonvpn.app.scan.ScanBackend? get() = null

    fun hasRoot(): Boolean = false

    val tunnelTester: com.carbonvpn.app.scan.TunnelTester? get() = null

    fun systemDnsServers(): List<String> = emptyList()

    fun otherVpnActive(): Boolean = false

    val networkLabel: String? get() = null

    val geoipFile: String? get() = null

    val isIgnoringBatteryOptimizations: Boolean get() = true

    val supportsBatteryOptimization: Boolean get() = false

    fun openBatteryOptimizationSettings() {}

    /** Whether the system shows this app's Live Updates; null where it has none. */
    fun liveUpdatesAllowed(): Boolean? = null

    fun openLiveUpdateSettings() {}

    val distribution: Distribution get() = Distribution.GitHub

    /** Personalized downloadable heavy-core packs (vc163). Essential
     * sing-box/Xray/WireGuard stay bundled; every other heavy core is a
     * signed split-APK pack the user downloads only if they use it. */
    val corePacks: kotlinx.coroutines.flow.StateFlow<List<CorePackUi>>
        get() = noCorePacks
    fun refreshCorePacks() {}
    fun installCorePack(id: String) {}
    fun cancelCorePack(id: String) {}
    fun deleteCorePack(id: String) {}

    val deviceAbis: List<String> get() = emptyList()

    /** The id of the launcher icon that is on, or null where it cannot be changed. */
    val appIcon: String? get() = null

    fun setAppIcon(id: String): Boolean = false


    /** Whether the home screen lets an app offer its widgets. */
    val canPinWidgets: Boolean get() = false

    /** Asks the home screen to add a widget: map, flag, graph or servers. */
    fun pinWidget(kind: String): Boolean = false

    fun canInstallUpdate(info: com.carbonvpn.app.data.update.UpdateInfo): Boolean = false

    suspend fun installUpdate(info: com.carbonvpn.app.data.update.UpdateInfo, progress: (Float) -> Unit): Result<Unit> =
        Result.failure(UnsupportedOperationException("updates install from the store on this platform"))

    fun openStorePage() {
        // No Amir-controlled Roya VPN update channel yet: never open
        // Carbon's store/repository page as if it were Roya VPN's.
    }
}

enum class AutomaticRendering { Gpu, SoftwareWindows, SoftwareNvidiaWayland }

interface AdminAccess {
    val remembered: Boolean

    fun setRemembered(on: Boolean): Result<Unit>
}

data class FilePick(val name: String, val bytes: ByteArray)

private val noDrops = kotlinx.coroutines.flow.MutableStateFlow<List<FilePick>>(emptyList())
private val noCorePacks = kotlinx.coroutines.flow.MutableStateFlow<List<CorePackUi>>(emptyList())

enum class CorePackState { NotDownloaded, Downloading, Installing, Installed, UpdateAvailable, Error }

data class CorePackUi(
    val id: String,
    val titleFa: String,
    val titleEn: String,
    val version: String = "",
    val installedVersion: String = "",
    val sizeBytes: Long = 0,
    val storageBytes: Long = 0,
    val state: CorePackState = CorePackState.NotDownloaded,
    val progress: Float = 0f,
    val errorFa: String = "",
)

data class InstalledApp(
    val packageName: String,
    val label: String,
    val isSystem: Boolean,
    val iconPng: ByteArray? = null,
)

val LocalPlatform = staticCompositionLocalOf<Platform> {
    error("LocalPlatform not provided — wrap the UI in a Platform provider")
}
