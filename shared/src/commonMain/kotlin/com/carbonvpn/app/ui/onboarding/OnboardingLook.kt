package com.carbonvpn.app.ui.onboarding

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import com.carbonvpn.app.ui.roya.Roya
import com.carbonvpn.app.ui.roya.RoyaStyle
import com.carbonvpn.app.ui.roya.LocalRoyaStyle

/**
 * The setup screens are drawn with Roya's colour slots; in Noir and Liquid Glass those slots
 * take that design's own colours, so the first run already looks like the design in use.
 */
@Composable
fun OnboardingLook(content: @Composable () -> Unit) {
    val base = Roya.colors
    val colors = when {
        com.carbonvpn.app.ui.noir.Noir.active -> com.carbonvpn.app.ui.noir.Noir.colors.let { n ->
            base.copy(
                dark = n.dark, ground = n.ground, surface = n.raised2, surface2 = n.raised3, line = n.line,
                ink = n.text, muted = n.text2, stage = n.raised, onStage = n.text,
                chipOnStage = n.raised3, lime = n.accent, onLime = n.onAccent, selected = n.raised3,
                dock = n.raised, dockLine = n.line,
            )
        }
        com.carbonvpn.app.ui.glass.Glass.active -> com.carbonvpn.app.ui.glass.Glass.colors.let { g ->
            base.copy(
                dark = g.dark, ground = g.page, surface = g.cell, surface2 = g.fill2, line = g.separator,
                ink = g.label, muted = g.label2, stage = g.tint, onStage = Color.White,
                lime = g.tint, onLime = Color.White, selected = g.fill2, dock = g.chromeSolid, dockLine = g.separator,
            )
        }
        else -> base
    }
    // One call for every design. With two, going from Noir to Roya here built the pages anew, back at the first.
    CompositionLocalProvider(LocalRoyaStyle provides RoyaStyle(colors, Roya.prefs, Roya.latin)) { content() }
}
