package com.carbonvpn.app.core

import android.content.Context
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.Log
import com.bringyour.sdk.AuthNetworkClientArgs
import com.bringyour.sdk.ConnectLocation
import com.bringyour.sdk.ConnectLocationId
import com.bringyour.sdk.DeviceLocal
import com.bringyour.sdk.FindProviders2Args
import com.bringyour.sdk.ProviderSpec
import com.bringyour.sdk.ProviderSpecList
import com.bringyour.sdk.Id
import com.bringyour.sdk.IoLoop
import com.bringyour.sdk.NetworkCreateArgs
import com.bringyour.sdk.NetworkSpace
import com.bringyour.sdk.NetworkSpaceManager
import com.bringyour.sdk.PerformanceProfile
import com.bringyour.sdk.Sdk
import kotlinx.coroutines.suspendCancellableCoroutine
import org.json.JSONArray
import org.json.JSONObject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.random.Random

/**
 * URnetwork official SDK (MPL-2.0, com.bringyour.sdk v2026.12.30).
 * One account per user via the instant-account path; JWT + seedphrase
 * only in EncryptedSharedPreferences (Keystore), never logged.
 * The same CarbonVpnService TUN fd is handed to Sdk IoLoop (detached).
 */
object UrnetworkController {
    private const val TAG = "Roya/URnetwork"

    private val lock = Any()
    @Volatile private var nativeLoaded = false
    @Volatile private var manager: NetworkSpaceManager? = null
    @Volatile private var space: NetworkSpace? = null
    @Volatile private var device: DeviceLocal? = null
    @Volatile private var ioLoop: IoLoop? = null

    private fun prefs(context: Context) = runCatching {
        val key = androidx.security.crypto.MasterKey.Builder(context.applicationContext)
            .setKeyScheme(androidx.security.crypto.MasterKey.KeyScheme.AES256_GCM).build()
        androidx.security.crypto.EncryptedSharedPreferences.create(
            context.applicationContext, "roya_urnetwork", key,
            androidx.security.crypto.EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            androidx.security.crypto.EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }.getOrNull()

    /**
     * Load URnetwork's gomobile library lazily, once, and only in the
     * isolated :urnetwork process (vc72). This must run before any
     * Sdk/go.Seq class is touched: go.Seq's static initializer loads the
     * process-correct library via GoSeqLoader, and in this process that is
     * liburnetwork.so, never zedcore's libgojni.so. A failed load leaves
     * [nativeLoaded] false so the next attempt can retry cleanly instead
     * of poisoning this object's class initialization.
     */
    private fun ensureNativeLoaded(context: Context) {
        if (nativeLoaded) return
        synchronized(lock) {
            if (nativeLoaded) return
            check(GoSeqLoader.isUrnetworkProcess()) {
                "URnetwork فقط در پروسه جدا اجرا می‌شود"
            }
            val library = java.io.File(
                context.applicationContext.applicationInfo.nativeLibraryDir,
                "liburnetwork.so",
            )
            check(library.isFile) { "کتابخانه URnetwork روی این گوشی پیدا نشد" }
            Log.d(TAG, "loading liburnetwork.so")
            System.loadLibrary("urnetwork")
            nativeLoaded = true
            Log.d(TAG, "liburnetwork.so loaded")
        }
    }

    private fun networkSpace(context: Context): NetworkSpace = synchronized(lock) {
        space?.let { return@synchronized it }
        ensureNativeLoaded(context)
        val appContext = context.applicationContext
        Log.d(TAG, "initializing NetworkSpaceManager")
        // Gomobile's Android bridge needs the application context for
        // its Java-side state; set it before NetworkSpaceManager init.
        // The correct native library is already loaded above, so this
        // binds go.Seq to URnetwork's runtime only.
        go.Seq.setContext(appContext)
        val dir = java.io.File(appContext.filesDir, "urnetwork").apply { mkdirs() }
        check(dir.isDirectory) { "پوشه داده URnetwork ساخته نشد" }
        var createdManager: NetworkSpaceManager? = null
        try {
            createdManager = Sdk.newNetworkSpaceManager(dir.absolutePath)
            val key = Sdk.newNetworkSpaceKey("ur.network", "main")
            val created = createdManager.updateNetworkSpace(key) {
                it.migrationHostName = "bringyour.com"
            }
            createdManager.setActiveNetworkSpace(created)
            prefs(appContext)?.getString("jwt", null)?.takeIf { it.isNotBlank() }
                ?.let { created.api.setByJwt(it) }
            manager = createdManager
            space = created
            Log.d(TAG, "NetworkSpace ready")
            created
        } catch (t: Throwable) {
            // Do not leave a half-initialized manager holding the data
            // directory; close it so a retry starts from a clean state.
            Log.d(TAG, "NetworkSpace init failed: ${t.javaClass.simpleName}: ${t.message}")
            runCatching { createdManager?.close() }
            throw t
        }
    }

    private fun randomName(): String {
        val a = listOf("captain", "silver", "quiet", "rapid", "amber", "cosmic", "velvet", "solar")
        val b = listOf("radio", "falcon", "harbor", "comet", "willow", "orbit", "ember", "signal")
        return "${a.random()}-${b.random()}-${Random.nextInt(10, 99)}"
    }

    suspend fun handle(context: Context, action: String, arg: String): String {
        // Action name only: arg can hold the recovery phrase, never log it.
        Log.d(TAG, "action=$action")
        val prefs = prefs(context) ?: error("ذخیره امن روی این گوشی در دسترس نیست")
        // Page-open state/settings/reveal are local-only and must not
        // initialize the native SDK. SDK init happens lazily only for
        // account/network actions, inside the isolated process.
        val api by lazy { networkSpace(context).api }
        return when (action) {
            "state" -> JSONObject().apply {
                put("account", prefs.getString("account", "") ?: "")
                put("hasAccount", !prefs.getString("jwt", null).isNullOrBlank())
                put("sdkVersion", "v2026.12.30")
            }.toString()
            "create" -> suspendCancellableCoroutine { cont ->
                val name = randomName()
                val args = NetworkCreateArgs().apply {
                    networkName = name; userName = name; terms = true; guestMode = true
                }
                api.networkCreate(args) { result, err ->
                    when {
                        err != null -> if (cont.isActive) cont.resumeWithException(err)
                        result?.error != null -> if (cont.isActive) cont.resumeWithException(
                            IllegalStateException(result.error.message ?: "ساخت حساب ناموفق بود"))
                        result?.network?.byJwt.isNullOrBlank() ->
                            if (cont.isActive) cont.resumeWithException(IllegalStateException("توکن حساب برنگشت؛ دوباره تلاش کن"))
                        else -> {
                            prefs.edit()
                                .putString("jwt", result.network.byJwt)
                                .putString("account", name)
                                .putString("seed", result.seedphrase ?: "")
                                .apply()
                            api.setByJwt(result.network.byJwt)
                            if (cont.isActive) cont.resume(JSONObject().put("account", name).toString())
                        }
                    }
                }
            }
            "recover" -> {
                // Seedphrase login goes through authLogin with the phrase as
                // user auth; if the API rejects it the exact error is shown.
                val phrase = arg.trim()
                require(phrase.isNotBlank()) { "عبارت بازیابی را وارد کن" }
                suspendCancellableCoroutine { cont ->
                    val args = com.bringyour.sdk.AuthLoginArgs().apply { seedphrase = phrase }
                    api.authLogin(args) { result, err ->
                        val jwt = runCatching { result?.network?.byJwt }.getOrNull()
                        when {
                            err != null -> if (cont.isActive) cont.resumeWithException(err)
                            jwt.isNullOrBlank() -> if (cont.isActive) cont.resumeWithException(
                                IllegalStateException("ورود با عبارت بازیابی پذیرفته نشد"))
                            else -> {
                                prefs.edit().putString("jwt", jwt).putString("seed", phrase)
                                    .putString("account", result.networkName ?: "").apply()
                                api.setByJwt(jwt)
                                if (cont.isActive) cont.resume(JSONObject().put("account", result.networkName ?: "").toString())
                            }
                        }
                    }
                }
            }
            "reveal" -> prefs.getString("seed", "") ?: ""
            "reset" -> {
                stopTunnel()
                prefs.edit().clear().apply()
                space?.api?.setByJwt("")
                "{}"
            }
            "quota" -> suspendCancellableCoroutine { cont ->
                api.subscriptionBalance { result, err ->
                    when {
                        err != null -> if (cont.isActive) cont.resumeWithException(err)
                        result == null -> if (cont.isActive) cont.resumeWithException(IllegalStateException("سهمیه برنگشت"))
                        else -> if (cont.isActive) cont.resume(JSONObject().apply {
                            put("startBytes", result.startBalanceByteCount)
                            put("balanceBytes", result.balanceByteCount)
                            put("openBytes", result.openTransferByteCount)
                            put("guest", result.guest)
                        }.toString())
                    }
                }
            }
            "locations" -> suspendCancellableCoroutine { cont ->
                // Server removed /network/find-locations (commit 978e15eb);
                // use FindProviders2 with a best-available spec and build
                // the location list from the returned providers.
                val specs = ProviderSpecList()
                specs.add(ProviderSpec().apply { bestAvailable = true })
                val args = FindProviders2Args().apply {
                    this.specs = specs
                    count = 64L
                }
                val started = System.currentTimeMillis()
                api.findProviders2(args) { result, err ->
                    when {
                        err != null -> if (cont.isActive) cont.resumeWithException(err)
                        result == null -> if (cont.isActive) cont.resumeWithException(IllegalStateException("لیست سرورها برنگشت"))
                        else -> {
                            val arr = JSONArray()
                            val seen = HashSet<String>()
                            val list = result.providerStats
                            val counts = HashMap<String, Int>()
                            val order = ArrayList<JSONObject>()
                            if (list != null) for (i in 0 until list.len()) {
                                val loc = list.get(i.toLong())?.location ?: continue
                                val id = loc.cityLocationId?.idStr ?: loc.countryLocationId?.idStr ?: ""
                                val key = id + "|" + (loc.city ?: "") + "|" + (loc.countryCode ?: "")
                                counts[key] = (counts[key] ?: 0) + 1
                                if (!seen.add(key)) continue
                                order.add(JSONObject().apply {
                                    put("id", id)
                                    put("name", loc.city ?: loc.country ?: "")
                                    put("city", loc.city ?: "")
                                    put("country", loc.country ?: "")
                                    put("countryCode", loc.countryCode ?: "")
                                    put("type", if (loc.city.isNullOrBlank()) "country" else "city")
                                    put("_key", key)
                                })
                            }
                            for (o in order) {
                                o.put("providers", counts[o.optString("_key")] ?: 1)
                                o.remove("_key")
                                arr.put(o)
                            }
                            if (cont.isActive) cont.resume(JSONObject().apply {
                                put("locations", arr)
                                put("apiMs", System.currentTimeMillis() - started)
                            }.toString())
                        }
                    }
                }
            }
            "settings" -> JSONObject().apply {
                put("allowDirect", prefs.getBoolean("allowDirect", false))
                put("postQuantum", prefs.getBoolean("postQuantum", true))
                put("residentialOnly", prefs.getBoolean("residentialOnly", false))
                put("uniqueIp", prefs.getBoolean("uniqueIp", false))
                put("strictLocation", prefs.getBoolean("strictLocation", false))
            }.toString()
            "setSetting" -> {
                val (k, v) = arg.split("=", limit = 2)
                prefs.edit().putBoolean(k, v == "true").apply()
                applyProfile(context)
                "{}"
            }
            else -> error("unknown urnetwork action")
        }
    }

    private fun profile(context: Context): PerformanceProfile {
        val prefs = prefs(context)
        return PerformanceProfile().apply {
            allowDirect = prefs?.getBoolean("allowDirect", false) ?: false
            postQuantumEncryption = prefs?.getBoolean("postQuantum", true) ?: true
            residentialOnly = prefs?.getBoolean("residentialOnly", false) ?: false
            uniqueIp = prefs?.getBoolean("uniqueIp", false) ?: false
            strictLocation = prefs?.getBoolean("strictLocation", false) ?: false
        }
    }

    private fun applyProfile(context: Context, target: DeviceLocal? = device) {
        runCatching { target?.setPerformanceProfile(profile(context)) }
    }

    /**
     * Called in the :urnetwork process with a Binder-duplicated TUN
     * descriptor. This controller takes ownership of [descriptor]:
     * detachFd() is called exactly once, IoLoop owns the raw fd after
     * creation, and every failure after detach closes that raw fd
     * exactly once. The caller's original descriptor is separate.
     */
    fun startTunnel(context: Context, descriptor: ParcelFileDescriptor, locationId: String) {
        synchronized(lock) {
            val prefs = prefs(context) ?: error("ذخیره امن در دسترس نیست")
            val jwt = prefs.getString("jwt", null)?.takeIf { it.isNotBlank() }
                ?: error("اول در صفحه URnetwork حساب بساز")
            val space = networkSpace(context)
            space.api.setByJwt(jwt)
            // DeviceLocal needs a client JWT (client_id claim); the
            // stored guest JWT is a network JWT. Exchange it first.
            val clientJwt = prefs.getString("clientJwt", null)?.takeIf { it.isNotBlank() } ?: run {
                val res = space.api.authNetworkClientSync(AuthNetworkClientArgs().apply {
                    deviceDescription = "Roya VPN"
                    deviceSpec = Build.MODEL ?: "Android"
                })
                val cj = res?.byClientJwt?.takeIf { it.isNotBlank() }
                    ?: error("URnetwork client token برنگشت: " + (res?.error?.message ?: "unknown"))
                prefs.edit().putString("clientJwt", cj).apply()
                cj
            }
            stopTunnelLocked()
            var instanceId = prefs.getString("instanceId", null)
            if (instanceId.isNullOrBlank()) {
                instanceId = Sdk.newId().idStr
                prefs.edit().putString("instanceId", instanceId).apply()
            }
            var dev: DeviceLocal? = null
            var rawFd = -1
            var loop: IoLoop? = null
            try {
                dev = Sdk.newDeviceLocalWithMemoryTarget(
                    space, clientJwt, "Roya VPN", Build.MODEL ?: "Android",
                    "2.5.13.42", Id().apply { idStr = instanceId },
                    false, null, 64L * 1024 * 1024,
                )
                dev.setRouteLocal(false) // kill switch: stop rather than leak
                LogBus.append("ROYA-LOG URnetwork: device created, clientId=" + runCatching { dev.clientId?.idStr }.getOrNull())
                dev.addConnectChangeListener { c -> LogBus.append("ROYA-LOG URnetwork: connectChanged=" + c) }
                dev.addTunnelChangeListener { t -> LogBus.append("ROYA-LOG URnetwork: tunnelChanged=" + t) }
                dev.addOfflineChangeListener { off, _ -> LogBus.append("ROYA-LOG URnetwork: offlineChanged=" + off) }
                applyProfile(context, dev)
                val location = ConnectLocation().apply {
                    connectLocationId = ConnectLocationId().apply {
                        if (locationId.isBlank() || locationId == "best") bestAvailable = true
                        else this.locationId = Id().apply { idStr = locationId }
                    }
                }
                dev.setConnectLocation(location)
                rawFd = descriptor.detachFd()
                check(rawFd >= 0) { "TUN fd جدا نشد" }
                loop = Sdk.newIoLoop(dev, rawFd) { }
                // IoLoop owns rawFd from here; do not close it ourselves.
                rawFd = -1
                device = dev
                ioLoop = loop
            } catch (t: Throwable) {
                runCatching { loop?.close() }
                if (rawFd >= 0) {
                    runCatching { ParcelFileDescriptor.adoptFd(rawFd).close() }
                }
                runCatching { dev?.close() }
                if (device === dev) device = null
                if (ioLoop === loop) ioLoop = null
                throw t
            }
            LogBus.append("ROYA-LOG URnetwork: tunnel started location=${if (locationId.isBlank()) "best" else "selected"}")
        }
    }

    fun stopTunnel() {
        synchronized(lock) { stopTunnelLocked() }
    }

    private fun stopTunnelLocked() {
        val loop = ioLoop
        val dev = device
        ioLoop = null
        device = null
        // IoLoop.close() closes the detached TUN fd it owns. DeviceLocal
        // is disposed only after the loop, and each exactly once because
        // the fields are cleared before either close runs.
        runCatching { loop?.close() }
        runCatching { dev?.close() }
    }
}
