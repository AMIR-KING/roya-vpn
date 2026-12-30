package com.carbonvpn.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntSize
import androidx.compose.animation.core.VisibilityThreshold

/**
 * Roya vc56: exact Servers server-card expand animation, shared by
 * every expandable/dropdown card (Aether modes, Psiphon regions,
 * selection menus). Extracted unchanged from NoirServers server card:
 * enter spring(0.74, 360) + fade 320ms delayed 110ms, exit
 * spring(0.9, 520) + fade 120ms, chevron spring(0.52, 380).
 * Only clip changed to true: clip=false drew content over the card
 * below while expanding (overlap) and left a gap while closing.
 */
object ExpandableCardMotion {
    val enter = expandVertically(
        spring(0.74f, 360f, IntSize.VisibilityThreshold),
        expandFrom = Alignment.Top,
        clip = true,
    ) + fadeIn(tween(320, delayMillis = 110))
    val exit = shrinkVertically(
        spring(0.9f, 520f, IntSize.VisibilityThreshold),
        shrinkTowards = Alignment.Top,
        clip = true,
    ) + fadeOut(tween(120))
    fun <T> chevronSpec() = spring<T>(0.52f, 380f)
    fun <T> placementSpec() = spring<T>(0.74f, 360f)
}

@Composable
fun ExpandableCardContent(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = ExpandableCardMotion.enter,
        exit = ExpandableCardMotion.exit,
    ) { content() }
}

