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

const val PageAnimationMs = 220
const val FlipAnimationMs = 360

fun screenTransition(
    style: ScreenTransition,
    forward: Boolean,

    direction: Int = 1,

    reduceMotion: Boolean = false,
): ContentTransform {
    if (reduceMotion) return fadeIn(tween(1)) togetherWith fadeOut(tween(1))
    val sign = (if (forward) 1 else -1) * direction
    return when (style) {
        ScreenTransition.Fade -> fadeIn(tween(PageAnimationMs)) togetherWith fadeOut(tween(PageAnimationMs))

        ScreenTransition.Slide ->
            (slideInHorizontally(tween(PageAnimationMs)) { w -> sign * w / 3 }) togetherWith
                (slideOutHorizontally(tween(PageAnimationMs)) { w -> -sign * w / 3 })

        ScreenTransition.Push ->
            (slideInHorizontally(tween(PageAnimationMs)) { w -> sign * w }) togetherWith
                (slideOutHorizontally(tween(PageAnimationMs)) { w -> -sign * w / 3 })

        ScreenTransition.Depth -> if (forward) {
            (scaleIn(tween(PageAnimationMs), initialScale = 0.88f)) togetherWith
                (scaleOut(tween(PageAnimationMs), targetScale = 1.12f))
        } else {
            (scaleIn(tween(PageAnimationMs), initialScale = 1.12f)) togetherWith
                (scaleOut(tween(PageAnimationMs), targetScale = 0.88f))
        }

        ScreenTransition.Elastic ->
            (
                slideInVertically(
                    spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
                ) { h -> h / 8 } +
                    scaleIn(
                        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
                        initialScale = 0.9f,
                    )
                ) togetherWith
                (scaleOut(tween(PageAnimationMs), targetScale = 0.96f))

        ScreenTransition.Curtain -> if (forward) {
            (slideInVertically(tween(PageAnimationMs)) { h -> h / 2 }) togetherWith
                (scaleOut(tween(PageAnimationMs), targetScale = 0.94f))
        } else {
            (scaleIn(tween(PageAnimationMs), initialScale = 0.94f)) togetherWith
                (slideOutVertically(tween(PageAnimationMs)) { h -> h / 2 })
        }

        ScreenTransition.Flip -> fadeIn(tween(FlipAnimationMs)) togetherWith fadeOut(tween(FlipAnimationMs))
    }
}

@Composable
fun AnimatedVisibilityScope.transitionDecoration(
    style: ScreenTransition,
    forward: Boolean,
    direction: Int = 1,
    reduceMotion: Boolean = false,
): Modifier {
    if (style != ScreenTransition.Flip || reduceMotion) return Modifier
    val sign = (if (forward) 1 else -1) * direction
    val angle by transition.animateFloat(
        transitionSpec = { tween(FlipAnimationMs) },
        label = "flip-angle",
    ) { state ->
        when (state) {
            EnterExitState.PreEnter -> 78f * sign
            EnterExitState.Visible -> 0f
            EnterExitState.PostExit -> -78f * sign
        }
    }
    return Modifier.graphicsLayer {
        rotationY = angle

        cameraDistance = 14f * density
        transformOrigin = TransformOrigin(if (sign > 0) 0.15f else 0.85f, 0.5f)

        compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.ModulateAlpha
    }
}

@Composable
fun layoutSign(): Int = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1 else 1

