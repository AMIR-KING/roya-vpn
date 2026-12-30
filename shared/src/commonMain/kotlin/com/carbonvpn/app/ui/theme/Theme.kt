package com.carbonvpn.app.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.ui.Modifier
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamicColorScheme
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.ktx.animateColorScheme
import com.carbonvpn.app.domain.model.AppDesign
import com.carbonvpn.app.domain.model.RoyaPrefs
import com.carbonvpn.app.domain.model.GlassPrefs
import com.carbonvpn.app.ui.glass.GlassLook
import com.carbonvpn.app.ui.glass.GlassPalette
import com.carbonvpn.app.ui.glass.LocalGlassLook
import com.carbonvpn.app.ui.glass.glassColorScheme
import com.carbonvpn.app.ui.roya.RoyaPalettes
import com.carbonvpn.app.ui.roya.RoyaStyle
import com.carbonvpn.app.ui.roya.LocalRoyaStyle
import com.carbonvpn.app.ui.roya.royaColorScheme
import com.carbonvpn.app.domain.model.ColorContrast
import com.carbonvpn.app.domain.model.ColorStyle

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CarbonTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,

    accentColor: Int = 0,
    amoledBlack: Boolean = false,

    colorStyle: ColorStyle = ColorStyle.ZedSecure,
    colorContrast: ColorContrast = ColorContrast.Standard,
    animateColors: Boolean = true,

    design: AppDesign = AppDesign.Noir,

    roya: RoyaPrefs = RoyaPrefs(),

    glass: GlassPrefs = GlassPrefs(),

    noir: com.carbonvpn.app.domain.model.NoirPrefs = com.carbonvpn.app.domain.model.NoirPrefs(),

    reduceMotion: Boolean = false,

    languageTag: String = "en",

    fontScale: Float = 1f,

    font: com.carbonvpn.app.domain.model.UiFont = com.carbonvpn.app.domain.model.UiFont.Auto,

    uiScale: Float = 1f,
    content: @Composable () -> Unit,
) {
    com.carbonvpn.app.ui.format.isolateForRightToLeft(languageTag == "fa")
    val system = if (dynamicColor) dynamicColorSchemeOrNull(darkTheme) else null
    val royaSeed = system?.primary ?: accentSeed(accentColor)
    val royaColors = remember(roya.palette, darkTheme, royaSeed, amoledBlack) {
        RoyaPalettes.of(roya.palette, darkTheme, royaSeed, amoledBlack)
    }
    val glassColors = remember(glass, darkTheme) { GlassPalette.of(darkTheme, glass) }
    val noirPrefs = noir
    val noirColors = remember(noir, design, darkTheme) { com.carbonvpn.app.ui.noir.NoirPalette.of(noir, darkTheme) }
    val scheme = when (design) {
        AppDesign.Noir -> remember(noirColors) { com.carbonvpn.app.ui.noir.noirColorScheme(noirColors) }
        else -> (system ?: rememberZedColorScheme(darkTheme, accentColor, colorStyle, colorContrast))
            .let { if (amoledBlack) it.amoled(darkTheme) else it }
            .let {
                // vc54 dark seated palette (light untouched).
                if (!darkTheme) it else it.copy(
                    background = Color(0xFF0B0F17), onBackground = Color(0xFFF2F5FA),
                    surface = Color(0xFF0B0F17), onSurface = Color(0xFFF2F5FA),
                    surfaceVariant = Color(0xFF182131), onSurfaceVariant = Color(0xFFA3AEC2),
                    surfaceContainerLowest = Color(0xFF0B0F17),
                    surfaceContainerLow = Color(0xFF182131),
                    surfaceContainer = Color(0xFF182131),
                    surfaceContainerHigh = Color(0xFF182131),
                    surfaceContainerHighest = Color(0xFF1F2A3D),
                    outline = Color(0xFF3D7BD9), outlineVariant = Color(0xFF3D7BD9),
                )
            }
    }
    val royaStyle = remember(royaColors, roya, languageTag) { RoyaStyle(royaColors, roya, latin = languageTag != "fa") }
    val glassLook = remember(glassColors, glass, languageTag) { GlassLook(glassColors, glass, latin = languageTag != "fa") }
    val noirFonts = if (design.noirLayout) {
        com.carbonvpn.app.ui.noir.rememberNoirFonts(noir.font, noir.numbers, languageTag)
    } else {
        com.carbonvpn.app.ui.noir.NoirFonts.Fallback
    }
    val noirLook = remember(noirColors, noirPrefs, languageTag, noirFonts, reduceMotion) {
        com.carbonvpn.app.ui.noir.NoirLook(
            colors = noirColors,
            prefs = noirPrefs,
            latin = languageTag != "fa",
            fonts = noirFonts,
            motion = com.carbonvpn.app.ui.noir.NoirMotion(noir.speed, reduceMotion),
        )
    }
    val colorScheme = if (animateColors) {
        animateColorScheme(scheme, animationSpec = { spring(stiffness = Spring.StiffnessMediumLow) })
    } else {
        scheme
    }

    val density = LocalDensity.current
    val scale = com.carbonvpn.app.domain.model.UiScale.clamp(uiScale)
    // vc48: exact picked MiSans sizes must not be rescaled by the old
    // in-app font-size setting; only the phone font scale applies.
    val scaled = remember(density, scale) {
        if (scale == 1f) density else Density(density.density * scale, density.fontScale)
    }
    val typography = typographyFor(languageTag, design, font, noir.font)
    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.expressive(),
        shapes = CarbonShapes,
        typography = typography,
    ) {
        CompositionLocalProvider(
            LocalDensity provides scaled,
            androidx.compose.material3.LocalTextStyle provides typography.bodyLarge,
            LocalIndication provides NoIndication,
            LocalAppDesign provides design,
            LocalAppDarkTheme provides darkTheme,
            LocalRoyaStyle provides royaStyle,
            LocalGlassLook provides glassLook,
            com.carbonvpn.app.ui.noir.LocalNoirLook provides noirLook,
            content = content,
        )
    }
}

@Composable
fun rememberZedColorScheme(
    dark: Boolean,
    accent: Int,
    style: ColorStyle,
    contrast: ColorContrast,
): ColorScheme = remember(dark, accent, style, contrast) { carbonColorScheme(dark, accent, style, contrast) }

fun carbonColorScheme(dark: Boolean, accent: Int, style: ColorStyle, contrast: ColorContrast): ColorScheme {
    val seed = accentSeed(accent)
    return if (style == ColorStyle.ZedSecure) {
        dynamicColorScheme(
            seedColor = seed,
            isDark = dark,
            primary = seed,
            secondary = BrandTeal,
            tertiary = BrandRose,
            style = PaletteStyle.TonalSpot,
            contrastLevel = contrast.level,
            specVersion = ColorSpec.SpecVersion.SPEC_2025,
        )
    } else {
        dynamicColorScheme(
            seedColor = seed,
            isDark = dark,
            style = style.palette,
            contrastLevel = contrast.level,
            specVersion = ColorSpec.SpecVersion.SPEC_2025,
        )
    }
}

fun accentSeed(index: Int): Color = AccentPresets.getOrNull(index)?.light ?: BrandIris

val ColorStyle.palette: PaletteStyle
    get() = when (this) {
        ColorStyle.ZedSecure, ColorStyle.TonalSpot -> PaletteStyle.TonalSpot
        ColorStyle.Vibrant -> PaletteStyle.Vibrant
        ColorStyle.Expressive -> PaletteStyle.Expressive
        ColorStyle.Rainbow -> PaletteStyle.Rainbow
        ColorStyle.FruitSalad -> PaletteStyle.FruitSalad
        ColorStyle.Fidelity -> PaletteStyle.Fidelity
        ColorStyle.Neutral -> PaletteStyle.Neutral
        ColorStyle.Monochrome -> PaletteStyle.Monochrome
    }

/** The size of one art pixel. */
private const val PIXEL_DP = 2.6f

val LocalAppDesign = staticCompositionLocalOf { AppDesign.Noir }

/**
 * vc54: the APP theme (ThemeMode System/Light="White"/Dark resolved in
 * MainActivity), never the phone theme and never guessed from a surface
 * colour. Seated cards/fields read this, so the White theme stays light
 * even on a dark phone and vice versa.
 */
val LocalAppDarkTheme = staticCompositionLocalOf { false }

@Composable
expect fun dynamicColorSchemeOrNull(darkTheme: Boolean): ColorScheme?

private object NoIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = object : Modifier.Node(), DrawModifierNode {
        override fun ContentDrawScope.draw() { drawContent() }
    }
    override fun equals(other: Any?): Boolean = other === this
    override fun hashCode(): Int = 0
}
