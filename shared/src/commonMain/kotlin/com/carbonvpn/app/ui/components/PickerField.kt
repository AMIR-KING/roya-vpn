package com.carbonvpn.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carbonvpn.app.ui.glass.CarbonDropdownMenu
import com.carbonvpn.app.ui.glass.CarbonMenuItem
import com.carbonvpn.app.ui.glass.GlassIcons
import com.carbonvpn.app.ui.noir.Noir
import com.carbonvpn.app.ui.theme.RoundedCornerShape

/**
 * Carbon's own dropdown field (Amir 2026-12-28): Carbon corner, raised card,
 * blue icon badge and Carbon menu rows — replaces the plain Material picker
 * in Aether and everywhere else. No layer over the old component.
 */
@Composable
fun <T> PickerField(
    label: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = options.firstOrNull { it.first == selected }?.second ?: ""
    val noir = Noir.active
    val c = if (noir) Noir.colors else null
    val corner = if (noir) Noir.corner else 24.dp
    val card = c?.raised2 ?: MaterialTheme.colorScheme.surfaceContainerHigh
    val line = c?.line ?: MaterialTheme.colorScheme.outlineVariant
    val text = c?.text ?: MaterialTheme.colorScheme.onSurface
    val sub = c?.text2 ?: MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(corner))
            .background(card)
            .border(1.dp, line, RoundedCornerShape(corner)),
    ) {
        Row(
            Modifier.fillMaxWidth()
                .clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = androidx.compose.material3.ripple(color = Color(0xFF0A84FF))) { expanded = !expanded } // Roya/Vc43 flash
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                Modifier.size(36.dp).clip(CircleShape).background(Color(0xFF0A84FF).copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(GlassIcons.UpDown, null, tint = Color(0xFF0A84FF), modifier = Modifier.size(18.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(label, fontSize = 12.sp, color = sub)
                Text(selectedLabel, fontSize = 16.sp, color = text)
            }
            val arrowTurn by androidx.compose.animation.core.animateFloatAsState(
                if (expanded) -90f else 0f,
                androidx.compose.animation.core.tween(300, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                label = "picker-arrow",
            )
            Icon(GlassIcons.ChevronRight, null, tint = sub, modifier = Modifier.size(14.dp).graphicsLayer { rotationZ = arrowTurn })
        }
        CarbonDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEachIndexed { index, (value, optionText) ->
                CarbonMenuItem(
                    text = optionText,
                    icon = null,
                    glassIcon = null,
                    checked = value == selected,
                    divider = index < options.lastIndex,
                    onClick = {
                        com.carbonvpn.app.core.LogBus.log(com.carbonvpn.app.core.LogSource.App, 'D', "Roya/CarbonMenu picker")
                        onSelect(value); expanded = false
                    },
                )
            }
        }
    }
}
