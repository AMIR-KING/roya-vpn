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

/**
 * Roya vc49: every icon design has a white-background and a black-background
 * version (logo design unchanged). The user picks design + mode:
 * auto (follows the phone theme), white, or black. Exactly one
 * activity-alias stays enabled; switching uses DONT_KILL_APP in the
 * background so the VPN never disconnects and the app never closes.
 * Android 13+ monochrome icons ship in the adaptive-icon resources.
 */
object AppIcons {
    val designs = listOf(
        "blue", "green", "purple", "red", "gold", "black",
        "pink", "turquoise", "orange", "white", "mask", "bird",
    )

    private const val PREFS = "roya_icon"
    private const val KEY_DESIGN = "design"
    private const val KEY_MODE = "mode" // auto | white | black

    private fun alias(design: String, mode: String): String =
        "com.carbonvpn.app.Icon${design.replaceFirstChar { it.uppercase() }}${if (mode == "black") "BlackBg" else "WhiteBg"}"

    private val allAliases: List<String> =
        listOf("dev.cluvex.zedsecure.MainActivity") +
            designs.flatMap { listOf(alias(it, "white"), alias(it, "black")) } +
            designs.map { "com.carbonvpn.app.Icon${it.replaceFirstChar { c -> c.uppercase() }}" }

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun design(ctx: Context): String =
        prefs(ctx).getString(KEY_DESIGN, null)?.takeIf { it in designs } ?: legacyDesign(ctx)

    fun mode(ctx: Context): String =
        prefs(ctx).getString(KEY_MODE, null)?.takeIf { it in listOf("auto", "white", "black") } ?: "auto"

    /** Encoded pick for the settings UI: "design|mode". */
    fun current(ctx: Context): String = "${design(ctx)}|${mode(ctx)}"

    private fun legacyDesign(ctx: Context): String {
        val pm = ctx.packageManager
        for (d in designs) {
            val name = "com.carbonvpn.app.Icon${d.replaceFirstChar { it.uppercase() }}"
            val state = runCatching {
                pm.getComponentEnabledSetting(ComponentName(ctx.packageName, name))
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

    /** UI entry: id is "design|mode" (a bare design keeps the saved mode). */
    fun set(ctx: Context, id: String): Boolean = runCatching {
        val parts = id.split("|")
        val d = parts[0].takeIf { it in designs } ?: return false
        val m = parts.getOrNull(1)?.takeIf { it in listOf("auto", "white", "black") } ?: mode(ctx)
        prefs(ctx).edit().putString(KEY_DESIGN, d).putString(KEY_MODE, m).apply()
        android.util.Log.d("Roya/Icon", "setAppIcon design=$d mode=$m")
        apply(ctx, ctx.resources.configuration)
        true
    }.getOrDefault(false)

    private fun apply(ctx: Context, config: Configuration) {
        val night = (config.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val effective = when (mode(ctx)) {
            "white" -> "white"
            "black" -> "black"
            else -> if (night) "black" else "white"
        }
        val target = alias(design(ctx), effective)
        android.util.Log.d("Roya/Icon", "apply design=${design(ctx)} mode=${mode(ctx)} effective=$effective night=$night")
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
        runCatching { apply(ctx, ctx.resources.configuration) }
    }

    /** Checked on app open, on configuration change and on background. */
    fun followTheme(ctx: Context, config: Configuration = ctx.resources.configuration) {
        runCatching { apply(ctx, config) }
    }
}
