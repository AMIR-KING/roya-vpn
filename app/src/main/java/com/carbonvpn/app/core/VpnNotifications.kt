package com.carbonvpn.app.core

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.carbonvpn.app.R
import com.carbonvpn.app.domain.model.CapsuleWhen
import com.carbonvpn.app.domain.model.NotifChip
import com.carbonvpn.app.ui.format.formatRate

/** One standard VPN notification for every engine/service. */
class VpnNotifications(private val ctx: Context) {
    enum class Stage { Preparing, Interface, Engine, Tunnel, Connected }

    sealed interface Phase {
        data class Connecting(val stage: Stage) : Phase
        data object Connected : Phase
        data class Failed(val reason: String, val retryable: Boolean = true) : Phase
    }

    fun createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            ctx.getString(R.string.notif_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = ctx.getString(R.string.notif_channel_desc)
            setShowBadge(false)
            enableVibration(false)
            setSound(null, null)
        }
        ctx.getSystemService(NotificationManager::class.java)?.apply {
            createNotificationChannel(channel)
            deleteNotificationChannel("zed_vpn")
        }
    }

    fun build(
        server: String,
        phase: Phase,
        protocolLabel: String = "",
        downBps: Long = 0,
        upBps: Long = 0,
        totalDown: Long = 0,
        totalUp: Long = 0,
        connectedAt: Long = 0,
        showSpeed: Boolean = true,
        livePromotion: Boolean = true,
        chip: NotifChip = NotifChip.Speed,
        capsuleWhen: CapsuleWhen = CapsuleWhen.Always,
        cardStyle: Boolean = false,
        stop: PendingIntent? = null,
    ): Notification {
        val title = BidiText.auto(shownServerName(ctx, server).ifBlank { ctx.getString(R.string.app_name) })
        val text = when (phase) {
            is Phase.Connecting -> ctx.getString(R.string.notif_chip_connecting) +
                protocolLabel.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()
            Phase.Connected -> {
                val speeds = if (showSpeed) speedLine(downBps, upBps) else ctx.getString(R.string.state_connected)
                speeds + protocolLabel.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()
            }
            is Phase.Failed -> phase.reason
        }
        Log.d(TAG, "notification phase=${phase.javaClass.simpleName} server=$title")
        return runCatching {
            custom(title.toString(), text, phase, downBps, upBps, totalDown, totalUp, connectedAt, stop ?: stopTunnel())
        }.getOrElse {
            // Fallback standard with same info; cause in logcat.
            Log.w(TAG, "custom notification failed, standard fallback", it)
            standard(ctx, title.toString(), text, stop ?: stopTunnel())
        }
    }

    private fun fa(s: String): String =
        if (java.util.Locale.getDefault().language == "fa") s.map { if (it.isDigit()) '۰' + (it - '0') else it }.joinToString("") else s

    private fun flagBitmap(code: String?): android.graphics.Bitmap {
        val size = 96
        val bmp = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bmp)
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        paint.color = android.graphics.Color.parseColor("#0A84FF")
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint)
        paint.color = android.graphics.Color.WHITE
        paint.textAlign = android.graphics.Paint.Align.CENTER
        paint.textSize = if (code.isNullOrBlank()) 44f else 34f
        paint.isFakeBoldText = true
        val label = code?.uppercase()?.take(2) ?: "🌐"
        canvas.drawText(label, size / 2f, size / 2f - (paint.descent() + paint.ascent()) / 2f, paint)
        return bmp
    }

    private fun custom(
        title: String, text: String, phase: Phase,
        downBps: Long, upBps: Long, totalDown: Long, totalUp: Long,
        connectedAt: Long, disconnect: PendingIntent,
    ): Notification {
        val exit = com.carbonvpn.app.data.net.NetworkInfoRepository.exitCountry()
            .takeIf { phase is Phase.Connected }
        val country = exit?.let { java.util.Locale("", it).getDisplayCountry(java.util.Locale.getDefault()) }
            ?.takeIf { it.isNotBlank() } ?: title
        val open = PendingIntent.getActivity(
            ctx, REQ_OPEN, ctx.packageManager.getLaunchIntentForPackage(ctx.packageName),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val collapsed = android.widget.RemoteViews(ctx.packageName, R.layout.notif_collapsed).apply {
            setImageViewBitmap(R.id.notif_flag, flagBitmap(exit))
            setTextViewText(R.id.notif_country, country)
            setTextViewText(R.id.notif_speeds, fa(text))
        }
        val expanded = android.widget.RemoteViews(ctx.packageName, R.layout.notif_expanded).apply {
            setImageViewBitmap(R.id.notif_flag_big, flagBitmap(exit))
            setTextViewText(R.id.notif_country_big, country)
            setTextViewText(R.id.notif_server, title)
            if (connectedAt > 0) {
                setChronometer(R.id.notif_chrono, connectedAt, null, phase is Phase.Connected)
            }
            val (dl, dlU) = formatRate(downBps); val (ul, ulU) = formatRate(upBps)
            val (tl, tlU) = formatRate(totalDown + totalUp)
            setTextViewText(R.id.notif_down, fa("↓ $dl $dlU"))
            setTextViewText(R.id.notif_up, fa("↑ $ul $ulU"))
            setTextViewText(R.id.notif_total, fa("Σ $tl $tlU"))
            setOnClickPendingIntent(R.id.notif_disconnect, disconnect)
            setOnClickPendingIntent(R.id.notif_change, open)
        }
        return NotificationCompat.Builder(ctx, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_qs_roya)
            .setContentTitle(country)
            .setContentText(text)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(collapsed)
            .setCustomBigContentView(expanded)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(open)
            .setShowWhen(false)
            .build()
    }

    private fun speedLine(downBps: Long, upBps: Long): String {
        val (dl, dlU) = formatRate(downBps)
        val (ul, ulU) = formatRate(upBps)
        return BidiText.ltr("↓ $dl $dlU  ↑ $ul $ulU").toString()
    }

    private fun stopTunnel(): PendingIntent =
        PendingIntent.getService(
            ctx, REQ_STOP,
            Intent(ctx, CarbonVpnService::class.java)
                .putExtra(VpnManager.EXTRA_COMMAND, VpnManager.CMD_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    // Kept for callers; standard notification needs no samples.
    fun sample(downBps: Long, upBps: Long) = Unit
    fun liveKey(): String = ""
    fun forget() = Unit

    companion object {
        private const val TAG = "Roya/Notification"
        const val CHANNEL_ID = "carbon_vpn"
        const val NOTIFICATION_ID = 1
        const val IKEV2_NOTIFICATION_ID = 2
        const val ACTION_CONNECT = "com.carbonvpn.app.action.CONNECT"
        private const val REQ_OPEN = 0
        private const val REQ_STOP = 1

        fun liveUpdatesAllowed(context: Context): Boolean? = null

        /** The single standard builder: ongoing, onlyAlertOnce, LOW, tap opens app. */
        fun standard(ctx: Context, title: String, text: String, disconnect: PendingIntent? = null): Notification {
            val open = PendingIntent.getActivity(
                ctx, REQ_OPEN, ctx.packageManager.getLaunchIntentForPackage(ctx.packageName),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            val b = NotificationCompat.Builder(ctx, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_qs_roya)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setSilent(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setCategory(NotificationCompat.CATEGORY_SERVICE)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setContentIntent(open)
                .setShowWhen(false)
            if (disconnect != null) {
                b.addAction(R.drawable.ic_close, ctx.getString(R.string.action_disconnect), disconnect)
            }
            return b.build()
        }
    }
}

/** A server's name as the app itself writes it. */
internal fun shownServerName(ctx: Context, stored: String): String = runCatching {
    com.carbonvpn.app.domain.config.CarbonBuiltIns.displayName(
        stored,
        (ctx.applicationContext as com.carbonvpn.app.CarbonApp).container.configRepository.profiles.value,
        java.util.Locale.getDefault().language == "fa",
    )
}.getOrDefault(stored)
