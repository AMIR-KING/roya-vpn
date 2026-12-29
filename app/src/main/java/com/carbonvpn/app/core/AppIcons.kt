package com.carbonvpn.app.core

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration

/** Does nothing: kept so old installs upgrading keep a valid component. */
class IconRefresh : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = Unit
}

object AppIcons {
    private val entries = linkedMapOf(
        "auto" to "dev.cluvex.zedsecure.MainActivity",
        "blue" to "com.carbonvpn.app.IconBlue",
        "red" to "com.carbonvpn.app.IconRed",
        "orange" to "com.carbonvpn.app.IconOrange",
        "green" to "com.carbonvpn.app.IconGreen",
        "purple" to "com.carbonvpn.app.IconPurple",
        "pink" to "com.carbonvpn.app.IconPink",
        "gold" to "com.carbonvpn.app.IconGold",
        "white" to "com.carbonvpn.app.IconWhite",
        "turquoise" to "com.carbonvpn.app.IconTurquoise",
        "mask" to "com.carbonvpn.app.IconMask",
        "black" to "com.carbonvpn.app.IconBlack",
        "bird" to "com.carbonvpn.app.IconBird",
    )

    private fun enabled(ctx: Context, entry: String): Boolean {
        val state = ctx.packageManager.getComponentEnabledSetting(ComponentName(ctx.packageName, entry))
        return state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
            (state == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT && entry == entries.getValue("auto"))
    }

    fun drawable(ctx: Context): Int = when (current(ctx)) {
        "green" -> com.carbonvpn.app.R.drawable.ic_roya_facet_green
        "red" -> com.carbonvpn.app.R.drawable.ic_roya_facet_red
        "orange" -> com.carbonvpn.app.R.drawable.ic_roya_facet_orange
        "purple" -> com.carbonvpn.app.R.drawable.ic_roya_facet_purple
        "pink" -> com.carbonvpn.app.R.drawable.ic_roya_facet_pink
        "gold" -> com.carbonvpn.app.R.drawable.ic_roya_facet_gold
        "bird" -> com.carbonvpn.app.R.drawable.ic_roya_bird
        "white" -> com.carbonvpn.app.R.drawable.ic_roya_facet_white
        "turquoise" -> com.carbonvpn.app.R.drawable.ic_roya_facet_turquoise
        "mask" -> com.carbonvpn.app.R.drawable.ic_roya_facet_mask
        "black" -> com.carbonvpn.app.R.drawable.ic_roya_facet_black
        else -> com.carbonvpn.app.R.drawable.ic_roya_facet_blue
    }

    fun current(ctx: Context): String =
        entries.entries.firstOrNull { enabled(ctx, it.value) }?.key ?: "auto"

    fun set(ctx: Context, id: String): Boolean = runCatching {
        val target = entries[id] ?: return false
        android.util.Log.d("Roya/Icon", "setAppIcon rail pick=$id")
        val pm = ctx.packageManager
        pm.setComponentEnabledSetting(
            ComponentName(ctx.packageName, target),
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP,
        )
        entries.values.filter { it != target }.forEach { entry ->
            pm.setComponentEnabledSetting(
                ComponentName(ctx.packageName, entry),
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP,
            )
        }
        true
    }.getOrDefault(false)

    fun heal(ctx: Context) {
        if (entries.values.none { enabled(ctx, it) }) set(ctx, "auto")
    }

    fun followTheme(ctx: Context, config: Configuration = ctx.resources.configuration) = Unit
}
