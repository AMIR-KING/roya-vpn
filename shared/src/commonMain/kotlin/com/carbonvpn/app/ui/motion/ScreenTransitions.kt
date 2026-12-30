package com.carbonvpn.app.ui.motion

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.carbonvpn.app.domain.model.ScreenTransition
import kotlin.math.abs

fun screenTransition(
    style: ScreenTransition,
    forward: Boolean,
    direction: Int = 1,
    reduceMotion: Boolean = false,
): ContentTransform {
    // Roya vc54: slide+fade 250ms simultaneous, no delay, both pages
    // together full width so no gap/white blink; shadow/border stay
    // constant (alpha is per-page graphicsLayer via fade, SizeTransform
    // clip=false at call sites so shadows are never clipped).
    val sign = (if (forward) 1 else -1) * direction
    val ms = if (reduceMotion) 0 else 250
    return (slideInHorizontally(tween(ms)) { w -> sign * w } + fadeIn(tween(ms))) togetherWith
        (slideOutHorizontally(tween(ms)) { w -> -sign * w } + fadeOut(tween(ms)))
}

@Composable
fun AnimatedVisibilityScope.transitionDecoration(
    style: ScreenTransition,
    forward: Boolean,
    direction: Int = 1,
    reduceMotion: Boolean = false,
): Modifier = Modifier

@Composable
fun layoutSign(): Int = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1 else 1
