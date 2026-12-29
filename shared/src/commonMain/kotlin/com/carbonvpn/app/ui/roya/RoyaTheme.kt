package com.carbonvpn.app.ui.roya

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.carbonvpn.app.domain.model.AppDesign
import com.carbonvpn.app.domain.model.RoyaPrefs
import com.carbonvpn.app.ui.theme.LocalAppDesign

@Immutable
class RoyaStyle(val colors: RoyaColors, val prefs: RoyaPrefs, val latin: Boolean)

val LocalRoyaStyle = staticCompositionLocalOf { RoyaStyle(RoyaPalettes.BrandDark, RoyaPrefs(), latin = true) }

object Roya {
    val colors: RoyaColors
        @Composable @ReadOnlyComposable get() = LocalRoyaStyle.current.colors

    val prefs: RoyaPrefs
        @Composable @ReadOnlyComposable get() = LocalRoyaStyle.current.prefs

    val latin: Boolean
        @Composable @ReadOnlyComposable get() = LocalRoyaStyle.current.latin

    val active: Boolean
        @Composable @ReadOnlyComposable get() = false // Roya theme deleted
}

fun royaColorScheme(c: RoyaColors): ColorScheme {
    val low = lerp(c.ground, c.surface, 0.5f)
    val highest = lerp(c.surface2, c.line, 0.25f)
    return if (c.dark) {
        darkColorScheme(
            primary = c.lime,
            onPrimary = c.onLime,
            primaryContainer = c.stage,
            onPrimaryContainer = c.onStage,
            inversePrimary = c.stage,
            secondary = c.violet.content,
            onSecondary = c.violet.container,
            secondaryContainer = c.violet.container,
            onSecondaryContainer = c.violet.content,
            tertiary = c.cyan.content,
            onTertiary = c.cyan.container,
            tertiaryContainer = c.cyan.container,
            onTertiaryContainer = c.cyan.content,
            background = c.ground,
            onBackground = c.ink,
            surface = c.ground,
            onSurface = c.ink,
            surfaceVariant = c.surface2,
            onSurfaceVariant = c.muted,
            surfaceTint = c.lime,
            inverseSurface = c.ink,
            inverseOnSurface = c.ground,
            error = c.danger,
            onError = c.onDanger,
            errorContainer = c.coral.container,
            onErrorContainer = c.coral.content,
            outline = c.muted.copy(alpha = 0.7f).compositeOver(c.ground),
            outlineVariant = c.line,
            scrim = Color.Black,
            surfaceBright = c.surface2,
            surfaceDim = c.ground,
            surfaceContainerLowest = c.ground,
            surfaceContainerLow = low,
            surfaceContainer = c.surface,
            surfaceContainerHigh = c.surface,
            surfaceContainerHighest = highest,
        )
    } else {
        lightColorScheme(
            primary = c.stage,
            onPrimary = c.onStage,
            primaryContainer = c.lime,
            onPrimaryContainer = c.onLime,
            inversePrimary = c.lime,
            secondary = c.violet.content,
            onSecondary = c.violet.container,
            secondaryContainer = c.violet.container,
            onSecondaryContainer = c.violet.content,
            tertiary = c.cyan.content,
            onTertiary = c.cyan.container,
            tertiaryContainer = c.cyan.container,
            onTertiaryContainer = c.cyan.content,
            background = c.ground,
            onBackground = c.ink,
            surface = c.ground,
            onSurface = c.ink,
            surfaceVariant = c.surface2,
            onSurfaceVariant = c.muted,
            surfaceTint = c.stage,
            inverseSurface = c.ink,
            inverseOnSurface = c.ground,
            error = c.bad,
            onError = Color.White,
            errorContainer = c.danger,
            onErrorContainer = c.onDanger,
            outline = c.muted.copy(alpha = 0.7f).compositeOver(c.ground),
            outlineVariant = c.line,
            scrim = Color.Black,
            surfaceBright = c.ground,
            surfaceDim = c.surface2,
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = low,
            surfaceContainer = c.surface,
            surfaceContainerHigh = c.surface,
            surfaceContainerHighest = c.surface2,
        )
    }
}

private fun Color.compositeOver(background: Color): Color {
    val a = alpha
    return Color(
        red = red * a + background.red * (1 - a),
        green = green * a + background.green * (1 - a),
        blue = blue * a + background.blue * (1 - a),
        alpha = 1f,
    )
}
