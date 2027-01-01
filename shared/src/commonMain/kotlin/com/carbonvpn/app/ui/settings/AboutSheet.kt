@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.carbonvpn.app.ui.settings

import androidx.compose.foundation.Image
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.getValue
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import com.carbonvpn.app.ui.theme.RoundedCornerShape
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carbonvpn.app.platform.AppInfo
import com.carbonvpn.app.shared.resources.Res
import com.carbonvpn.app.shared.resources.*
import com.carbonvpn.app.ui.roya.Roya
import com.carbonvpn.app.ui.roya.RoyaCard
import com.carbonvpn.app.ui.roya.RoyaToneKind
import com.carbonvpn.app.ui.roya.RoyaType
import com.carbonvpn.app.ui.glass.Glass
import com.carbonvpn.app.ui.glass.GlassType
import com.carbonvpn.app.ui.glass.GlassZMark
import com.carbonvpn.app.ui.glass.glassCell
import com.carbonvpn.app.ui.glass.glassHighlight
import com.carbonvpn.app.ui.platform.LocalPlatform
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import com.carbonvpn.app.ui.components.seated


@Composable
internal fun AboutPage(contentPadding: PaddingValues, modifier: Modifier) {
    val platform = LocalPlatform.current
    SettingsPageScaffold(
        title = stringResource(Res.string.settings_about),
        art = SettingsArts.About,
        contentPadding = contentPadding,
        modifier = modifier,
    ) {
        AboutHero()
        val fa = androidx.compose.ui.text.intl.Locale.current.language == "fa"
        AiButton(
            if (fa) "اشتراک‌گذاری فایل برنامه" else "Share app file",
            primary = true, enabled = true,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth(),
        ) { platform.shareAppApk() }
    }
}

@Composable
private fun AboutHero() {
    // ZedSecure About layout copied (Amir 2026-12-28), own Roya icon,
    // name and version, blue kept: centered raised Noir card, icon tile,
    // wide name, blue version badge, developer line.
    val name = stringResource(Res.string.app_name)
    val version = stringResource(Res.string.about_version, AppInfo.versionName)
    val c = com.carbonvpn.app.ui.noir.Noir.colors
    val shape = RoundedCornerShape(34.dp) // Roya/Vc44 picked card
    Column(
        Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth()
            .seated(shape = shape, fill = c.raised)
            .padding(horizontal = 22.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // About icon follows the picked app icon, like launcher/splash/in-app.
        com.carbonvpn.app.ui.carbon.CarbonMarkTile(84.dp, shape = RoundedCornerShape(19.dp))
        Spacer(Modifier.height(6.dp))
        // Exact copy of the Home wordmark: Archivo ExtraBold 44sp/-1.5sp, Roya bright, VPN blue, always LTR.
        androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) {
            Row {
                Text("Roya ", style = com.carbonvpn.app.ui.noir.NoirType.hero(44.sp).copy(fontFamily = com.carbonvpn.app.ui.theme.archivoFamily(), fontWeight = FontWeight.SemiBold, letterSpacing = (-1.5).sp), color = if (c.dark) Color.White else Color(0xFF111827), maxLines = 1)
                Text("VPN", style = com.carbonvpn.app.ui.noir.NoirType.hero(44.sp).copy(fontFamily = com.carbonvpn.app.ui.theme.archivoFamily(), fontWeight = FontWeight.SemiBold, letterSpacing = (-1.5).sp), color = Color(0xFF0A84FF), maxLines = 1)
            }
        }
        Box(
            Modifier.padding(top = 14.dp, bottom = 0.dp)
                .clip(RoundedCornerShape(50))
                .background(Color(0x1A0A84FF))
                .border(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f), RoundedCornerShape(50))
                .padding(horizontal = 18.dp, vertical = 7.dp),
        ) {
            Text(
                "اینترنت برای همه، بدون محدودیت",
                style = androidx.compose.ui.text.TextStyle(
                    fontFamily = com.carbonvpn.app.ui.theme.estedadFamily(),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.sp,
                    lineHeight = 19.2.sp,
                    textAlign = TextAlign.Center,
                ),
                color = Color(0xFF0A84FF),
            )
        }
        Box(Modifier.clip(RoundedCornerShape(999.dp)).background(Color(0xFF0A84FF)).padding(horizontal = 12.dp, vertical = 4.dp)) {
            Text(version, style = com.carbonvpn.app.ui.noir.NoirType.body(13.sp).copy(fontWeight = FontWeight.Bold), color = Color.White)
        }
        // Proof marker (Amir 2027-01-01): unique visible build marker, grows every build.
        Text(
            "ROYA-BUILD-MARKER-vc172-proton-guest-roya-free-royatg-royalink origami-r-icons-master-blue",
            style = com.carbonvpn.app.ui.noir.NoirType.caption(11.sp),
            color = c.text3,
        )
        // Developed block exactly as Amir picked (2026-12-29).
        Column(
            Modifier.fillMaxWidth().padding(top = 22.dp).offset(x = 0.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            DottedHeart(size = 44.dp, beatDurationMs = 1150, beatScale = 1.14f)
            Spacer(Modifier.height(8.dp))
            Text(
                "Developed By",
                style = androidx.compose.ui.text.TextStyle(
                    fontFamily = com.carbonvpn.app.ui.theme.playfairFamily(),
                    fontWeight = FontWeight.SemiBold,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                    fontSize = 15.sp,
                    letterSpacing = 2.0.sp,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(2.dp))
            Text(
                "Amir Alizadeh",
                style = androidx.compose.ui.text.TextStyle(
                    fontFamily = com.carbonvpn.app.ui.theme.playfairFamily(),
                    fontWeight = FontWeight.Bold,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                    fontSize = 12.sp,
                    letterSpacing = 1.00.sp,
                ),
                color = Color(0xFF0A84FF),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun GlassHero(name: String, version: String, builtOn: String) {
    val c = Glass.colors
    val tile = RoundedCornerShape(26.dp)
    Column(
        Modifier
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .fillMaxWidth()
            .glassCell(c, RoundedCornerShape(26.dp))
            .padding(horizontal = 20.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        com.carbonvpn.app.ui.carbon.CarbonMarkTile(96.dp, shape = tile)
        Box(Modifier.size(6.dp))
        Text(name, style = GlassType.title2().copy(fontSize = 26.sp, lineHeight = 31.sp, fontWeight = FontWeight.Bold), color = c.label)
        Text(version, style = GlassType.headline(), color = c.label2)
        Text("Developed By 𝑨𝒎𝒊𝒓 𝑨𝒍𝒊𝒛𝒂𝒅𝒆𝒉", style = GlassType.headline(), color = c.label2)
    }
}

@Composable
private fun RoyaHero(name: String, version: String, builtOn: String) {
    val c = Roya.colors
    RoyaCard(
        tone = c.tone(RoyaToneKind.Stage),
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth(),
        motif = MaterialShapes.Cookie9Sided,
        motifSize = 220.dp,
        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        com.carbonvpn.app.ui.carbon.CarbonMarkTile(72.dp)
        Text(name, style = RoyaType.display(), color = c.tone(RoyaToneKind.Stage).content)
        Text(version, style = RoyaType.rowTitle(), color = c.tone(RoyaToneKind.Stage).content.copy(alpha = 0.86f))
        Text("Developed By 𝑨𝒎𝒊𝒓 𝑨𝒍𝒊𝒛𝒂𝒅𝒆𝒉", style = RoyaType.rowTitle(), color = c.tone(RoyaToneKind.Stage).content.copy(alpha = 0.86f))
    }
}

@Composable
private fun PixelHero(name: String, version: String, builtOn: String) {
    Column(
        Modifier
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(32.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = 24.dp, vertical = 26.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        com.carbonvpn.app.ui.carbon.CarbonMarkTile(92.dp, shape = RoundedCornerShape(24.dp))
        Box(Modifier.size(6.dp))
        Text(
            name,
            style = MaterialTheme.typography.headlineMediumEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            version,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        Text("Developed By 𝑨𝒎𝒊𝒓 𝑨𝒍𝒊𝒛𝒂𝒅𝒆𝒉", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun AboutFootnote(text: String) {
    val color = when {
        com.carbonvpn.app.ui.noir.Noir.active -> com.carbonvpn.app.ui.noir.Noir.colors.text3
        Glass.active -> Glass.colors.label3
        Roya.active -> Roya.colors.muted
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val style = when {
        com.carbonvpn.app.ui.noir.Noir.active -> com.carbonvpn.app.ui.noir.NoirType.caption(12.5.sp)
        Glass.active -> GlassType.footnote()
        Roya.active -> RoyaType.body()
        else -> MaterialTheme.typography.bodySmall
    }
    Text(
        text,
        style = style,
        color = color,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 10.dp),
    )
}


/** Dotted heart 26dp, pink 0xFFFF2E7E, heartbeat 1200ms (Amir preview pick 2). */
@Composable
private fun DottedHeart(size: androidx.compose.ui.unit.Dp = 28.dp, beatDurationMs: Int = 1150, beatScale: Float = 1.14f) {
    val transition = androidx.compose.animation.core.rememberInfiniteTransition(label = "dottedHeartBeat")
    val easing = androidx.compose.animation.core.CubicBezierEasing(0.42f, 0f, 0.58f, 1f)
    val scale by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.keyframes {
                durationMillis = beatDurationMs
                1f at 0 using easing
                beatScale at (beatDurationMs * 0.12f).toInt() using easing
                1f at (beatDurationMs * 0.24f).toInt() using easing
                (1f + (beatScale - 1f) * 0.62f) at (beatDurationMs * 0.36f).toInt() using easing
                1f at (beatDurationMs * 0.48f).toInt() using easing
                1f at beatDurationMs using easing
            },
        ),
        label = "dottedHeartScale",
    )
    val rows = listOf(
        ".##...##.",
        "#########",
        "#########",
        ".#######.",
        "..#####..",
        "...###...",
        "....#....",
    )
    androidx.compose.foundation.Canvas(
        Modifier.size(size).graphicsLayer { scaleX = scale; scaleY = scale },
    ) {
        val step = this.size.width / 9f
        rows.forEachIndexed { row, line ->
            line.forEachIndexed { col, ch ->
                if (ch == '#') {
                    drawCircle(
                        color = Color(0xFFE91E63),
                        radius = step * 0.34f,
                        center = androidx.compose.ui.geometry.Offset((col + 0.5f) * step, (row + 0.5f) * step),
                    )
                }
            }
        }
    }
}

