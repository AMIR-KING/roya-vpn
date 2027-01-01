package com.carbonvpn.app.core

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageInstaller
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import com.carbonvpn.app.platform.AppInfo
import com.carbonvpn.app.ui.platform.CorePackState
import com.carbonvpn.app.ui.platform.CorePackUi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * vc163 personalized downloadable heavy cores.
 *
 * Essential sing-box (libgojni), Xray (libxray, arm64) and WireGuard
 * (libwg*) stay in the base APK so the first connection needs no download.
 * Every other heavy core ships as a signed split APK ("core pack") in the
 * same GitHub release, described by core-manifest.json (exact size +
 * SHA-256 + mirrors). A pack is downloaded with resume, verified, then
 * installed through PackageInstaller as a split of this same package and
 * signature, so its native libraries live in the app's own native-library
 * namespace and survive base updates as installed splits. Nothing here
 * fakes a core: a missing pack is an honest Persian error, never a
 * display-only engine.
 */
object CorePacks {
    data class Def(val id: String, val fa: String, val en: String, val libs: List<String>, val abis: Set<String>)
    private val ALL = setOf("arm64-v8a", "armeabi-v7a", "x86", "x86_64")
    private val ARM = setOf("arm64-v8a")
    val DEFS = listOf(
        Def("lantern", "لنترن", "Lantern", listOf("liblantern.so"), ARM),
        Def("geph", "گف", "Geph", listOf("libgeph.so"), ARM),
        Def("aether", "اتر و Roya WARP", "Aether & Roya WARP", listOf("libaether.so"), ARM),
        Def("urnetwork", "URnetwork", "URnetwork", listOf("liburnetwork.so"), setOf("arm64-v8a", "armeabi-v7a", "x86_64")),
        Def("proton", "Proton و Mozilla", "Proton & Mozilla", listOf("libandroidvpnrust.so", "libspake2.so"), ALL),
        Def("tor", "تور و WebTunnel", "Tor & WebTunnel", listOf("libtor.so", "libobfs4proxy.so", "libsnowflake.so", "libconjure.so"), ALL),
        Def("openconnect", "OpenConnect", "OpenConnect", listOf("libopenconnect.so"), ALL),
        Def("snispoof", "SNI Spoof", "SNI Spoof", listOf("libsnispoof.so"), ALL),
        Def("zedscan", "اسکنر DNS", "DNS scanner", listOf("libzedscan.so", "libzedscan_cli.so"), ALL),
        Def("zeptun", "Zeptun", "Zeptun", listOf("libzeptun-jni.so"), ALL),
    )
    fun def(id: String) = DEFS.firstOrNull { it.id == id }
    fun splitName(id: String) = "core_$id"
    fun packForLib(lib: String) = DEFS.firstOrNull { lib in it.libs }

    /** Exact Persian blocker when a core is not downloaded yet. */
    fun missingMessage(lib: String): String {
        val d = packForLib(lib)
        return if (d != null) "هسته ${d.fa} هنوز دانلود نشده؛ از افزودن سرور ← هسته‌های دانلودی دانلودش کن."
        else "هسته $lib در برنامه نیست."
    }

    private fun abiDirs(context: Context): List<File> {
        val info = context.applicationInfo
        val abis = Build.SUPPORTED_ABIS.toList()
        val dirs = mutableListOf<File>()
        info.nativeLibraryDir?.let { dirs += File(it) }
        val splits = info.splitSourceDirs?.toList().orEmpty()
        for (split in splits) {
            val parent = File(split).parentFile ?: continue
            for (abi in abis) {
                dirs += File(parent, "lib/$abi")
                dirs += File(parent, "lib/${abi.substringBefore('-')}")
            }
            dirs += File(parent, "lib")
        }
        return dirs.distinct()
    }

    /** Real executable/library file for [lib], from the base APK or an
     * installed core pack split. Null when the pack is not downloaded. */
    fun file(context: Context, lib: String): File? {
        for (dir in abiDirs(context)) {
            val f = File(dir, lib)
            if (f.isFile && f.length() > 0) return f
        }
        return null
    }

    fun requireFile(context: Context, lib: String): File =
        file(context, lib) ?: throw IllegalStateException(missingMessage(lib))

    /** Load a JNI library from base or an installed split. */
    fun loadLibrary(context: Context, name: String) {
        try {
            System.loadLibrary(name)
            return
        } catch (_: UnsatisfiedLinkError) {
        }
        val f = file(context, "lib$name.so")
        if (f != null) {
            System.load(f.absolutePath)
            return
        }
        // Split libraries may only be reachable inside the split APK;
        // the class loader knows that path.
        val found = runCatching {
            context.classLoader.javaClass.getMethod("findLibrary", String::class.java)
                .invoke(context.classLoader, name) as? String
        }.getOrNull()
        if (!found.isNullOrBlank()) {
            System.load(found)
            return
        }
        throw UnsatisfiedLinkError(missingMessage("lib$name.so"))
    }

    fun installedSplitNames(context: Context): Set<String> {
        val info = context.applicationInfo
        val names = runCatching {
            info.javaClass.getField("splitNames").get(info) as? Array<*>
        }.getOrNull()?.mapNotNull { it as? String }?.toSet().orEmpty()
        if (names.isNotEmpty()) return names
        // Fallback: a pack counts as installed only if its libs resolve.
        return DEFS.filter { d -> d.libs.all { file(context, it) != null } }
            .map { splitName(it.id) }.toSet()
    }

    fun isInstalled(context: Context, id: String): Boolean =
        splitName(id) in installedSplitNames(context) ||
            (def(id)?.libs?.all { file(context, it) != null } == true &&
                File(context.applicationInfo.nativeLibraryDir ?: "", def(id)!!.libs.first()).isFile.not())
}

class CorePackManager(private val context: Context) {
    private val app = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _packs = MutableStateFlow<List<CorePackUi>>(emptyList())
    val packs: StateFlow<List<CorePackUi>> = _packs
    private val jobs = mutableMapOf<String, Job>()
    private val prefs get() = app.getSharedPreferences("roya_core_packs", Context.MODE_PRIVATE)
    private val dir get() = File(app.filesDir, "core-packs").apply { mkdirs() }
    private data class Remote(val version: String, val size: Long, val sha: String, val urls: List<String>)
    @Volatile private var remote: Map<String, Remote> = emptyMap()
    @Volatile private var manifestError: String = ""

    init { refresh() }

    private fun abi(): String = Build.SUPPORTED_ABIS.firstOrNull { it in setOf("arm64-v8a", "armeabi-v7a", "x86", "x86_64") } ?: "arm64-v8a"

    private fun manifestUrls(): List<String> {
        val tag = "v${AppInfo.versionName}-vc${AppInfo.versionCode}"
        return listOf(
            "https://github.com/AMIR-KING/roya-vpn/releases/download/$tag/core-manifest.json",
            "https://raw.githubusercontent.com/AMIR-KING/roya-vpn/main/core-manifest.json",
            "https://cdn.jsdelivr.net/gh/AMIR-KING/roya-vpn@main/core-manifest.json",
        )
    }

    fun refresh() {
        publish()
        scope.launch {
            val err = fetchManifest()
            manifestError = err ?: ""
            publish()
        }
    }

    private fun online(): Boolean = runCatching {
        val cm = app.getSystemService(ConnectivityManager::class.java)
        val caps = cm?.getNetworkCapabilities(cm.activeNetwork)
        caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
    }.getOrDefault(false)

    private fun fetchManifest(): String? {
        if (!online()) return "اینترنت نیست؛ حجم و نسخه هسته‌ها وقتی آنلاین شدی دیده می‌شود."
        var last: Exception? = null
        for (url in manifestUrls()) {
            try {
                val text = httpGet(url)
                val root = JSONObject(text)
                val arr = root.optJSONArray("packs") ?: continue
                val map = mutableMapOf<String, Remote>()
                for (i in 0 until arr.length()) {
                    val p = arr.optJSONObject(i) ?: continue
                    if (p.optString("abi") != abi()) continue
                    val urls = mutableListOf<String>()
                    p.optJSONArray("urls")?.let { u -> for (j in 0 until u.length()) urls += u.optString(j) }
                    if (urls.isEmpty()) p.optString("url").takeIf { it.isNotBlank() }?.let { urls += it }
                    map[p.optString("id")] = Remote(
                        version = p.optString("version"),
                        size = p.optLong("sizeBytes"),
                        sha = p.optString("sha256").lowercase(),
                        urls = urls,
                    )
                }
                if (map.isNotEmpty()) {
                    remote = map
                    prefs.edit().putString("manifest", text).apply()
                    return null
                }
            } catch (e: Exception) {
                last = e
            }
        }
        // Cached manifest keeps exact sizes visible offline.
        prefs.getString("manifest", null)?.let { cached ->
            runCatching {
                val arr = JSONObject(cached).optJSONArray("packs")
                val map = mutableMapOf<String, Remote>()
                if (arr != null) for (i in 0 until arr.length()) {
                    val p = arr.optJSONObject(i) ?: continue
                    if (p.optString("abi") != abi()) continue
                    val urls = mutableListOf<String>()
                    p.optJSONArray("urls")?.let { u -> for (j in 0 until u.length()) urls += u.optString(j) }
                    map[p.optString("id")] = Remote(p.optString("version"), p.optLong("sizeBytes"), p.optString("sha256").lowercase(), urls)
                }
                if (map.isNotEmpty()) remote = map
            }
        }
        return "فهرست هسته‌ها گرفته نشد${last?.message?.let { ": $it" } ?: ""}"
    }

    private fun httpGet(url: String): String {
        val c = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000; readTimeout = 30_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Roya VPN")
        }
        try {
            if (c.responseCode !in 200..299) throw IllegalStateException("HTTP ${c.responseCode}")
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
    }

    private fun publish() {
        val installed = CorePacks.installedSplitNames(app)
        val current = _packs.value.associateBy { it.id }
        _packs.value = CorePacks.DEFS.filter { abi() in it.abis }.map { d ->
            val r = remote[d.id]
            val isIn = CorePacks.splitName(d.id) in installed
            val installedVersion = prefs.getString("ver_${d.id}", "") ?: ""
            val part = File(dir, "${d.id}-${abi()}.apk.part")
            val splitStorage = splitFile(d.id)?.length() ?: 0L
            val prev = current[d.id]
            val busy = prev?.state == CorePackState.Downloading || prev?.state == CorePackState.Installing
            CorePackUi(
                id = d.id, titleFa = d.fa, titleEn = d.en,
                version = r?.version ?: "",
                installedVersion = installedVersion,
                sizeBytes = r?.size ?: 0,
                storageBytes = splitStorage + if (part.isFile) part.length() else 0,
                state = when {
                    busy -> prev!!.state
                    prev?.state == CorePackState.Error && !isIn -> CorePackState.Error
                    isIn && r != null && installedVersion.isNotEmpty() && r.version != installedVersion -> CorePackState.UpdateAvailable
                    isIn -> CorePackState.Installed
                    else -> CorePackState.NotDownloaded
                },
                progress = if (busy) prev!!.progress else 0f,
                errorFa = when {
                    prev?.state == CorePackState.Error -> prev.errorFa
                    r == null && manifestError.isNotEmpty() -> manifestError
                    else -> ""
                },
            )
        }
    }

    private fun splitFile(id: String): File? {
        val info = app.applicationInfo
        val names = runCatching {
            info.javaClass.getField("splitNames").get(info) as? Array<*>
        }.getOrNull()?.map { it as? String } ?: return null
        val idx = names.indexOf(CorePacks.splitName(id))
        if (idx < 0) return null
        return info.splitSourceDirs?.getOrNull(idx)?.let { File(it) }
    }

    private fun setState(id: String, state: CorePackState, progress: Float = 0f, error: String = "") {
        _packs.value = _packs.value.map {
            if (it.id == id) it.copy(state = state, progress = progress, errorFa = error) else it
        }
    }

    fun install(id: String) {
        if (jobs[id]?.isActive == true) return
        jobs[id] = scope.launch {
            try {
                if (remote[id] == null) fetchManifest()
                val r = remote[id] ?: throw IllegalStateException(
                    if (!online()) "اینترنت نیست؛ دانلود هسته وقتی آنلاین شدی انجام می‌شود."
                    else "این هسته برای معماری گوشی تو در فهرست نیست."
                )
                val apk = download(id, r)
                setState(id, CorePackState.Installing, 1f)
                installSplit(id, apk)
                prefs.edit().putString("ver_$id", r.version).apply()
                apk.delete()
                publish()
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) {
                    setState(id, CorePackState.NotDownloaded)
                } else {
                    setState(id, CorePackState.Error, error = e.message ?: "دانلود هسته کامل نشد.")
                }
                publishKeepError(id)
            }
        }
    }

    private fun publishKeepError(id: String) {
        val err = _packs.value.firstOrNull { it.id == id }
        publish()
        if (err?.state == CorePackState.Error) setState(id, CorePackState.Error, error = err.errorFa)
    }

    fun cancel(id: String) {
        jobs[id]?.cancel()
        setState(id, CorePackState.NotDownloaded)
        publish()
    }

    fun delete(id: String) {
        scope.launch {
            try {
                removeSplit(id)
                prefs.edit().remove("ver_$id").apply()
                File(dir, "$id-${abi()}.apk.part").delete()
                File(dir, "$id-${abi()}.apk").delete()
            } catch (e: Exception) {
                setState(id, CorePackState.Error, error = e.message ?: "حذف هسته انجام نشد.")
            }
            publish()
        }
    }

    private suspend fun download(id: String, r: Remote): File = withContext(Dispatchers.IO) {
        val part = File(dir, "$id-${abi()}.apk.part")
        val done = File(dir, "$id-${abi()}.apk")
        if (done.isFile && sha256(done) == r.sha) return@withContext done
        var last: Exception? = null
        for (attempt in 0..1) {
            for (url in r.urls) {
                try {
                    downloadFrom(id, url, part, r.size)
                    if (part.length() != r.size) throw IllegalStateException("حجم دانلود کامل نیست (${part.length()} از ${r.size} بایت).")
                    if (sha256(part) != r.sha) {
                        part.delete()
                        throw IllegalStateException("فایل هسته خراب بود و پاک شد؛ دوباره دانلود می‌شود.")
                    }
                    if (done.exists()) done.delete()
                    if (!part.renameTo(done)) throw IllegalStateException("فایل هسته ذخیره نشد.")
                    return@withContext done
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    last = e
                }
            }
        }
        throw last ?: IllegalStateException("دانلود هسته انجام نشد.")
    }

    private fun downloadFrom(id: String, url: String, part: File, total: Long) {
        var have = if (part.isFile) part.length() else 0L
        if (have > total) { part.delete(); have = 0 }
        val c = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000; readTimeout = 60_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Roya VPN")
            if (have > 0) setRequestProperty("Range", "bytes=$have-")
        }
        try {
            val resume = have > 0 && c.responseCode == 206
            if (c.responseCode !in 200..299) throw IllegalStateException("HTTP ${c.responseCode}")
            if (!resume) have = 0
            setState(id, CorePackState.Downloading, if (total > 0) have.toFloat() / total else 0f)
            java.io.FileOutputStream(part, resume).use { out ->
                val buf = ByteArray(64 * 1024)
                var got = have
                while (true) {
                    if (jobs[id]?.isActive == false) throw kotlinx.coroutines.CancellationException()
                    val n = c.inputStream.read(buf)
                    if (n < 0) break
                    out.write(buf, 0, n)
                    got += n
                    if (total > 0) setState(id, CorePackState.Downloading, (got.toFloat() / total).coerceIn(0f, 1f))
                }
            }
        } finally {
            c.disconnect()
        }
    }

    private fun sha256(f: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        f.inputStream().use { input ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                md.update(buf, 0, n)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    private suspend fun installSplit(id: String, apk: File) = withContext(Dispatchers.IO) {
        val installer = app.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_INHERIT_EXISTING)
        params.setAppPackageName(app.packageName)
        val sessionId = installer.createSession(params)
        try {
            installer.openSession(sessionId).use { session ->
                session.openWrite("core-$id.apk", 0, apk.length()).use { out ->
                    apk.inputStream().use { it.copyTo(out) }
                    session.fsync(out)
                }
                commitAndWait(session, id)
            }
        } catch (e: Exception) {
            runCatching { installer.abandonSession(sessionId) }
            throw e
        }
    }

    private suspend fun removeSplit(id: String) = withContext(Dispatchers.IO) {
        if (!CorePacks.isInstalled(app, id)) return@withContext
        val installer = app.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_INHERIT_EXISTING)
        params.setAppPackageName(app.packageName)
        val sessionId = installer.createSession(params)
        try {
            installer.openSession(sessionId).use { session ->
                val m = session.javaClass.getMethod("removeSplit", String::class.java)
                m.invoke(session, CorePacks.splitName(id))
                commitAndWait(session, id)
            }
        } catch (e: Exception) {
            runCatching { installer.abandonSession(sessionId) }
            throw IllegalStateException("حذف هسته انجام نشد: ${e.message}")
        }
    }

    private fun commitAndWait(session: PackageInstaller.Session, id: String) {
        val action = "com.royavpn.android.CORE_PACK_RESULT.$id.${System.nanoTime()}"
        val latch = java.util.concurrent.CountDownLatch(1)
        var failure: String? = null
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, -999)) {
                    PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                        val confirm = if (Build.VERSION.SDK_INT >= 33) {
                            intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                        } else {
                            @Suppress("DEPRECATION") intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
                        }
                        confirm?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        if (confirm != null) ctx.startActivity(confirm)
                        else { failure = "تأیید نصب روی گوشی باز نشد."; latch.countDown() }
                    }
                    PackageInstaller.STATUS_SUCCESS -> latch.countDown()
                    else -> {
                        failure = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
                            ?: "نصب هسته روی گوشی انجام نشد."
                        latch.countDown()
                    }
                }
            }
        }
        if (Build.VERSION.SDK_INT >= 33) {
            app.registerReceiver(receiver, IntentFilter(action), Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            app.registerReceiver(receiver, IntentFilter(action))
        }
        try {
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
            val pi = PendingIntent.getBroadcast(app, id.hashCode(), Intent(action).setPackage(app.packageName), flags)
            session.commit(pi.intentSender)
            if (!latch.await(10, java.util.concurrent.TimeUnit.MINUTES)) {
                throw IllegalStateException("نصب هسته روی گوشی کامل نشد؛ دوباره تلاش کن.")
            }
            failure?.let { throw IllegalStateException(it) }
        } finally {
            runCatching { app.unregisterReceiver(receiver) }
        }
    }
}
