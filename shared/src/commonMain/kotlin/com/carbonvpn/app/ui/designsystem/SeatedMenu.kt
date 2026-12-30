package com.carbonvpn.app.ui.designsystem

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.carbonvpn.app.ui.components.seated
import com.carbonvpn.app.ui.theme.LocalAppDarkTheme
import com.carbonvpn.app.ui.theme.RoundedCornerShape

/**
 * Roya vc54: the one dropdown menu. Popup with 40dp shadow space,
 * radius 30, opaque white / dark #182131, blue border, seated shadow,
 * 25% scrim tap-to-close, fade+scale from the button (180ms), scrolls
 * when tall. Dividers inside use SeatedMenuDivider (#E3ECF7).
 */
@Composable
fun SeatedMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (!expanded) return
    val dark = LocalAppDarkTheme.current
    Popup(
        alignment = Alignment.TopEnd,
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(focusable = true, usePlatformDefaultWidth = false),
    ) {
        Box(
            Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.25f))
                .clickable { onDismissRequest() },
        ) {
            AnimatedVisibility(
                visible = true,
                enter = fadeIn(tween(180)) + scaleIn(tween(180), initialScale = 0.92f, transformOrigin = TransformOrigin(1f, 0f)),
                exit = fadeOut(tween(180)) + scaleOut(tween(180), targetScale = 0.92f, transformOrigin = TransformOrigin(1f, 0f)),
                modifier = Modifier.align(Alignment.TopEnd).padding(40.dp),
            ) {
                CompositionLocalProvider(
                    LocalContentColor provides if (dark) Color(0xFFF2F5FA) else Color(0xFF16181D),
                ) {
                    Column(
                        modifier
                            .widthIn(min = 220.dp, max = 320.dp)
                            .heightIn(max = 480.dp)
                            .seated(
                                shape = RoundedCornerShape(30.dp),
                                fill = if (dark) Color(0xFF182131) else Color.White,
                                borderColor = if (dark) Color(0xFF3D7BD9) else null,
                            )
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 6.dp),
                        content = content,
                    )
                }
            }
        }
    }
}

@Composable
fun SeatedMenuDivider() {
    val dark = LocalAppDarkTheme.current
    Box(
        Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            .background(if (dark) Color(0xFF3D7BD9) else Color(0xFFE3ECF7))
            .heightIn(min = 1.dp, max = 1.dp)
            .widthIn(min = 180.dp),
    )
}

/** Roya vc54: navigation chevron — blue rounded-square, white chevron,
 *  seated shadow (the circled Settings one, everywhere). */
@Composable
fun SeatedChevron(modifier: Modifier = Modifier, size: androidx.compose.ui.unit.Dp = 36.dp) {
    Box(
        modifier.size(size).seated(
            shape = RoundedCornerShape(12.dp),
            fill = Color(0xFF0A84FF),
            borderColor = if (LocalAppDarkTheme.current) Color(0xFF6FB6FF) else Color(0xFF8ECBFF),
            borderWidth = 1.5.dp,
        ),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.material3.Icon(
            com.carbonvpn.app.ui.glass.GlassIcons.ChevronRight,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(16.dp),
        )
    }
}
