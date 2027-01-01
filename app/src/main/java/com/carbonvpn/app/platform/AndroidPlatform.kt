package com.carbonvpn.app.platform

import kotlinx.coroutines.ensureActive

import android.os.Build
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings as AndroidSettings
import android.widget.Toast
import androidx.core.graphics.drawable.toBitmap
import android.graphics.Bitmap
import com.carbonvpn.app.core.platform.ZsxSharing
import com.carbonvpn.app.data.assets.GeoAssets
import com.carbonvpn.app.data.update.Distribution
import com.carbonvpn.app.data.update.GitHubReleases
import com.carbonvpn.app.data.update.PlayStore
import com.carbonvpn.app.data.assets.GeoAssetsRepository
import com.carbonvpn.app.ui.platform.FilePick
import com.carbonvpn.app.ui.platform.InstalledApp
import kotlinx.coroutines.launch
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import com.carbonvpn.app.ui.platform.Platform
import java.io.ByteArrayOutputStream

class AndroidPlatform(
    private val context: Context,
    private val filePicker: suspend () -> FilePick?,
    private val qrScanner: ((String?) -> Unit) -> Unit = { it(null) },

    private val imagePicker: suspend () -> ByteArray? = { null },
) : Platform {
    private val iconState = androidx.compose.runtime.mutableStateOf(com.carbonvpn.app.core.AppIcons.current(context.applicationContext))
    override val appIcon: String? get() = iconState.value

    override fun setAppIcon(id: String): Boolean =
        com.carbonvpn.app.core.AppIcons.set(context.applicationContext, id).also { if (it) iconState.value = id }


    private val widgets get() = context.getSystemService(android.appwidget.AppWidgetManager::class.java)

    override val canPinWidgets: Boolean get() = Build.VERSION.SDK_INT >= 26 && runCatching { widgets?.isRequestPinAppWidgetSupported }.getOrNull() == true

    override fun pinWidget(kind: String): Boolean = Build.VERSION.SDK_INT >= 26 && runCatching {
        widgets.requestPinAppWidget(android.content.ComponentName(context, com.carbonvpn.app.core.CarbonPictureWidget.of(kind)), null, null)
    }.getOrDefault(false)

    override fun scanQrCode(onResult: (String?) -> Unit) = qrScanner(onResult)

    override fun liveStats(): com.carbonvpn.app.ui.platform.LiveStats {
        val cpu = cpuSample()
        val battery = batterySample()
        return com.carbonvpn.app.ui.platform.LiveStats(
            cpuPercent = cpu?.first,
            coreCount = Runtime.getRuntime().availableProcessors().coerceAtLeast(1),
            memoryBytes = memorySample(),
            threads = runCatching { java.io.File("/proc/self/task").list()?.size }.getOrNull(),
            tempC = battery.tempC,
            batteryPercent = battery.percent,
            charging = battery.charging,
            currentMilliAmps = currentSample(),
            thermalStatus = thermalSample(),
            thermalHeadroom = headroomSample(),
            processUptimeMs = cpu?.second,
        )
    }

    private var lastCpuTicks: Long = -1
    private var lastCpuAtMs: Long = 0

    private fun cpuSample(): Pair<Float?, Long?>? = runCatching {
        val stat = java.io.File("/proc/self/stat").readText()

        val fields = stat.substring(stat.lastIndexOf(')') + 2).split(' ')
        val ticks = fields[11].toLong() + fields[12].toLong()
        val startTicks = fields[19].toLong()
        val hz = runCatching {
            android.system.Os.sysconf(android.system.OsConstants._SC_CLK_TCK)
        }.getOrDefault(100L).coerceAtLeast(1L)
        val now = android.os.SystemClock.elapsedRealtime()
        val uptimeMs = now - startTicks * 1000 / hz
        val percent = if (lastCpuTicks >= 0 && now > lastCpuAtMs) {
            val seconds = (now - lastCpuAtMs) / 1000f
            ((ticks - lastCpuTicks).toFloat() / hz / seconds * 100f).coerceAtLeast(0f)
        } else {
            null
        }
        lastCpuTicks = ticks
        lastCpuAtMs = now
        percent to uptimeMs
    }.getOrNull()

    private fun memorySample(): Long? = runCatching {
        java.io.File("/proc/self/status").useLines { lines ->
            lines.firstOrNull { it.startsWith("VmRSS:") }
                ?.filter { it.isDigit() }
                ?.toLongOrNull()
                ?.times(1024)
        }
    }.getOrNull()

    private data class BatterySample(val tempC: Float?, val percent: Int?, val charging: Boolean)

    private fun batterySample(): BatterySample = runCatching {
        val intent = context.registerReceiver(
            null,
            android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED),
        ) ?: return@runCatching BatterySample(null, null, false)
        val tenths = intent.getIntExtra(android.os.BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
        val level = intent.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(android.os.BatteryManager.EXTRA_SCALE, -1)
        val status = intent.getIntExtra(android.os.BatteryManager.EXTRA_STATUS, -1)
        BatterySample(
            tempC = if (tenths == Int.MIN_VALUE) null else tenths / 10f,
            percent = if (level >= 0 && scale > 0) level * 100 / scale else null,
            charging = status == android.os.BatteryManager.BATTERY_STATUS_CHARGING ||
                status == android.os.BatteryManager.BATTERY_STATUS_FULL,
        )
    }.getOrElse { BatterySample(null, null, false) }

    private fun currentSample(): Int? = runCatching {
        val bm = context.getSystemService(android.os.BatteryManager::class.java) ?: return@runCatching null
        val raw = bm.getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
        if (raw == Int.MIN_VALUE || raw == 0) return@runCatching null
        val magnitude = if (raw < 0) -raw else raw
        if (magnitude >= 5_000) raw / 1000 else raw
    }.getOrNull()

    private var lastHeadroom: Float? = null
    private var lastHeadroomAtMs = 0L

    private fun headroomSample(): Float? = runCatching {
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.R) return@runCatching null
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - lastHeadroomAtMs < 3_000L) return@runCatching lastHeadroom
        lastHeadroomAtMs = now
        val pm = context.getSystemService(android.os.PowerManager::class.java) ?: return@runCatching null
        val value = pm.getThermalHeadroom(0)

        lastHeadroom = if (value.isNaN() || value.isInfinite()) null else value.coerceIn(0f, 2f)
        lastHeadroom
    }.getOrNull()

    private fun thermalSample(): Int? = runCatching {
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.Q) return@runCatching null
        context.getSystemService(android.os.PowerManager::class.java)?.currentThermalStatus
    }.getOrNull()

    override fun cryptoAcceleration(): String =
        runCatching { com.carbonvpn.app.core.XrayController.cryptoAcceleration() }.getOrDefault("")

    override fun scanQrFromImage(onResult: (String?) -> Unit) {
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main).launch {
            val bytes = runCatching { imagePicker() }.getOrNull()
            if (bytes == null) {
                onResult(null)
                return@launch
            }
            val text = withContext(kotlinx.coroutines.Dispatchers.Default) {
                com.carbonvpn.app.qr.QrImageDecoder.decode(bytes)
            }
            onResult(text)
        }
    }

    override val supportsDynamicColor: Boolean
        get() = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S

    override val hasStatusNotification: Boolean get() = true

    override val simCountry: String? get() = telephonyCountry { it.simCountryIso }

    override val mobileNetworkCountry: String? get() = telephonyCountry { it.networkCountryIso }

    private fun telephonyCountry(pick: (android.telephony.TelephonyManager) -> String?): String? = runCatching {
        context.getSystemService(android.telephony.TelephonyManager::class.java)
            ?.let(pick)
            ?.trim()
            ?.uppercase()
            ?.takeIf { it.length == 2 && it.all { ch -> ch in 'A'..'Z' } }
    }.getOrNull()

    override val supportsQrScan: Boolean
        get() = context.packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_CAMERA_ANY)

    override fun copyToClipboard(text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("Roya VPN", text))
    }

    override fun readClipboard(): String? {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
        return runCatching {
            cm.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString()
        }.getOrNull()
    }

    override fun shareText(text: String) {
        if (text.length > INLINE_SHARE_LIMIT) {
            ZsxSharing.shareText(context, "carbon-export.txt", text)
            return
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(intent, null).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        runCatching { context.startActivity(chooser) }
            .onFailure { ZsxSharing.shareText(context, "carbon-export.txt", text) }
    }

    // vc113: update APK downloads INSIDE the app (progress in the update
    // sheet), verified package/version, then system installer. Never browser.
    override fun canInstallUpdate(info: com.carbonvpn.app.data.update.UpdateInfo): Boolean =
        !info.downloadUrl.isNullOrBlank()

    override suspend fun installUpdate(
        info: com.carbonvpn.app.data.update.UpdateInfo,
        progress: (Float) -> Unit,
    ): Result<Unit> = runCatching {
        // vc124 internal downloader: resume Range, fallback apkUrls,
        // storage check, sha256 + signature + version verify, cleanup.
        val urls = info.apkUrls.ifEmpty { listOfNotNull(info.downloadUrl) }
        check(urls.isNotEmpty()) { "no download url" }
        withContext(kotlinx.coroutines.Dispatchers.IO) {
            val dir = java.io.File(context.cacheDir, "shared/updates").apply { mkdirs() }
            dir.listFiles()?.filter { it.name != "RoyaVPN-${info.versionName}-vc${info.versionCode}.apk" }?.forEach { it.delete() }
            val out = java.io.File(dir, "RoyaVPN-${info.versionName}-vc${info.versionCode}.apk")
            val need = if (info.sizeBytes > 0) info.sizeBytes else 260_000_000L
            check(dir.usableSpace > need) { "not enough storage" }
            var lastError: Throwable? = null
            var downloaded = false
            for (url in urls) {
                try {
                    var attempt = 0
                    while (!downloaded && attempt < 3) {
                        attempt++
                        val existing = if (out.exists()) out.length() else 0L
                        var conn = java.net.URL(url).openConnection() as java.net.HttpURLConnection
                        conn.instanceFollowRedirects = false
                        conn.connectTimeout = 20_000; conn.readTimeout = 60_000
                        conn.setRequestProperty("User-Agent", "RoyaVPN-Update")
                        if (existing > 0) conn.setRequestProperty("Range", "bytes=$existing-")
                        var hops = 0
                        while (conn.responseCode in 301..308 && hops < 6) {
                            val loc = conn.getHeaderField("Location") ?: break
                            conn.disconnect()
                            conn = java.net.URL(loc).openConnection() as java.net.HttpURLConnection
                            conn.instanceFollowRedirects = false
                            conn.connectTimeout = 20_000; conn.readTimeout = 60_000
                            conn.setRequestProperty("User-Agent", "RoyaVPN-Update")
                            if (existing > 0) conn.setRequestProperty("Range", "bytes=$existing-")
                            hops++
                        }
                        check(conn.responseCode in 200..299) { "download HTTP ${conn.responseCode}" }
                        val append = existing > 0 && conn.responseCode == 206
                        val total = (if (append) existing else 0L) + conn.contentLengthLong.coerceAtLeast(0)
                        conn.inputStream.use { input ->
                            java.io.FileOutputStream(out, append).use { output ->
                                val buf = ByteArray(64 * 1024); var done = if (append) existing else 0L
                                while (true) {
                                    val n = input.read(buf); if (n < 0) break
                                    output.write(buf, 0, n); done += n
                                    if (total > 0) withContext(kotlinx.coroutines.Dispatchers.Main) {
                                        progress((done.toFloat() / total).coerceIn(0f, 0.99f))
                                    }
                                }
                            }
                        }
                        conn.disconnect()
                        downloaded = out.length() > 1_000_000 && (info.sizeBytes <= 0 || out.length() >= info.sizeBytes)
                    }
                    if (downloaded) break
                } catch (e: Throwable) {
                    if (e is kotlinx.coroutines.CancellationException) throw e
                    lastError = e
                }
            }
            check(downloaded) { "download failed: ${lastError?.message}" }
            if (info.sha256.isNotBlank()) {
                val digest = java.security.MessageDigest.getInstance("SHA-256")
                out.inputStream().use { input ->
                    val buf = ByteArray(64 * 1024)
                    while (true) { val n = input.read(buf); if (n < 0) break; digest.update(buf, 0, n) }
                }
                val hex = digest.digest().joinToString("") { "%02x".format(it) }
                check(hex == info.sha256) { "sha256 mismatch" }
            }
            val flags = if (Build.VERSION.SDK_INT >= 28) android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES
                else @Suppress("DEPRECATION") android.content.pm.PackageManager.GET_SIGNATURES
            val archive = context.packageManager.getPackageArchiveInfo(out.absolutePath, flags)
                ?: error("invalid APK")
            check(archive.packageName == "com.royavpn.android") { "wrong package" }
            val code = if (Build.VERSION.SDK_INT >= 28) archive.longVersionCode.toInt()
                else @Suppress("DEPRECATION") archive.versionCode
            check(info.versionCode <= 0 || code == info.versionCode) { "wrong versionCode $code" }
            // Same signing key as installed app.
            runCatching {
                val installed = context.packageManager.getPackageInfo(context.packageName, flags)
                fun certs(pi: android.content.pm.PackageInfo): Set<String> =
                    if (Build.VERSION.SDK_INT >= 28) pi.signingInfo?.apkContentsSigners?.map { it.toCharsString() }?.toSet().orEmpty()
                    else @Suppress("DEPRECATION") pi.signatures?.map { it.toCharsString() }?.toSet().orEmpty()
                val a = certs(archive); val b = certs(installed)
                check(a.isNotEmpty() && b.isNotEmpty() && a.intersect(b).isNotEmpty()) { "signing key mismatch" }
            }.getOrThrow()
            withContext(kotlinx.coroutines.Dispatchers.Main) { progress(1f) }
            if (Build.VERSION.SDK_INT >= 26 && !context.packageManager.canRequestPackageInstalls()) {
                val settings = Intent(
                    AndroidSettings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:" + context.packageName),
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(settings)
                error("install permission needed")
            }
            val uri = androidx.core.content.FileProvider.getUriForFile(
                context, context.packageName + ".fileprovider", out,
            )
            val install = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(install)
        }
    }

    override fun openUri(url: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    override fun openOfficialPage(url: String) {
        val activity = context as? android.app.Activity
        val opened = activity != null && runCatching {
            val back = android.app.PendingIntent.getActivity(
                activity, 72,
                Intent(activity, com.carbonvpn.app.MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or
                    if (Build.VERSION.SDK_INT >= 31) android.app.PendingIntent.FLAG_IMMUTABLE else 0,
            )
            val fa = java.util.Locale.getDefault().language == "fa"
            val title = if (fa) "برگشت به Roya VPN" else "Back to Roya VPN"
            val bar = android.widget.RemoteViews(activity.packageName, com.carbonvpn.app.R.layout.browser_return).apply {
                setTextViewText(com.carbonvpn.app.R.id.browser_return_title, title)
                setTextViewText(
                    com.carbonvpn.app.R.id.browser_return_note,
                    if (fa) "بعد از دانلود کانفیگ اینجا بزنید" else "Tap here after downloading the config",
                )
            }
            val tab = androidx.browser.customtabs.CustomTabsIntent.Builder()
                .setShowTitle(true)
                .setUrlBarHidingEnabled(false)
                .setShareState(androidx.browser.customtabs.CustomTabsIntent.SHARE_STATE_OFF)
                .setSecondaryToolbarViews(bar, intArrayOf(com.carbonvpn.app.R.id.browser_return), back)
                .addMenuItem(title, back)
                .build()
            tab.launchUrl(activity, Uri.parse(url))
        }.isSuccess
        if (!opened) openUri(url)
    }

    override val supportsGephRegistration: Boolean
        get() = com.carbonvpn.app.core.BundledCores.file(context, "libgeph.so") != null

    // Proton session (UID + tokens + certificate seed, never the
    // password), encrypted with an Android Keystore master key.
    private val protonPrefs: android.content.SharedPreferences? by lazy {
        runCatching {
            val masterKey = androidx.security.crypto.MasterKey.Builder(context.applicationContext)
                .setKeyScheme(androidx.security.crypto.MasterKey.KeyScheme.AES256_GCM)
                .build()
            androidx.security.crypto.EncryptedSharedPreferences.create(
                context.applicationContext,
                "roya_proton",
                masterKey,
                androidx.security.crypto.EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                androidx.security.crypto.EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
            )
        }.getOrNull()
    }

    override fun protonSession(): String? =
        runCatching { protonPrefs?.getString("session", null) }.getOrNull()

    override fun setProtonSession(value: String?) {
        runCatching {
            val prefs = protonPrefs ?: return
            if (value == null) prefs.edit().remove("session").apply()
            else prefs.edit().putString("session", value).apply()
        }
    }

    override fun protonGuestSession(): String? =
        runCatching { protonPrefs?.getString("guest_session", null) }.getOrNull()

    override fun setProtonGuestSession(value: String?) {
        runCatching {
            val prefs = protonPrefs ?: return
            if (value == null) prefs.edit().remove("guest_session").apply()
            else prefs.edit().putString("guest_session", value).apply()
        }
    }

    override fun royaFreeStore(): String? =
        runCatching { protonPrefs?.getString("roya_free", null) }.getOrNull()

    override fun setRoyaFreeStore(value: String?) {
        runCatching {
            val prefs = protonPrefs ?: return
            if (value == null) prefs.edit().remove("roya_free").apply()
            else prefs.edit().putString("roya_free", value).apply()
        }
    }

    override suspend fun royaTg(action: String, arg: String): String =
        com.carbonvpn.app.core.RoyaTgProxy.handle(context, action, arg)


    override suspend fun urnetwork(action: String, arg: String): String =
        com.carbonvpn.app.core.UrnetworkRemote.handle(context, action, arg)

    override fun urnetworkSecure(enabled: Boolean) {
        val activity = context as? android.app.Activity ?: return
        activity.runOnUiThread {
            if (enabled) activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
            else activity.window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    override suspend fun registerGephAccount(onProgress: (Double) -> Unit): String =
        com.carbonvpn.core.engine.GephRegistrar(
            com.carbonvpn.app.core.BundledCores.requireFile(context, "libgeph.so"),
            java.io.File(context.noBackupFilesDir, "carbon-engine"),
        ) { line -> com.carbonvpn.app.core.AppLog.i("GephRegister", line) }.register(onProgress)

    private fun aetherBin() = com.carbonvpn.app.core.BundledCores.file(context, "libaether.so") ?: java.io.File(context.applicationInfo.nativeLibraryDir, "libaether.so")
    private fun aetherWorkDir() = java.io.File(context.noBackupFilesDir, "carbon-engine").apply { mkdirs() }

    override suspend fun aetherNewWarpKeys(): String = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val bin = aetherBin()
        check(bin.isFile) { "libaether.so is missing" }
        val dir = aetherWorkDir()
        // --register keeps an existing identity, so move the old files aside
        // first; the new enrollment writes fresh keys to the same paths.
        val stamp = System.currentTimeMillis()
        listOf("aether.toml", "aether-masque.toml").forEach { name ->
            val f = java.io.File(dir, name)
            if (f.isFile) f.renameTo(java.io.File(dir, "$name.bak-$stamp"))
        }
        val cmd = listOf(
            bin.absolutePath, "--register", "all",
            "--config", java.io.File(dir, "aether.toml").absolutePath,
            "--masque-config", java.io.File(dir, "aether-masque.toml").absolutePath,
        )
        com.carbonvpn.app.core.LogBus.append("I/roya stage: Aether get-new-WARP-keys spawning --register all")
        val proc = ProcessBuilder(cmd).directory(dir).redirectErrorStream(true).apply {
            environment()["HOME"] = dir.absolutePath
            environment()["TMPDIR"] = dir.absolutePath
        }.start()
        val output = StringBuilder()
        val reader = Thread {
            runCatching {
                proc.inputStream.bufferedReader().forEachLine { line ->
                    synchronized(output) { output.appendLine(line) }
                    com.carbonvpn.app.core.LogBus.append("I/Roya/Aether: $line")
                }
            }
        }.apply { isDaemon = true; start() }
        val done = proc.waitFor(90, java.util.concurrent.TimeUnit.SECONDS)
        if (!done) { proc.destroyForcibly(); error("WARP key registration timed out") }
        reader.join(2_000)
        val ok = java.io.File(dir, "aether.toml").let { it.isFile && it.readText().contains("private_key") } ||
            java.io.File(dir, "aether-masque.toml").let { it.isFile && it.readText().contains("private_key") }
        com.carbonvpn.app.core.LogBus.append("I/roya stage: Aether WARP keys re-enrolled ok=$ok exit=${proc.exitValue()}")
        check(ok) { "registration wrote no identity: ${output.takeLast(400)}" }
        output.toString().takeLast(600)
    }

    override suspend fun aetherScanEndpoint(protocol: String, scan: String, ipVersion: String): String =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val bin = aetherBin()
            check(bin.isFile) { "libaether.so is missing" }
            val dir = aetherWorkDir()
            val settings = com.carbonvpn.app.domain.config.AetherSettings(
                protocol = protocol, scan = scan, ipVersion = ipVersion,
            )
            val port = com.carbonvpn.app.core.LocalPortPicker.pick(18119)
            val cmd = listOf(bin.absolutePath) +
                com.carbonvpn.app.domain.config.AetherCommand.args(settings, port) +
                listOf(
                    "--config", java.io.File(dir, "aether.toml").absolutePath,
                    "--masque-config", java.io.File(dir, "aether-masque.toml").absolutePath,
                )
            com.carbonvpn.app.core.LogBus.append("I/roya stage: Aether scan endpoint spawning ${cmd.drop(1).joinToString(" ")}")
            val proc = ProcessBuilder(cmd).directory(dir).redirectErrorStream(true).apply {
                environment()["HOME"] = dir.absolutePath
                environment()["TMPDIR"] = dir.absolutePath
            }.start()
            val endpointPattern = Regex("""(\d{1,3}(?:\.\d{1,3}){3}:\d{2,5}|\[[0-9a-fA-F:]+\]:\d{2,5})""")
            var found: String? = null
            val deadline = System.currentTimeMillis() + 120_000
            val reader = Thread {
                runCatching {
                    proc.inputStream.bufferedReader().forEachLine { line ->
                        com.carbonvpn.app.core.LogBus.append("I/Roya/Aether scan: $line")
                        val lower = line.lowercase()
                        if (found == null && ("gateway" in lower || "edge" in lower || "peer" in lower || "endpoint" in lower || "connected" in lower)) {
                            endpointPattern.find(line)?.let { found = it.value }
                        }
                    }
                }
            }.apply { isDaemon = true; start() }
            while (found == null && System.currentTimeMillis() < deadline && proc.isAlive) {
                Thread.sleep(500)
            }
            proc.destroy()
            if (!proc.waitFor(3, java.util.concurrent.TimeUnit.SECONDS)) proc.destroyForcibly()
            val result = found ?: error("scan found no gateway in time; see log")
            com.carbonvpn.app.core.LogBus.append("I/roya stage: Aether scan endpoint result $result")
            result
        }

    override suspend fun telegramReachable(): String =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val started = System.currentTimeMillis()
            val ok = runCatching {
                java.net.Socket().use { socket ->
                    socket.connect(java.net.InetSocketAddress("api.telegram.org", 443), 6_000)
                    socket.isConnected
                }
            }.getOrDefault(false)
            val ms = System.currentTimeMillis() - started
            com.carbonvpn.app.core.LogBus.append("I/roya stage: Telegram reachability ok=$ok ${ms}ms")
            if (ok) "OK ${ms}ms" else "FAIL ${ms}ms"
        }

    @Volatile private var localSocksProc: Process? = null

    override suspend fun localSocksServer(enabled: Boolean, args: List<String>): String =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            if (!enabled) {
                localSocksProc?.destroy()
                localSocksProc = null
                com.carbonvpn.app.core.LogBus.append("I/roya stage: local SOCKS server stopped")
                return@withContext "stopped"
            }
            val bin = aetherBin()
            check(bin.isFile) { "libaether.so is missing" }
            val dir = aetherWorkDir()
            val port = 10819
            localSocksProc?.destroy()
            val cmd = listOf(bin.absolutePath) + args + listOf(
                "--bind", "127.0.0.1:$port",
                "--config", java.io.File(dir, "aether.toml").absolutePath,
                "--masque-config", java.io.File(dir, "aether-masque.toml").absolutePath,
                "--quick-reconnect",
            )
            val proc = ProcessBuilder(cmd).directory(dir).redirectErrorStream(true).apply {
                environment()["HOME"] = dir.absolutePath
                environment()["TMPDIR"] = dir.absolutePath
            }.start()
            localSocksProc = proc
            Thread {
                runCatching {
                    proc.inputStream.bufferedReader().forEachLine { line ->
                        com.carbonvpn.app.core.LogBus.append("I/Roya/local SOCKS: $line")
                    }
                }
            }.apply { isDaemon = true; start() }
            com.carbonvpn.app.core.LogBus.append("I/roya stage: local SOCKS server on 127.0.0.1:$port")
            "127.0.0.1:$port"
        }

    override fun toast(message: String) {
        mainHandler.post { Toast.makeText(context, message, Toast.LENGTH_SHORT).show() }
    }

    private val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())

    private val INLINE_SHARE_LIMIT = 64 * 1024

    override fun shareAppApk() {
        // Roya/Vc44: share the real installed APK file under the About card.
        Thread({
            runCatching {
                val src = java.io.File(context.applicationInfo.sourceDir)
                // file_paths.xml exposes cache/shared/ only; writing to cache root made
                // FileProvider throw and the system share sheet never opened.
                val dir = java.io.File(context.cacheDir, "shared").apply { mkdirs() }
                val out = java.io.File(dir, "RoyaVPN-" + com.carbonvpn.app.platform.AppInfo.versionName + ".apk")
                // Roya vc49: re-copying 164MB on every tap made the sheet look
                // dead; reuse the identical copy, copy only when it changed.
                if (!out.isFile || out.length() != src.length() || out.lastModified() < src.lastModified()) {
                    val tmp = java.io.File(dir, out.name + ".tmp")
                    src.inputStream().use { input -> tmp.outputStream().use { input.copyTo(it) } }
                    if (!tmp.renameTo(out)) { tmp.copyTo(out, overwrite = true); tmp.delete() }
                }
                android.util.Log.d("Roya/Share", "shareAppApk ready bytes=" + out.length())
                val uri = androidx.core.content.FileProvider.getUriForFile(context, context.packageName + ".fileprovider", out)
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/vnd.android.package-archive"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    clipData = android.content.ClipData.newUri(context.contentResolver, out.name, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val chooser = Intent.createChooser(intent, null).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    clipData = android.content.ClipData.newUri(context.contentResolver, out.name, uri)
                }
                mainHandler.post { context.startActivity(chooser) }
            }.onFailure {
                com.carbonvpn.app.core.LogBus.append("E/Roya/Share app file failed: ${it.message}")
                toast("اشتراک‌گذاری فایل برنامه نشد")
            }
        }, "roya-share-apk").start()
    }

    override fun shareFiles(files: List<Pair<String, ByteArray>>) {
        Thread({ runCatching { ZsxSharing.shareMany(context, files) } }, "zsx-share").start()
    }

    override fun saveFile(name: String, mime: String, bytes: ByteArray) {
        ZsxSharing.shareAs(context, name, mime, bytes)
    }

    override val supportsPerAppProxy: Boolean get() = true

    override fun lanIpv4Addresses(): List<String> = LanAddresses.ipv4()

    override fun installedApps(): List<InstalledApp> {
        val pm = context.packageManager
        val packages = runCatching {
            pm.getInstalledPackages(0)
        }.getOrElse { return emptyList() }

        val launchable = runCatching {
            pm.queryIntentActivities(
                android.content.Intent(android.content.Intent.ACTION_MAIN)
                    .addCategory(android.content.Intent.CATEGORY_LAUNCHER),
                0,
            ).mapNotNull { it.activityInfo?.packageName }.toHashSet()
        }.getOrDefault(hashSetOf())
        return packages.mapNotNull { pkg ->
            val info = pkg.applicationInfo ?: return@mapNotNull null

            if (pkg.packageName == context.packageName) return@mapNotNull null
            val system = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val updated = (info.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
            InstalledApp(
                packageName = pkg.packageName,
                label = runCatching { pm.getApplicationLabel(info).toString() }
                    .getOrDefault(pkg.packageName),
                isSystem = system && !updated && pkg.packageName !in launchable,
            )
        }.sortedBy { it.label.lowercase() }
    }

    override fun appIcon(packageName: String): ByteArray? = runCatching {
        context.packageManager.getApplicationIcon(packageName)
            .toBitmap(width = ICON_PX, height = ICON_PX)
            .toPng()
    }.getOrNull()

    override val geoAssets: GeoAssets get() = GeoAssetsRepository(context)

    private val scanner by lazy {
        com.carbonvpn.app.scan.NativeScanBackend.create(
            load = { com.carbonvpn.app.core.BundledCores.loadLibrary(context, "zedscan") },
            protector = { fd -> com.carbonvpn.app.core.VpnSocketGuard.protect(fd) },
        )
    }

    override val dnsScanner: com.carbonvpn.app.scan.ScanBackend? get() = scanner

    private val rootCli: java.io.File
        get() = com.carbonvpn.app.core.BundledCores.file(context, "libzedscan_cli.so") ?: java.io.File(context.applicationInfo.nativeLibraryDir, "libzedscan_cli.so")

    override val rootScanner: com.carbonvpn.app.scan.ScanBackend?
        get() = rootCli.takeIf { it.isFile }?.let {
            com.carbonvpn.app.scan.ProcessScanBackend(listOf("su", "-c", "${it.absolutePath} --stdin"))
        }

    @Volatile
    private var rootChecked: Boolean? = null

    override fun hasRoot(): Boolean {
        if (rootChecked == true) return true
        val ok = rootCli.isFile && com.carbonvpn.app.scan.ProcessScanBackend.hasRoot()
        rootChecked = ok
        return ok
    }

    private val tester by lazy { com.carbonvpn.app.core.AndroidTunnelTester() }

    override val tunnelTester: com.carbonvpn.app.scan.TunnelTester get() = tester

    private fun underlyingNetworks(): List<Pair<android.net.Network, android.net.NetworkCapabilities>> = runCatching {
        val cm = context.getSystemService(android.net.ConnectivityManager::class.java)
        @Suppress("DEPRECATION")
        cm.allNetworks.mapNotNull { n ->
            val caps = cm.getNetworkCapabilities(n) ?: return@mapNotNull null
            if (caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_VPN)) return@mapNotNull null
            if (!caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)) return@mapNotNull null
            n to caps
        }
    }.getOrDefault(emptyList())

    override fun systemDnsServers(): List<String> = runCatching {
        val cm = context.getSystemService(android.net.ConnectivityManager::class.java)
        underlyingNetworks().flatMap { (n, _) ->
            cm.getLinkProperties(n)?.dnsServers.orEmpty().mapNotNull { it.hostAddress?.substringBefore('%') }
        }.distinct()
    }.getOrDefault(emptyList())

    override fun otherVpnActive(): Boolean = runCatching {
        if (com.carbonvpn.app.core.VpnSocketGuard.service != null) return@runCatching false
        val cm = context.getSystemService(android.net.ConnectivityManager::class.java)
        val active = cm.activeNetwork ?: return@runCatching false
        cm.getNetworkCapabilities(active)?.hasTransport(android.net.NetworkCapabilities.TRANSPORT_VPN) == true
    }.getOrDefault(false)

    override val networkLabel: String?
        get() = runCatching {
            val caps = underlyingNetworks().firstOrNull()?.second ?: return@runCatching null
            when {
                caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
                caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_CELLULAR) ->
                    context.getSystemService(android.telephony.TelephonyManager::class.java)?.networkOperatorName?.takeIf { it.isNotBlank() } ?: "Mobile"
                caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
                else -> null
            }
        }.getOrNull()

    override val geoipFile: String?
        get() = java.io.File(GeoAssetsRepository(context).assetDir, GeoAssets.GEOIP).takeIf { it.isFile && it.length() > 0 }?.absolutePath

    override suspend fun pickFileBytes(): FilePick? = filePicker()

    override val supportsBatteryOptimization: Boolean get() = true

    override val isIgnoringBatteryOptimizations: Boolean
        get() = runCatching {
            val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            pm.isIgnoringBatteryOptimizations(context.packageName)
        }.getOrDefault(true)

    override fun liveUpdatesAllowed(): Boolean? = com.carbonvpn.app.core.VpnNotifications.liveUpdatesAllowed(context)

    override fun openLiveUpdateSettings() {
        listOf("android.settings.APP_NOTIFICATION_PROMOTION_SETTINGS", AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS).any { action ->
            runCatching {
                context.startActivity(
                    Intent(action).putExtra(AndroidSettings.EXTRA_APP_PACKAGE, context.packageName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }.isSuccess
        }
    }

    override fun openBatteryOptimizationSettings() {
        val candidates = listOf(
            Intent(AndroidSettings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
            Intent(
                AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", context.packageName, null),
            ),
            Intent(AndroidSettings.ACTION_SETTINGS),
        )
        for (intent in candidates) {
            val ok = runCatching {
                context.startActivity(intent.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
            }.isSuccess
            if (ok) return
        }
    }

    override val supportsNetworkTypeRules: Boolean get() = true

    override val distribution: Distribution by lazy {
        if (signingCertSha256() == PlayStore.SIGNING_CERT_SHA256) Distribution.PlayStore else Distribution.GitHub
    }

    override val deviceAbis: List<String> get() = android.os.Build.SUPPORTED_ABIS.toList()


    @Suppress("DEPRECATION")
    private fun signingCertSha256(): String? = runCatching {
        val pm = context.packageManager
        val cert = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES).signingInfo
            if (info == null) null
            else if (info.hasMultipleSigners()) info.apkContentsSigners.firstOrNull()
            else info.signingCertificateHistory.lastOrNull()
        } else {
            pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES).signatures?.firstOrNull()
        } ?: return@runCatching null
        java.security.MessageDigest.getInstance("SHA-256").digest(cert.toByteArray())
            .joinToString("") { "%02x".format(it) }
    }.getOrNull()

    override fun openStorePage() {
        // No Amir-controlled Roya VPN update channel yet.
    }

    private fun Bitmap.toPng(): ByteArray = ByteArrayOutputStream().use {
        compress(Bitmap.CompressFormat.PNG, 100, it); it.toByteArray()
    }

    private companion object {
        const val ICON_PX = 128
    }
}
