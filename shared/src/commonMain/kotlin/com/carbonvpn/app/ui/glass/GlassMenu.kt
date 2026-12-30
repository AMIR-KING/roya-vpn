package com.carbonvpn.app.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.layout
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.carbonvpn.app.shared.resources.Res
import com.carbonvpn.app.shared.resources.action_close
import com.carbonvpn.app.ui.platform.appVerticalScroll
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun CarbonMenuItem(
    text: String,
    icon: DrawableResource?,
    glassIcon: ImageVector?,
    onClick: () -> Unit,
    enabled: Boolean = true,
    destructive: Boolean = false,
    checked: Boolean = false,
    divider: Boolean = true,
) {
    if (com.carbonvpn.app.ui.noir.Noir.active) {
        com.carbonvpn.app.ui.noir.NoirMenuItem(text, glassIcon, onClick, enabled, destructive, checked, divider)
        return
    }
    if (Glass.active) {
        val c = Glass.colors
        val color = if (destructive) c.red else c.label
        Row(
            Modifier
                .fillMaxWidth()
                .widthIn(min = 236.dp)
                .clickable(remember { MutableInteractionSource() }, glassRowIndication(), enabled = enabled, role = Role.Button, onClick = onClick)
                .heightIn(min = 46.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .graphicsLayer { alpha = if (enabled) 1f else 0.35f },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (glassIcon != null) {
                Icon(glassIcon, contentDescription = null, tint = color, modifier = Modifier.size(19.dp))
            } else {
                Spacer(Modifier.size(19.dp))
            }
            Text(text, style = GlassType.body(), color = color, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (checked) {
                Icon(GlassIcons.Check, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
            }
        }
    } else {
        // Carbon's own menu row (replaces the Material item everywhere).
        val color = if (destructive) androidx.compose.material3.MaterialTheme.colorScheme.error else androidx.compose.material3.MaterialTheme.colorScheme.onSurface
        Row(
            Modifier.fillMaxWidth().widthIn(min = 232.dp)
                .clickable(remember { MutableInteractionSource() }, androidx.compose.material3.ripple(color = androidx.compose.ui.graphics.Color(0xFF0A84FF)), enabled = enabled, role = Role.Button, onClick = onClick) // Roya/Vc43 flash on selectable rows, like the clip
                .heightIn(min = 48.dp).padding(horizontal = 18.dp, vertical = 10.dp)
                .graphicsLayer { alpha = if (enabled) 1f else 0.35f },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(13.dp),
        ) {
            if (glassIcon != null) Icon(glassIcon, null, tint = color, modifier = Modifier.size(18.dp))
            else if (icon != null) Icon(painterResource(icon), null, tint = color, modifier = Modifier.size(18.dp))
            else Spacer(Modifier.size(18.dp))
            Text(text, color = color, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (checked) Icon(GlassIcons.Check, null, tint = color, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
fun CarbonMenuDivider() {
    if (com.carbonvpn.app.ui.noir.Noir.active) {
        com.carbonvpn.app.ui.noir.NoirHairline(Modifier.padding(vertical = 4.dp))
        return
    }
    if (Glass.active) {
        Box(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .height(6.dp)
                .background(Glass.colors.fill2),
        )
    } else {
        HorizontalDivider()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlassSheet(
    title: String,
    sheetState: SheetState,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = Glass.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 38.dp, topEnd = 38.dp),
        containerColor = c.sheet,
        scrimColor = c.dim,
        dragHandle = {
            Box(
                Modifier
                    .padding(top = 8.dp, bottom = 4.dp)
                    .size(width = 36.dp, height = 5.dp)
                    .clip(GlassShapes.capsule)
                    .background(c.label3),
            )
        },
    tonalElevation = 7.dp) {
        Column(
            Modifier
                .fillMaxWidth()
                .appVerticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 20.dp),
        ) {
            Box(Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 14.dp)) {
                GlassCircleButton(
                    icon = GlassIcons.Close,
                    label = stringResource(Res.string.action_close),
                    onClick = onDismiss,
                    iconSize = 17.dp,
                    modifier = Modifier.align(Alignment.CenterStart),
                )
                Text(
                    title,
                    style = GlassType.headline(),
                    color = c.label,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.align(Alignment.Center).padding(horizontal = 60.dp),
                )
            }
            content()
        }
    }
}

@Composable
fun GlassSheetRow(
    title: String,
    color: Color,
    icon: ImageVector,
    onClick: () -> Unit,
    badge: String? = null,
) {
    val c = Glass.colors
    GlassRow(
        title = title,
        leading = { GlassBadge(color = color, icon = icon) },
        trailing = if (badge != null) {
            {
                Text(
                    badge,
                    style = GlassType.caption().copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                    maxLines = 1,
                    modifier = Modifier
                        .clip(GlassShapes.capsule)
                        .background(c.green)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
        } else {
            null
        },
        chevron = true,
        onClick = onClick,
    )
}

@Composable
fun GlassSheetGroup(title: String?, content: @Composable () -> Unit) {
    if (title != null) GlassSectionHeader(title, Modifier.padding(top = 4.dp)) else Spacer(Modifier.width(0.dp))
    GlassGroup(inset = 58.dp, horizontalPadding = 14.dp, content = content)
}

@Composable
fun carbonMenuContainer(): Color = when {
    com.carbonvpn.app.ui.noir.Noir.active -> com.carbonvpn.app.ui.noir.Noir.colors.menu
    Glass.active -> Glass.colors.menu
    else -> androidx.compose.material3.MenuDefaults.containerColor
}

@Composable
fun carbonMenuShape(fallback: androidx.compose.ui.graphics.Shape): androidx.compose.ui.graphics.Shape =
    when {
        com.carbonvpn.app.ui.noir.Noir.active -> RoundedCornerShape(com.carbonvpn.app.ui.noir.Noir.corner * 0.8f)
        Glass.active -> RoundedCornerShape(24.dp)
        else -> fallback
    }

/** Carbon's own dropdown: opens accordion-style inside its own card, compact,
 *  smooth expand/collapse, never floating over the page (Amir 2026-12-29). */
@Composable
fun CarbonDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    androidx.compose.animation.AnimatedVisibility(
        visible = expanded,
        enter = androidx.compose.animation.expandVertically(
            androidx.compose.animation.core.tween(300, easing = androidx.compose.animation.core.FastOutSlowInEasing),
        ) + androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(220, easing = androidx.compose.animation.core.FastOutSlowInEasing)),
        exit = androidx.compose.animation.shrinkVertically(
            androidx.compose.animation.core.tween(260, easing = androidx.compose.animation.core.FastOutSlowInEasing),
        ) + androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(180, easing = androidx.compose.animation.core.FastOutSlowInEasing)),
    ) {
        Column(
            modifier
                .fillMaxWidth()
                .clip(carbonMenuShape(RoundedCornerShape(24.dp)))
                .background(carbonMenuContainer())
                .padding(vertical = 4.dp),
            content = content,
        )
    }
}
