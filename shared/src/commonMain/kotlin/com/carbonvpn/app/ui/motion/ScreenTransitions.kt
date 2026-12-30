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
    // vc59: restore every page-animation option as a real, distinct
    // transition. The vc54-vc58 shadow fix had collapsed all styles to
    // the same slide, so the picker preview and tab changes looked
    // identical whatever was chosen. Call sites keep SizeTransform
    // clip=false and transitionDecoration keeps ModulateAlpha, so card
    // shadows are not clipped by the page container.
    val sign = (if (forward) 1 else -1) * direction
    if (reduceMotion) return fadeIn(tween(0)) togetherWith fadeOut(tween(0))
    return when (style) {
        // محو: cross-fade only, no travel.
        ScreenTransition.Fade ->
            fadeIn(tween(280)) togetherWith fadeOut(tween(220))
        // لغزش: the new page slides over the old one, which stays put.
        ScreenTransition.Slide ->
            slideInHorizontally(tween(300)) { w -> sign * w } togetherWith
                fadeOut(tween(300), targetAlpha = 0.99f)
        // هل دادن: both pages travel together, full width, no gap.
        ScreenTransition.Push ->
            slideInHorizontally(tween(300)) { w -> sign * w } togetherWith
                slideOutHorizontally(tween(300)) { w -> -sign * w }
        // عمق: the new page rises from depth while the old one recedes.
        ScreenTransition.Depth ->
            (fadeIn(tween(320)) + scaleIn(tween(320), initialScale = 0.90f) +
                slideInHorizontally(tween(320)) { w -> sign * w / 3 }) togetherWith
                (fadeOut(tween(260)) + scaleOut(tween(260), targetScale = 0.92f))
        // کشسان: spring travel with a visible overshoot/settle.
        ScreenTransition.Elastic -> {
            val enter = spring<androidx.compose.ui.unit.IntOffset>(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow,
            )
            val exit = spring<androidx.compose.ui.unit.IntOffset>(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow,
            )
            slideInHorizontally(enter) { w -> sign * w } togetherWith
                slideOutHorizontally(exit) { w -> -sign * w }
        }
        // پرده: the new page drops in vertically like a curtain.
        ScreenTransition.Curtain ->
            slideInVertically(tween(340)) { h -> -h } togetherWith
                (fadeOut(tween(300)) + scaleOut(tween(300), targetScale = 0.98f))
        // چرخش: rotationY is applied by transitionDecoration; a short
        // travel + fade here keeps the flip readable.
        ScreenTransition.Flip ->
            (fadeIn(tween(340)) + slideInHorizontally(tween(340)) { w -> sign * w / 4 }) togetherWith
                (fadeOut(tween(300)) + slideOutHorizontally(tween(300)) { w -> -sign * w / 4 })
    }
}

@Composable
fun AnimatedVisibilityScope.transitionDecoration(
    style: ScreenTransition,
    forward: Boolean,
    direction: Int = 1,
    reduceMotion: Boolean = false,
): Modifier {
    val sign = (if (forward) 1 else -1) * direction
    // Flip needs a real 3D turn on the page itself. Entering pages turn
    // from edge-on to flat; leaving pages turn away to edge-on.
    val rotationY = if (style == ScreenTransition.Flip && !reduceMotion) {
        val value by transition.animateFloat(
            transitionSpec = { tween(340) },
            label = "page-flip",
        ) { state ->
            when (state) {
                EnterExitState.PreEnter -> sign * 72f
                EnterExitState.Visible -> 0f
                EnterExitState.PostExit -> -sign * 72f
            }
        }
        value
    } else {
        0f
    }
    return Modifier.graphicsLayer {
        compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.ModulateAlpha
        alpha = 1f
        this.rotationY = rotationY
        cameraDistance = 18f * density
        transformOrigin = TransformOrigin(0.5f, 0.5f)
    }
}

@Composable
fun layoutSign(): Int = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1 else 1
