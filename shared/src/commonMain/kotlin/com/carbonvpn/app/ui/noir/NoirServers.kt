@file:OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.carbonvpn.app.ui.noir

import com.carbonvpn.app.ui.components.seatedCard
import com.carbonvpn.app.ui.components.seated

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import com.carbonvpn.app.ui.theme.CircleShape
import com.carbonvpn.app.ui.theme.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.carbonvpn.app.core.VpnManager
import com.carbonvpn.app.domain.config.Subscription
import com.carbonvpn.app.domain.config.VpnProfile
import com.carbonvpn.app.domain.model.ConnectionState
import com.carbonvpn.app.domain.model.NoirDensity
import com.carbonvpn.app.platform.currentTimeMillis
import com.carbonvpn.app.shared.resources.Res
import com.carbonvpn.app.shared.resources.*
import com.carbonvpn.app.ui.format.formatBytes
import com.carbonvpn.app.ui.format.ltrIsolate
import com.carbonvpn.app.ui.glass.GlassIcons
import com.carbonvpn.app.ui.onboarding.TourTargets
import com.carbonvpn.app.ui.onboarding.tourTarget
import com.carbonvpn.app.ui.platform.LocalPlatform
import com.carbonvpn.app.ui.platform.appVerticalScroll
import com.carbonvpn.app.ui.platform.onSecondaryClick
import com.carbonvpn.app.ui.platform.rememberAppSheetState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private const val NoirServersSingBox = " · sing-box"
private const val NoirServersRiseWindowMs = 800L
private const val NoirServersRiseStepMs = 45
private const val NoirServersRiseLimit = 12
private val NoirServersRiseEasing = CubicBezierEasing(0.2f, 0.9f, 0.25f, 1f)

private class NoirServersMetrics(val height: Dp, val flag: Dp, val name: TextUnit, val detail: TextUnit)

private val NoirServersCompact = NoirServersMetrics(62.dp, 36.dp, 16.sp, 12.sp)
private val NoirServersNormal = NoirServersMetrics(92.dp, 44.dp, 16.sp, 13.sp) // vc105 clean server card
private val NoirServersRoomy = NoirServersMetrics(90.dp, 50.dp, 18.sp, 14.sp)

private class NoirServersTool(
    val icon: ImageVector,
    val label: StringResource,
    val onClick: () -> Unit,
    val danger: Boolean = false,
)

@Composable
fun rememberNoirServersConnection(): ConnectionState {
    val flow = remember { VpnManager.status.map { it.state }.distinctUntilChanged() }
    val state by flow.collectAsStateWithLifecycle(VpnManager.status.value.state)
    return state
}

@Composable
fun noirServersGap(): Dp = when (Noir.prefs.density) {
    NoirDensity.Compact -> 6.dp
    NoirDensity.Normal -> 8.dp
    NoirDensity.Roomy -> 10.dp
}

data class NoirServersColumns(val twoColumns: Boolean) : GridCells {
    override fun Density.calculateCrossAxisCellSizes(availableSize: Int, spacing: Int): List<Int> {
        val count = if (twoColumns && availableSize >= 640.dp.roundToPx()) 2 else 1
        val usable = (availableSize - spacing * (count - 1)).coerceAtLeast(0)
        val cell = usable / count
        val rest = usable % count
        return List(count) { cell + if (it < rest) 1 else 0 }
    }
}

@Composable
fun Modifier.noirServersRise(index: Int, startedAt: Long): Modifier {
    val m = Noir.motion
    val play = remember(startedAt) { m.animate && currentTimeMillis() - startedAt <= NoirServersRiseWindowMs }
    if (!play) return this
    val reveal = remember(startedAt) { Animatable(0f) }
    LaunchedEffect(reveal) {
        reveal.animateTo(
            1f,
            m.tween(680, NoirServersRiseEasing, index.coerceAtMost(NoirServersRiseLimit) * NoirServersRiseStepMs),
        )
    }
    return graphicsLayer {
        val v = reveal.value
        alpha = 1f // vc63: shadow constant first frame, no fade/ghost
        translationY = (1f - v) * 8.dp.toPx()
    }
}

@Composable
fun NoirServersTopBar(
    title: String,
    count: String?,
    testing: Boolean,
    pingDone: Int = 0,
    pingTotal: Int = 0,
    onPing: () -> Unit,
    pingMenuOpen: Boolean,
    onPingMenuDismiss: () -> Unit,
    pingMenu: @Composable ColumnScope.() -> Unit,
    onAdd: () -> Unit,
    onAddLongPress: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Noir.colors
    val haptics = rememberNoirHaptics()
    val platform = LocalPlatform.current
    val menuShape = RoundedCornerShape(Noir.corner * 0.8f)
    val boltTransition = androidx.compose.animation.core.rememberInfiniteTransition(label = "bolt")
    val boltRotation by boltTransition.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            androidx.compose.animation.core.tween(900, easing = androidx.compose.animation.core.LinearEasing),
            androidx.compose.animation.core.RepeatMode.Restart,
        ),
        label = "boltRotation",
    )
    Column(modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 8.dp)) { // vc167 titleTopPadding=14.dp exact preview, no clip/overlap
        // vc167 exact top capsule picked by Amir: circle=40.dp, label=11.sp
        // blue bold one-line, padV=6.dp, gap=2.dp, radius=26.dp, equal
        // columns with dividers. Dock and title untouched.
        NoirFitTitle(title, NoirType.hero(24.sp), c.text, Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        val faTop = androidx.compose.ui.text.intl.Locale.current.language == "fa"
        Row(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(if (c.dark) Color.White.copy(alpha = 0.07f) else Color.White.copy(alpha = 0.72f))
                .border(1.5.dp, Color(0xFF0A84FF).copy(alpha = 0.45f), RoundedCornerShape(26.dp))
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Box(contentAlignment = Alignment.Center) {
                NoirIconButton(
                    icon = GlassIcons.Bolt,
                    label = stringResource(if (testing) Res.string.ping_stop else Res.string.ping_test),
                    onClick = onPing,
                    onLongClick = { platform.toast(if (testing) "توقف تست پینگ" else "تست پینگ همه سرورها") },
                    size = 40.dp,
                    iconSize = 22.dp,
                    tint = Color.White,
                    container = Color(0xFFFF9F0A),
                    outline = null,
                    modifier = Modifier.tourTarget(TourTargets.SERVERS_PING)
                        .graphicsLayer { rotationZ = if (testing) boltRotation else 0f },
                )
                if (testing) {
                    androidx.compose.material3.CircularProgressIndicator(
                        progress = { if (pingTotal > 0) (pingDone.toFloat() / pingTotal).coerceIn(0f, 1f) else 0f },
                        modifier = Modifier.size(40.dp),
                        color = Color.White,
                        trackColor = Color.White.copy(alpha = 0.35f),
                        strokeWidth = 2.5.dp,
                    )
                }
                com.carbonvpn.app.ui.glass.CarbonDropdownMenu(
                    expanded = pingMenuOpen,
                    onDismissRequest = onPingMenuDismiss,
                    content = pingMenu,
                )
            }
            Text(if (testing) (if (faTop) "توقف" else "Stop") else if (faTop) "تست سرعت" else "Speed", style = NoirType.caption(11.sp, androidx.compose.ui.text.font.FontWeight.Bold), color = if (c.dark) Color(0xFF5EB1FF) else Color(0xFF0A84FF), maxLines = 1)
            }
            Box(Modifier.width(1.dp).height(58.dp).background(Color(0xFF0A84FF).copy(alpha = if (c.dark) 0.28f else 0.18f)))
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Box {
                NoirIconButton(
                    icon = GlassIcons.More,
                    label = stringResource(Res.string.servers_actions),
                    onClick = onMore,
                    onLongClick = { platform.toast("گزینه‌های بیشتر سرورها") },
                    size = 40.dp,
                    iconSize = 22.dp,
                    tint = Color.White,
                    container = Color(0xFFBF5AF2),
                    outline = null,
                    modifier = Modifier.tourTarget(TourTargets.SERVERS_MORE),
                )
            }
            Text(if (faTop) "گزینه‌ها" else "Options", style = NoirType.caption(11.sp, androidx.compose.ui.text.font.FontWeight.Bold), color = if (c.dark) Color(0xFF5EB1FF) else Color(0xFF0A84FF), maxLines = 1)
            }
            Box(Modifier.width(1.dp).height(58.dp).background(Color(0xFF0A84FF).copy(alpha = if (c.dark) 0.28f else 0.18f)))
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            NoirIconButton(
                icon = GlassIcons.Plus,
                label = stringResource(Res.string.servers_add),
                onClick = onAdd,
                onLongClick = {
                    haptics.heavy()
                    platform.toast("افزودن سرور")
                    onAddLongPress()
                },
                tint = Color.White,
                container = Color(0xFF30D158),
                outline = null,
                size = 40.dp,
                iconSize = 22.dp,
                modifier = Modifier.tourTarget(TourTargets.SERVERS_ADD),
            )
            Text(if (faTop) "افزودن" else "Add", style = NoirType.caption(11.sp, androidx.compose.ui.text.font.FontWeight.Bold), color = if (c.dark) Color(0xFF5EB1FF) else Color(0xFF0A84FF), maxLines = 1)
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(top = 2.dp, end = 6.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Spacer(Modifier.weight(1f))
            if (count != null) {
                Box(Modifier.padding(bottom = 8.dp)) {
                    if (Noir.latin) {
                        NoirOdometer(
                            text = NoirType.caps(count),
                            style = NoirType.mono(11.sp).copy(letterSpacing = 0.08.em),
                            color = c.text2,
                        )
                    } else {
                        Text(count, style = NoirType.caption(12.sp), color = c.text2, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
fun NoirServersPingProgress(real: Boolean, done: Int, total: Int, modifier: Modifier = Modifier) {
    val c = Noir.colors
    val target = if (total <= 0) 0f else (done.toFloat() / total).coerceIn(0f, 1f)
    val shown by animateFloatAsState(target, Noir.motion.settle(), label = "noir-servers-ping")
    Column(
        modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            NoirDot(color = c.accent, pulsing = true, size = 6.dp)
            Text(
                NoirType.caps(stringResource(if (real) Res.string.ping_real else Res.string.ping_tcp)),
                style = NoirType.eyebrow(),
                color = c.text2,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            NoirOdometer(text = "$done / $total", style = NoirType.mono(12.sp), color = c.text)
        }
        Box(Modifier.fillMaxWidth().height(4.dp).clip(NoirShapes.pill).background(c.raised3)) {
            Box(
                Modifier
                    .fillMaxWidth(shown.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .clip(NoirShapes.pill)
                    .background(c.accent),
            )
        }
    }
}

@Composable
fun NoirServersSelectionBar(
    visible: Boolean,
    count: Int,
    allSelected: Boolean,
    canMove: Boolean,
    onToggleAll: () -> Unit,
    onMove: () -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Noir.colors
    val m = Noir.motion
    AnimatedVisibility(
        visible = visible,
        modifier = modifier.fillMaxWidth(),
        enter = expandVertically(m.spring(0.8f, 420f, IntSize.VisibilityThreshold), clip = false) + fadeIn(m.tween(220)),
        exit = shrinkVertically(m.spring(0.9f, 520f, IntSize.VisibilityThreshold), clip = false) + fadeOut(m.tween(140)),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .height(56.dp)
                .clip(NoirShapes.pill)
                .background(c.raised2)
                .border(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f), NoirShapes.pill)
                // Amir 2026-12-29: even gaps between the multi-select
                // buttons, all kept inside the selection card.
                .padding(start = 16.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                stringResource(Res.string.select_count, count),
                style = NoirType.label(15.sp, FontWeight.Bold),
                color = c.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            NoirButton(
                text = stringResource(if (allSelected) Res.string.select_none else Res.string.select_all),
                onClick = onToggleAll,
                kind = NoirButtonKind.Ghost,
                height = 40.dp,
            )
            // vc62-multiselect-solid-v1: solid yellow folder / solid red
            // trash stay fully visible even with 0 selected (clicks are
            // guarded no-ops instead of the pale disabled alpha).
            NoirIconButton(
                icon = GlassIcons.Folder,
                label = stringResource(Res.string.groups_move),
                onClick = { if (canMove && count > 0) onMove() },
                size = 40.dp,
                iconSize = 22.dp,
                tint = Color(0xFFFFB300),
                container = Color(0xFFFFF0B3),
                outline = null,
            )
            NoirIconButton(
                icon = GlassIcons.Trash,
                label = stringResource(Res.string.action_delete),
                onClick = { if (count > 0) onDelete() },
                size = 40.dp,
                iconSize = 22.dp,
                tint = Color(0xFFEF4337),
                container = Color(0xFFFDECEA),
                outline = null,
            )
            NoirIconButton(
                icon = GlassIcons.Close,
                label = stringResource(Res.string.action_cancel),
                onClick = onClose,
                size = 40.dp,
                iconSize = 20.dp,
                tint = c.text,
                container = c.raised3,
                outline = null,
            )
        }
    }
}

@Composable
fun NoirServersRow(
    profile: VpnProfile,
    detail: String,
    country: String?,
    subscription: String?,
    active: Boolean,
    connection: ConnectionState,
    selecting: Boolean,
    selected: Boolean,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onClick: () -> Unit,
    canShare: Boolean,
    onPingReal: () -> Unit,
    onPingTcp: () -> Unit,
    onShare: () -> Unit,
    onShareQr: () -> Unit,
    onEdit: () -> Unit,
    onRename: () -> Unit,
    onMoveGroup: (() -> Unit)?,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    displayName: String = profile.name,
    tag: String? = null, // Carbon: "Same IP" for engines that keep your address
    onTogglePin: (() -> Unit)? = null,
    onToggleCdnDecoy: (() -> Unit)? = null,
    // vc161: "tcp"/"real" while that exact test runs for this server.
    pingTestingKind: String? = null,
    menu: @Composable ColumnScope.(close: () -> Unit) -> Unit,
) {
    val c = Noir.colors
    val m = Noir.motion
    val prefs = Noir.prefs
    val haptics = rememberNoirHaptics()
    val metrics = NoirServersNormal // vc105 exact: min84 flag54 name17 subtitle13 in every density
    val live = active && connection == ConnectionState.Connected
    val open = expanded && !selecting
    val chosen = selecting && selected
    val ping = profile.lastPingMs
    var menuOpen by remember { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    val bring = remember { BringIntoViewRequester() }
    var wasOpen by remember { mutableStateOf(open) }
    LaunchedEffect(open) {
        if (open && !wasOpen) {
            delay(m.ms(300).toLong())
            bring.bringIntoView()
        }
        wasOpen = open
    }
    val fill by animateColorAsState(
        if (active || chosen || open) c.raised2 else c.raised,
        m.tween(300),
        label = "noir-servers-row-fill",
    )
    val edge by animateColorAsState(
        when {
            live -> Color(0xFF30D158)
            chosen || active -> Color(0xFF0A84FF)
            else -> c.line
        },
        m.tween(300),
        label = "noir-servers-row-edge",
    )
    val wash = if (active && prefs.glow && prefs.flagGlow) rememberFlagColors(country) else emptyList()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val shape = NoirShapes.row()
    Box(
        modifier
            .fillMaxWidth()
            .bringIntoViewRequester(bring)
            .noirPress(interaction, 0.975f)
            .seatedCard(shape = RoundedCornerShape(30.dp), fill = fill)
            .then(
                if (wash.isNotEmpty()) {
                    Modifier.serversWash(wash, prefs.glowStrength, rtl, 16.dp + metrics.flag / 2, metrics.height / 2)
                } else {
                    Modifier
                },
            )
            .onSecondaryClick { if (!selecting) menuOpen = true },
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = metrics.height)
                    .clickable(
                        interactionSource = interaction,
                        indication = noirHighlight(),
                        role = Role.Button,
                    ) {
                        if (selecting) haptics.tick() else if (!active) haptics.confirm()
                        onClick()
                    }
                    .padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AnimatedVisibility(
                    visible = selecting,
                    enter = expandHorizontally(m.spring(0.8f, 520f, IntSize.VisibilityThreshold), expandFrom = Alignment.Start) +
                        fadeIn(m.tween(160)),
                    exit = shrinkHorizontally(m.spring(0.9f, 640f, IntSize.VisibilityThreshold), shrinkTowards = Alignment.Start) +
                        fadeOut(m.tween(110)),
                ) {
                    ServersSelectMark(selected)
                }
                // Amir 2026-12-29: the real exit-country flag always
                // stays beside the server name (globe until verified);
                // no preference may hide it again.
                ServersFlag(country, metrics.flag, active, live, fill)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    // vc62-subscription-inner-v1: same exact Servers row
                    // inside subscriptions; name/protocol one clean line,
                    // never wrapped weirdly or truncated mid-tag.
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (active && country == null) {
                            NoirDot(color = if (live) c.accent else c.text2, pulsing = live, size = 7.dp)
                        }
                        // vc165: server name always one full line (Lantern
                        // Sweden wrapped); fit-shrink instead of wrapping
                        // or truncating the name.
                        NoirFitTitle(
                            displayName,
                            style = NoirType.headline(metrics.name),
                            color = c.text,
                            modifier = Modifier.weight(1f),
                            minSize = 13.sp,
                        )
                        if (profile.pinned) {
                            Icon(GlassIcons.Pin, contentDescription = null, tint = c.text, modifier = Modifier.size(13.dp))
                        }
                        if (tag != null) {
                            ServersTag(text = tag, color = c.text, container = c.raised3)
                        }
                        Spacer(Modifier.weight(1f))
                        Box(Modifier.clip(NoirShapes.pill).background(c.raised3).padding(horizontal = 8.dp, vertical = 4.dp)) {
                            if (pingTestingKind != null) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    androidx.compose.material3.CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp, color = c.accent)
                                    Text(
                                        if (androidx.compose.ui.text.intl.Locale.current.language == "fa") "تست…" else "Testing…",
                                        style = NoirType.caption(12.sp, FontWeight.SemiBold), color = c.text, maxLines = 1,
                                    )
                                }
                            } else ServersLtr {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    if (prefs.rowSignal) NoirSignal(pingMs = if (live && (ping == null || ping <= 0)) 100 else ping?.let { if (it > 0) it else -1 })
                                    ServersPing(if (live && (ping == null || ping <= 0)) null else ping, Modifier.widthIn(min = 34.dp), live = live)
                                }
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (active) ServersStateTag(live)
                        if (prefs.rowProtocol) {
                            Box(Modifier.weight(1f)) {
                                ServersDetailLine(
                                    detail, metrics.detail,
                                    state = !active && ping != null && ping <= 0,
                                    live = false,
                                    failed = !active && ping != null && ping <= 0,
                                )
                            }
                        } else {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
                if (selecting) {
                    Spacer(Modifier.width(6.dp))
                } else {
                    // vc114 clean card: flag/name/ping/switch only.
                    // Pin/share/QR/edit/rename/favorite live in three-dot menu;
                    // details stay collapsed until chosen there.
                    NoirSwitch(checked = active, onCheckedChange = { onClick() })
                    // vc133 expand/collapse chevron replaces three-dot; actions inside expanded details/menu.
                    Box(
                        Modifier.size(48.dp).clip(CircleShape).background(c.raised3)
                            .clickable(role = Role.Button) { onExpandedChange(!expanded) },
                        contentAlignment = Alignment.Center,
                    ) {
                        val chevronRotation by androidx.compose.animation.core.animateFloatAsState(
                            targetValue = if (expanded) 270f else 90f,
                            animationSpec = androidx.compose.animation.core.tween(280),
                            label = "server-chevron",
                        )
                        Icon(GlassIcons.ChevronRight, contentDescription = if (androidx.compose.ui.text.intl.Locale.current.language == "fa") "جزئیات سرور" else "Server details",
                            tint = c.text, modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = chevronRotation })
                    }
                }
            }
            AnimatedVisibility(
                visible = open,
                enter = expandVertically(m.spring(0.74f, 360f, IntSize.VisibilityThreshold), expandFrom = Alignment.Top, clip = true) +
                    fadeIn(m.tween(320, delay = 110)),
                exit = shrinkVertically(m.spring(0.9f, 520f, IntSize.VisibilityThreshold), shrinkTowards = Alignment.Top, clip = true) +
                    fadeOut(m.tween(120)),
            ) {
                ServersDetails(
                    profile = profile,
                    subscription = subscription,
                    active = active,
                    connection = connection,
                    canShare = canShare,
                    onUse = onClick,
                    onPingReal = onPingReal,
                    onPingTcp = onPingTcp,
                    onShare = onShare,
                    onShareQr = onShareQr,
                    onEdit = onEdit,
                    onRename = onRename,
                    onMoveGroup = onMoveGroup,
                    onDelete = onDelete,
                    onTogglePin = onTogglePin,
                    onToggleCdnDecoy = onToggleCdnDecoy,
                    pingTestingKind = pingTestingKind,
                )
            }
        }
        Box(Modifier.align(Alignment.TopEnd).padding(top = 10.dp, end = 14.dp)) {
            com.carbonvpn.app.ui.glass.CarbonDropdownMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false },
            ) {
                com.carbonvpn.app.ui.glass.CarbonMenuItem(
                    text = if (androidx.compose.ui.text.intl.Locale.current.language == "fa") "جزئیات" else "Details",
                    icon = null,
                    glassIcon = GlassIcons.Info,
                    onClick = { menuOpen = false; onExpandedChange(!expanded) },
                )
                menu { menuOpen = false }
            }
        }
    }
}

@Composable
fun NoirServersProviderCard(
    sub: Subscription,
    serverCount: Int,
    updatedAgo: String?,
    updating: Boolean,
    onUpdate: () -> Unit,
    onManage: () -> Unit,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Noir.colors
    val now = currentTimeMillis()
    val used = sub.used
    val total = sub.total
    val fraction = if (used != null && total != null && total > 0) (used.toDouble() / total).toFloat().coerceIn(0f, 1f) else null
    val expireAt = sub.expireAt
    val expired = expireAt != null && expireAt <= now
    val daysLeft = expireAt?.let { ((it - now) / 86_400_000L).toInt() }
    val exhausted = fraction != null && fraction >= 1f
    val warning = !expired && !exhausted && ((fraction != null && fraction > 0.8f) || (daysLeft != null && daysLeft < 3))
    val state = when {
        expired || exhausted -> c.bad
        warning -> c.warn
        else -> c.chalk
    }
    val usageText = when {
        used != null && total != null ->
            stringResource(Res.string.subs_usage, ltrIsolate(formatBytes(used)), ltrIsolate(formatBytes(total)))
        used != null -> stringResource(Res.string.subs_usage_unlimited, ltrIsolate(formatBytes(used)))
        else -> null
    }
    val expiryText = when {
        expired -> stringResource(Res.string.subs_expired)
        exhausted -> stringResource(Res.string.subs_quota_exhausted)
        daysLeft == null -> null
        daysLeft <= 0 -> stringResource(Res.string.subs_expires_today)
        daysLeft == 1 -> stringResource(Res.string.subs_one_day_left)
        else -> stringResource(Res.string.subs_days_left, daysLeft)
    }
    NoirCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(44.dp).clip(CircleShape).background(c.raised3), contentAlignment = Alignment.Center) {
                Icon(GlassIcons.Link, contentDescription = null, tint = c.text, modifier = Modifier.size(20.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    sub.title?.takeIf { it.isNotBlank() } ?: sub.name,
                    style = NoirType.headline(16.sp),
                    color = c.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    NoirType.caps(stringResource(Res.string.roya_sub_meta, serverCount) + (updatedAgo?.let { " · $it" } ?: "")),
                    style = serversMetaStyle(),
                    color = c.text2,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                if (updating) {
                    NoirSpinner(size = 20.dp, color = c.text)
                } else {
                    NoirIconButton(
                        icon = GlassIcons.Refresh,
                        label = stringResource(Res.string.subs_update),
                        onClick = onUpdate,
                        container = c.raised3,
                        outline = null,
                    )
                }
            }
        }
        if (fraction != null) {
            ServersUsageBar(fraction, state)
        }
        if (usageText != null || expiryText != null) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    usageText.orEmpty(),
                    style = NoirType.body(13.sp),
                    color = c.text2,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (expiryText != null) {
                    Text(
                        expiryText,
                        style = NoirType.label(13.sp),
                        color = if (expired || exhausted || warning) state else c.text2,
                        maxLines = 1,
                    )
                }
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            sub.supportUrl?.let { url ->
                NoirChip(
                    label = stringResource(Res.string.subs_support),
                    selected = false,
                    onClick = { onOpenUrl(url) },
                    leading = GlassIcons.Info,
                )
            }
            sub.webPageUrl?.let { url ->
                NoirChip(
                    label = stringResource(Res.string.subs_website),
                    selected = false,
                    onClick = { onOpenUrl(url) },
                    leading = GlassIcons.Globe,
                )
            }
            NoirChip(
                label = stringResource(Res.string.noir_servers_manage),
                selected = false,
                onClick = onManage,
                leading = GlassIcons.Sliders,
            )
        }
    }
}

@Composable
fun NoirServersAutoCard(
    title: String,
    line: String,
    tone: Color,
    active: Boolean,
    live: Boolean,
    onSelect: () -> Unit,
    onDetails: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Noir.colors
    val m = Noir.motion
    val haptics = rememberNoirHaptics()
    val interaction = remember { MutableInteractionSource() }
    val shape = NoirShapes.row()
    val fill by animateColorAsState(if (active) c.raised2 else c.raised, m.tween(300), label = "noir-servers-auto-fill")
    val edge by animateColorAsState(
        if (active) c.accent.copy(alpha = 0.55f) else c.line,
        m.tween(300),
        label = "noir-servers-auto-edge",
    )
    Row(
        modifier
            .fillMaxWidth()
            .noirPress(interaction, 0.975f)
            .seated()
            .clickable(interactionSource = interaction, indication = noirHighlight(), role = Role.Button) {
                haptics.confirm()
                onSelect()
            }
            .heightIn(min = 76.dp)
            .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.size(44.dp).serversHalo(tone, live), contentAlignment = Alignment.Center) {
            Box(Modifier.matchParentSize().clip(CircleShape).background(tone))
            Icon(GlassIcons.Bolt, contentDescription = null, tint = NoirPalette.onColor(tone), modifier = Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    title,
                    style = NoirType.headline(17.sp),
                    color = c.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (active) {
                    ServersTag(stringResource(Res.string.config_active), color = c.onAccent, container = c.accent)
                }
            }
            Text(line, style = NoirType.body(13.sp), color = c.text2, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        // vc62-info-blue-v1: blue seated circle, white i, same 44dp size
        // and shadow as the lightning circle; never gray/clipped.
        NoirIconButton(
            icon = GlassIcons.Info,
            label = stringResource(Res.string.auto_details),
            onClick = onDetails,
            size = 44.dp,
            iconSize = 20.dp,
            tint = Color.White,
            container = Color(0xFF0A84FF),
            outline = null,
        )
    }
}

@Composable
fun NoirServersEmptyState(onAdd: () -> Unit, onPaste: () -> Unit, modifier: Modifier = Modifier) {
    val c = Noir.colors
    Box(modifier, contentAlignment = Alignment.Center) {
        Column(
            Modifier
                .fillMaxWidth()
                .appVerticalScroll(rememberScrollState())
                .padding(horizontal = 32.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ServersRadar(Modifier.size(148.dp))
            Spacer(Modifier.height(26.dp))
            Text(
                stringResource(Res.string.servers_empty_title),
                style = NoirType.title(26.sp),
                color = c.text,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(Res.string.servers_empty_body),
                style = NoirType.body(15.sp),
                color = c.text2,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(26.dp))
            NoirButton(
                text = stringResource(Res.string.servers_add),
                onClick = onAdd,
                kind = NoirButtonKind.Accent,
                icon = GlassIcons.Plus,
                modifier = Modifier.widthIn(max = 320.dp).fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            NoirButton(
                text = stringResource(Res.string.servers_add_clipboard),
                onClick = onPaste,
                kind = NoirButtonKind.Secondary,
                icon = GlassIcons.Clipboard,
                modifier = Modifier.widthIn(max = 320.dp).fillMaxWidth(),
            )
        }
    }
}

@Composable
fun NoirServersNoMatch(onClear: () -> Unit, modifier: Modifier = Modifier) {
    val c = Noir.colors
    Column(
        modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 24.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(stringResource(Res.string.noir_servers_no_match), style = NoirType.title(20.sp), color = c.text)
        Text(stringResource(Res.string.noir_servers_no_match_body), style = NoirType.body(15.sp), color = c.text2)
        Spacer(Modifier.height(2.dp))
        NoirButton(
            text = stringResource(Res.string.action_clear),
            onClick = onClear,
            kind = NoirButtonKind.Primary,
            height = 44.dp,
        )
    }
}

@Composable
private fun ServersLtr(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr, content = content)
}

@Composable
private fun serversTagStyle(): TextStyle =
    if (Noir.latin) {
        NoirType.mono(9.5.sp, FontWeight.SemiBold).copy(letterSpacing = 0.08.em)
    } else {
        NoirType.caption(10.sp, FontWeight.Bold)
    }

@Composable
private fun serversMetaStyle(): TextStyle =
    if (Noir.latin) NoirType.mono(11.sp).copy(letterSpacing = 0.05.em) else NoirType.caption(12.sp)

@Composable
private fun ServersTag(
    text: String,
    color: Color,
    container: Color,
    modifier: Modifier = Modifier,
    caps: Boolean = true,
) {
    Text(
        if (caps) NoirType.caps(text) else text,
        style = serversTagStyle(),
        color = color,
        maxLines = 1,
        softWrap = false,
        modifier = modifier
            .clip(NoirShapes.pill)
            .background(container)
            .padding(horizontal = 7.dp, vertical = 2.dp),
    )
}

@Composable
private fun ServersStateTag(live: Boolean, failed: Boolean = false) {
    val fa = androidx.compose.ui.text.intl.Locale.current.language == "fa"
    ServersTag(
        text = when {
            failed -> if (fa) "ناموفق" else "Failed"
            live -> stringResource(Res.string.noir_servers_badge_live)
            else -> stringResource(Res.string.noir_servers_badge_selected)
        },
        color = Color.White,
        container = when {
            failed -> Color(0xFFEF4337)
            live -> Color(0xFF30D158)
            else -> Color(0xFF0A84FF)
        },
    )
}

@Composable
private fun ServersDetailLine(detail: String, size: TextUnit, state: Boolean, live: Boolean, failed: Boolean = false) {
    val c = Noir.colors
    val singBox = detail.endsWith(NoirServersSingBox)
    val plain = if (singBox) detail.removeSuffix(NoirServersSingBox) else detail
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (state) {
            ServersStateTag(live, failed = failed)
        }
        Text(
            plain,
            style = NoirType.body(size),
            color = c.text2,
            maxLines = 2,
            softWrap = true,
            overflow = TextOverflow.Visible,
            modifier = Modifier.weight(1f),
        )
        if (singBox) {
            ServersTag("sing-box", color = c.text2, container = c.raised3, caps = false)
        }
    }
}

@Composable
private fun ServersPing(ms: Int?, modifier: Modifier = Modifier, live: Boolean = false) {
    val c = Noir.colors
    Box(modifier, contentAlignment = Alignment.CenterEnd) {
        when {
            ms == null -> Text(if (live) "متصل" else "—", style = NoirType.caption(12.sp, FontWeight.SemiBold), color = if (live) c.accent else c.text3, maxLines = 1)
            ms <= 0 -> Text(
                stringResource(Res.string.glass_timeout),
                style = NoirType.caption(12.sp, FontWeight.SemiBold),
                color = c.bad,
                maxLines = 1,
            )
            else -> ServersLtr {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NoirOdometer(text = ms.toString(), style = NoirType.mono(13.sp, FontWeight.SemiBold), color = noirPingColor(ms))
                    Text(" ms", style = NoirType.mono(11.sp), color = c.text3, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun ServersChevron(open: Boolean, onToggle: () -> Unit) {
    val c = Noir.colors
    val m = Noir.motion
    val turn by animateFloatAsState(if (open) 180f else 0f, m.bouncy(), label = "noir-servers-chevron")
    val back by animateColorAsState(if (open) c.raised3 else c.raised3.copy(alpha = 0f), m.tween(220), label = "noir-servers-chevron-bg")
    val label = stringResource(if (open) Res.string.noir_servers_hide_details else Res.string.noir_servers_show_details)
    val interaction = remember { MutableInteractionSource() }
    val tint = if (open) c.text else c.text3
    Box(
        Modifier
            .noirPress(interaction, 0.86f)
            .size(44.dp)
            .clip(CircleShape)
            .background(back)
            .clickable(
                interactionSource = interaction,
                indication = noirHighlight(),
                role = Role.Button,
                onClickLabel = label,
                onClick = onToggle,
            )
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(16.dp).graphicsLayer { rotationZ = turn }) {
            val path = Path().apply {
                moveTo(size.width * 0.2f, size.height * 0.36f)
                lineTo(size.width * 0.5f, size.height * 0.66f)
                lineTo(size.width * 0.8f, size.height * 0.36f)
            }
            drawPath(path, tint, style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
private fun ServersSelectMark(selected: Boolean) {
    val c = Noir.colors
    val p by animateFloatAsState(if (selected) 1f else 0f, Noir.motion.bouncy(), label = "noir-servers-mark")
    val k = p.coerceIn(0f, 1f)
    Box(
        Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(c.chalk.copy(alpha = k))
            .border(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            GlassIcons.CheckBold,
            contentDescription = null,
            tint = c.onChalk,
            modifier = Modifier.size(13.dp).graphicsLayer {
                alpha = k
                scaleX = 0.5f + 0.5f * p
                scaleY = 0.5f + 0.5f * p
            },
        )
    }
}

@Composable
private fun ServersFlag(country: String?, size: Dp, active: Boolean, live: Boolean, ring: Color) {
    val c = Noir.colors
    Box(Modifier.size(size)) {
        Box(Modifier.matchParentSize().serversHalo(c.accent, live))
        NoirFlag(countryCode = country, size = size)
        if (active) {
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 2.dp, y = 2.dp)
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(ring),
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(if (live) c.accent else c.text2))
            }
        }
    }
}

@Composable
private fun Modifier.serversHalo(color: Color, on: Boolean): Modifier {
    val m = Noir.motion
    if (!on || !m.animate) return this
    val transition = rememberInfiniteTransition(label = "noir-servers-halo")
    val wave = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(m.ms(1900), easing = LinearOutSlowInEasing), RepeatMode.Restart),
        label = "noir-servers-halo-wave",
    )
    return drawBehind {
        val p = wave.value
        val r = size.minDimension / 2f
        drawCircle(color.copy(alpha = (0.5f * (1f - p)).coerceIn(0f, 1f)), radius = r * (1f + 0.6f * p), center = center)
    }
}

private fun Modifier.serversWash(colors: List<Color>, strength: Float, rtl: Boolean, x: Dp, y: Dp): Modifier = drawBehind {
    val cx = if (rtl) size.width - x.toPx() else x.toPx()
    val cy = y.toPx()
    val r = size.width * 0.62f
    val step = if (rtl) -1f else 1f
    colors.take(2).forEachIndexed { i, col ->
        val center = Offset(cx + step * i * r * 0.35f, cy)
        drawCircle(
            brush = Brush.radialGradient(
                0f to col.copy(alpha = (0.26f * strength).coerceIn(0f, 1f)),
                1f to Color.Transparent,
                center = center,
                radius = r,
            ),
            radius = r,
            center = center,
        )
    }
}

/** vc161 compact delay-test pill: equal width, >=52dp, full centered label,
 * spinner on the running test, both disabled while either runs. */
@Composable
private fun androidx.compose.foundation.layout.RowScope.ServersDelayButton(
    kind: String,
    labelRes: StringResource,
    icon: ImageVector,
    pingTestingKind: String?,
    onClick: () -> Unit,
) {
    val running = pingTestingKind == kind
    val enabled = pingTestingKind == null
    Row(
        Modifier.weight(1f).heightIn(min = 52.dp)
            .seated(shape = NoirShapes.pill, fill = if (Noir.colors.dark) Color(0xFF1D3A5F) else Color(0xFFEAF4FF))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
    ) {
        if (running) {
            androidx.compose.material3.CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = Noir.colors.accent)
        } else {
            Icon(icon, contentDescription = null, tint = if (enabled) Noir.colors.accent else Noir.colors.text3, modifier = Modifier.size(17.dp))
        }
        Text(
            stringResource(labelRes),
            style = NoirType.label(14.sp, FontWeight.Bold),
            color = if (enabled || running) Noir.colors.text else Noir.colors.text3,
            textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Visible,
        )
    }
}

@Composable
private fun ServersDetails(
    profile: VpnProfile,
    subscription: String?,
    active: Boolean,
    connection: ConnectionState,
    canShare: Boolean,
    onUse: () -> Unit,
    onPingReal: () -> Unit,
    onPingTcp: () -> Unit,
    onShare: () -> Unit,
    onShareQr: () -> Unit,
    onEdit: () -> Unit,
    onRename: () -> Unit,
    onMoveGroup: (() -> Unit)?,
    onDelete: () -> Unit,
    onTogglePin: (() -> Unit)? = null,
    onToggleCdnDecoy: (() -> Unit)? = null,
    pingTestingKind: String? = null,
) {
    val haptics = rememberNoirHaptics()
    val canPing = (!profile.isManagedTunnel || profile.isSingBoxConfig) && !profile.isDnsBasedTunnel
    val ping = profile.lastPingMs
    val tools = buildList {
        // Carbon: pin instead of the per-server delay test and the group move.
        if (onTogglePin != null) {
            add(NoirServersTool(GlassIcons.Pin, if (profile.pinned) Res.string.carbon_unpin else Res.string.carbon_pin, onTogglePin))
        }
        if (canShare) {
            add(NoirServersTool(GlassIcons.Share, Res.string.action_share, onShare))
            add(NoirServersTool(GlassIcons.Qr, Res.string.noir_servers_qr, onShareQr))
        }
        // Only a server behind Cloudflare's own certificate can be reached at another of its addresses.
        if (onToggleCdnDecoy != null && profile.source is com.carbonvpn.app.domain.config.ProfileSource.Link && (profile.cdnDecoy || profile.linkServer?.tls?.security == "tls")) {
            add(NoirServersTool(if (profile.cdnDecoy) GlassIcons.Check else GlassIcons.Globe, if (profile.cdnDecoy) Res.string.carbon_cdn_on else Res.string.carbon_cdn, onToggleCdnDecoy))
        }
        if (profile.isEditable) add(NoirServersTool(GlassIcons.Sliders, Res.string.action_edit, onEdit))
        add(NoirServersTool(GlassIcons.Pencil, Res.string.servers_rename, onRename))
        add(NoirServersTool(GlassIcons.Trash, Res.string.action_delete, onDelete, danger = true))
    }
    val platform = LocalPlatform.current
    val faDetails = androidx.compose.ui.text.intl.Locale.current.language == "fa"
    val tech = if (profile.isCustom) {
        stringResource(Res.string.servers_custom_config)
    } else {
        profile.transportLabel.removeSuffix(NoirServersSingBox)
    }
    Column(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // vc137 clean expanded details: no duplicate summary/protocol chips,
        // no truncated chips; label/value rows wrap fully.
        @Composable
        fun DetailRow(label: String, value: String, icon: ImageVector, onClick: (() -> Unit)? = null) {
            Row(
                Modifier.fillMaxWidth()
                    .clip(NoirShapes.small()).background(Noir.colors.raised3)
                    .then(if (onClick != null) Modifier.clickable(role = Role.Button) { onClick() } else Modifier)
                    .heightIn(min = 48.dp).padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(icon, contentDescription = null, tint = Noir.colors.text3, modifier = Modifier.size(16.dp))
                Text(label, style = NoirType.caption(12.sp, FontWeight.SemiBold), color = Noir.colors.text3, maxLines = 1, softWrap = false)
                Text(
                    value, style = NoirType.caption(13.sp, FontWeight.SemiBold), color = Noir.colors.text,
                    maxLines = 3, overflow = TextOverflow.Visible, modifier = Modifier.weight(1f),
                )
            }
        }
        DetailRow(if (faDetails) "پروتکل" else "Protocol", tech, GlassIcons.Shield)
        if (subscription != null) DetailRow(if (faDetails) "سابلینک" else "Sublink", subscription, GlassIcons.Subscriptions)
        serversEndpoint(profile)?.let { endpoint ->
            DetailRow(if (faDetails) "آدرس" else "Address", ltrIsolate(maskedEndpoint(endpoint)), GlassIcons.Copy) {
                platform.copyToClipboard(endpoint)
            }
        }
        DetailRow(
            if (faDetails) "ترافیک" else "Traffic",
            "↓ " + ltrIsolate(formatBytes(profile.bytesDown)) + "  ↑ " + ltrIsolate(formatBytes(profile.bytesUp)),
            GlassIcons.Bolt,
        )
        ServersUse(active, connection) {
            haptics.confirm()
            onUse()
        }
        // vc161: same per-server delay tests on Servers and Subscription
        // (shared expanded card, one render path). Real wiring is the
        // caller's onPingTcp/onPingReal; while one runs both buttons are
        // disabled and the running one shows a spinner, never a number.
        // Managed/DNS tunnels keep no fake test (their own engines are
        // measured on their engine pages), exactly like ping-all.
        if (canPing) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ServersDelayButton("tcp", Res.string.ping_tcp, GlassIcons.Speed, pingTestingKind) { haptics.tick(); onPingTcp() }
            ServersDelayButton("real", Res.string.ping_real, GlassIcons.Bolt, pingTestingKind) { haptics.tick(); onPingReal() }
        }
        // vc167 exact preview values picked by Amir (replaces old grid):
        // circleSize=48.dp, labelSize=12.sp, rowGap=6.dp, cardRadius=22.dp,
        // titleTopPadding=14.dp; equal columns, row2 centered (3+2),
        // labels blue bold, maxLines=1, no clipping.
        val actions = tools.filter { !it.danger }
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
                .background(if (Noir.colors.dark) Color.White.copy(alpha = 0.05f) else Color.White.copy(alpha = 0.55f))
                .border(1.5.dp, Noir.colors.line, RoundedCornerShape(22.dp))
                .padding(horizontal = 10.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
        actions.chunked(3).forEachIndexed { rowIndex, row ->
            Row(Modifier.fillMaxWidth()) {
                if (row.size < 3) Spacer(Modifier.weight((3 - row.size) / 2f))
                row.forEachIndexed { i, tool -> ServersToolCell(tool, rowIndex * 3 + i, Modifier.weight(1f)) }
                if (row.size < 3) Spacer(Modifier.weight((3 - row.size) / 2f))
            }
        }
        }
        // Delete separated, full-width red pill.
        Box(Modifier.fillMaxWidth().height(1.dp).background(Noir.colors.line))
        tools.filter { it.danger }.forEach { tool ->
            Row(
                Modifier.fillMaxWidth().height(48.dp)
                    .seated(shape = NoirShapes.pill, fill = if (Noir.colors.dark) Color(0xFF3A1D22) else Color(0xFFFDECEA))
                    .clickable(role = Role.Button) { tool.onClick() },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            ) {
                Icon(tool.icon, contentDescription = null, tint = Noir.colors.bad, modifier = Modifier.size(18.dp))
                Text(stringResource(tool.label), style = NoirType.label(15.sp, FontWeight.Bold), color = Noir.colors.bad, maxLines = 1)
            }
        }
    }
}

private fun maskedEndpoint(endpoint: String): String {
    val host = endpoint.substringBeforeLast(':'); val port = endpoint.substringAfterLast(':', "")
    val masked = if (host.length <= 4) "•••" else host.take(2) + "•••" + host.takeLast(2)
    return if (port.isBlank()) masked else "$masked:$port"
}

private fun serversEndpoint(profile: VpnProfile): String? {
    if (profile.isLocked) return null
    val host = profile.address.trim()
    if (host.isEmpty() || profile.port <= 0) return null
    return if (host.contains(':') && !host.startsWith("[")) "[$host]:${profile.port}" else "$host:${profile.port}"
}

@Composable
private fun ServersInfo(
    text: String,
    icon: ImageVector,
    color: Color = Noir.colors.text2,
    mono: Boolean = true,
) {
    val c = Noir.colors
    Row(
        Modifier
            .height(28.dp)
            .clip(NoirShapes.tiny())
            .background(c.raised3)
            .padding(horizontal = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(icon, contentDescription = null, tint = c.text3, modifier = Modifier.size(12.dp))
        Text(
            text,
            style = if (mono) NoirType.mono(11.sp).copy(letterSpacing = 0.04.em) else NoirType.caption(12.sp, FontWeight.SemiBold),
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 260.dp),
        )
    }
}

@Composable
private fun ServersUse(active: Boolean, connection: ConnectionState, onUse: () -> Unit) {
    val c = Noir.colors
    if (active && connection.isActive) {
        // Vc61: active server labeled once; this is the disconnect button.
        Row(
            Modifier.fillMaxWidth().height(48.dp)
                .seated(shape = NoirShapes.pill, fill = if (c.dark) Color(0xFF3A1D22) else Color(0xFFFDECEA))
                .clickable(role = Role.Button, onClick = onUse),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        ) {
            Icon(GlassIcons.Close, contentDescription = null, tint = Color(0xFFEF4337), modifier = Modifier.size(16.dp))
            Text(
                if (androidx.compose.ui.text.intl.Locale.current.language == "fa") "قطع اتصال" else "Disconnect",
                style = NoirType.label(15.sp, FontWeight.Bold),
                color = Color(0xFFEF4337),
                maxLines = 1,
            )
        }
    } else if (active) {
        Row(
            Modifier.fillMaxWidth().height(48.dp)
                .seated(shape = NoirShapes.pill, fill = if (c.dark) Color(0xFF1D3A5F) else Color(0xFFEAF4FF)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        ) {
            Icon(GlassIcons.Check, contentDescription = null, tint = c.accent, modifier = Modifier.size(16.dp))
            Text(
                stringResource(Res.string.noir_servers_badge_selected),
                style = NoirType.label(15.sp, FontWeight.Bold),
                color = c.text,
                maxLines = 1,
            )
        }
    } else {
        NoirButton(
            text = stringResource(if (connection.isActive) Res.string.noir_servers_switch else Res.string.noir_servers_use),
            onClick = onUse,
            kind = NoirButtonKind.Accent,
            height = 48.dp,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ServersToolCell(tool: NoirServersTool, index: Int, modifier: Modifier = Modifier) {
    val c = Noir.colors
    val m = Noir.motion
    val haptics = rememberNoirHaptics()
    val interaction = remember { MutableInteractionSource() }
    val pop = remember { Animatable(if (m.animate) 0f else 1f) }
    LaunchedEffect(Unit) {
        delay(m.ms(80 + index * 28).toLong())
        pop.animateTo(1f, m.bouncy())
    }
    val tint = if (tool.danger) c.bad else c.text
    Column(
        modifier
            .graphicsLayer {
                compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.ModulateAlpha
                val v = pop.value
                alpha = v.coerceIn(0f, 1f)
                scaleX = 0.7f + 0.3f * v
                scaleY = 0.7f + 0.3f * v
            }
            .noirPress(interaction, 0.9f)
            .clip(NoirShapes.small())
            .clickable(interactionSource = interaction, indication = noirHighlight(), role = Role.Button) {
                haptics.tick()
                tool.onClick()
            }
            .padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            listOf(Color(0xFF0A84FF), Color(0xFFBF5AF2), Color(0xFF30D158), Color(0xFFFF9F0A), Color(0xFFFF375F), Color(0xFF64D2FF))[index % 6].copy(alpha = 0.85f),
                            listOf(Color(0xFF0A84FF), Color(0xFFBF5AF2), Color(0xFF30D158), Color(0xFFFF9F0A), Color(0xFFFF375F), Color(0xFF64D2FF))[index % 6],
                        ),
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(tool.icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
        }
        Text(
            stringResource(tool.label),
            style = NoirType.caption(12.sp, FontWeight.Bold),
            color = if (tool.danger) c.bad else if (c.dark) Color(0xFF5EB1FF) else Color(0xFF0A84FF),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Visible,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
        )
    }
}

@Composable
private fun ServersUsageBar(fraction: Float, color: Color) {
    val c = Noir.colors
    val m = Noir.motion
    val shown = remember { Animatable(if (m.animate) 0f else fraction) }
    LaunchedEffect(fraction) {
        shown.animateTo(fraction, m.spring(0.9f, 140f))
    }
    Box(Modifier.fillMaxWidth().height(6.dp).clip(NoirShapes.pill).background(c.raised3)) {
        Box(
            Modifier
                .fillMaxWidth(shown.value.coerceIn(0.02f, 1f))
                .fillMaxHeight()
                .clip(NoirShapes.pill)
                .background(color),
        )
    }
}

@Composable
private fun ServersRadar(modifier: Modifier = Modifier) {
    val c = Noir.colors
    val m = Noir.motion
    val sweep = if (m.animate) {
        rememberInfiniteTransition(label = "noir-servers-radar").animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(m.ms(5200), easing = LinearEasing), RepeatMode.Restart),
            label = "noir-servers-radar-turn",
        )
    } else {
        null
    }
    val ring = c.line2
    val beam = c.accent
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val r = size.minDimension / 2f
            val stroke = Stroke(1.dp.toPx())
            for (i in 1..3) drawCircle(ring, radius = r * i / 3f, style = stroke)
            rotate(sweep?.value ?: 300f) {
                drawCircle(
                    brush = Brush.sweepGradient(
                        0f to Color.Transparent,
                        0.78f to Color.Transparent,
                        1f to beam.copy(alpha = 0.32f),
                        center = center,
                    ),
                    radius = r,
                )
            }
        }
        Box(
            Modifier
                .size(58.dp)
                .clip(CircleShape)
                .background(c.raised2)
                .border(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(GlassIcons.Server, contentDescription = null, tint = c.text, modifier = Modifier.size(24.dp))
        }
    }
}


