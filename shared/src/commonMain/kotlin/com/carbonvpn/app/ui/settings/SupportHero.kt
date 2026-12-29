package com.carbonvpn.app.ui.settings

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.carbonvpn.app.domain.model.AppDesign
import com.carbonvpn.app.ui.theme.LocalAppDesign
import com.carbonvpn.app.ui.theme.geistMonoFamily
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

private const val COLS = 25
private const val ROWS = 15
private const val TAU = (2 * PI).toFloat()
private val HEART = listOf(
    "..###...###..",
    ".#####.#####.",
    "#############",
    "#############",
    "#############",
    ".###########.",
    "..#########..",
    "...#######...",
    "....#####....",
    ".....###.....",
    "......#......",
)
private val Rose = Color(0xFFFF6F9F)

/** The heart of the support page, drawn the way the chosen design draws everything else. */
@Composable
internal fun SupportHero(look: AiLook, still: Boolean, modifier: Modifier) {
    val beat: State<Float> = if (still) remember { mutableFloatStateOf(0.1f) }
        else rememberInfiniteTransition(label = "heart").animateFloat(0f, 1f, infiniteRepeatable(tween(2_400, easing = LinearEasing)), label = "beat")
    when (LocalAppDesign.current) {
        AppDesign.Noir -> DotHeart(look.text, beat, still, modifier)
        AppDesign.Ocean -> RingHeart(look.accent, beat, modifier)
    }
}

/** Two quick beats and a rest, about 1. */
private fun thump(t: Float): Float {
    fun kick(at: Float) = (t - at).let { if (it < 0f) 0f else exp(-it * 14f) * sin(min(it * 14f, PI.toFloat())) }
    return 1f + 0.26f * kick(0.04f) + 0.16f * kick(0.22f)
}

/** A heart about [c], [r] from its middle to its side. */
private fun heart(c: Offset, r: Float): Path = Path().apply {
    fun x(v: Float) = c.x + v * r
    fun y(v: Float) = c.y + v * r
    moveTo(x(0f), y(0.92f))
    cubicTo(x(-0.30f), y(0.66f), x(-1f), y(0.24f), x(-1f), y(-0.30f))
    cubicTo(x(-1f), y(-0.66f), x(-0.74f), y(-0.88f), x(-0.48f), y(-0.88f))
    cubicTo(x(-0.26f), y(-0.88f), x(-0.08f), y(-0.76f), x(0f), y(-0.54f))
    cubicTo(x(0.08f), y(-0.76f), x(0.26f), y(-0.88f), x(0.48f), y(-0.88f))
    cubicTo(x(0.74f), y(-0.88f), x(1f), y(-0.66f), x(1f), y(-0.30f))
    cubicTo(x(1f), y(0.24f), x(0.30f), y(0.66f), x(0f), y(0.92f))
    close()
}

/** Noir: a heart in the home screen's dots, with a beat that runs outwards from its middle. */
@Composable
private fun DotHeart(dot: Color, beat: State<Float>, still: Boolean, modifier: Modifier) {
    Canvas(modifier.height(190.dp)) {
        val step = min(size.width / COLS, size.height / ROWS)
        val left = (size.width - step * COLS) / 2f
        for (row in 0 until ROWS) for (col in 0 until COLS) {
            val inside = HEART.getOrNull(row - (ROWS - HEART.size) / 2)?.getOrNull(col - (COLS - HEART[0].length) / 2) == '#'
            val center = Offset(left + (col + 0.5f) * step, (row + 0.5f) * step)
            if (!inside) { drawCircle(dot.copy(alpha = 0.09f), step * 0.30f, center); continue }
            val wave = if (still) 0.6f else (sin((beat.value * 2 - hypot(col - (COLS - 1) / 2f, row - (ROWS - 1) / 2f) / 8f) * PI.toFloat()) + 1f) / 2f
            drawCircle(Rose.copy(alpha = 0.45f + 0.55f * wave), step * (0.31f + 0.09f * wave), center)
        }
    }
}

/** 8-bit: an extra life over a brick floor, with coins jumping on both sides. */


/** ASCII: the heart as a terminal would print it, in a few frames laid out once. */


/** Liquid Glass: a drop of rose glass that takes the light on its upper left. */


/** Roya: one flat heart sending out rings of itself across its tile. */
@Composable
private fun RingHeart(ink: Color, beat: State<Float>, modifier: Modifier) {
    Canvas(modifier.height(170.dp).clip(androidx.compose.ui.graphics.RectangleShape)) {
        val r = size.height * 0.30f
        for (k in 0..3) {
            val t = (k + beat.value) / 4f
            drawPath(heart(center, r * (1f + t * 1.9f)), ink.copy(alpha = 0.34f * (1f - t)), style = Stroke(2.5.dp.toPx()))
        }
        drawPath(heart(center, r * thump(beat.value)), ink)
    }
}

/** Pixel: Material's own soft shapes. Each turns by one of its own steps a beat, so it never seems to jump back. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ShapeHeart(beat: State<Float>, modifier: Modifier) {
    val m = MaterialTheme.colorScheme
    Box(modifier.height(190.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.size(180.dp).graphicsLayer { rotationZ = beat.value * 30f }.clip(MaterialShapes.Cookie12Sided.toShape()).background(m.primaryContainer))
        Box(Modifier.align(Alignment.TopStart).size(46.dp).graphicsLayer { rotationZ = -beat.value * 90f }.clip(MaterialShapes.Cookie4Sided.toShape()).background(m.tertiaryContainer))
        Box(Modifier.align(Alignment.BottomEnd).size(38.dp).graphicsLayer { rotationZ = beat.value * 90f }.clip(MaterialShapes.Clover4Leaf.toShape()).background(m.secondaryContainer))
        Canvas(Modifier.size(104.dp)) { drawPath(heart(center, size.minDimension * 0.44f * thump(beat.value)), m.primary) }
    }
}
