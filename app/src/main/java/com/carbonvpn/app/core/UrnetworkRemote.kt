package com.carbonvpn.app.core

import android.app.Service
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Binder
import android.os.IBinder
import android.os.Parcel
import android.os.ParcelFileDescriptor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * URnetwork SDK isolation (vc71).
 *
 * Root cause of the page crash: URnetwork and zedcore/libbox are both
 * gomobile libraries. They ship the identical Java `go.Seq` bridge and
 * both native libraries export `Java_go_Seq_*`. The old code stripped
 * URnetwork's `go/` classes and loaded `liburnetwork.so` in the main
 * process; if libbox had already loaded `libgojni.so`, URnetwork
 * refnums were handed to the wrong Go runtime and the process could
 * die natively while the page was opening.
 *
 * The SDK now runs only in the dedicated `:urnetwork` process. That
 * process loads `liburnetwork.so` before touching `Sdk`/`go.Seq` and
 * never uses libbox, so the gomobile bridge binds to URnetwork. The
 * main process talks to it over Binder; a native SDK failure can kill
 * only the isolated process and is reported as a normal page error.
 */
class UrnetworkService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val binder = object : Binder() {
        override fun onTransact(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean {
            return when (code) {
                UrnetworkRemote.TRANSACTION_HANDLE -> {
                    data.enforceInterface(UrnetworkRemote.DESCRIPTOR)
                    val action = data.readString().orEmpty()
                    val arg = data.readString().orEmpty()
                    val result = runCatching {
                        runBlocking { UrnetworkController.handle(applicationContext, action, arg) }
                    }
                    reply?.writeNoException()
                    reply?.writeString(result.getOrNull())
                    reply?.writeString(result.exceptionOrNull()?.message ?: result.exceptionOrNull()?.javaClass?.simpleName)
                    true
                }
                UrnetworkRemote.TRANSACTION_START_TUNNEL -> {
                    data.enforceInterface(UrnetworkRemote.DESCRIPTOR)
                    val locationId = data.readString().orEmpty()
                    val descriptor = ParcelFileDescriptor.CREATOR.createFromParcel(data)
                    val result = runCatching {
                        // Ownership of this Binder-duplicated descriptor moves
                        // to UrnetworkController/IoLoop. The caller keeps and
                        // closes only its own original descriptor.
                        UrnetworkController.startTunnel(applicationContext, descriptor, locationId)
                    }
                    if (result.isFailure) {
                        // If startTunnel failed before detach, this closes the
                        // duplicate. If it detached and then failed, the
                        // controller has already closed the raw fd exactly
                        // once and this ParcelFileDescriptor is detached, so
                        // close() is a no-op rather than a double close.
                        runCatching { descriptor.close() }
                    }
                    reply?.writeNoException()
                    reply?.writeString(result.exceptionOrNull()?.message ?: result.exceptionOrNull()?.javaClass?.simpleName)
                    true
                }
                UrnetworkRemote.TRANSACTION_STOP_TUNNEL -> {
                    data.enforceInterface(UrnetworkRemote.DESCRIPTOR)
                    runCatching { UrnetworkController.stopTunnel() }
                    reply?.writeNoException()
                    true
                }
                else -> super.onTransact(code, data, reply, flags)
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onDestroy() {
        scope.launch { runCatching { UrnetworkController.stopTunnel() } }
        super.onDestroy()
    }
}

object UrnetworkRemote {
    const val DESCRIPTOR = "com.carbonvpn.app.core.UrnetworkRemote"
    const val TRANSACTION_HANDLE = IBinder.FIRST_CALL_TRANSACTION
    const val TRANSACTION_START_TUNNEL = IBinder.FIRST_CALL_TRANSACTION + 1
    const val TRANSACTION_STOP_TUNNEL = IBinder.FIRST_CALL_TRANSACTION + 2

    @Volatile private var binder: IBinder? = null
    @Volatile private var connection: ServiceConnection? = null
    private val lock = Any()

    private suspend fun bind(context: Context): IBinder {
        binder?.takeIf { it.isBinderAlive }?.let { return it }
        return withTimeout(15_000) {
            suspendCancellableCoroutine { cont ->
                val appContext = context.applicationContext
                val conn = object : ServiceConnection {
                    override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                        if (service == null) {
                            if (cont.isActive) cont.resumeWithException(
                                IllegalStateException("سرویس URnetwork وصل نشد"),
                            )
                            return
                        }
                        synchronized(lock) {
                            binder = service
                            connection = this
                        }
                        service.linkToDeath({
                            // The isolated SDK process died: native crash
                            // or the system killed it. Log it as such
                            // instead of a generic "engine closed".
                            LogBus.append("E/roya URnetwork: SDK process died (native crash or killed by system)")
                            synchronized(lock) {
                                if (binder === service) binder = null
                            }
                        }, 0)
                        if (cont.isActive) cont.resume(service)
                    }

                    override fun onServiceDisconnected(name: ComponentName?) {
                        LogBus.append("E/roya URnetwork: SDK service disconnected (process died or was killed)")
                        synchronized(lock) { binder = null }
                    }

                    override fun onBindingDied(name: ComponentName?) {
                        synchronized(lock) { binder = null }
                        runCatching { appContext.unbindService(this) }
                    }

                    override fun onNullBinding(name: ComponentName?) {
                        if (cont.isActive) cont.resumeWithException(
                            IllegalStateException("سرویس URnetwork پاسخ نداد"),
                        )
                    }
                }
                val intent = Intent(appContext, UrnetworkService::class.java)
                val ok = runCatching {
                    appContext.bindService(intent, conn, Context.BIND_AUTO_CREATE)
                }.getOrDefault(false)
                if (!ok && cont.isActive) {
                    cont.resumeWithException(IllegalStateException("سرویس URnetwork شروع نشد"))
                }
                cont.invokeOnCancellation {
                    runCatching { appContext.unbindService(conn) }
                }
            }
        }
    }

    private fun transact(
        remote: IBinder,
        code: Int,
        write: (Parcel) -> Unit,
        read: (Parcel) -> String?,
    ): String? {
        val data = Parcel.obtain()
        val reply = Parcel.obtain()
        try {
            data.writeInterfaceToken(DESCRIPTOR)
            write(data)
            if (!remote.transact(code, data, reply, 0)) {
                error("سرویس URnetwork پاسخ نداد")
            }
            reply.readException()
            return read(reply)
        } finally {
            data.recycle()
            reply.recycle()
        }
    }

    suspend fun handle(context: Context, action: String, arg: String): String {
        var last: Throwable? = null
        repeat(3) { attempt ->
            try { return handleOnce(context, action, arg) } catch (t: Throwable) {
                last = t
                if (t !is android.os.DeadObjectException && t !is android.os.RemoteException) throw t
                synchronized(lock) { binder = null }
                kotlinx.coroutines.delay(400L * (attempt + 1))
            }
        }
        throw IllegalStateException("سرویس URnetwork قطع شد؛ دوباره تلاش کن", last)
    }

    private suspend fun handleOnce(context: Context, action: String, arg: String): String {
        val remote = bind(context)
        return withTimeout(45_000) {
            kotlinx.coroutines.withContext(Dispatchers.IO) {
                var value: String? = null
                val error = transact(
                    remote,
                    TRANSACTION_HANDLE,
                    write = { parcel ->
                        parcel.writeString(action)
                        parcel.writeString(arg)
                    },
                    read = { parcel ->
                        value = parcel.readString()
                        parcel.readString()
                    },
                )
                if (!error.isNullOrBlank()) error(error)
                value ?: error("پاسخ URnetwork خالی بود")
            }
        }
    }

    suspend fun startTunnel(context: Context, descriptor: ParcelFileDescriptor, locationId: String) {
        val remote = bind(context)
        withTimeout(60_000) {
            kotlinx.coroutines.withContext(Dispatchers.IO) {
                val error = transact(
                    remote,
                    TRANSACTION_START_TUNNEL,
                    write = { parcel ->
                        parcel.writeString(locationId)
                        descriptor.writeToParcel(parcel, 0)
                    },
                    read = { parcel -> parcel.readString() },
                )
                if (!error.isNullOrBlank()) error(error)
            }
        }
    }

    /** True while the isolated URnetwork SDK process is alive. */
    fun isAlive(): Boolean = binder?.isBinderAlive == true

    fun stopTunnel(context: Context) {
        val remote = binder ?: return
        runCatching {
            transact(remote, TRANSACTION_STOP_TUNNEL, write = {}, read = { null })
        }.onFailure {
            synchronized(lock) { binder = null }
        }
    }
}
