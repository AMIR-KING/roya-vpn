package com.carbonvpn.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.carbonvpn.app.ui.theme.RoundedCornerShape

/** Roya vc49: exact seated-card code picked by Amir, every card page. */
@Composable
fun Modifier.seatedCard(shape: Shape = RoundedCornerShape(28.dp)): Modifier {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return this
        .shadow(
            elevation = 7.dp,
            shape = shape,
            ambientColor = Color(0xFF0F2346).copy(alpha = 0.26f),
            spotColor = Color(0xFF0F2346).copy(alpha = 0.26f),
        )
        .clip(shape)
        .background(if (dark) Color.Black else Color.White)
        .border(1.4.dp, Color(0xFF0A84FF).copy(alpha = 0.40f), shape)
}

@Composable
fun SeatedCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier.seatedCard()) { content() }
}
