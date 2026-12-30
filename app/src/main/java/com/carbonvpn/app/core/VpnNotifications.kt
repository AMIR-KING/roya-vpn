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
        // Vc56 exact standard notification: no RemoteViews, no
        // DecoratedCustomViewStyle, no BigPictureStyle, no large icon.
        val fa = java.util.Locale.getDefault().language == "fa"
        // vc62-notification-flag-v2: immediate flag from the selected
        // server's country name/code in its name (e.g. Netherlands),
        // no globe, no waiting for exit lookup; confirmed exit later
        // rebuilds the same notification id.
        val exit = (com.carbonvpn.app.data.net.NetworkInfoRepository.exitCountry()
            ?: countryCodeFromServerName(server)
            ?: com.carbonvpn.app.data.net.NetworkInfoRepository.cachedCountry())
            ?.uppercase()?.takeIf { it.length == 2 }
        val country = exit?.let {
            java.util.Locale("", it).getDisplayCountry(if (fa) java.util.Locale("fa") else java.util.Locale.getDefault())
        }?.takeIf { it.isNotBlank() }
        val flag = exit?.map { Character.toChars(0x1F1E6 + (it - 'A')).concatToString() }
            ?.joinToString("") ?: "🌐"
        val title = when (phase) {
            Phase.Connected ->
                if (country != null) "$flag ${if (fa) "متصل" else "Connected"} · $country"
                else "$flag ${if (fa) "متصل" else "Connected"}"
            is Phase.Connecting -> "$flag ${if (fa) "در حال اتصال" else "Connecting"}${country?.let { " · $it" } ?: "" // vc62-notification-title-v1 title never engine/server}"
            is Phase.Failed -> if (fa) "اتصال ناموفق" else "Connection failed"
        }
        // Vc61: stable two-line layout, never wraps/jumps. No stage
        // text at all (no ساخت رابط); connecting = engine + cancel.
        val bidi = androidx.core.text.BidiFormatter.getInstance(java.util.Locale.US)
        val text = when (phase) {
            Phase.Connected -> {
                val line1 = if (showSpeed) speedLine(downBps, upBps) else if (fa) "متصل" else "Connected"
                val line2 = listOf(
                    protocolLabel.takeIf { it.isNotBlank() },
                    if (connectedAt > 0) bidi.unicodeWrap(durationLine(connectedAt)) else bidi.unicodeWrap("00:00:00"),
                ).filterNotNull().joinToString(" · ")
                "$line1\n$line2"
            }
            is Phase.Connecting -> {
                val now = System.currentTimeMillis()
                if (connectingSince == 0L) connectingSince = now
                val long = now - connectingSince > 20_000
                listOf(protocolLabel.takeIf { it.isNotBlank() },
                    if (long) "هنوز در حال اتصال…" else null).filterNotNull().joinToString(" · ")
                    .ifBlank { if (fa) "در حال اتصال…" else "Connecting…" }
            }
            is Phase.Failed -> phase.reason
        }
        if (phase !is Phase.Connecting) connectingSince = 0L
        Log.d(TAG, "notification phase=${phase.javaClass.simpleName} sameId=$NOTIFICATION_ID")
        return standard(
            ctx, title, text, stop ?: stopTunnel(),
            subText = protocolLabel.takeIf { it.isNotBlank() },
            primaryLabel = when (phase) {
                is Phase.Connecting -> "لغو"
                is Phase.Failed -> if (phase.retryable) "تلاش دوباره" else "قطع اتصال"
                Phase.Connected -> "قطع اتصال"
            },
            showChangeServer = phase is Phase.Connected,
        )
    }

    private fun countryCodeFromServerName(name: String): String? {
        val n = name.lowercase()
        val map = mapOf(
            "netherlands" to "NL", "holland" to "NL", "amsterdam" to "NL", "هلند" to "NL",
            "germany" to "DE", "frankfurt" to "DE", "آلمان" to "DE",
            "france" to "FR", "paris" to "FR", "فرانسه" to "FR",
            "finland" to "FI", "helsinki" to "FI", "فنلاند" to "FI",
            "sweden" to "SE", "stockholm" to "SE", "سوئد" to "SE",
            "poland" to "PL", "warsaw" to "PL", "لهستان" to "PL",
            "turkey" to "TR", "türkiye" to "TR", "istanbul" to "TR", "ترکیه" to "TR",
            "united states" to "US", "usa" to "US", "america" to "US", "آمریکا" to "US",
            "united kingdom" to "GB", "london" to "GB", "انگلیس" to "GB",
            "canada" to "CA", "کانادا" to "CA", "japan" to "JP", "tokyo" to "JP", "ژاپن" to "JP",
            "singapore" to "SG", "سنگاپور" to "SG", "switzerland" to "CH", "zurich" to "CH", "سوئیس" to "CH",
            "austria" to "AT", "vienna" to "AT", "اتریش" to "AT",
            "spain" to "ES", "madrid" to "ES", "اسپانیا" to "ES",
            "italy" to "IT", "milan" to "IT", "ایتالیا" to "IT",
            "norway" to "NO", "oslo" to "NO", "نروژ" to "NO",
            "denmark" to "DK", "copenhagen" to "DK", "دانمارک" to "DK",
            "ireland" to "IE", "dublin" to "IE", "ایرلند" to "IE",
            "romania" to "RO", "bucharest" to "RO", "رومانی" to "RO",
            "lithuania" to "LT", "vilnius" to "LT", "لیتوانی" to "LT",
            "latvia" to "LV", "riga" to "LV", "estonia" to "EE", "tallinn" to "EE",
            "czech" to "CZ", "prague" to "CZ", "hungary" to "HU", "budapest" to "HU",
            "bulgaria" to "BG", "sofia" to "BG", "ukraine" to "UA", "kyiv" to "UA",
            "iran" to "IR", "tehran" to "IR", "ایران" to "IR",
            "india" to "IN", "mumbai" to "IN", "هند" to "IN",
            "australia" to "AU", "sydney" to "AU", "استرالیا" to "AU",
            "brazil" to "BR", "sao paulo" to "BR", "برزیل" to "BR",
        )
        map.entries.firstOrNull { n.contains(it.key) }?.let { return it.value }
        // Bare two-letter code token, e.g. "NL-1" / "[DE]".
        return Regex("(?<![A-Za-z])([A-Z]{2})(?![A-Za-z])").find(name)?.groupValues?.get(1)
            ?.takeIf { java.util.Locale("", it).getDisplayCountry(java.util.Locale.ENGLISH).isNotBlank() && it != "IR" || it == "IR" }
    }

    private fun durationLine(connectedAt: Long): String {
        val sec = ((System.currentTimeMillis() - connectedAt) / 1000).coerceAtLeast(0)
        return String.format(java.util.Locale.US, "%02d:%02d:%02d", sec / 3600, (sec % 3600) / 60, sec % 60)
    }

    private fun speedLine(downBps: Long, upBps: Long): String {
        // Latin digits/units (Locale.US in formatRate), each direction
        // isolated with BidiFormatter.unicodeWrap so RTL never reorders.
        val bidi = androidx.core.text.BidiFormatter.getInstance(java.util.Locale.US)
        val (dl, dlU) = formatRate(downBps)
        val (ul, ulU) = formatRate(upBps)
        return bidi.unicodeWrap("↓ $dl $dlU") + "  " + bidi.unicodeWrap("↑ $ul $ulU")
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
        @Volatile private var connectingSince: Long = 0L
        private const val REQ_OPEN = 0
        private const val REQ_STOP = 1

        fun liveUpdatesAllowed(context: Context): Boolean? = null

        /** The single standard builder: ongoing, onlyAlertOnce, LOW, tap opens app. */
        fun standard(ctx: Context, title: String, text: String, disconnect: PendingIntent? = null, subText: String? = null, primaryLabel: String = "قطع اتصال", showChangeServer: Boolean = true): Notification {
            val open = PendingIntent.getActivity(
                ctx, REQ_OPEN, ctx.packageManager.getLaunchIntentForPackage(ctx.packageName),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            val b = NotificationCompat.Builder(ctx, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_qs_roya)
                .setContentTitle(title)
                .setContentText(text.substringBefore("\n"))
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setSilent(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setCategory(NotificationCompat.CATEGORY_SERVICE)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setContentIntent(open)
                .setShowWhen(false)
            if (!subText.isNullOrBlank()) b.setSubText(subText)
            if (disconnect != null) {
                b.addAction(R.drawable.ic_close, primaryLabel, if (primaryLabel == "تلاش دوباره") open else disconnect)
                if (showChangeServer) b.addAction(R.drawable.ic_qs_roya, "تغییر سرور", open)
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

