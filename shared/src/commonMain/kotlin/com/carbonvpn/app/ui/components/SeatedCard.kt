package com.carbonvpn.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.carbonvpn.app.ui.theme.RoundedCornerShape

/** Roya vc52: exact seated-card code picked by Amir, every frame/card/button in the app. */
@Composable
fun Modifier.seatedCard(shape: Shape = RoundedCornerShape(30.dp), fill: Color? = null): Modifier {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return this
        .shadow(
            elevation = 15.dp,
            shape = shape,
            ambientColor = Color(0xFF0F2346).copy(alpha = 0.22f),
            spotColor = Color(0xFF0F2346).copy(alpha = 0.22f),
        )
        .clip(shape)
        .background(fill ?: if (dark) Color.Black else Color.White)
        // Border drawn after content: opaque rows inside a group card used
        // to paint over the border, so only padded cards showed it (vc50).
        .drawWithContent {
            drawContent()
            val stroke = 1.4.dp.toPx()
            val r = minOf(30.dp.toPx(), size.minDimension / 2f)
            drawRoundRect(
                color = Color(0xFF0A84FF).copy(alpha = 0.40f),
                topLeft = Offset(stroke / 2f, stroke / 2f),
                size = Size(size.width - stroke, size.height - stroke),
                cornerRadius = CornerRadius((r - stroke / 2f).coerceAtLeast(0f)),
                style = Stroke(stroke),
            )
        }
}

@Composable
fun SeatedCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier.seatedCard()) { content() }
}
