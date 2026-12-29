package com.carbonvpn.app.ui.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Amir pick 2026-12-27: Carbon blue — Archivo ExtraBold, 44sp, weight 800,
 *  letterSpacing -1.5sp, centered, Roya #111827, VPN #0A84FF. On a dark (auto/Noir)
 *  background #111827 would be unreadable, so Roya turns white there; VPN stays #0A84FF. */
@Composable
fun RoyaWordmark(modifier: Modifier = Modifier, fontSize: Float = 44f, centered: Boolean = true, alignEnd: Boolean = false) {
    val archivo = archivoFamily()
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val roya = if (dark) Color.White else Color(0xFF111827)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        // alignEnd: in Persian settings the wordmark sits at the right,
        // beside the icon and above the version line (Amir 2026-12-29).
        Box(modifier.fillMaxWidth(), contentAlignment = when { centered -> Alignment.Center; alignEnd -> Alignment.CenterEnd; else -> Alignment.CenterStart }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Roya", style = TextStyle(color = roya, fontFamily = archivo, fontSize = fontSize.sp, lineHeight = fontSize.sp, fontWeight = FontWeight.ExtraBold, fontStyle = FontStyle.Normal, letterSpacing = (-1.5).sp), maxLines = 1, textAlign = TextAlign.Center)
                Spacer(Modifier.width((fontSize * 0.23f).dp))
                Text("VPN", style = TextStyle(color = Color(0xFF0A84FF), fontFamily = archivo, fontSize = fontSize.sp, lineHeight = fontSize.sp, fontWeight = FontWeight.ExtraBold, fontStyle = FontStyle.Normal, letterSpacing = (-1.5).sp), maxLines = 1, textAlign = TextAlign.Center)
            }
        }
    }
}
