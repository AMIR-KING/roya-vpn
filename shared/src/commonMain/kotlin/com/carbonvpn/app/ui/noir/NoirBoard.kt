package com.carbonvpn.app.ui.noir

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.fadeIn
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.carbonvpn.app.domain.model.NoirBoard
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

private const val Letters = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
private val FlipEase = CubicBezierEasing(0.2f, 0.7f, 0.3f, 1f)
private const val MinCells = 10
private const val MaxCells = 12
private const val PlainMax = 18

internal object NoirBoardText {
    const val OFFLINE = "OFFLINE"
    const val CONNECTING = "CONNECTING"
    const val ONLINE = "ONLINE"
    const val LOCATING = "LOCATING"

    private val short = mapOf(
        "US" to "USA",
        "GB" to "UK",
        "AE" to "UAE",
        "HK" to "HONG KONG",
        "MO" to "MACAO",
        "BA" to "BOSNIA",
        "CD" to "DR CONGO",
        "CG" to "CONGO",
        "DO" to "DOMINICAN",
        "ZA" to "S AFRICA",
        "SA" to "SAUDI",
        "CF" to "C AFRICA",
        "PS" to "PALESTINE",
        "VA" to "VATICAN",
        "MM" to "MYANMAR",
        "CI" to "IVORY COAST",
        "TT" to "TRINIDAD",
        "KN" to "ST KITTS",
        "VC" to "ST VINCENT",
        "AG" to "ANTIGUA",
        "PG" to "PAPUA",
        "MK" to "MACEDONIA",
        "LI" to "LIECHTENSTN",
    )

    private val special = mapOf(
        'ß' to "SS", 'ẞ' to "SS", 'Æ' to "AE", 'æ' to "AE", 'Ø' to "O", 'ø' to "O", 'Œ' to "OE", 'œ' to "OE",
        'Ł' to "L", 'ł' to "L", 'Đ' to "D", 'đ' to "D", 'Ð' to "D", 'ð' to "D", 'Þ' to "TH", 'þ' to "TH",
        'ı' to "I", 'Ħ' to "H", 'ħ' to "H",
    )

    fun fold(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val decomposed = java.text.Normalizer.normalize(raw.trim(), java.text.Normalizer.Form.NFD)
        val out = StringBuilder()
        for (ch in decomposed) {
            when {
                ch.category == CharCategory.NON_SPACING_MARK -> Unit
                ch in 'A'..'Z' || ch in '0'..'9' || ch == '-' -> out.append(ch)
                ch in 'a'..'z' -> out.append(ch.uppercaseChar())
                ch == ' ' || ch == ',' || ch == '/' || ch == '_' || ch == '&' -> out.append(' ')
                ch == '.' || ch == '\'' || ch == '’' || ch == '(' || ch == ')' -> Unit
                else -> out.append(special[ch] ?: return null)
            }
        }
        val text = out.toString().split(' ').filter { it.isNotEmpty() }.joinToString(" ")
        return text.takeIf { t -> t.any { it in 'A'..'Z' } }
    }

    fun country(code: String?): String? {
        val cc = code?.trim()?.uppercase()?.takeIf { it.length == 2 && it.all { ch -> ch in 'A'..'Z' } } ?: return null
        short[cc]?.let { return it }
        val name = runCatching {
            java.util.Locale.Builder().setRegion(cc).build().getDisplayCountry(java.util.Locale.ENGLISH)
        }.getOrNull()
        return fold(name)
    }

    /** Names a sign should not spell in full, or that arrive written another way. */
    private val cities = mapOf(
        "NEW YORK CITY" to "NEW YORK", "NEWYORK" to "NEW YORK", "NYC" to "NEW YORK", "NEW YORK NY" to "NEW YORK",
        "WASHINGTON DC" to "WASHINGTON", "FRANKFURT MAIN" to "FRANKFURT", "FRANKFURT A M" to "FRANKFURT",
    )

    /** Where the name proper ends: "Frankfurt am Main", "Stratford upon Avon". */
    private val tail = Regex("(?<=[A-Z]{4}) (AM|AN DER|AN DEM|IM|BEI|OB DER|UPON|ON THE|SUR|DEL|DE LA|DISTRICT|PROVINCE|REGION|BOROUGH)( .*)?$")

    /** A city as a sign has it: no river, no district, no state after it. */
    fun city(raw: String?): String? {
        val name = fold(raw?.substringBefore('(')?.substringBefore(',')?.substringBefore('/')) ?: return null
        return cities[name] ?: name.replace(tail, "").let { cities[it] ?: it }
    }

    /** The same, but as it is written in a sentence: "Frankfurt am Main" is Frankfurt there too. */
    fun plain(raw: String): String {
        val sign = city(raw) ?: return raw
        val own = raw.substringBefore('(').substringBefore(',').trim()
        return if (sign == "NEW YORK") "New York" else own.split(' ').take(sign.count { it == ' ' } + 1).joinToString(" ")
    }

    /** One line, or two for a name of several words that would have to be written small. */
    fun lines(text: String, most: Int): List<String> {
        val words = text.split(' ').filter { it.isNotEmpty() }
        if (text.length <= most || words.size < 2) return listOf(fit(text, most))
        val at = (words.size - 1 downTo 1).minBy { i -> max(words.take(i).joinToString(" ").length, words.drop(i).joinToString(" ").length) }
        return listOf(words.take(at), words.drop(at)).map { fit(it.joinToString(" "), most) }
    }

    fun exit(city: String?, countryCode: String?, country: String?): String =
        city(city) ?: country(countryCode) ?: fold(country) ?: ONLINE

    /** Words that mean nothing at the end of a name. */
    private val loose = setOf("AM", "AN", "DE", "DU", "DEL", "DER", "DEN", "LA", "LE", "ON", "OF", "THE", "AND", "UND", "SUR", "UPON", "DI", "DA", "DO", "EL")

    fun fit(text: String, cells: Int): String {
        if (text.length <= cells) return text
        val words = text.split(' ').filter { it.isNotEmpty() }
        var built = ""
        for (word in words) {
            val next = if (built.isEmpty()) word else "$built $word"
            if (next.length > cells) break
            built = next
        }
        while (built.substringAfterLast(' ', "") in loose) built = built.substringBeforeLast(' ')
        if (built.length >= 4) return built
        if (words.size == 2 && words[1].length + 2 <= cells) return "${words[0][0]} ${words[1]}"
        val longest = words.filter { it.length <= cells }.maxByOrNull { it.length }
        if (longest != null && longest.length >= 4) return longest
        return text.take(cells).trimEnd()
    }
}

@Composable
internal fun NoirBoardDisplay(
    text: String,
    tone: Color,
    description: String,
    modifier: Modifier = Modifier,
    replay: Int = 0,
    onClick: (() -> Unit)? = null,
    flagColors: List<Color> = emptyList(),
    flagActive: Boolean = false,
) {
    val look = LocalNoirLook.current
    val shown by animateColorAsState(tone, look.motion.tween(600), label = "noir-board-tone")
    val base = modifier
        .fillMaxWidth()
        .then(
            if (onClick != null) {
                Modifier.clickable(interactionSource = null, indication = null, onClick = onClick)
            } else {
                Modifier
            },
        )
        .clearAndSetSemantics { contentDescription = description }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        // A split-flap board belongs to Noir; the other two say the city in their own way.
        when (look.prefs.board) {
            NoirBoard.Flap -> FlapBoard(text, shown, replay, base, flagColors, flagActive)
            NoirBoard.Plain -> PlainBoard(text, shown, base)
        }
    }
}

private object BoardSettledState { var last: String? = null }

@Composable
private fun FlapBoard(text: String, tone: Color, replay: Int, modifier: Modifier, flagColors: List<Color> = emptyList(), flagActive: Boolean = false) {
    val look = LocalNoirLook.current
    val c = look.colors
    val motion = look.motion
    val density = LocalDensity.current
    BoxWithConstraints(modifier) {
        val gap = 4.dp
        val fit = ((maxWidth + gap) / (28.dp + gap)).toInt()
        val cells = fit.coerceIn(MinCells, MaxCells)
        val cellWidth = (maxWidth - gap * (cells - 1)) / cells
        val cellHeight = (cellWidth * 1.4f).coerceIn(38.dp, 54.dp)
        val target = NoirBoardText.fit(text, cells).trimEnd()
        val style = NoirType.wide(with(density) { (cellWidth.toPx() * 0.66f).toSp() })
        var settled by remember { mutableStateOf(target) }
        var seenReplay by remember { mutableIntStateOf(replay) }
        var frame by remember { mutableIntStateOf(-1) }
        var salt by remember { mutableIntStateOf(0) }
        val total = max(21, 3 + 2 * (cells - 1)) + 1
        LaunchedEffect(target, replay) {
            if (target == settled && replay == seenReplay) return@LaunchedEffect
            settled = target
            seenReplay = replay
            if (motion.reduced) {
                frame = -1
                return@LaunchedEffect
            }
            salt = Random.nextInt(Letters.length)
            for (f in 0..total) {
                frame = f
                delay(motion.ms(52).toLong())
            }
            frame = -1
        }
        val top = c.raised2
        val topEnd = lerp(c.raised2, c.raised, 0.45f)
        val bottom = c.raised
        val bottomEnd = lerp(c.raised, c.ground, 0.55f)
        val shape = NoirShapes.tiny()
        val enter = if (motion.reduced) {
            EnterTransition.None
        } else {
            expandHorizontally(motion.tween(260), expandFrom = Alignment.Start) + fadeIn(motion.tween(260))
        }
        val exit = if (motion.reduced) {
            ExitTransition.None
        } else {
            shrinkHorizontally(motion.tween(220), shrinkTowards = Alignment.Start) + fadeOut(motion.tween(160))
        }
        // CityLetters (exact copied spec): separated tiles, flag colour
        // cycle black/red/gold with phase per letter, flip 420ms with
        // 55ms delay per letter, font 24/19/15 by length, height 52,
        // radius 14, gap 7, border 1.5.
        val letters = settled.filter { it != ' ' }
        val fontSize = when {
            letters.length <= 6 -> 24.sp
            letters.length <= 9 -> 19.sp
            else -> 15.sp
        }
        Row(
            Modifier.align(Alignment.Center),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            letters.forEachIndexed { i, ch ->
                // Vc61: OFFLINE = gray readable tiles, no flag colours.
                // Flag colours only while connected/connecting.
                val cycle = if (flagActive && flagColors.isNotEmpty()) flagColors
                    else if (c.dark) listOf(Color(0xFF3A3F47), Color(0xFF2E333B), Color(0xFF454B54))
                    else listOf(Color(0xFFD8DCE2), Color(0xFFC9CED6), Color(0xFFE3E7ED))
                // Vc61: returning Home never replays the flip; only a
                // real city/country change animates from zero.
                val alreadySettled = BoardSettledState.last == settled
                val phase = remember { Animatable(if (alreadySettled) 1f else 0f) }
                LaunchedEffect(settled) {
                    if (BoardSettledState.last == settled) {
                        phase.snapTo(1f)
                        return@LaunchedEffect
                    }
                    phase.snapTo(0f)
                    delay((i * 55).toLong())
                    phase.animateTo(1f, tween(420, easing = FlipEase))
                    BoardSettledState.last = settled
                }
                val tileColor by animateColorAsState(
                    cycle[(i + (phase.value * 3).toInt()) % cycle.size],
                    tween(420, delayMillis = i * 55),
                    label = "city-tile-$i",
                )
                // vc62-city-letters-v1: white/light flag phase becomes a
                // light-gray tile with a dark letter, never invisible.
                val rawLum = 0.299f * tileColor.red + 0.587f * tileColor.green + 0.114f * tileColor.blue
                val shownTile = if (rawLum > 0.85f) Color(0xFFE5E7EB) else tileColor
                val lum = 0.299f * shownTile.red + 0.587f * shownTile.green + 0.114f * shownTile.blue
                Box(
                    Modifier
                        .height(52.dp)
                        .weight(1f, fill = false)
                        .clip(RoundedCornerShape(14.dp))
                        .background(shownTile)
                        .border(1.5.dp, if (rawLum > 0.85f) Color(0xFFB6BCC6) else Color.White.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 8.dp)
                        .graphicsLayer {
                            rotationX = (1f - phase.value) * -84f
                            cameraDistance = 12f
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        ch.toString(),
                        style = NoirType.wide(fontSize),
                        color = if (lum > 0.62f) Color(0xFF111827) else Color.White,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun FlapCell(
    ch: Char,
    tone: Color,
    style: TextStyle,
    height: Dp,
    shape: Shape,
    top: Color,
    topEnd: Color,
    bottom: Color,
    bottomEnd: Color,
    motion: NoirMotion,
    modifier: Modifier,
) {
    val split = if (Noir.colors.dark) Color.Black.copy(alpha = 0.8f) else Noir.colors.ground.copy(alpha = 0.95f)
    val flip = remember { Animatable(0f) }
    var shown by remember { mutableStateOf(ch) }
    LaunchedEffect(ch) {
        if (ch == shown) return@LaunchedEffect
        shown = ch
        if (motion.reduced) return@LaunchedEffect
        flip.snapTo(-84f)
        flip.animateTo(0f, motion.tween(120, FlipEase))
    }
    Box(
        modifier
            .height(height)
            .clip(shape)
            .drawWithContent {
                val half = size.height / 2f
                drawRect(
                    Brush.verticalGradient(listOf(top, topEnd), startY = 0f, endY = half),
                    size = Size(size.width, half),
                )
                drawRect(
                    Brush.verticalGradient(listOf(bottom, bottomEnd), startY = half, endY = size.height),
                    topLeft = Offset(0f, half),
                    size = Size(size.width, size.height - half),
                )
                drawContent()
                val line = 1.dp.toPx()
                drawRect(
                    split,
                    topLeft = Offset(0f, half - line / 2f),
                    size = Size(size.width, line),
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            if (shown == ' ') "" else shown.toString(),
            style = style,
            color = tone,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.graphicsLayer {
                val r = flip.value
                rotationX = r
                alpha = 0.3f + 0.7f * (1f - min(1f, abs(r) / 84f))
                cameraDistance = 6f * density
            },
        )
    }
}

@Composable
private fun PlainBoard(text: String, tone: Color, modifier: Modifier) {
    val motion = Noir.motion
    val density = LocalDensity.current
    val label = NoirBoardText.fit(text, PlainMax)
    BoxWithConstraints(modifier.height(54.dp), contentAlignment = Alignment.CenterStart) {
        val widthPx = with(density) { maxWidth.toPx() }
        val capPx = with(density) { 36.dp.toPx() }
        AnimatedContent(
            targetState = label,
            transitionSpec = {
                (fadeIn(motion.tween(360)) + slideInVertically(motion.tween(360)) { it / 3 }) togetherWith
                    (fadeOut(motion.tween(200)) + slideOutVertically(motion.tween(200)) { -it / 3 })
            },
            contentAlignment = Alignment.CenterStart,
            label = "noir-board-plain",
        ) { shown ->
            val fit = noirFitSize(shown, NoirType.wide(with(density) { capPx.toSp() }), widthPx)
            Text(
                shown,
                style = NoirType.wide(fit),
                color = tone,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

