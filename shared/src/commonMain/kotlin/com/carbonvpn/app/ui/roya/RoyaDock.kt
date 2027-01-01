package com.carbonvpn.app.ui.roya

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carbonvpn.app.ui.navigation.TopDestination
import com.carbonvpn.app.ui.onboarding.TourTargets
import com.carbonvpn.app.ui.onboarding.tourTarget
import com.carbonvpn.app.ui.theme.misansFamily
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

val RoyaDockHeight: Dp = 72.dp
val RoyaDockMargin: Dp = 14.dp

// Liquid-glass dock, exact picked code (2026-12-29): static matte glass,
// no live blur so scrolling never lags. Colors per tab.
private fun dockColor(dest: TopDestination): Color = when (dest) {
    TopDestination.Home -> Color(0xFF0A84FF)
    TopDestination.Servers -> Color(0xFFBF5AF2)
    TopDestination.Map -> Color(0xFF30D158)
    TopDestination.Settings -> Color(0xFFFF9F0A)
    else -> Color(0xFF0A84FF)
}

@Composable
fun RoyaDock(
    tabs: List<TopDestination>,
    current: TopDestination,
    onSelect: (TopDestination) -> Unit,
    visible: Boolean,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val dark = Roya.colors.dark
    Box(
        modifier.fillMaxWidth().navigationBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = slideInVertically(spring(dampingRatio = 0.72f, stiffness = 173f)) { it * 2 } + fadeIn(),
            exit = slideOutVertically(spring(dampingRatio = 0.72f, stiffness = 173f)) { it * 2 } + fadeOut(),
        ) {
            val shape = RoundedCornerShape(24.dp) // vc162 blue dock exact
            Box(
                Modifier.fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .padding(bottom = 14.dp)
                    .height(72.dp)
                    .shadow(0.dp, shape)
                    .clip(shape)
                    .background(if (dark) Color(0xFF151B2E) else Color(0xFFFFFFFF)), // vc138 solid: content never shows through
            ) {
                // Static matte layer (instead of live blur)
                Box(
                    Modifier.matchParentSize().background(
                        Brush.horizontalGradient(
                            listOf(
                                Color(0xFF0A84FF).copy(alpha = 0.18f),
                                Color(0xFF2563EB).copy(alpha = 0.10f),
                                Color(0xFF2563EB).copy(alpha = 0.08f),
                                Color(0xFF2563EB).copy(alpha = 0.06f),
                            ),
                        ),
                    ),
                )
                // Glass shine 0%
                Box(
                    Modifier.matchParentSize().background(
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = if (dark) 0.10f else 0.35f),
                                Color.White.copy(alpha = 0.00f),
                                Color.Transparent,
                            ),
                        ),
                    ),
                )
                Box(Modifier.matchParentSize().border(1.dp, Color.White.copy(alpha = if (dark) 0.18f else 0.55f), shape))
                Row(Modifier.fillMaxSize().padding(8.dp)) {
                    tabs.forEach { dest ->
                        val selected = dest == current
                        val color = dockColor(dest)
                        val label = stringResource(dest.labelRes)
                        Box(
                            Modifier.weight(1f).fillMaxHeight().padding(horizontal = 3.dp, vertical = 3.dp)
                                .tourTarget(TourTargets.nav(dest.name))
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    if (selected) Brush.verticalGradient(
                                        if (dark) listOf(Color(0xFF256FFB), Color(0xFF1D4ED8)) else listOf(Color(0xFFE6F0FF), Color(0xFFE6F0FF)),
                                    ) else Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent)),
                                )
                                .semantics { contentDescription = label; this.selected = selected }
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Tab,
                                ) {
                                    if (!selected) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(dest)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                // vc118 dock icons: subscription white card quota bar + clock badge;
                                // settings gear glass circle + blue dot; others colorful iOS tiles.
                                Box(contentAlignment = Alignment.Center) {
                                    when (dest) {
                                        TopDestination.Subscriptions -> Column(
                                            Modifier.size(width = 46.dp, height = 34.dp)
                                                .clip(RoundedCornerShape(12.dp)).background(Color.White)
                                                .padding(horizontal = 7.dp, vertical = 6.dp),
                                            verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
                                        ) {
                                            Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)).background(Color(0xFFE5EAF2))) {
                                                Box(Modifier.fillMaxWidth(0.72f).fillMaxHeight().clip(RoundedCornerShape(999.dp)).background(color))
                                            }
                                            Box(Modifier.padding(top = 5.dp).fillMaxWidth(0.62f).height(5.dp).clip(RoundedCornerShape(999.dp)).background(Color(0xFFD6DEEA)))
                                        }
                                        TopDestination.Settings -> Box(
                                            Modifier.size(34.dp).clip(RoundedCornerShape(999.dp))
                                                .background(if (dark) Color(0xFF2A2F3A) else Color(0xFFEAF2FB))
                                                .border(1.dp, Color.White.copy(alpha = if (dark) 0.28f else 0.75f), RoundedCornerShape(999.dp)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(com.carbonvpn.app.ui.glass.GlassIcons.Gear, null,
                                                tint = Color(0xFF0A84FF), modifier = Modifier.size(24.dp))
                                        }
                                        else -> Box(
                                            Modifier.size(width = 46.dp, height = 34.dp)
                                                .clip(RoundedCornerShape(15.dp))
                                                .background(Brush.verticalGradient(listOf(lerp(color, Color.White, 0.22f), color, lerp(color, Color.Black, 0.13f)))),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                when (dest) {
                                                    TopDestination.Home -> com.carbonvpn.app.ui.glass.GlassIcons.Shield
                                                    TopDestination.Servers -> com.carbonvpn.app.ui.glass.GlassIcons.Box
                                                    TopDestination.Map -> com.carbonvpn.app.ui.glass.GlassIcons.MapFill
                                                    TopDestination.SpeedTest -> com.carbonvpn.app.ui.glass.GlassIcons.Speed
                                                    TopDestination.Logs -> com.carbonvpn.app.ui.glass.GlassIcons.Logs
                                                    TopDestination.Routing -> com.carbonvpn.app.ui.glass.GlassIcons.Routing
                                                    TopDestination.Apps -> com.carbonvpn.app.ui.glass.GlassIcons.Apps
                                                    TopDestination.Vault -> com.carbonvpn.app.ui.glass.GlassIcons.Lock
                                                    else -> com.carbonvpn.app.ui.glass.GlassIcons.Box
                                                },
                                                null, tint = Color.White, modifier = Modifier.size(26.dp),
                                            )
                                        }
                                    }
                                    if (dest == TopDestination.Subscriptions) {
                                        Box(
                                            Modifier.align(Alignment.TopEnd).size(16.dp).clip(RoundedCornerShape(999.dp))
                                                .background(color).border(1.5.dp, Color.White, RoundedCornerShape(999.dp)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(com.carbonvpn.app.ui.glass.GlassIcons.Timer, null, tint = Color.White, modifier = Modifier.size(10.dp))
                                        }
                                    }
                                }
                                Text(
                                    label,
                                    fontFamily = misansFamily(),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) { if (dark) Color.White else Color(0xFF2563EB) } else if (dark) Color(0xFF98A2B3) else Color(0xFF667085),
                                    maxLines = 2,
                                    lineHeight = 13.sp,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                                )
                                Box(
                                    Modifier.padding(top = 2.dp).size(4.dp).clip(RoundedCornerShape(999.dp))
                                        .background(if (selected) { if (dark) Color.White else Color(0xFF2563EB) } else Color.Transparent),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
