package com.carbonvpn.app.ui.components

import androidx.compose.ui.unit.sp

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
fun Modifier.seated(
    shape: Shape = RoundedCornerShape(28.dp),
    fill: Color? = null,
    borderWidth: androidx.compose.ui.unit.Dp? = null,
    borderColor: Color? = null,
    brush: androidx.compose.ui.graphics.Brush? = null,
    shadowElevation: androidx.compose.ui.unit.Dp? = null,
): Modifier {
    // App theme, not phone theme / surface guess (White-theme fix).
    val dark = com.carbonvpn.app.ui.theme.LocalAppDarkTheme.current
    val strokeWidth = borderWidth ?: if (dark) 1.5.dp else 1.4.dp
    val strokeColor = borderColor ?: if (dark) Color(0xFF3D7BD9) else Color(0xFF0A84FF).copy(alpha = 0.40f)
    return this
        // Shadow first, clip after: the shadow itself is never clipped
        // by this modifier. Dark: blue shadow #0A84FF alpha .22
        // (radius ~24 / offsetY ~6 via elevation 18); light unchanged.
        .then(
            if (dark) {
                Modifier.shadow(
                    elevation = shadowElevation ?: 18.dp,
                    shape = shape,
                    ambientColor = Color(0xFF0A84FF).copy(alpha = 0.22f),
                    spotColor = Color(0xFF0A84FF).copy(alpha = 0.22f),
                )
            } else {
                Modifier.shadow(elevation = shadowElevation ?: 7.dp, shape = shape)
            },
        )
        .clip(shape)
        .then(
            // Gradient/map fills keep their exact colours; shadow is
            // already applied above, before this clip/background.
            if (brush != null) Modifier.background(brush)
            else Modifier.background(fill ?: if (dark) Color(0xFF182131) else Color.White),
        )
        // Border drawn after content so opaque rows inside a group card
        // cannot paint over it.
        .drawWithContent {
            drawContent()
            val stroke = strokeWidth.toPx()
            val shapeRadius = (shape as? androidx.compose.foundation.shape.CornerBasedShape)?.topStart?.toPx(size, this) ?: 28.dp.toPx()
            val r = minOf(shapeRadius, size.minDimension / 2f)
            drawRoundRect(
                color = strokeColor,
                topLeft = Offset(stroke / 2f, stroke / 2f),
                size = Size(size.width - stroke, size.height - stroke),
                cornerRadius = CornerRadius((r - stroke / 2f).coerceAtLeast(0f)),
                style = Stroke(stroke),
            )
        }
}

/** Previous name kept so every existing call site uses the same seated code. */
@Composable
fun Modifier.seatedCard(
    shape: Shape = RoundedCornerShape(28.dp),
    fill: Color? = null,
    brush: androidx.compose.ui.graphics.Brush? = null,
): Modifier = seated(shape, fill, brush = brush)

/**
 * Roya vc54: every text input sits on the exact seated card above
 * (Modifier.seated() on the field itself). The Material field inside is
 * fully transparent — no second container, no inner border — so only the
 * seated white/black fill, shadow 7 and 1.4dp blue border show. Text,
 * placeholder, label and cursor stay clearly visible in light and dark.
 */
@Composable
fun seatedTextFieldColors(): androidx.compose.material3.TextFieldColors {
    val dark = com.carbonvpn.app.ui.theme.LocalAppDarkTheme.current
    val text = if (dark) Color(0xFFF2F5FA) else Color(0xFF111827)
    val hint = if (dark) Color(0xFFA3AEC2) else Color(0xFF6B7280)
    return androidx.compose.material3.OutlinedTextFieldDefaults.colors(
        focusedContainerColor = if (dark) Color(0xFF0F1B33) else Color(0xFFF8FAFF),
        unfocusedContainerColor = if (dark) Color(0xFF0F1B33) else Color(0xFFF8FAFF),
        disabledContainerColor = Color.Transparent,
        errorContainerColor = Color.Transparent,
        focusedBorderColor = Color(0xFF2563EB),
        unfocusedBorderColor = Color(0xFF2563EB),
        disabledBorderColor = Color.Transparent,
        errorBorderColor = Color.Transparent,
        focusedTextColor = text,
        unfocusedTextColor = text,
        disabledTextColor = hint,
        errorTextColor = text,
        cursorColor = Color(0xFF2563EB),
        errorCursorColor = Color(0xFF0A84FF),
        focusedPlaceholderColor = hint,
        unfocusedPlaceholderColor = hint,
        disabledPlaceholderColor = hint,
        focusedLabelColor = hint,
        unfocusedLabelColor = hint,
        disabledLabelColor = hint,
        focusedLeadingIconColor = Color(0xFF2563EB),
        unfocusedLeadingIconColor = Color(0xFF2563EB),
        focusedTrailingIconColor = Color(0xFF2563EB),
        unfocusedTrailingIconColor = Color(0xFF2563EB),
    )
}

@Composable
fun SeatedCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier.seated()) { content() }
}

/**
 * Roya vc54: the ONE round blue icon button of the whole app — lightning,
 * dots, plus, back, stop, info, arrows, close, sync and every other round
 * icon button render through this. Blue #0A84FF fill, white icon,
 * light-blue border 1.5dp, the same seated shadow 7, CircleShape.
 * Callers keep their exact size and position; only the old separate
 * IconButton/FAB shadow styles are deleted. The info "i" is white on
 * blue here, never a white blob on a white card.
 */
@Composable
fun SeatedIconButton(
    painter: androidx.compose.ui.graphics.painter.Painter,
    label: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 48.dp,
    iconSize: androidx.compose.ui.unit.Dp = 22.dp,
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    iconModifier: Modifier = Modifier,
    fill: Color = Color(0xFF0A84FF),
    iconTint: Color = Color.White,
    shadowElevation: androidx.compose.ui.unit.Dp? = null,
    borderColor: Color? = null,
) {
    val interaction = androidx.compose.runtime.remember {
        androidx.compose.foundation.interaction.MutableInteractionSource()
    }
    Box(
        modifier
            .size(size)
            .seated(
                shape = androidx.compose.foundation.shape.CircleShape,
                fill = fill,
                borderWidth = 1.5.dp,
                borderColor = borderColor ?: if (com.carbonvpn.app.ui.theme.LocalAppDarkTheme.current) Color(0xFF6FB6FF) else Color(0xFF8ECBFF),
                shadowElevation = shadowElevation,
            )
            .combinedClickable(
                interactionSource = interaction,
                indication = androidx.compose.material3.ripple(color = Color.White),
                enabled = enabled,
                role = androidx.compose.ui.semantics.Role.Button,
                onClickLabel = label,
                onLongClick = onLongClick,
                onClick = onClick,
            )
            .alpha(if (enabled) 1f else 0.38f),
        contentAlignment = androidx.compose.ui.Alignment.Center,
    ) {
        androidx.compose.material3.Icon(
            painter = painter,
            contentDescription = label,
            tint = iconTint,
            modifier = iconModifier.size(iconSize),
        )
    }
}

/** ImageVector twin of [SeatedIconButton] (GlassIcons / Noir icons). */
@Composable
fun SeatedIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 48.dp,
    iconSize: androidx.compose.ui.unit.Dp = 22.dp,
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    iconModifier: Modifier = Modifier,
    fill: Color = Color(0xFF0A84FF),
    iconTint: Color = Color.White,
) {
    SeatedIconButton(
        painter = androidx.compose.ui.graphics.vector.rememberVectorPainter(icon),
        label = label,
        onClick = onClick,
        modifier = modifier,
        size = size,
        iconSize = iconSize,
        enabled = enabled,
        onLongClick = onLongClick,
        iconModifier = iconModifier,
        fill = fill,
        iconTint = iconTint,
    )
}

/** Exact server-count badge for sublink chips. vc161: never an empty/zero badge. */
@Composable
fun ServerCountBadge(count: Int, selected: Boolean) {
    if (count <= 0) return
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

/** Roya vc54: opaque seated chip (user-agent gray-blob fix). Fill is
 *  always opaque: white / selected #E8F3FF in light, card / deep blue
 *  in dark; text #16181D / selected #0A5FCC. One shadow+clip+fill via
 *  seated (chip shadow ~radius14/offset5 via elevation 7). */
@Composable
fun SeatedChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dark = com.carbonvpn.app.ui.theme.LocalAppDarkTheme.current
    val fill = when {
        selected && dark -> Color(0xFF1D3A5F)
        selected -> Color(0xFFE8F3FF)
        dark -> Color(0xFF182131)
        else -> Color.White
    }
    val content = when {
        selected && dark -> Color(0xFF6FB6FF)
        selected -> Color(0xFF0A5FCC)
        dark -> Color(0xFFF2F5FA)
        else -> Color(0xFF16181D)
    }
    Box(
        modifier
            .seated(shape = RoundedCornerShape(50), fill = fill)
            .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides content,
        ) { label() }
    }
}

