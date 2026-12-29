package com.carbonvpn.app.core

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager

/** Does nothing: kept so old installs upgrading keep a valid component. */
class IconRefresh : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = Unit
}

/**
 * Roya vc51: the white/black/auto background system is deleted. Icons are
 * exactly the previous versions' designs; the user only picks a design.
 * Exactly one activity-alias stays enabled; switching uses DONT_KILL_APP
 * so the VPN never disconnects and the app never closes.
 */
object AppIcons {
    val designs = listOf(
        "blue", "green", "purple", "red", "gold", "black",
        "pink", "turquoise", "orange", "white", "mask", "bird",
    )

    private const val PREFS = "roya_icon"
    private const val KEY_DESIGN = "design"

    private fun alias(design: String): String =
        "com.carbonvpn.app.Icon${design.replaceFirstChar { it.uppercase() }}"

    // Includes the deleted vc49/vc50 background aliases so an upgrade
    // heals back to the previous icon instead of leaving one enabled.
    private val allAliases: List<String> =
        listOf("dev.cluvex.zedsecure.MainActivity") +
            designs.map { alias(it) } +
            designs.flatMap { listOf(alias(it) + "WhiteBg", alias(it) + "BlackBg") }

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun design(ctx: Context): String =
        prefs(ctx).getString(KEY_DESIGN, null)?.takeIf { it in designs } ?: legacyDesign(ctx)

    fun current(ctx: Context): String = design(ctx)

    private fun legacyDesign(ctx: Context): String {
        val pm = ctx.packageManager
        for (d in designs) {
            val state = runCatching {
                pm.getComponentEnabledSetting(ComponentName(ctx.packageName, alias(d)))
            }.getOrDefault(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
            if (state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) return d
        }
        return "blue"
    }

    fun drawable(ctx: Context): Int = when (design(ctx)) {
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

    /** UI entry: a design id (an old "design|mode" pick keeps the design). */
    fun set(ctx: Context, id: String): Boolean = runCatching {
        val d = id.substringBefore("|").takeIf { it in designs } ?: return false
        prefs(ctx).edit().putString(KEY_DESIGN, d).remove("mode").apply()
        android.util.Log.d("Roya/Icon", "vc51 setAppIcon design=$d")
        apply(ctx)
        true
    }.getOrDefault(false)

    private fun apply(ctx: Context) {
        val target = alias(design(ctx))
        android.util.Log.d("Roya/Icon", "vc51 apply design=${design(ctx)}")
        val pm = ctx.packageManager
        pm.setComponentEnabledSetting(
            ComponentName(ctx.packageName, target),
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP,
        )
        allAliases.filter { it != target }.forEach { entry ->
            runCatching {
                pm.setComponentEnabledSetting(
                    ComponentName(ctx.packageName, entry),
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP,
                )
            }
        }
    }

    fun heal(ctx: Context) {
        runCatching { apply(ctx) }
    }
}
