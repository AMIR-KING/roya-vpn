@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.carbonvpn.app.ui.update

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.carbonvpn.app.data.update.UpdateChecker
import com.carbonvpn.app.data.update.UpdateInfo
import com.carbonvpn.app.domain.model.AppDesign
import com.carbonvpn.app.platform.AppInfo
import com.carbonvpn.app.shared.resources.Res
import com.carbonvpn.app.shared.resources.update_action_later
import com.carbonvpn.app.shared.resources.update_action_update
import com.carbonvpn.app.shared.resources.update_available_title
import com.carbonvpn.app.shared.resources.update_downloading
import com.carbonvpn.app.shared.resources.update_failed
import com.carbonvpn.app.shared.resources.update_open_page
import com.carbonvpn.app.shared.resources.update_verifying
import com.carbonvpn.app.shared.resources.update_whats_new
import com.carbonvpn.app.ui.roya.Roya
import com.carbonvpn.app.ui.roya.RoyaType
import com.carbonvpn.app.ui.format.ltrIsolate
import com.carbonvpn.app.ui.glass.Glass
import com.carbonvpn.app.ui.glass.GlassIcons
import com.carbonvpn.app.ui.glass.GlassType
import com.carbonvpn.app.ui.glass.glassHighlight
import com.carbonvpn.app.ui.glass.glassPress
import com.carbonvpn.app.ui.noir.Noir
import com.carbonvpn.app.ui.noir.NoirButton
import com.carbonvpn.app.ui.noir.NoirButtonKind
import com.carbonvpn.app.ui.noir.NoirShapes
import com.carbonvpn.app.ui.noir.NoirType
import com.carbonvpn.app.ui.noir.noirHair
import com.carbonvpn.app.ui.platform.LocalPlatform
import com.carbonvpn.app.ui.platform.Platform
import com.carbonvpn.app.ui.platform.appVerticalScroll
import com.carbonvpn.app.ui.theme.CarbonGradients
import com.carbonvpn.app.ui.theme.LocalAppDesign
import com.carbonvpn.app.ui.theme.PixelMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import com.carbonvpn.app.ui.components.seated

/** What every design's update message shares: the words, and what its two buttons do. */
@Stable
internal class UpdateOffer(val info: UpdateInfo, private val platform: Platform, private val scope: CoroutineScope, private val dismiss: () -> Unit) {
    var progress by mutableStateOf<Float?>(null)
        private set
    var failed by mutableStateOf(false)
        private set
    val busy get() = progress != null
    private val installable = platform.canInstallUpdate(info)

    private var job: Job? = null
    var startedAt by mutableStateOf(0L)
        private set
    fun later() { if (!busy) dismiss() }
    fun cancel() { job?.cancel(); job = null; progress = null }

    fun take() {
        if (busy) return
        // vc113: always download inside the app; never open browser/GitHub.
        if (installable) {
            failed = false
            progress = 0f
            startedAt = com.carbonvpn.app.platform.currentTimeMillis(); job = scope.launch { platform.installUpdate(info) { done -> progress = done }.onFailure { progress = null; failed = true } }
        } else {
            failed = true
        }
    }
}

@Composable
fun UpdateDialog(info: UpdateInfo, onDismiss: () -> Unit) {
    val platform = LocalPlatform.current
    val scope = rememberCoroutineScope()
    val offer = remember(info) { UpdateOffer(info, platform, scope, onDismiss) }
    Dialog(onDismissRequest = offer::later, properties = DialogProperties(usePlatformDefaultWidth = false)) { UpdateCard(offer) }
}

@Composable
internal fun UpdateCard(offer: UpdateOffer) {
    val still = !Noir.motion.animate
    val pop = remember { Animatable(if (still) 1f else 0f) }
    LaunchedEffect(Unit) { pop.animateTo(1f, spring(0.72f, 420f)) }
    Box(
        Modifier.padding(horizontal = 22.dp, vertical = 28.dp).widthIn(max = 420.dp).graphicsLayer {
            val p = pop.value
            scaleX = 0.92f + 0.08f * p; scaleY = scaleX; alpha = p.coerceIn(0f, 1f)
        },
    ) {
        when (LocalAppDesign.current) {
            AppDesign.Noir -> NoirUpdate(offer)
            AppDesign.Ocean -> NoirUpdate(offer)
        }
    }
}

@Composable private fun fa() = Locale.current.language == "fa"

/** "You have 4.1.0", under the new version's number. */
@Composable private fun haveText() = if (fa()) "نسخهٔ شما ${ltrIsolate(AppInfo.versionName)}" else "You have ${AppInfo.versionName}"

@Composable private fun title() = stringResource(Res.string.update_available_title)
@Composable private fun takeText(o: UpdateOffer) = stringResource(Res.string.update_action_update)
@Composable private fun laterText() = stringResource(Res.string.update_action_later)
@Composable private fun workText(done: Float) =
    if (done >= 1f) stringResource(Res.string.update_verifying) else stringResource(Res.string.update_downloading, ltrIsolate("${(done * 100).toInt()}%"))

/** The news, in the app's own language, a line for each with the design's mark before it. */
@Composable
private fun News(o: UpdateOffer, style: TextStyle, ink: Color, max: androidx.compose.ui.unit.Dp = 260.dp, mark: @Composable () -> Unit) {
    val persian = fa()
    val lines = remember(o.info, persian) { UpdateChecker.notesIn(o.info.releaseNotes, persian) }
    if (lines.isEmpty()) return
    val tones = listOf(Color(0xFF0A84FF), Color(0xFFFF375F), Color(0xFFBF5AF2), Color(0xFF30D158), Color(0xFFFF9F0A), Color(0xFF32ADE6))
    val icons = listOf(GlassIcons.List, GlassIcons.Search, GlassIcons.More, GlassIcons.CheckCircle, GlassIcons.Bolt, GlassIcons.Cloud)
    // vc123 changelog each own icon card, scrollable if many.
    Column(Modifier.fillMaxWidth().heightIn(max = max).appVerticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        lines.forEachIndexed { index, line ->
            val tone = tones[index % tones.size]
            Row(
                Modifier.fillMaxWidth().clip(androidx.compose.foundation.shape.RoundedCornerShape(20.dp))
                    .background(Noir.colors.raised).border(1.dp, tone.copy(alpha = 0.35f), androidx.compose.foundation.shape.RoundedCornerShape(20.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(42.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(13.dp))
                        .background(Brush.verticalGradient(listOf(lerp(tone, Color.White, 0.22f), tone, lerp(tone, Color.Black, 0.13f)))),
                    contentAlignment = Alignment.Center,
                ) { Icon(icons[index % icons.size], null, tint = Color.White, modifier = Modifier.size(22.dp)) }
                Text(line, style = style, color = ink, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun Failure(o: UpdateOffer, style: TextStyle, color: Color) { if (o.failed) Text(stringResource(Res.string.update_failed), style = style, color = color) }

/** The letters a version is written with, five dots by seven. */
private val Digits = mapOf(
    '0' to intArrayOf(14, 17, 17, 17, 17, 17, 14), '1' to intArrayOf(4, 12, 4, 4, 4, 4, 14), '2' to intArrayOf(14, 17, 1, 2, 4, 8, 31),
    '3' to intArrayOf(31, 2, 4, 2, 1, 17, 14), '4' to intArrayOf(2, 6, 10, 18, 31, 2, 2), '5' to intArrayOf(31, 16, 30, 1, 1, 17, 14),
    '6' to intArrayOf(6, 8, 16, 30, 17, 17, 14), '7' to intArrayOf(31, 1, 2, 4, 8, 8, 8), '8' to intArrayOf(14, 17, 17, 14, 17, 17, 14),
    '9' to intArrayOf(14, 17, 17, 15, 1, 2, 12), '.' to intArrayOf(0, 0, 0, 0, 0, 1, 1),
)

/** Which dots spell [version], as column and row, and how many columns it takes. */
private fun spell(version: String): Pair<List<Pair<Int, Int>>, Int> {
    val dots = ArrayList<Pair<Int, Int>>()
    var x = 0
    for (ch in version) {
        val rows = Digits[ch] ?: continue
        val wide = if (ch == '.') 1 else 5
        rows.forEachIndexed { j, bits -> for (i in 0 until wide) if (bits shr (wide - 1 - i) and 1 == 1) dots += (x + i) to j }
        x += wide + 1
    }
    return dots to (x - 1).coerceAtLeast(1)
}

@Composable
private fun rememberSeconds(): () -> Float {
    if (!Noir.motion.animate) return { 1.2f }
    val t = rememberInfiniteTransition(label = "update").animateFloat(0f, 60f, infiniteRepeatable(tween(60_000, easing = LinearEasing), RepeatMode.Restart), label = "s")
    return { t.value }
}

// ---- Noir: the home screen's dots spell the new version, and fill as it comes down. ----

@Composable
private fun NoirUpdate(o: UpdateOffer) {
    val c = Noir.colors
    val shape = NoirShapes.card()
    val time = rememberSeconds()
    val done by animateFloatAsState(o.progress ?: 0f, tween(300), label = "done")
    Column(Modifier.fillMaxWidth().seated(shape = shape, fill = c.sheet)) {
        Canvas(Modifier.fillMaxWidth().height(168.dp).background(c.ground)) {
            val (dots, wide) = spell(o.info.versionName)
            val cols = maxOf(29, wide + 6)
            val step = size.width / (cols + 1)
            val rows = (size.height / step).toInt()
            val left = (cols - wide) / 2
            val top = (rows - 7) / 2
            val lit = dots.toHashSet()
            val t = time()
            for (j in 0 until rows) for (i in 0 until cols) {
                val on = (i - left to j - top) in lit
                val wave = (sin(t * 2.2f - i * 0.34f - j * 0.22f) + 1f) / 2f
                val at = Offset((i + 1) * step, (size.height - (rows - 1) * step) / 2f + j * step)
                val reached = !o.busy || i / cols.toFloat() <= done
                val color = when {
                    on && reached -> lerp(c.accent, c.text, 0.25f * wave)
                    on -> c.accent.copy(alpha = 0.28f)
                    o.busy && reached -> c.accent.copy(alpha = 0.20f)
                    else -> c.text.copy(alpha = 0.05f + 0.05f * wave)
                }
                drawCircle(color, step * (if (on) 0.36f + 0.05f * wave else 0.24f), at)
            }
        }
        Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title(), style = NoirType.title(23.sp), color = c.text)
                Text(haveText(), style = NoirType.body(14.sp), color = c.text2)
            }
            News(o, NoirType.body(14.5.sp).copy(lineHeight = 22.sp), c.text2) { Box(Modifier.size(5.dp).clip(NoirShapes.pill).background(c.accent)) }
            Failure(o, NoirType.body(13.5.sp), c.bad)
            val p = o.progress
            if (p != null) {
                // vc123 in-app download card: progress/size/speed/cancel/install.
                val faDl = fa()
                val elapsedSec = ((com.carbonvpn.app.platform.currentTimeMillis() - o.startedAt) / 1000.0).coerceAtLeast(0.1)
                val totalMb = 234.0
                val doneMb = totalMb * p
                val speed = if (p > 0f) doneMb / elapsedSec else 0.0
                fun fmt(v: Double) = ((v * 10).toInt() / 10.0).toString()
                Column(
                    Modifier.fillMaxWidth().clip(androidx.compose.foundation.shape.RoundedCornerShape(22.dp))
                        .background(c.raised).border(1.dp, c.accent.copy(alpha = 0.4f), androidx.compose.foundation.shape.RoundedCornerShape(22.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            Modifier.size(46.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(999.dp)).background(c.accent),
                            contentAlignment = Alignment.Center,
                        ) { Icon(GlassIcons.Download, null, tint = Color.White, modifier = Modifier.size(24.dp)) }
                        Text(
                            if (p >= 1f) (if (faDl) "در حال نصب…" else "Installing…")
                            else if (faDl) "در حال دانلود به‌روزرسانی…" else "Downloading update…",
                            style = NoirType.label(16.sp, FontWeight.Bold), color = c.text, modifier = Modifier.weight(1f),
                        )
                        Text(ltrIsolate("${(p * 100).toInt()}%"), style = NoirType.mono(24.sp, FontWeight.Bold), color = c.accent)
                    }
                    Box(Modifier.fillMaxWidth().height(10.dp).clip(NoirShapes.pill).background(c.raised3)) {
                        Box(Modifier.fillMaxWidth(p.coerceIn(0f, 1f)).fillMaxHeight().clip(NoirShapes.pill).background(c.accent))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            ltrIsolate("${fmt(doneMb)} / ${fmt(totalMb)} MB") + " · " + ltrIsolate("${fmt(speed)} MB/s"),
                            style = NoirType.caption(12.sp), color = c.text2, modifier = Modifier.weight(1f), maxLines = 1,
                        )
                        if (p < 1f) Box(
                            Modifier.clip(NoirShapes.pill).border(1.dp, c.bad.copy(alpha = 0.6f), NoirShapes.pill)
                                .clickable(role = Role.Button) { o.cancel() }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text(if (faDl) "✕ لغو دانلود" else "✕ Cancel", style = NoirType.caption(12.sp, FontWeight.SemiBold), color = c.bad, maxLines = 1)
                        }
                    }
                }
            } else Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NoirButton(laterText(), o::later, Modifier.weight(0.8f), kind = NoirButtonKind.Secondary)
                NoirButton(takeText(o), o::take, Modifier.weight(1.2f), kind = NoirButtonKind.Accent)
            }
        }
    }
}






// ---- Liquid Glass: a card like the system's own, with the app's icon and a ring that fills. ----



/** Carbon's C, drawn to fill its box. */
@Composable
private fun CarbonC(color: Color, modifier: Modifier) = Canvas(modifier) {
    val k = min(size.width / 240f, size.height / 290.14f)
    val x = (size.width - 240f * k) / 2f
    val y = (size.height - 290.14f * k) / 2f
    fun at(px: Float, py: Float) = Offset(x + (px - 136.04f) * k, y + (py - 110.93f) * k)
    val points = listOf(at(188.03f, 110.93f), at(332.02f, 110.93f), at(375.96f, 164.35f), at(188.03f, 164.35f), at(188.03f, 346.58f), at(375.96f, 346.58f), at(332.02f, 401.07f), at(136.04f, 401.07f), at(136.04f, 164.35f))
    drawPath(Path().apply { points.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }; close() }, color)
}

// ---- Roya: tiles of its own, the first one filling as it comes down. ----



// ---- Pixel: Material's own expressive shapes and wave. ----



@Composable
private fun Tag(text: String, fill: Color, ink: Color) = Box(Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(50)).background(fill).padding(horizontal = 13.dp, vertical = 6.dp)) {
    Text(ltrIsolate(text), style = MaterialTheme.typography.labelLarge, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

// ---- Old: the first design's gradient on top, a plain card below. ----


