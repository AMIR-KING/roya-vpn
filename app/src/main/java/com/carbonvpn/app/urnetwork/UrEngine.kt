package com.carbonvpn.app.urnetwork

import android.content.Context
import com.carbonvpn.app.core.BundledCores
import com.carbonvpn.app.core.GoSeqLoader
import com.carbonvpn.app.core.LogBus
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
object UrEngine {
    private const val TAG = "Roya/URnetwork"

    private val lock = Any()
    @Volatile private var nativeLoaded = false
    @Volatile private var manager: NetworkSpaceManager? = null
    @Volatile private var space: NetworkSpace? = null
    @Volatile private var device: DeviceLocal? = null
    @Volatile private var ioLoop: IoLoop? = null
    private val connectUp = java.util.concurrent.atomic.AtomicBoolean(false)
    private val tunnelUp = java.util.concurrent.atomic.AtomicBoolean(false)
    private val offline = java.util.concurrent.atomic.AtomicBoolean(false)
    private val remoteIngressBytes = java.util.concurrent.atomic.AtomicLong(0)
    private val remoteEgressBytes = java.util.concurrent.atomic.AtomicLong(0)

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
            val library = BundledCores.file(context, "liburnetwork.so") ?: java.io.File(context.applicationContext.applicationInfo.nativeLibraryDir, "liburnetwork.so")
            check(library.isFile) { BundledCores.missingMessage("liburnetwork.so") }
            Log.d(TAG, "loading liburnetwork.so")
            BundledCores.loadLibrary(context, "urnetwork")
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
            // The SDK refreshes the network JWT in the background; the
            // refreshed value must replace the stored one or the next
            // start reuses an expired token and every call is 401.
            runCatching {
                created.api.addJwtRefreshListener { refreshed ->
                    if (!refreshed.isNullOrBlank()) {
                        prefs(appContext)?.edit()?.putString("jwt", refreshed)?.apply()
                        Log.d(TAG, "jwt refreshed by SDK and stored")
                    }
                }
            }.onFailure { Log.d(TAG, "jwt refresh listener failed: ${it.javaClass.simpleName}") }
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

    private fun isUnauthorized(t: Throwable): Boolean {
        val m = t.message.orEmpty()
        return m.contains("401") || m.contains("Unauthorized", ignoreCase = true)
    }

    /**
     * Refresh the network JWT through the official SDK (vc95). The old
     * code stored the guest JWT once and reused it forever, so once it
     * expired every quota/locations/connect call failed with
     * "401 Unauthorized" and nothing ever refreshed it. On failure the
     * account and recovery phrase are kept untouched and the user is
     * asked to sign in again.
     */
    private fun refreshJwt(context: Context) {
        val prefs = prefs(context) ?: error("ذخیره امن روی این گوشی در دسترس نیست")
        val api = networkSpace(context).api
        Log.d(TAG, "refreshing jwt via SDK")
        val result = runCatching { api.refreshJwtSync() }
            .getOrElse {
                Log.d(TAG, "jwt refresh threw ${it.javaClass.simpleName}: ${it.message}")
                error("نشست URnetwork تمام شده؛ دوباره وارد شو (حساب و عبارت بازیابی پاک نشده‌اند)")
            }
        val fresh = result?.byJwt?.takeIf { it.isNotBlank() }
        if (fresh == null) {
            Log.d(TAG, "jwt refresh rejected: ${result?.error?.message}")
            error("نشست URnetwork تمام شده؛ دوباره وارد شو (حساب و عبارت بازیابی پاک نشده‌اند)")
        }
        prefs.edit().putString("jwt", fresh).remove("clientJwt").apply()
        api.setByJwt(fresh)
        Log.d(TAG, "jwt refreshed and stored")
    }

    /** Run [block]; on 401 refresh the token once and retry exactly once. */
    private suspend fun <T> withAuthRetry(context: Context, stage: String, block: suspend () -> T): T {
        return try {
            block()
        } catch (t: Throwable) {
            if (!isUnauthorized(t)) throw t
            Log.d(TAG, "$stage got 401; refreshing token and retrying once")
            refreshJwt(context)
            try {
                block()
            } catch (retry: Throwable) {
                if (isUnauthorized(retry)) {
                    error("نشست URnetwork تمام شده؛ دوباره وارد شو (حساب و عبارت بازیابی پاک نشده‌اند)")
                }
                throw retry
            }
        }
    }

    private fun persianUrError(e: Throwable): Throwable {
        val m = e.message.orEmpty()
        return when {
            m.contains("429") || m.contains("too many", true) || m.contains("rate", true) ->
                IllegalStateException("URnetwork موقتاً ساخت حساب را محدود کرده (429)؛ حسابت پاک نشده، چند دقیقه دیگر دوباره تلاش کن")
            m.contains("ECONNREFUSED") || m.contains("Connection refused") ->
                IllegalStateException("اتصال به URnetwork رد شد؛ اینترنت یا VPN گوشی را چک کن")
            else -> e
        }
    }

    /** Instant guest via official REST when the SDK path fails:
     *  POST https://api.bringyour.com/auth/network-create
     *  {terms:true, time_zone, locales}. Seedphrase returned once,
     *  stored encrypted by caller, never logged. */
    private fun restCreateGuest(name: String): Pair<String, String> {
        val body = JSONObject()
            .put("terms", true)
            .put("time_zone", java.util.TimeZone.getDefault().id)
            .put("locales", JSONArray().put(java.util.Locale.getDefault().toLanguageTag()))
            .put("network_name", name)
            .put("user_name", name)
            .put("guest_mode", true)
        val conn = java.net.URL("https://api.bringyour.com/auth/network-create")
            .openConnection() as java.net.HttpURLConnection
        conn.requestMethod = "POST"
        conn.connectTimeout = 10000; conn.readTimeout = 20000
        conn.setRequestProperty("Content-Type", "application/json")
        conn.doOutput = true
        conn.outputStream.use { it.write(body.toString().encodeToByteArray()) }
        val code = conn.responseCode
        if (code == 429) throw IllegalStateException(
            "URnetwork موقتاً ساخت حساب را محدود کرده (429)؛ حسابت پاک نشده، چند دقیقه دیگر دوباره تلاش کن")
        val text = (if (code in 200..299) conn.inputStream else conn.errorStream)
            ?.readBytes()?.decodeToString().orEmpty()
        if (code !in 200..299) throw IllegalStateException("ساخت حساب URnetwork ناموفق بود (HTTP $code)")
        val o = JSONObject(text)
        val network = o.optJSONObject("network")
        val jwt = network?.optString("by_jwt").orEmpty()
            .ifBlank { network?.optString("byJwt").orEmpty() }
            .ifBlank { o.optString("by_jwt") }
        val seed = o.optString("seedphrase").ifBlank { o.optString("seed_phrase") }
        if (jwt.isBlank()) throw IllegalStateException("توکن حساب URnetwork برنگشت؛ دوباره تلاش کن")
        return jwt to seed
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
                put("personal", prefs.getBoolean("personal", false))
                put("hasGuest", !prefs.getString("guestJwt", null).isNullOrBlank())
                put("sdkVersion", "v2026.12.30")
            }.toString()
            "create" -> try { suspendCancellableCoroutine { cont ->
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
            } } catch (e: Throwable) {
                // SDK path failed: official REST instant-guest fallback.
                // 429 keeps any existing account untouched.
                if (!prefs.getString("jwt", null).isNullOrBlank()) throw persianUrError(e)
                val name = randomName()
                val (jwt, seed) = try { restCreateGuest(name) }
                    catch (re: Throwable) { throw persianUrError(re) }
                prefs.edit().putString("jwt", jwt).putString("account", name)
                    .putString("seed", seed).apply()
                runCatching { api.setByJwt(jwt) }
                JSONObject().put("account", name).toString()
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
            "login" -> {
                // vc98 personal account login via official SDK
                // authLoginWithPassword (userAuth + password + optional
                // OTP). Password is transient: never stored or logged.
                // Guest jwt/seed/account are backed up first and restored
                // on logout; quota/locations caches clear on switch.
                val req = JSONObject(arg)
                val userAuth = req.optString("userAuth").trim()
                val password = req.optString("password")
                val otp = req.optString("otp").trim()
                require(userAuth.isNotBlank() && password.isNotBlank()) { "ایمیل/نام کاربری و رمز را وارد کن" }
                suspendCancellableCoroutine { cont ->
                    fun finish(jwt: String, account: String) {
                        val e = prefs.edit()
                        if (!prefs.getBoolean("personal", false)) {
                            prefs.getString("jwt", null)?.takeIf { it.isNotBlank() }?.let {
                                e.putString("guestJwt", it)
                                    .putString("guestAccount", prefs.getString("account", "") ?: "")
                                    .putString("guestSeed", prefs.getString("seed", "") ?: "")
                            }
                        }
                        e.putString("jwt", jwt)
                            .putString("account", account)
                            .putBoolean("personal", true)
                            .remove("clientJwt").remove("lastQuota").remove("lastLocations")
                            .apply()
                        api.setByJwt(jwt)
                        if (cont.isActive) cont.resume(
                            JSONObject().put("account", account).toString())
                    }
                    if (otp.isNotBlank()) {
                        // SDK: verifyOtpNumeric is a Boolean flag on the
                        // password login; the OTP code itself goes through
                        // authVerify(userAuth, verifyCode).
                        val args = com.bringyour.sdk.AuthVerifyArgs().apply {
                            this.userAuth = userAuth
                            verifyCode = otp
                        }
                        api.authVerify(args) { result, err ->
                            val jwt = runCatching { result?.network?.byJwt }.getOrNull()
                            when {
                                err != null -> if (cont.isActive) cont.resumeWithException(err)
                                jwt.isNullOrBlank() -> if (cont.isActive) cont.resumeWithException(
                                    IllegalStateException(result?.error?.message ?: "کد تأیید پذیرفته نشد"))
                                else -> finish(jwt, userAuth)
                            }
                        }
                    } else {
                        val args = com.bringyour.sdk.AuthLoginWithPasswordArgs().apply {
                            this.userAuth = userAuth
                            this.password = password
                            verifyOtpNumeric = true
                        }
                        api.authLoginWithPassword(args) { result, err ->
                            val jwt = runCatching { result?.network?.byJwt }.getOrNull()
                            when {
                                err != null -> if (cont.isActive) cont.resumeWithException(err)
                                result?.verificationRequired != null -> if (cont.isActive)
                                    cont.resumeWithException(IllegalStateException(
                                        "کد تأیید (OTP) لازم است؛ کد را وارد کن و دوباره بزن"))
                                jwt.isNullOrBlank() -> if (cont.isActive) cont.resumeWithException(
                                    IllegalStateException(result?.error?.message ?: "ورود پذیرفته نشد"))
                                else -> finish(jwt, result.network.networkName ?: userAuth)
                            }
                        }
                    }
                }
            }
            "logout" -> {
                stopTunnel()
                val guestJwt = prefs.getString("guestJwt", null)?.takeIf { it.isNotBlank() }
                val e = prefs.edit().remove("clientJwt").remove("lastQuota").remove("lastLocations")
                    .putBoolean("personal", false)
                if (guestJwt != null) {
                    e.putString("jwt", guestJwt)
                        .putString("account", prefs.getString("guestAccount", "") ?: "")
                        .putString("seed", prefs.getString("guestSeed", "") ?: "")
                    api.setByJwt(guestJwt)
                } else {
                    e.remove("jwt").remove("account")
                    space?.api?.setByJwt("")
                }
                e.apply()
                "{}"
            }
            "reveal" -> prefs.getString("seed", "") ?: ""
            "reset" -> {
                stopTunnel()
                prefs.edit().clear().apply()
                space?.api?.setByJwt("")
                "{}"
            }
            "quota" -> try { withAuthRetry(context, "quota") { suspendCancellableCoroutine { cont ->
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
            } }.also { prefs.edit().putString("lastQuota", it).apply() }
            } catch (t: Throwable) {
                // vc98: transient error must not blank quota; serve last healthy.
                prefs.getString("lastQuota", null)?.takeIf { it.isNotBlank() } ?: throw t
            }
            "locations" -> try { withAuthRetry(context, "locations") { suspendCancellableCoroutine { cont ->
                // Server removed /network/find-locations (commit 978e15eb);
                // use FindProviders2 with a best-available spec and build
                // the location list from the returned providers.
                val specs = ProviderSpecList()
                specs.add(ProviderSpec().apply { bestAvailable = true })
                val args = FindProviders2Args().apply {
                    this.specs = specs
                    count = 256L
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
            } }.also {
                // vc98: cache last healthy (non-empty) server list only.
                if (JSONObject(it).optJSONArray("locations")?.length()?.let { n -> n > 0 } == true) {
                    prefs.edit().putString("lastLocations", it).apply()
                }
            }
            } catch (t: Throwable) {
                prefs.getString("lastLocations", null)?.takeIf { it.isNotBlank() } ?: throw t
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
    /**
     * vc98: stable device identity pair (clientId + instanceId), created
     * ONCE in encrypted prefs and reused across startup/process. The old
     * code exchanged a fresh client JWT every start WITHOUT clientId, so
     * the server minted a new client each time while the persisted
     * instanceId belonged to the previous client; SDK startup then failed
     * with "client startup changed the established instance identity".
     * An old pair with instanceId but no clientId is corrupt: regenerate
     * BOTH once (guest jwt/seed/account preserved).
     */
    private fun identityPair(prefs: android.content.SharedPreferences): Pair<String, String> {
        var clientId = prefs.getString("clientId", null)?.takeIf { it.isNotBlank() }
        var instanceId = prefs.getString("instanceId", null)?.takeIf { it.isNotBlank() }
        if (clientId == null || instanceId == null) {
            clientId = Sdk.newId().idStr
            instanceId = Sdk.newId().idStr
            prefs.edit().putString("clientId", clientId)
                .putString("instanceId", instanceId).remove("clientJwt").commit()
            Log.d(TAG, "device identity pair created once and persisted")
        }
        return clientId to instanceId
    }

    fun startTunnel(context: Context, descriptor: ParcelFileDescriptor, locationId: String) {
        synchronized(lock) {
            val prefs = prefs(context) ?: error("ذخیره امن در دسترس نیست")
            val jwt = prefs.getString("jwt", null)?.takeIf { it.isNotBlank() }
                ?: error("اول در صفحه URnetwork حساب بساز")
            val space = networkSpace(context)
            space.api.setByJwt(jwt)
            // DeviceLocal needs a client JWT (client_id claim); the
            // stored guest JWT is a network JWT. Exchange it fresh on
            // every start: the old code cached the client JWT forever,
            // so an expired one was reused until the engine died.
            // A 401 here refreshes the network JWT once and retries once.
            var (clientId, instanceId) = identityPair(prefs)
            fun exchangeClientJwt(withId: Boolean): String {
                val res = space.api.authNetworkClientSync(AuthNetworkClientArgs().apply {
                    if (withId) this.clientId = Id().apply { idStr = clientId }
                    deviceDescription = "Roya VPN"
                    deviceSpec = Build.MODEL ?: "Android"
                })
                return res?.byClientJwt?.takeIf { it.isNotBlank() }
                    ?: error("URnetwork client token برنگشت: " + (res?.error?.message ?: "unknown"))
            }
            fun clientIdFromJwt(jwt: String): String? = runCatching {
                val payload = jwt.split(".").getOrNull(1) ?: return null
                val json = org.json.JSONObject(
                    String(android.util.Base64.decode(payload, android.util.Base64.URL_SAFE or android.util.Base64.NO_WRAP)),
                )
                json.optString("client_id").takeIf { it.isNotBlank() }
                    ?: json.optString("clientId").takeIf { it.isNotBlank() }
            }.getOrNull()
            fun exchangeOrReregister(): String {
                return try {
                    exchangeClientJwt(true)
                } catch (t: Throwable) {
                    // vc102: locally invented clientId was never registered
                    // server-side ("Client does not exist"). Re-register
                    // once WITHOUT clientId; server mints the real client,
                    // persist its id from the client JWT claim. Guest/
                    // personal account, quota and seed stay untouched.
                    if (t.message.orEmpty().contains("Client does not exist", true)) {
                        Log.d(TAG, "client not registered; re-registering once")
                        val fresh = exchangeClientJwt(false)
                        clientIdFromJwt(fresh)?.let { realId ->
                            clientId = realId
                            instanceId = Sdk.newId().idStr
                            prefs.edit().putString("clientId", clientId)
                                .putString("instanceId", instanceId).commit()
                            Log.d(TAG, "client re-registered and identity persisted")
                        }
                        fresh
                    } else throw t
                }
            }
            val clientJwt = try {
                exchangeOrReregister()
            } catch (t: Throwable) {
                if (!isUnauthorized(t)) throw t
                Log.d(TAG, "client token exchange got 401; refreshing and retrying once")
                refreshJwt(context)
                try {
                    exchangeOrReregister()
                } catch (retry: Throwable) {
                    if (isUnauthorized(retry)) {
                        error("نشست URnetwork تمام شده؛ دوباره وارد شو (حساب و عبارت بازیابی پاک نشده‌اند)")
                    }
                    throw retry
                }
            }
            prefs.edit().putString("clientJwt", clientJwt).apply()
            stopTunnelLocked()
            connectUp.set(false); tunnelUp.set(false); offline.set(false)
            remoteIngressBytes.set(0); remoteEgressBytes.set(0)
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
                LogBus.append("ROYA-LOG URnetwork: device created")
                dev.addConnectChangeListener { c ->
                    connectUp.set(c)
                    LogBus.append("ROYA-LOG URnetwork: connectChanged=" + c)
                }
                dev.addTunnelChangeListener { t ->
                    tunnelUp.set(t)
                    LogBus.append("ROYA-LOG URnetwork: tunnelChanged=" + t)
                }
                dev.addOfflineChangeListener { off, _ ->
                    offline.set(off)
                    LogBus.append("ROYA-LOG URnetwork: offlineChanged=" + off)
                }
                runCatching {
                    dev.addPacketStatsChangeListener { stats ->
                        val ingress = runCatching { stats.remoteIngressByteCount }.getOrDefault(0L)
                        val egress = runCatching { stats.remoteEgressByteCount }.getOrDefault(0L)
                        remoteIngressBytes.set(ingress)
                        remoteEgressBytes.set(egress)
                    }
                }.onFailure {
                    LogBus.append("E/roya URnetwork: packet stats listener failed: ${it.javaClass.simpleName}: ${it.message}")
                }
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
            // «Connected» only after the SDK itself reports connect +
            // tunnel up and real remote-ingress bytes. Before this the
            // tunnel was declared connected the instant IoLoop existed,
            // then the stats loop killed it seconds later as
            // "engine did not respond" with zero traffic.
            val deadline = System.currentTimeMillis() + 45_000
            while (System.currentTimeMillis() < deadline) {
                if (connectUp.get() && tunnelUp.get() && remoteIngressBytes.get() > 0) break
                Thread.sleep(250)
            }
            LogBus.append(
                "ROYA-LOG URnetwork: proof connect=${connectUp.get()} tunnel=${tunnelUp.get()} " +
                    "offline=${offline.get()} remoteIngress=${remoteIngressBytes.get()}B remoteEgress=${remoteEgressBytes.get()}B",
            )
            if (!(connectUp.get() && tunnelUp.get() && remoteIngressBytes.get() > 0)) {
                stopTunnelLocked()
                error("URnetwork وصل نشد؛ داده‌ای از تونل رد نشد. سرور یا شبکه دیگری را امتحان کن")
            }
            LogBus.append("ROYA-LOG URnetwork: tunnel proven location=${if (locationId.isBlank()) "best" else "selected"}")
        }
    }

    fun stopTunnel() {
        synchronized(lock) { stopTunnelLocked() }
    }

    private fun stopTunnelLocked() {
        if (ioLoop != null || device != null) {
            LogBus.append(
                "ROYA-LOG URnetwork: stopping tunnel connect=${connectUp.get()} tunnel=${tunnelUp.get()} " +
                    "offline=${offline.get()} remoteIngress=${remoteIngressBytes.get()}B",
            )
        }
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
