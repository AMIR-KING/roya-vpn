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
    // Fade is applied once by transitionDecoration's ModulateAlpha
    // layer; a second fadeIn/fadeOut alpha double-blends card shadows
    // into halos and blinks on return. Slide stays 250ms simultaneous.
    return slideInHorizontally(tween(ms)) { w -> sign * w } togetherWith
        slideOutHorizontally(tween(ms)) { w -> -sign * w }
}

@Composable
fun AnimatedVisibilityScope.transitionDecoration(
    style: ScreenTransition,
    forward: Boolean,
    direction: Int = 1,
    reduceMotion: Boolean = false,
): Modifier {
    // Vc56 root fix, every page/subpage: page alpha is CONSTANT. The
    // old 0->1 fade made every seated card shadow blink/pop on entry
    // (Settings included) because the shadow sits outside the card.
    // The 250ms slide animation above is unchanged; shadows/borders
    // render at their final strength from the first frame.
    return Modifier.graphicsLayer {
        compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.ModulateAlpha
        alpha = 1f
    }
}

@Composable
fun layoutSign(): Int = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1 else 1
