package com.carbonvpn.app.core

import android.content.Context
import android.os.Build
import android.os.ParcelFileDescriptor
import com.bringyour.sdk.ConnectLocation
import com.bringyour.sdk.ConnectLocationId
import com.bringyour.sdk.DeviceLocal
import com.bringyour.sdk.FindLocationsArgs
import com.bringyour.sdk.Id
import com.bringyour.sdk.IoLoop
import com.bringyour.sdk.NetworkCreateArgs
import com.bringyour.sdk.NetworkSpace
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

    private fun networkSpace(context: Context): NetworkSpace {
        space?.let { return it }
        val dir = java.io.File(context.filesDir, "urnetwork").apply { mkdirs() }
        val manager = Sdk.newNetworkSpaceManager(dir.absolutePath)
        val key = Sdk.newNetworkSpaceKey("ur.network", "main")
        val created = manager.updateNetworkSpace(key) { it.migrationHostName = "bringyour.com" }
        prefs(context)?.getString("jwt", null)?.let { created.api.setByJwt(it) }
        space = created
        return created
    }

    private fun randomName(): String {
        val a = listOf("captain", "silver", "quiet", "rapid", "amber", "cosmic", "velvet", "solar")
        val b = listOf("radio", "falcon", "harbor", "comet", "willow", "orbit", "ember", "signal")
        return "${a.random()}-${b.random()}-${Random.nextInt(10, 99)}"
    }

    suspend fun handle(context: Context, action: String, arg: String): String {
        val prefs = prefs(context) ?: error("ذخیره امن روی این گوشی در دسترس نیست")
        val api = networkSpace(context).api
        return when (action) {
            "state" -> JSONObject().apply {
                put("account", prefs.getString("account", "") ?: "")
                put("hasAccount", !prefs.getString("jwt", null).isNullOrBlank())
                put("sdkVersion", runCatching { Sdk.getVersion() }.getOrDefault("v2026.12.30"))
            }.toString()
            "create" -> suspendCancellableCoroutine { cont ->
                val name = randomName()
                val args = NetworkCreateArgs().apply {
                    networkName = name; userName = name; terms = true; guestMode = true
                }
                api.networkCreate(args) { result, err ->
                    when {
                        err != null -> cont.resumeWithException(err)
                        result?.error != null -> cont.resumeWithException(
                            IllegalStateException(result.error.message ?: "ساخت حساب ناموفق بود"))
                        result?.network?.byJwt.isNullOrBlank() ->
                            cont.resumeWithException(IllegalStateException("توکن حساب برنگشت؛ دوباره تلاش کن"))
                        else -> {
                            prefs.edit()
                                .putString("jwt", result.network.byJwt)
                                .putString("account", result.network.networkName ?: name)
                                .putString("seed", result.seedphrase ?: "")
                                .apply()
                            api.setByJwt(result.network.byJwt)
                            cont.resume(JSONObject().put("account", result.network.networkName ?: name).toString())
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
                            err != null -> cont.resumeWithException(err)
                            jwt.isNullOrBlank() -> cont.resumeWithException(
                                IllegalStateException("ورود با عبارت بازیابی پذیرفته نشد"))
                            else -> {
                                prefs.edit().putString("jwt", jwt).putString("seed", phrase)
                                    .putString("account", result.network.networkName ?: "").apply()
                                api.setByJwt(jwt)
                                cont.resume(JSONObject().put("account", result.network.networkName ?: "").toString())
                            }
                        }
                    }
                }
            }
            "reveal" -> prefs.getString("seed", "") ?: ""
            "reset" -> {
                stopTunnel()
                prefs.edit().clear().apply()
                api.setByJwt("")
                "{}"
            }
            "quota" -> suspendCancellableCoroutine { cont ->
                api.subscriptionBalance { result, err ->
                    when {
                        err != null -> cont.resumeWithException(err)
                        result == null -> cont.resumeWithException(IllegalStateException("سهمیه برنگشت"))
                        else -> cont.resume(JSONObject().apply {
                            put("startBytes", result.startBalanceByteCount)
                            put("balanceBytes", result.balanceByteCount)
                            put("openBytes", result.openTransferByteCount)
                            put("guest", result.guest)
                        }.toString())
                    }
                }
            }
            "locations" -> suspendCancellableCoroutine { cont ->
                val args = FindLocationsArgs().apply { query = arg }
                val started = System.currentTimeMillis()
                api.findLocations(args) { result, err ->
                    when {
                        err != null -> cont.resumeWithException(err)
                        result == null -> cont.resumeWithException(IllegalStateException("لیست سرورها برنگشت"))
                        else -> {
                            val arr = JSONArray()
                            val list = result.locations
                            for (i in 0 until list.len()) {
                                val loc = list.get(i) ?: continue
                                arr.put(JSONObject().apply {
                                    put("id", loc.locationId?.idStr ?: "")
                                    put("name", loc.name ?: "")
                                    put("city", loc.city ?: "")
                                    put("country", loc.country ?: "")
                                    put("countryCode", loc.countryCode ?: "")
                                    put("type", loc.locationType ?: "")
                                    put("providers", loc.providerCount)
                                })
                            }
                            cont.resume(JSONObject().apply {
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

    private fun applyProfile(context: Context) {
        runCatching { device?.setPerformanceProfile(profile(context)) }
    }

    /** Called by CarbonVpnService with its established TUN descriptor. */
    fun startTunnel(context: Context, descriptor: ParcelFileDescriptor, locationId: String) {
        val prefs = prefs(context) ?: error("ذخیره امن در دسترس نیست")
        val jwt = prefs.getString("jwt", null)?.takeIf { it.isNotBlank() }
            ?: error("اول در صفحه URnetwork حساب بساز")
        val space = networkSpace(context)
        space.api.setByJwt(jwt)
        stopTunnel()
        var instanceId = prefs.getString("instanceId", null)
        if (instanceId.isNullOrBlank()) {
            instanceId = Sdk.newId().idStr
            prefs.edit().putString("instanceId", instanceId).apply()
        }
        val dev = Sdk.newDeviceLocalWithMemoryTarget(
            space, jwt, "Roya VPN", Build.MODEL ?: "Android",
            "2.5.13.38", Id().apply { idStr = instanceId },
            false, null, 64L * 1024 * 1024,
        )
        device = dev
        dev.setRouteLocal(false) // kill switch: stop rather than leak
        applyProfile(context)
        val location = ConnectLocation().apply {
            connectLocationId = ConnectLocationId().apply {
                if (locationId.isBlank() || locationId == "best") bestAvailable = true
                else this.locationId = Id().apply { idStr = locationId }
            }
        }
        dev.setConnectLocation(location)
        ioLoop = Sdk.newIoLoop(dev, descriptor.detachFd()) { }
        LogBus.append("I/roya URnetwork SDK tunnel started location=${if (locationId.isBlank()) "best" else "selected"}")
    }

    fun stopTunnel() {
        runCatching { ioLoop?.close() }; ioLoop = null
        runCatching { device?.close() }; device = null
    }
}
