package com.carbonvpn.app.ui.components

import androidx.compose.ui.unit.sp

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.carbonvpn.app.ui.theme.RoundedCornerShape

/**
 * Roya vc53: the exact Rules-card code, shared by every frame/card/button
 * in the app (dock excluded). Shape 28, pure white/black fill,
 * shadowElevation 7, border 1.4dp blue 0xFF0A84FF at alpha 0.40.
 * Blue primary buttons pass fill = Color(0xFF0A84FF) with the same shadow.
 */
@Composable
fun Modifier.seated(shape: Shape = RoundedCornerShape(28.dp), fill: Color? = null): Modifier {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return this
        .shadow(elevation = 7.dp, shape = shape)
        .clip(shape)
        .background(fill ?: if (dark) Color.Black else Color.White)
        // Border drawn after content so opaque rows inside a group card
        // cannot paint over it.
        .drawWithContent {
            drawContent()
            val stroke = 1.4.dp.toPx()
            val r = minOf(28.dp.toPx(), size.minDimension / 2f)
            drawRoundRect(
                color = Color(0xFF0A84FF).copy(alpha = 0.40f),
                topLeft = Offset(stroke / 2f, stroke / 2f),
                size = Size(size.width - stroke, size.height - stroke),
                cornerRadius = CornerRadius((r - stroke / 2f).coerceAtLeast(0f)),
                style = Stroke(stroke),
            )
        }
}

/** Previous name kept so every existing call site uses the same seated code. */
@Composable
fun Modifier.seatedCard(shape: Shape = RoundedCornerShape(28.dp), fill: Color? = null): Modifier =
    seated(shape, fill)

@Composable
fun SeatedCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier.seated()) { content() }
}

/** Exact server-count badge for sublink chips. */
@Composable
fun ServerCountBadge(count: Int, selected: Boolean) {
    Box(
        Modifier
            .defaultMinSize(minWidth = 22.1.dp)
            .clip(RoundedCornerShape(50))
            .background(if (selected) Color.White else Color(0xFFD6EAFF))
            .padding(horizontal = 8.dp, vertical = 2.dp),
        contentAlignment = androidx.compose.ui.Alignment.Center,
    ) {
        androidx.compose.material3.Text(
            count.toString(),
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 13.sp,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
            ),
            color = Color(0xFF0A84FF),
            maxLines = 1,
            softWrap = false,
        )
    }
}
