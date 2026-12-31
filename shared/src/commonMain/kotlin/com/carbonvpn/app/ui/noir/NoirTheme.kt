package com.carbonvpn.app.ui.noir

import androidx.compose.material3.lightColorScheme
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.carbonvpn.app.domain.model.AppDesign
import com.carbonvpn.app.domain.model.NoirAccent
import com.carbonvpn.app.domain.model.NoirFont
import com.carbonvpn.app.domain.model.NoirGround
import com.carbonvpn.app.domain.model.NoirNumbers
import com.carbonvpn.app.domain.model.NoirPrefs
import com.carbonvpn.app.ui.theme.LocalAppDesign
import com.carbonvpn.app.ui.theme.archivoExpandedFamily
import com.carbonvpn.app.ui.theme.archivoFamily
import com.carbonvpn.app.ui.theme.geistMonoFamily
import com.carbonvpn.app.ui.theme.interDisplayFamily
import com.carbonvpn.app.ui.theme.interFamily
import com.carbonvpn.app.ui.theme.vazirmatnFamily
import kotlin.math.max
import kotlin.math.roundToInt

@Immutable
data class NoirColors(
    val ground: Color,
    val raised: Color,
    val raised2: Color,
    val raised3: Color,
    val line: Color,
    val line2: Color,
    val text: Color,
    val text2: Color,
    val text3: Color,
    val accent: Color,
    val onAccent: Color,
    val chalk: Color,
    val onChalk: Color,
    val amber: Color,
    val idle: Color,
    val good: Color,
    val warn: Color,
    val bad: Color,
    val sheet: Color,
    val menu: Color,
    val scrim: Color,
    /** Noir is black by default and white by day; what is laid over its pictures asks this. */
    val dark: Boolean = true,
) {
    /** Behind the flag and the globe: deeper than a black page, and grey on a white one, so a flag's white shows. */
    val pit: Color get() = if (dark) lerp(ground, Color.Black, 0.45f) else lerp(ground, Color.Black, 0.06f)
}

object NoirPalette {
    val accents: Map<NoirAccent, Color> = linkedMapOf(
        // Carbon: white first (the default); ZedSecure's lime closes the row, before Custom.
        NoirAccent.Chalk to Color(0xFFF2F2EF),
        NoirAccent.Ice to Color(0xFF8FD3FF),
        NoirAccent.Ember to Color(0xFFFF9A62),
        NoirAccent.Rose to Color(0xFFFF8FB4),
        NoirAccent.Violet to Color(0xFFB9A6FF),
        NoirAccent.Mint to Color(0xFF7EF0C6),
        NoirAccent.Gold to Color(0xFFF5D25C),
        NoirAccent.Lime to Color(0xFFC7F24E),
    )

    /** The same names deep enough to be read on white; the white one becomes black. */
    private val accentsByDay: Map<NoirAccent, Color> = linkedMapOf(
        NoirAccent.Chalk to Color(0xFF0A84FF),
        NoirAccent.Ice to Color(0xFF1C7FC7),
        NoirAccent.Ember to Color(0xFFD9581A),
        NoirAccent.Rose to Color(0xFFD13C74),
        NoirAccent.Violet to Color(0xFF6A50D3),
        NoirAccent.Mint to Color(0xFF0B8F68),
        NoirAccent.Gold to Color(0xFFA87B00),
        NoirAccent.Lime to Color(0xFF568000),
    )

    fun accents(dark: Boolean): Map<NoirAccent, Color> = if (dark) accents else accentsByDay

    fun accentOf(p: NoirPrefs, dark: Boolean = true): Color {
        if (p.accent != NoirAccent.Custom) return accents(dark)[p.accent] ?: accents(dark).getValue(NoirAccent.Chalk)
        val own = Color(p.customAccent).copy(alpha = 1f)
        if (dark) return own
        // A pale colour of one's own is deepened until it stands out on white.
        var c = own
        var steps = 0
        while (c.luminance() > 0.3f && steps < 12) { c = lerp(c, Color.Black, 0.1f); steps++ }
        return c
    }

    fun onColor(c: Color): Color = if (c.luminance() > 0.36f) Color(0xFF0A0A0A) else Color(0xFFF7F7F4)

    fun of(p: NoirPrefs, dark: Boolean = true): NoirColors {
        val accent = accentOf(p, dark)
        if (!dark) return byDay(p, accent)
        val g = when (p.ground) {
            NoirGround.Carbon -> Ground(0xFF0A0A0A, 0xFF111111, 0xFF1A1A1A, 0xFF242424, 0xFF1F1F1F, 0xFF2E2E2C, 0xFFF2F2EF, 0xFF9A9A96, 0xFF5E5E5A)
            NoirGround.Black -> Ground(0xFF000000, 0xFF0C0C0C, 0xFF151515, 0xFF1F1F1F, 0xFF1A1A1A, 0xFF2A2A2A, 0xFFF2F2EF, 0xFF9A9A96, 0xFF5C5C58)
            NoirGround.Ink -> Ground(0xFF06080D, 0xFF0D1118, 0xFF141A23, 0xFF1C2330, 0xFF1A202B, 0xFF283040, 0xFFEEF1F6, 0xFF94A0B4, 0xFF566076)
        }
        // Cards like Amir's reference shots (2026-12-29): soft-black page,
        // dark-grey/soft-black cards, thin blue border; strong blue only
        // on buttons, selection and emphasis. No heavy-blue card remains.
        // vc54 dark seated palette (light/byDay untouched):
        // page #0B0F17, card #182131, border #3D7BD9,
        // text #F2F5FA, muted #A3AEC2.
        val raised = Color(0xFF182131)
        return NoirColors(
            ground = Color(0xFF0B0F17),
            raised = raised,
            raised2 = Color(0xFF182131),
            raised3 = Color(0xFF1F2A3D),
            line = Color(0xFF3D7BD9),
            line2 = Color(0xFF6FB6FF),
            text = Color(0xFFF2F5FA),
            text2 = Color(0xFFA3AEC2),
            text3 = Color(0xFFA3AEC2),
            accent = Color(0xFF0A84FF),
            onAccent = Color.White,
            chalk = Color(0xFF0A84FF),
            onChalk = Color.White,
            amber = Color(0xFFF2B84B),
            idle = Color(0xFF77776F),
            good = Color(0xFF8BDB7F),
            warn = Color(0xFFF2B84B),
            bad = Color(0xFFFF6B5E),
            sheet = Color(0xFF0B0F17),
            menu = Color(0xFF182131),
            scrim = Color.Black.copy(alpha = 0.62f),
        )
    }

    private fun byDay(p: NoirPrefs, accent: Color): NoirColors {
        // Original Carbon-like Noir by day (Amir 2026-12-28): neutral
        // surfaces/text, only blue icons and blue frames remain.
        return NoirColors(
            // Cards like Amir's reference shots (2026-12-29): white/very
            // pale cards, thin blue border; strong blue only on buttons,
            // selection and emphasis. No heavy-blue card remains.
            ground = Color(0xFFFFFFFF), raised = Color(0xFFFFFFFF), raised2 = Color(0xFFF2F8FF), raised3 = Color(0xFFEAF4FF),
            line = Color(0xFF0A84FF).copy(alpha = 0.45f), line2 = Color(0xFF0A84FF).copy(alpha = 0.70f), text = Color(0xFF111827), text2 = Color(0xFF6B7280), text3 = Color(0xFF6B7280),
            accent = Color(0xFF0A84FF), onAccent = Color.White, chalk = Color(0xFF0A84FF), onChalk = Color.White,
            amber = Color(0xFFB07400), idle = Color(0xFF6B7280), good = Color(0xFF23893A), warn = Color(0xFFB07400), bad = Color(0xFFD2362A),
            sheet = Color(0xFFFFFFFF), menu = Color(0xFFFFFFFF), scrim = Color.Black.copy(alpha = 0.4f), dark = false,
        )
    }

    private class Ground(
        val ground: Long,
        val raised: Long,
        val raised2: Long,
        val raised3: Long,
        val line: Long,
        val line2: Long,
        val text: Long,
        val text2: Long,
        val text3: Long,
    )
}

fun noirColorScheme(c: NoirColors): ColorScheme = if (c.dark) byNight(c) else lightColorScheme(
    primary = c.accent, onPrimary = c.onAccent,
    primaryContainer = lerp(c.raised2, c.accent, 0.14f), onPrimaryContainer = lerp(c.accent, Color.Black, 0.3f), inversePrimary = lerp(c.accent, Color.White, 0.5f),
    secondary = c.chalk, onSecondary = c.onChalk, secondaryContainer = c.raised3, onSecondaryContainer = c.text,
    tertiary = c.good, onTertiary = Color.White, tertiaryContainer = lerp(c.raised2, c.good, 0.16f), onTertiaryContainer = lerp(c.good, Color.Black, 0.35f),
    background = c.ground, onBackground = c.text, surface = c.ground, onSurface = c.text, surfaceVariant = c.raised2, onSurfaceVariant = c.text2, surfaceTint = c.raised,
    inverseSurface = c.chalk, inverseOnSurface = c.onChalk,
    error = c.bad, onError = Color.White, errorContainer = lerp(c.raised2, c.bad, 0.16f), onErrorContainer = lerp(c.bad, Color.Black, 0.35f),
    outline = c.line2, outlineVariant = c.line, scrim = Color.Black, surfaceBright = c.ground, surfaceDim = c.raised3,
    surfaceContainerLowest = c.ground, surfaceContainerLow = c.raised, surfaceContainer = c.raised, surfaceContainerHigh = c.raised2, surfaceContainerHighest = c.raised3,
)

private fun byNight(c: NoirColors): ColorScheme = darkColorScheme(
    primary = c.accent,
    onPrimary = c.onAccent,
    primaryContainer = lerp(c.raised2, c.accent, 0.24f),
    onPrimaryContainer = lerp(c.accent, Color.White, 0.5f),
    inversePrimary = lerp(c.accent, Color.Black, 0.3f),
    secondary = c.chalk,
    onSecondary = c.onChalk,
    secondaryContainer = c.raised3,
    onSecondaryContainer = c.text,
    tertiary = c.good,
    onTertiary = Color.Black,
    tertiaryContainer = lerp(c.raised2, c.good, 0.24f),
    onTertiaryContainer = lerp(c.good, Color.White, 0.5f),
    background = c.ground,
    onBackground = c.text,
    surface = c.ground,
    onSurface = c.text,
    surfaceVariant = c.raised2,
    onSurfaceVariant = c.text2,
    surfaceTint = c.raised,
    inverseSurface = c.chalk,
    inverseOnSurface = c.onChalk,
    error = c.bad,
    onError = Color.Black,
    errorContainer = lerp(c.raised2, c.bad, 0.26f),
    onErrorContainer = lerp(c.bad, Color.White, 0.5f),
    outline = c.line2,
    outlineVariant = c.line,
    scrim = Color.Black,
    surfaceBright = c.raised3,
    surfaceDim = c.ground,
    surfaceContainerLowest = c.ground,
    surfaceContainerLow = c.raised,
    surfaceContainer = c.raised,
    surfaceContainerHigh = c.raised2,
    surfaceContainerHighest = c.raised3,
)

@Immutable
class NoirFonts(
    val display: FontFamily,
    val wide: FontFamily,
    val body: FontFamily,
    val mono: FontFamily,
    val trueMono: Boolean,
) {
    companion object {
        val Fallback = NoirFonts(FontFamily.Default, FontFamily.Default, FontFamily.Default, FontFamily.Monospace, true)
    }
}

@Composable
fun rememberNoirFonts(font: NoirFont, numbers: NoirNumbers, language: String): NoirFonts {
    val misans = com.carbonvpn.app.ui.theme.misansFamily()
    return remember(misans) { NoirFonts(misans, misans, misans, misans, false) }
}

@Immutable
class NoirMotion(val speed: Float, val reduced: Boolean) {
    val animate: Boolean get() = !reduced

    fun ms(base: Int): Int = if (reduced) 0 else max(1, (base / speed).roundToInt())

    fun <T> tween(base: Int, easing: Easing = FastOutSlowInEasing, delay: Int = 0): FiniteAnimationSpec<T> =
        if (reduced) snap() else androidx.compose.animation.core.tween(ms(base), if (delay == 0) 0 else ms(delay), easing)

    fun <T> spring(damping: Float = 0.78f, stiffness: Float = 420f, visibilityThreshold: T? = null): FiniteAnimationSpec<T> =
        if (reduced) snap() else androidx.compose.animation.core.spring(damping, stiffness * speed * speed, visibilityThreshold)

    fun <T> bouncy(visibilityThreshold: T? = null): FiniteAnimationSpec<T> = spring(0.52f, 380f, visibilityThreshold)

    fun <T> settle(visibilityThreshold: T? = null): FiniteAnimationSpec<T> = spring(0.9f, 300f, visibilityThreshold)

    fun <T> snappy(visibilityThreshold: T? = null): FiniteAnimationSpec<T> = spring(0.86f, 900f, visibilityThreshold)
}

@Immutable
class NoirLook(
    val colors: NoirColors,
    val prefs: NoirPrefs,
    val latin: Boolean,
    val fonts: NoirFonts,
    val motion: NoirMotion,
)

val LocalNoirLook = staticCompositionLocalOf {
    NoirLook(NoirPalette.of(NoirPrefs()), NoirPrefs(), latin = true, fonts = NoirFonts.Fallback, motion = NoirMotion(1f, false))
}

object Noir {
    val colors: NoirColors
        @Composable @ReadOnlyComposable get() = LocalNoirLook.current.colors

    val prefs: NoirPrefs
        @Composable @ReadOnlyComposable get() = LocalNoirLook.current.prefs

    val latin: Boolean
        @Composable @ReadOnlyComposable get() = LocalNoirLook.current.latin

    val fonts: NoirFonts
        @Composable @ReadOnlyComposable get() = LocalNoirLook.current.fonts

    val motion: NoirMotion
        @Composable @ReadOnlyComposable get() = LocalNoirLook.current.motion

    val corner: Dp
        @Composable @ReadOnlyComposable get() = 26.dp // fixed corner radius (Amir 2026-12-29)

    val active: Boolean
        @Composable @ReadOnlyComposable get() = LocalAppDesign.current.noirLayout
}

object NoirType {
    private val centered = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)

    @Composable
    @ReadOnlyComposable
    private fun track(latinValue: TextUnit): TextUnit = if (Noir.latin) latinValue else 0.sp

    // vc48: every Noir screen renders through these styles, so they must
    // carry the exact picked MiSans roles instead of bypassing MaterialTheme
    // typography with their own old sizes. Call-site size arguments are kept
    // for compatibility but no longer override the picked role.
    @Composable
    @ReadOnlyComposable
    fun hero(size: TextUnit = 31.sp): TextStyle = TextStyle(
        fontFamily = Noir.fonts.display,
        fontWeight = FontWeight.SemiBold,
        fontSize = size.value.coerceIn(20f, 26f).sp,
        lineHeight = (size.value.coerceIn(20f, 26f) * 1.25f).sp,
        letterSpacing = track((-0.3).sp),
        lineHeightStyle = centered,
    )

    @Composable
    @ReadOnlyComposable
    fun title(size: TextUnit = 22.sp): TextStyle = TextStyle(
        fontFamily = Noir.fonts.display,
        fontWeight = FontWeight.SemiBold,
        fontSize = size.value.coerceIn(16f, 20f).sp,
        lineHeight = (size.value.coerceIn(16f, 20f) * 1.25f).sp,
        lineHeightStyle = centered,
    )

    @Composable
    @ReadOnlyComposable
    fun headline(size: TextUnit = 15.5.sp): TextStyle = TextStyle(
        fontFamily = Noir.fonts.body,
        fontWeight = FontWeight.Medium,
        fontSize = size.value.coerceIn(14f, 17f).sp,
        lineHeight = (size.value.coerceIn(14f, 17f) * 1.3f).sp,
        lineHeightStyle = centered,
    )

    @Composable
    @ReadOnlyComposable
    fun body(size: TextUnit = 14.sp, weight: FontWeight = FontWeight.Normal): TextStyle = TextStyle(
        fontFamily = Noir.fonts.body,
        fontWeight = weight,
        fontSize = size.value.coerceIn(12f, 15.5f).sp,
        lineHeight = (size.value.coerceIn(12f, 15.5f) * 1.35f).sp,
        lineHeightStyle = centered,
    )

    @Composable
    @ReadOnlyComposable
    fun label(size: TextUnit = 15.sp, weight: FontWeight = FontWeight.Normal): TextStyle = TextStyle(
        fontFamily = Noir.fonts.body,
        fontWeight = weight,
        fontSize = size.value.coerceIn(12f, 15f).sp,
        lineHeight = (size.value.coerceIn(12f, 15f) * 1.3f).sp,
        letterSpacing = track(0.1.sp),
        lineHeightStyle = centered,
    )

    @Composable
    @ReadOnlyComposable
    fun caption(size: TextUnit = 12.sp, weight: FontWeight = FontWeight.Medium): TextStyle = TextStyle(
        fontFamily = Noir.fonts.body,
        fontWeight = weight,
        fontSize = size.value.coerceIn(10f, 12.5f).sp,
        lineHeight = (size.value.coerceIn(10f, 12.5f) * 1.3f).sp,
        letterSpacing = track(0.1.sp),
        lineHeightStyle = centered,
    )

    @Composable
    @ReadOnlyComposable
    fun eyebrow(size: TextUnit = 11.5.sp): TextStyle = TextStyle(
        fontFamily = Noir.fonts.body,
        fontWeight = FontWeight.Normal,
        fontSize = size.value.coerceIn(10f, 12f).sp,
        lineHeight = (size.value.coerceIn(10f, 12f) * 1.35f).sp,
        letterSpacing = track(0.1.sp),
        lineHeightStyle = centered,
    )

    @Composable
    @ReadOnlyComposable
    fun mono(size: TextUnit = 12.5.sp, weight: FontWeight = FontWeight.Normal): TextStyle =
        if (size.value >= 20f) TextStyle(
            fontFamily = Noir.fonts.mono,
            fontWeight = FontWeight.SemiBold,
            fontSize = size.value.coerceIn(20f, 28f).sp,
            lineHeight = (size.value.coerceIn(20f, 28f) * 1.25f).sp,
            fontFeatureSettings = "tnum",
            lineHeightStyle = centered,
        ) else TextStyle(
            fontFamily = Noir.fonts.mono,
            fontWeight = FontWeight.Normal,
            fontSize = size.value.coerceIn(11f, 14f).sp,
            lineHeight = (size.value.coerceIn(11f, 14f) * 1.25f).sp,
            fontFeatureSettings = "tnum",
            lineHeightStyle = centered,
        )

    @Composable
    @ReadOnlyComposable
    fun wide(size: TextUnit = 25.sp, weight: FontWeight = FontWeight.SemiBold): TextStyle = TextStyle(
        fontFamily = Noir.fonts.wide,
        fontWeight = FontWeight.SemiBold,
        fontSize = size,
        lineHeight = 1.25.em,
        letterSpacing = track(0.02.em),
        lineHeightStyle = centered,
    )

    @Composable
    @ReadOnlyComposable
    fun caps(text: String): String = if (Noir.latin) text.uppercase() else text
}

internal val noirHair: Dp get() = 1.dp
internal fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCorners(color: Color, topLeft: androidx.compose.ui.geometry.Offset = androidx.compose.ui.geometry.Offset.Zero, size: androidx.compose.ui.geometry.Size = androidx.compose.ui.geometry.Size(this.size.width - topLeft.x, this.size.height - topLeft.y), cornerRadius: androidx.compose.ui.geometry.CornerRadius = androidx.compose.ui.geometry.CornerRadius.Zero, style: androidx.compose.ui.graphics.drawscope.DrawStyle = androidx.compose.ui.graphics.drawscope.Fill) {
    drawRoundRect(color, topLeft, size, cornerRadius, style)
}
internal fun androidx.compose.ui.Modifier.pixelBevel(): androidx.compose.ui.Modifier = this
