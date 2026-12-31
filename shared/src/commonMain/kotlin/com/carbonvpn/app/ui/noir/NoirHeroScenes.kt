package com.carbonvpn.app.ui.noir

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import com.carbonvpn.app.data.map.WorldMap
import com.carbonvpn.app.shared.resources.Res
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

internal class NoirGlobeDots(
    val x: FloatArray,
    val y: FloatArray,
    val z: FloatArray,
    val country: IntArray,
    val index: Map<String, Int>,
    val anchors: Map<String, FloatArray>,
)

internal object NoirGlobeData {
    private const val POINTS = 18000
    private val lock = Mutex()
    private var cached: NoirGlobeDots? = null

    fun peek(): NoirGlobeDots? = cached

    suspend fun load(): NoirGlobeDots? {
        cached?.let { return it }
        return lock.withLock {
            cached ?: run {
                val countries = WorldMap.countries()
                if (countries.isEmpty()) {
                    null
                } else {
                    withContext(Dispatchers.Default) { runCatching { build(countries) }.getOrNull() }?.also { cached = it }
                }
            }
        }
    }

    private fun build(countries: List<WorldMap.Country>): NoirGlobeDots {
        val boxes = countries.map { c ->
            var minX = Float.MAX_VALUE
            var minY = Float.MAX_VALUE
            var maxX = -Float.MAX_VALUE
            var maxY = -Float.MAX_VALUE
            for (r in c.rings) {
                var i = 0
                while (i + 1 < r.size) {
                    minX = min(minX, r[i])
                    maxX = max(maxX, r[i])
                    minY = min(minY, r[i + 1])
                    maxY = max(maxY, r[i + 1])
                    i += 2
                }
            }
            floatArrayOf(minX, minY, maxX, maxY)
        }
        val ox = FloatArray(POINTS)
        val oy = FloatArray(POINTS)
        val oz = FloatArray(POINTS)
        val oc = IntArray(POINTS)
        val golden = PI * (3.0 - sqrt(5.0))
        var n = 0
        for (i in 0 until POINTS) {
            val sy = 1.0 - (i + 0.5) / POINTS * 2.0
            val lat = asin(sy)
            val lon = (i * golden) % (2.0 * PI) - PI
            val px = ((lon * 180.0 / PI + 180.0) / 360.0 * WorldMap.WIDTH).toFloat()
            val py = ((90.0 - lat * 180.0 / PI) / 180.0 * WorldMap.HEIGHT).toFloat()
            var hit = -1
            for (k in countries.indices) {
                val b = boxes[k]
                if (px < b[0] || px > b[2] || py < b[1] || py > b[3]) continue
                if (inside(px, py, countries[k].rings)) {
                    hit = k
                    break
                }
            }
            if (hit < 0) continue
            val cl = cos(lat)
            ox[n] = (cl * sin(lon)).toFloat()
            oy[n] = sy.toFloat()
            oz[n] = (cl * cos(lon)).toFloat()
            oc[n] = hit
            n++
        }
        val anchors = HashMap<String, FloatArray>(countries.size * 2)
        val index = HashMap<String, Int>(countries.size * 2)
        countries.forEachIndexed { i, c ->
            index[c.code] = i
            val lon = c.anchorX / WorldMap.WIDTH * 360f - 180f
            val lat = 90f - c.anchorY / WorldMap.HEIGHT * 180f
            anchors[c.code] = unitOf(lat, lon)
        }
        return NoirGlobeDots(ox.copyOf(n), oy.copyOf(n), oz.copyOf(n), oc.copyOf(n), index, anchors)
    }

    private fun inside(x: Float, y: Float, rings: List<FloatArray>): Boolean {
        var hit = false
        for (r in rings) {
            val n = r.size / 2
            var j = n - 1
            for (i in 0 until n) {
                val xi = r[i * 2]
                val yi = r[i * 2 + 1]
                val xj = r[j * 2]
                val yj = r[j * 2 + 1]
                if ((yi > y) != (yj > y) && x < (xj - xi) * (y - yi) / (yj - yi) + xi) hit = !hit
                j = i
            }
        }
        return hit
    }

    private fun unitOf(latDeg: Float, lonDeg: Float): FloatArray {
        val la = latDeg * PI.toFloat() / 180f
        val lo = lonDeg * PI.toFloat() / 180f
        return floatArrayOf(cos(la) * sin(lo), sin(la), cos(la) * cos(lo))
    }
}

internal class NoirFlagGrids(val cols: Int, val rows: Int, private val grids: Map<String, ByteArray>) {
    fun of(code: String?): ByteArray? = code?.trim()?.uppercase()?.let { grids[it] }
}

internal object NoirFlagData {
    private val lock = Mutex()
    private var cached: NoirFlagGrids? = null

    fun peek(): NoirFlagGrids? = cached

    suspend fun load(): NoirFlagGrids? {
        cached?.let { return it }
        return lock.withLock {
            cached ?: runCatching { parse(Res.readBytes("files/map/flaggrid.bin")) }.getOrNull()?.also { cached = it }
        }
    }

    private fun parse(b: ByteArray): NoirFlagGrids {
        require(b.size > 8 && b[0] == 'Z'.code.toByte() && b[1] == 'F'.code.toByte() && b[2] == 'G'.code.toByte() && b[3] == '1'.code.toByte())
        val cols = b[4].toInt() and 0xFF
        val rows = b[5].toInt() and 0xFF
        val count = (b[6].toInt() and 0xFF) or ((b[7].toInt() and 0xFF) shl 8)
        val cell = cols * rows * 3
        var o = 8
        val map = HashMap<String, ByteArray>(count * 2)
        repeat(count) {
            val code = "${b[o].toInt().toChar()}${b[o + 1].toInt().toChar()}"
            o += 2
            map[code] = b.copyOfRange(o, o + cell)
            o += cell
        }
        return NoirFlagGrids(cols, rows, map)
    }
}

@Composable
internal fun rememberNoirGlobeDots(): NoirGlobeDots? {
    val dots by produceState(NoirGlobeData.peek()) { if (value == null) value = NoirGlobeData.load() }
    return dots
}

@Composable
internal fun rememberNoirFlagGrids(): NoirFlagGrids? {
    val grids by produceState(NoirFlagData.peek()) { if (value == null) value = NoirFlagData.load() }
    return grids
}

internal class NoirSceneState {
    var last = -1.0
    var lon = 0.9f
    var lat = 0.38f
    var lit = 0f
    var arc = 0f
    var cur: FloatArray? = null
    var scramble: FloatArray? = null
    var lastScramble = -1.0
    var revealAt = 0.0
    var revealCode: String? = null
    private var seed = 11

    fun step(t: Double): Float {
        val d = if (last < 0.0) 0.0 else (t - last).coerceIn(0.0, 0.1)
        last = t
        return d.toFloat()
    }

    fun rnd(): Float {
        seed = ((seed.toLong() * 16807L) % 2147483647L).toInt()
        return seed / 2147483647f
    }
}

private const val FlagFloor = 0.2f

private val GlobeStars: FloatArray = run {
    var s = 7L
    FloatArray(70 * 3) {
        s = s * 16807L % 2147483647L
        s / 2147483647f
    }
}

private fun wrapAngle(a: Float): Float {
    var v = a
    val tau = (2.0 * PI).toFloat()
    while (v > PI) v -= tau
    while (v < -PI) v += tau
    return v
}

internal fun DrawScope.drawNoirGlobe(
    dots: NoirGlobeDots?,
    s: NoirSceneState,
    t: Double,
    live: Boolean,
    on: Boolean,
    connecting: Boolean,
    exitCode: String?,
    originCode: String?,
    accent: Color,
    ink: Color,
    stars: Boolean,
    byDay: Boolean = false,
) {
    val dt = s.step(t)
    val w = size.width
    val h = size.height
    if (w <= 1f || h <= 1f) return
    if (stars) {
        for (i in 0 until 70) {
            val a = GlobeStars[i * 3 + 2] * (0.35f + 0.25f * sin(t.toFloat() * 1.3f + i))
            drawRect(ink.copy(alpha = a.coerceIn(0f, 1f)), Offset(GlobeStars[i * 3] * w, GlobeStars[i * 3 + 1] * h), Size(1.2f * density, 1.2f * density))
        }
    }
    val exit = exitCode?.uppercase()?.let { dots?.anchors?.get(it) }
    val origin = originCode?.uppercase()?.let { dots?.anchors?.get(it) }
    val ease = if (live) 1f - exp(-dt * 2.4f) else 1f
    if ((on || connecting) && exit != null) {
        val mx = (origin?.get(0) ?: 0f) + exit[0]
        val my = (origin?.get(1) ?: 0f) + exit[1]
        val mz = (origin?.get(2) ?: 0f) + exit[2]
        val len = max(1e-4f, sqrt(mx * mx + my * my + mz * mz))
        val sway = if (live) sin(t.toFloat() * 0.25f) * 0.06f else 0f
        val targetLon = atan2(mx, mz) + sway
        val targetLat = asin((my / len).coerceIn(-1f, 1f)).coerceIn(-0.3f, 0.75f)
        s.lon = wrapAngle(s.lon + wrapAngle(targetLon - s.lon) * ease)
        s.lat += (targetLat - s.lat) * ease
    } else {
        if (live) {
            s.lon = wrapAngle(s.lon + dt * 0.07f)
        } else if (origin != null) {
            s.lon = atan2(origin[0], origin[2])
        }
        s.lat += (0.38f - s.lat) * (if (live) 1f - exp(-dt * 1.5f) else 1f)
    }
    val litEase = if (live) 1f - exp(-dt * 3f) else 1f
    s.lit += ((if (on) 1f else 0f) - s.lit) * litEase
    val arcTarget = when {
        on -> 1f
        connecting -> 0.85f
        else -> 0f
    }
    val arcRate = when {
        !live -> 1f
        on -> 1f - exp(-dt * 4f)
        connecting -> 1f - exp(-dt * 0.9f)
        else -> 1f - exp(-dt * 6f)
    }
    s.arc += (arcTarget - s.arc) * arcRate

    val cx = w / 2f
    val cy = h * 0.55f
    val r = min(w, h) * 0.4f
    val cl = cos(s.lon)
    val sl = sin(s.lon)
    val ca = cos(s.lat)
    val sa = sin(s.lat)
    val lit = s.lit

    drawCircle(
        Brush.radialGradient(
            0.7f to lerp(ink, accent, lit).copy(alpha = 0.1f + 0.12f * lit),
            1f to Color.Transparent,
            center = Offset(cx, cy),
            radius = r * 1.35f,
        ),
        radius = r * 1.35f,
        center = Offset(cx, cy),
    )
    drawCircle(
        Brush.radialGradient(
            0f to if (byDay) Color(0xFFFBFBF9) else Color(0xFF151515),
            1f to if (byDay) Color(0xFFD2D2CD) else Color(0xFF070707),
            center = Offset(cx - r * 0.3f, cy - r * 0.35f),
            radius = r * 1.2f,
        ),
        radius = r,
        center = Offset(cx, cy),
    )

    if (dots != null) {
        val exitIdx = exitCode?.uppercase()?.let { dots.index[it] } ?: -1
        val homeIdx = originCode?.uppercase()?.let { dots.index[it] } ?: -1
        val dim = lerp(ink, Color(0xFF8A8A84), 0.4f)
        val unitPx = density
        for (i in dots.x.indices) {
            val x = dots.x[i]
            val y = dots.y[i]
            val z = dots.z[i]
            val x1 = x * cl - z * sl
            val z1 = x * sl + z * cl
            val y2 = y * ca - z1 * sa
            val z2 = y * sa + z1 * ca
            if (z2 <= 0f) continue
            val sx = cx + r * x1
            val sy = cy - r * y2
            val depth = z2.pow(0.8f)
            val a = 0.16f + 0.74f * depth
            val c = dots.country[i]
            if (c == exitIdx && lit > 0.02f) {
                val d = (1.6f + 0.9f * z2) * unitPx
                drawRect(accent.copy(alpha = (min(1f, a + 0.25f) * lit + a * 0.6f * (1f - lit)).coerceIn(0f, 1f)), Offset(sx - d / 2f, sy - d / 2f), Size(d, d))
            } else {
                val d = (1.1f + 0.6f * z2) * unitPx
                val color = if (c == homeIdx) ink else dim
                val alpha = if (c == homeIdx) a else a * 0.62f
                drawRect(color.copy(alpha = alpha.coerceIn(0f, 1f)), Offset(sx - d / 2f, sy - d / 2f), Size(d, d))
            }
        }
    }

    fun project(px: Float, py: Float, pz: Float, lift: Float): FloatArray {
        val x1 = px * cl - pz * sl
        val z1 = px * sl + pz * cl
        val y2 = py * ca - z1 * sa
        val z2 = py * sa + z1 * ca
        return floatArrayOf(cx + r * lift * x1, cy - r * lift * y2, z2)
    }

    if (origin != null && exit != null && s.arc > 0.01f) {
        val dot = (origin[0] * exit[0] + origin[1] * exit[1] + origin[2] * exit[2]).coerceIn(-1f, 1f)
        val om = acos(dot)
        val so = sin(om).takeIf { it > 1e-4f } ?: 1f
        val reach = min(0.32f, 0.12f + om * 0.18f)
        fun along(u: Float): FloatArray {
            val a = sin((1f - u) * om) / so
            val b = sin(u * om) / so
            val lift = 1f + sin(PI.toFloat() * u) * reach
            return project(a * origin[0] + b * exit[0], a * origin[1] + b * exit[1], a * origin[2] + b * exit[2], lift)
        }
        val steps = 48
        val stroke = 2f * density
        var prev = along(0f)
        for (k in 1..steps) {
            val u = k.toFloat() / steps
            if ((k - 1).toFloat() / steps > s.arc) break
            val next = along(min(u, s.arc))
            if (prev[2] > -0.15f || next[2] > -0.15f) {
                drawLine(
                    accent.copy(alpha = (0.35f + 0.55f * u) * (if (on) 1f else 0.7f)),
                    Offset(prev[0], prev[1]),
                    Offset(next[0], next[1]),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
            }
            prev = next
        }
        if (on && live) {
            val q = along(((t * 0.45) % 1.0).toFloat())
            val rr = 9f * density
            drawCircle(
                Brush.radialGradient(0f to Color.White.copy(alpha = 0.95f), 1f to accent.copy(alpha = 0f), center = Offset(q[0], q[1]), radius = rr),
                radius = rr,
                center = Offset(q[0], q[1]),
            )
        }
    }
    if (origin != null) {
        val p = project(origin[0], origin[1], origin[2], 1f)
        if (p[2] > 0f) {
            drawCircle(ink, radius = 3f * density, center = Offset(p[0], p[1]))
            drawCircle(ink.copy(alpha = 0.4f), radius = 7f * density, center = Offset(p[0], p[1]), style = Stroke(1f * density))
        }
    }
    if (exit != null && s.arc > 0.98f && on) {
        val p = project(exit[0], exit[1], exit[2], 1f)
        if (p[2] > 0f) {
            for (k in 0 until 2) {
                val ph = if (live) ((t * 0.6 + k * 0.5) % 1.0).toFloat() else 0.5f
                drawCircle(
                    accent.copy(alpha = 0.7f * (1f - ph)),
                    radius = (4f + ph * 18f) * density,
                    center = Offset(p[0], p[1]),
                    style = Stroke(1.5f * density),
                )
            }
            drawCircle(accent, radius = 3.6f * density, center = Offset(p[0], p[1]))
        }
    }
}

internal fun DrawScope.drawNoirFlag(
    grids: NoirFlagGrids?,
    s: NoirSceneState,
    t: Double,
    live: Boolean,
    on: Boolean,
    connecting: Boolean,
    exitCode: String?,
    accent: Color,
    flash: Boolean,
    topInset: Float,
    byDay: Boolean = false,
    glowColors: List<Color> = emptyList(),
    skyHour: Float = 12f,
) {
    // An unlit dot, a little apart from what is behind it.
    val rest = if (byDay) 0.75f else 0.13f
    val dt = s.step(t)
    val cols = grids?.cols ?: 24
    val rows = grids?.rows ?: 15
    val n = cols * rows
    val cur = s.cur?.takeIf { it.size == n * 3 } ?: FloatArray(n * 3) { rest }.also { s.cur = it }
    val scr = s.scramble?.takeIf { it.size == n * 3 } ?: FloatArray(n * 3) { rest }.also { s.scramble = it }
    val flag = if (on) grids?.of(exitCode) else null
    val code = exitCode?.uppercase()
    if (on && code != s.revealCode) {
        s.revealCode = code
        s.revealAt = t
    } else if (!on) {
        s.revealCode = null
    }
    if (connecting && t - s.lastScramble > 0.09) {
        s.lastScramble = t
        for (i in 0 until n) {
            val v = s.rnd()
            val lime = v > 0.86f
            scr[i * 3] = if (lime) accent.red else (if (byDay) 0.45f else 0.1f) + v * 0.35f
            scr[i * 3 + 1] = if (lime) accent.green else (if (byDay) 0.45f else 0.1f) + v * 0.35f
            scr[i * 3 + 2] = if (lime) accent.blue else (if (byDay) 0.45f else 0.1f) + v * 0.33f
        }
    }
    val w = size.width
    val h = size.height
    val padX = 20f * density
    val bottom = 18f * density
    val pitch = min((w - padX * 2f) / cols, (h - topInset - bottom) / rows)
    if (pitch <= 0f) return
    val gx = (w - pitch * cols) / 2f + pitch / 2f
    val gy = topInset + (h - topInset - bottom - pitch * rows) / 2f + pitch / 2f
    if (on) drawCountrySunrise(code, glowColors.ifEmpty { listOf(accent) }, skyHour, t, live, byDay, topInset)
    val k = if (live) 1f - exp(-dt * 9f) else 1f
    val amp = if (!live) 0f else if (on) pitch * 0.32f else if (connecting) pitch * 0.18f else pitch * 0.05f
    val tf = t.toFloat()
    val since = (t - s.revealAt).toFloat()
    for (j in 0 until rows) {
        for (i in 0 until cols) {
            val idx = j * cols + i
            val dx = i - (cols - 1) / 2f
            val dy = (j - (rows - 1) / 2f) * 1.4f
            val dist = hypot(dx, dy)
            val delay = if (live) dist * 0.035f else 0f
            var tr: Float
            var tg: Float
            var tb: Float
            if (on && since >= delay) {
                if (flash && live && since < delay + 0.12f) {
                    tr = 1f
                    tg = 1f
                    tb = 1f
                } else if (flag != null) {
                    tr = max((flag[idx * 3].toInt() and 0xFF) / 255f, FlagFloor)
                    tg = max((flag[idx * 3 + 1].toInt() and 0xFF) / 255f, FlagFloor)
                    tb = max((flag[idx * 3 + 2].toInt() and 0xFF) / 255f, FlagFloor)
                    val high = max(tr, max(tg, tb))
                    if (byDay && high - min(tr, min(tg, tb)) > 0.12f) {
                        // On a light page a flag's own colours look washed out: purer, and as bright as they go.
                        val mean = (tr + tg + tb) / 3f
                        val gain = min(1.3f, 0.96f / (mean + (high - mean) * 1.45f))
                        tr = max(0f, mean + (tr - mean) * 1.45f) * gain
                        tg = max(0f, mean + (tg - mean) * 1.45f) * gain
                        tb = max(0f, mean + (tb - mean) * 1.45f) * gain
                    }
                } else {
                    val f = 0.55f + 0.45f * ((i + j) % 2)
                    tr = accent.red * f
                    tg = accent.green * f
                    tb = accent.blue * f
                }
            } else if (connecting) {
                tr = scr[idx * 3]
                tg = scr[idx * 3 + 1]
                tb = scr[idx * 3 + 2]
            } else {
                val rip = if (live) max(0f, cos(dist * 0.55f - tf * 1.4f)) * 0.1f else 0f
                tr = if (byDay) rest - rip else rest + rip
                tg = tr
                tb = tr
            }
            cur[idx * 3] += (tr - cur[idx * 3]) * k
            cur[idx * 3 + 1] += (tg - cur[idx * 3 + 1]) * k
            cur[idx * 3 + 2] += (tb - cur[idx * 3 + 2]) * k
            val ph = i * 0.42f + j * 0.1f - tf * 2.3f
            val wave = sin(ph)
            // A white stripe must not fade into the grey behind it.
            val shade = if (!on) 1f else if (byDay) 0.95f + 0.05f * cos(ph) else 0.8f + 0.2f * cos(ph)
            val x = gx + i * pitch
            val y = gy + j * pitch + wave * amp
            val rad = pitch * (if (byDay && on) 0.42f else 0.36f) * (if (on) 0.92f + 0.08f * cos(ph) else 1f)
            drawCircle(
                Color(
                    (cur[idx * 3] * shade).coerceIn(0f, 1f),
                    (cur[idx * 3 + 1] * shade).coerceIn(0f, 1f),
                    (cur[idx * 3 + 2] * shade).coerceIn(0f, 1f),
                ),
                radius = rad,
                center = Offset(x, y),
            )
        }
    }
    // vc109: sun + landmark are FOREGROUND for every country, so the
    // dotted flag never covers windmill/sun/buildings.
    if (on) drawCountryForeground(code, glowColors.ifEmpty { listOf(accent) }, skyHour, t, live, byDay)
}

// vc106 Country Sunrise: one shared cinematic system for every country.
// Flag colours light the sky, a country landmark sits in silhouette, and
// unknown countries keep the same sunrise with a clean generic skyline.
private fun DrawScope.drawCountrySunrise(code: String?, colors: List<Color>, hour: Float, t: Double, live: Boolean, byDay: Boolean, topInset: Float) {
    val w = size.width; val h = size.height
    val phase = ((hour % 24f) + 24f) % 24f
    val night = phase < 5.5f || phase >= 19.5f
    val dawn = phase in 5.5f..8.5f
    val dusk = phase in 17f..19.5f
    val skyTop = when { night -> Color(0xFF071426); dawn -> Color(0xFF2B2A55); dusk -> Color(0xFF33204D); else -> Color(0xFF12365E) }
    val skyBottom = when { night -> Color(0xFF0B1D33); dawn -> Color(0xFFFF9A56); dusk -> Color(0xFFFF6B4A); else -> Color(0xFF2E7FC2) }
    val a = if (byDay) 0.52f else 0.85f
    drawRect(Brush.verticalGradient(listOf(skyTop.copy(alpha=a), skyBottom.copy(alpha=a*0.72f)), startY=topInset*0.35f, endY=h), topLeft=Offset(0f, topInset*0.35f), size=Size(w, h-topInset*0.35f))
    val drift = if (live) sin(t*0.22).toFloat()*w*0.012f else 0f
    val sunX = w*(0.5f + drift/w); val sunY = h*(if (night) 0.30f else if (dawn||dusk) 0.66f else 0.38f)
    val glow = colors.first()
    drawCircle(Brush.radialGradient(listOf(glow.copy(alpha=0.55f), colors.getOrElse(1){glow}.copy(alpha=0.22f), Color.Transparent), center=Offset(sunX,sunY), radius=w*0.46f), radius=w*0.46f, center=Offset(sunX,sunY))
    if (night) {
        for (i in 0 until 28) {
            val x = ((i*73)%100)/100f*w; val y = topInset + ((i*37)%45)/100f*h
            val tw = if (live) 0.45f+0.55f*(0.5f+0.5f*sin(t*1.7+i).toFloat()) else 0.8f
            drawCircle(Color.White.copy(alpha=0.55f*tw), radius=1.4f*density, center=Offset(x,y))
        }
    }
}

private fun DrawScope.drawCountryLandmark(code: String?, t: Double, live: Boolean, byDay: Boolean) {
    val w=size.width; val h=size.height; val base=h-2f*density
    val ink = if (byDay) Color(0xFF10233D).copy(alpha=0.82f) else Color(0xFF050D18).copy(alpha=0.88f)
    val par = if (live) sin(t*0.18).toFloat()*4f*density else 0f
    fun rect(x:Float,y:Float,ww:Float,hh:Float)=drawRect(ink, Offset(x+par,y), Size(ww,hh))
    fun tri(x1:Float,y1:Float,x2:Float,y2:Float,x3:Float,y3:Float){ val p=Path(); p.moveTo(x1+par,y1); p.lineTo(x2+par,y2); p.lineTo(x3+par,y3); p.close(); drawPath(p,ink) }
    fun dome(cx:Float,cy:Float,r:Float){ drawArc(ink,180f,180f,true,Offset(cx-r+par,cy-r),Size(r*2,r*2)); rect(cx-r,cy,r*2,base-cy) }
    // shared skyline
    val hs=floatArrayOf(.16f,.24f,.13f,.20f,.11f,.22f,.15f,.18f)
    hs.forEachIndexed{i,v-> rect(w*i/8f, base-h*v, w/8f-3f*density, h*v)}
    when(code){
        "TR"->{ dome(w*.34f,h*.78f,w*.11f); dome(w*.58f,h*.82f,w*.08f); rect(w*.20f,h*.55f,5f*density,h*.45f); tri(w*.20f,h*.55f,w*.20f+5f*density,h*.55f,w*.20f+2.5f*density,h*.43f); rect(w*.74f,h*.50f,w*.055f,h*.50f); tri(w*.74f,h*.50f,w*.795f,h*.50f,w*.767f,h*.38f) }
        "FR"->{ tri(w*.42f,base,w*.58f,base,w*.50f,h*.34f); rect(w*.455f,h*.72f,w*.09f,5f*density); rect(w*.475f,h*.55f,w*.05f,4f*density) }
        "DE"->{ rect(w*.34f,h*.58f,w*.32f,8f*density); for(i in 0..5) rect(w*(.36f+i*.055f),h*.62f,7f*density,h*.38f) }
        "NL"->{ rect(w*.47f,h*.58f,w*.06f,h*.42f); for(i in 0..3){ val a=(i*90+20)*PI/180; drawLine(ink,Offset(w*.50f+par,h*.55f),Offset(w*.50f+par+cos(a).toFloat()*w*.13f,h*.55f+sin(a).toFloat()*h*.20f),7f*density,StrokeCap.Round)}; rect(w*.12f,h*.78f,w*.16f,h*.22f); rect(w*.72f,h*.78f,w*.16f,h*.22f) }
        "GB"->{ rect(w*.46f,h*.38f,w*.08f,h*.62f); tri(w*.46f,h*.38f,w*.54f,h*.38f,w*.50f,h*.25f); drawCircle(Color(0xFFFFD98A),h*.035f,Offset(w*.50f+par,h*.47f)) }
        "JP"->{ tri(w*.18f,base,w*.68f,base,w*.43f,h*.42f); rect(w*.72f,h*.60f,w*.18f,7f*density); rect(w*.75f,h*.60f,7f*density,h*.40f); rect(w*.86f,h*.60f,7f*density,h*.40f) }
        "AE"->{ tri(w*.46f,base,w*.54f,base,w*.50f,h*.22f); rect(w*.49f,h*.22f,3f*density,h*.18f) }
        "US"->{ rect(w*.47f,h*.55f,w*.06f,h*.45f); drawCircle(ink,h*.045f,Offset(w*.50f+par,h*.50f)); drawLine(ink,Offset(w*.50f+par,h*.58f),Offset(w*.59f+par,h*.40f),8f*density,StrokeCap.Round); tri(w*.34f,base,w*.66f,base,w*.50f,h*.78f) }
        "CA"->{ tri(w*.08f,base,w*.48f,base,w*.28f,h*.52f); tri(w*.38f,base,w*.78f,base,w*.58f,h*.58f); rect(w*.82f,h*.42f,6f*density,h*.58f); drawCircle(ink,h*.055f,Offset(w*.82f+3f*density+par,h*.40f)) }
        "SE"->{ for(i in 0..3){ val x=w*(.14f+i*.20f); rect(x,h*.76f,w*.14f,h*.24f); tri(x,h*.76f,x+w*.14f,h*.76f,x+w*.07f,h*.64f)}; tri(w*.86f,base,w*.96f,base,w*.91f,h*.48f) }
        else->{ dome(w*.50f,h*.80f,w*.10f); rect(w*.48f,h*.52f,w*.04f,h*.30f) }
    }
}

private fun DrawScope.drawCountryForeground(code: String?, colors: List<Color>, hour: Float, t: Double, live: Boolean, byDay: Boolean) {
    val w = size.width; val h = size.height
    val phase = ((hour % 24f) + 24f) % 24f
    val night = phase < 5.5f || phase >= 19.5f
    val dawn = phase in 5.5f..8.5f
    val dusk = phase in 17f..19.5f
    val drift = if (live) sin(t*0.22).toFloat()*w*0.012f else 0f
    val sunX = w*0.5f + drift
    val sunY = h*(if (night) 0.30f else if (dawn||dusk) 0.68f else 0.40f)
    val glow = colors.first()
    drawCircle(Brush.radialGradient(listOf(glow.copy(alpha=0.38f), Color.Transparent), center=Offset(sunX,sunY), radius=w*0.34f), radius=w*0.34f, center=Offset(sunX,sunY))
    drawCircle(if (night) Color(0xFFF4F7FF) else Color(0xFFFFD98A), radius=h*0.062f, center=Offset(sunX,sunY))
    drawCountryLandmark(code, t, live, byDay)
}
