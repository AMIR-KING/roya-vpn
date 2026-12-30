@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.carbonvpn.app.ui.noir

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import com.carbonvpn.app.ui.theme.CircleShape
import com.carbonvpn.app.ui.theme.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carbonvpn.app.domain.model.AppSettings
import com.carbonvpn.app.domain.model.NavTabs
import com.carbonvpn.app.domain.model.NoirAccent
import com.carbonvpn.app.domain.model.NoirBlock
import com.carbonvpn.app.domain.model.NoirBoard
import com.carbonvpn.app.domain.model.NoirConnect
import com.carbonvpn.app.domain.model.NoirDensity
import com.carbonvpn.app.domain.model.NoirFont
import com.carbonvpn.app.domain.model.NoirGround
import com.carbonvpn.app.domain.model.NoirHero
import com.carbonvpn.app.domain.model.NoirNumbers
import com.carbonvpn.app.domain.model.NoirPrefs
import com.carbonvpn.app.shared.resources.Res
import com.carbonvpn.app.shared.resources.*
import com.carbonvpn.app.ui.glass.GlassIcons
import com.carbonvpn.app.ui.navigation.TopDestination
import com.carbonvpn.app.ui.platform.LocalPlatform
import com.carbonvpn.app.ui.platform.appVerticalScroll
import com.carbonvpn.app.ui.settings.ColorPickerDialog
import com.carbonvpn.app.ui.settings.availableNavTabs
import com.carbonvpn.app.ui.theme.archivoExpandedFamily
import com.carbonvpn.app.ui.theme.archivoFamily
import com.carbonvpn.app.ui.theme.toArgbLong
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt
import com.carbonvpn.app.ui.format.ltrIsolate

private typealias NoirCustomizeSet = ((NoirPrefs) -> NoirPrefs) -> Unit

private class NoirCustomizeSection(
    val key: String,
    val title: String,
    val words: List<String>,
    val content: @Composable () -> Unit,
)

private val NoirCustomizeRainbow = Brush.sweepGradient(
    listOf(
        Color(0xFFFF6B5E),
        Color(0xFFF5D25C),
        Color(0xFFC7F24E),
        Color(0xFF7EF0C6),
        Color(0xFF8FD3FF),
        Color(0xFFB9A6FF),
        Color(0xFFFF8FB4),
        Color(0xFFFF6B5E),
    ),
)

@Composable
internal fun NoirCustomizePage(
    settings: AppSettings,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit,
) {
    val c = Noir.colors
    val p = settings.noir
    val set: NoirCustomizeSet = { change -> onUpdate { it.copy(noir = change(it.noir)) } }
    val haptics = rememberNoirHaptics()
    var query by rememberSaveable { mutableStateOf("") }
    var confirmReset by rememberSaveable { mutableStateOf(false) }
    val perApp = LocalPlatform.current.supportsPerAppProxy
    val tabs = remember(settings.navTabs, perApp) {
        NavTabs.parse(settings.navTabs, availableNavTabs(perApp)).map { TopDestination.of(it) }
    }
    val sections = listOf(
        NoirCustomizeSection(
            key = "colour",
            title = stringResource(Res.string.noir_customize_colour),
            words = listOf(
                stringResource(Res.string.noir_customize_accent),
                stringResource(Res.string.noir_customize_custom_colour),
                stringResource(Res.string.noir_customize_ground),
                stringResource(Res.string.noir_customize_ground_carbon),
                stringResource(Res.string.noir_customize_ground_black),
                stringResource(Res.string.noir_customize_ground_ink),
                stringResource(Res.string.noir_customize_glow),
                stringResource(Res.string.noir_customize_glow_strength),
                stringResource(Res.string.noir_customize_flag_glow),
            ) + NoirAccent.entries.map { noirSettingsAccentName(it) },
        ) {
            NoirThemeRow(settings.themeMode, flush = true) { mode -> onUpdate { it.copy(themeMode = mode) } }
            NoirCustomizeColour(p, set)
        },
        NoirCustomizeSection(
            key = "home",
            title = stringResource(Res.string.noir_customize_home),
            words = listOf(
                stringResource(Res.string.noir_customize_hero),
                stringResource(Res.string.noir_customize_hero_flag),
                stringResource(Res.string.noir_customize_hero_globe),
                stringResource(Res.string.noir_customize_hero_tunnel),
                stringResource(Res.string.noir_customize_hero_glow),
                stringResource(Res.string.noir_customize_hero_minimal),
                stringResource(Res.string.noir_customize_stars),
                stringResource(Res.string.noir_customize_flash),
                stringResource(Res.string.noir_customize_board),
                stringResource(Res.string.noir_customize_connect),
                stringResource(Res.string.noir_customize_blocks),
                stringResource(Res.string.noir_customize_block_speed),
                stringResource(Res.string.noir_customize_block_quick),
                stringResource(Res.string.noir_customize_block_plan),
            ),
        ) { NoirCustomizeHome(p, set) },
        NoirCustomizeSection(
            key = "motion",
            title = stringResource(Res.string.noir_customize_motion),
            words = listOf(
                stringResource(Res.string.noir_customize_speed),
                stringResource(Res.string.noir_customize_press),
                stringResource(Res.string.noir_customize_tilt),
                stringResource(Res.string.noir_customize_rolling),
                stringResource(Res.string.noir_customize_blur),
                stringResource(Res.string.noir_customize_blur_strength),
            ),
        ) { NoirCustomizeMotion(p, set) },
        NoirCustomizeSection(
            key = "dock",
            title = stringResource(Res.string.noir_customize_dock),
            words = listOf(
                stringResource(Res.string.noir_customize_dock_labels),
                stringResource(Res.string.noir_customize_dock_autohide),
                stringResource(Res.string.noir_customize_status_pill),
            ),
        ) { NoirCustomizeDock(p, set, tabs) },
        NoirCustomizeSection(
            key = "rows",
            title = stringResource(Res.string.noir_customize_rows),
            words = listOf(
                stringResource(Res.string.noir_customize_row_flag),
                stringResource(Res.string.noir_customize_row_signal),
                stringResource(Res.string.noir_customize_row_ping),
                stringResource(Res.string.noir_customize_row_protocol),
                stringResource(Res.string.noir_customize_density),
            ),
        ) { NoirCustomizeRows(p, set) },
        NoirCustomizeSection(
            key = "widgets",
            title = stringResource(Res.string.noir_customize_widgets),
            words = listOf(
                stringResource(Res.string.noir_customize_widgets),
                stringResource(Res.string.noir_customize_widget_map),
                stringResource(Res.string.noir_customize_widget_flag),
            ),
        ) { NoirCustomizeWidgets() },
        NoirCustomizeSection(
            key = "feel",
            title = stringResource(Res.string.noir_customize_feel),
            words = listOf(stringResource(Res.string.noir_customize_haptics)),
        ) { NoirCustomizeFeel(p, set) },
    )
    val q = query.trim()
    val shown = sections.filter { section ->
        q.isEmpty() ||
            section.title.contains(q, ignoreCase = true) ||
            section.words.any { it.contains(q, ignoreCase = true) }
    }
    Column(
        modifier
            .fillMaxWidth()
            .appVerticalScroll(rememberScrollState(), contentPadding)
            .padding(contentPadding),
    ) {
        Spacer(Modifier.height(6.dp))
        NoirTopBar(
            title = stringResource(Res.string.noir_customize_title),
            subtitle = stringResource(Res.string.noir_customize_sub),
        )
        Spacer(Modifier.height(12.dp))
        NoirSearchField(
            value = query,
            onValueChange = { query = it },
            placeholder = stringResource(Res.string.noir_customize_search),
            modifier = Modifier.padding(horizontal = 16.dp),
            clearLabel = stringResource(Res.string.action_clear),
        )
        if (shown.isEmpty()) {
            Text(
                stringResource(Res.string.noir_settings_no_results, q),
                style = NoirType.body(15.sp),
                color = c.text2,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 48.dp),
            )
        }
        shown.forEachIndexed { i, section ->
            key(section.key) {
                NoirCustomizeBlock(
                    number = sections.indexOf(section) + 1,
                    title = section.title,
                    modifier = Modifier.noirSettingsRise(i),
                    content = section.content,
                )
            }
        }
        if (q.isEmpty()) {
            Column(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 34.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                NoirButton(
                    text = stringResource(Res.string.noir_customize_reset),
                    onClick = { confirmReset = true },
                    modifier = Modifier.fillMaxWidth(),
                    kind = NoirButtonKind.Secondary,
                    icon = GlassIcons.Refresh,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    stringResource(Res.string.noir_customize_reset_sub),
                    style = NoirType.caption(12.sp),
                    color = c.text3,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
            }
        }
        Spacer(Modifier.height(32.dp))
    }
    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            containerColor = c.sheet,
            shape = RoundedCornerShape(Noir.corner + 4.dp),
            title = {
                Text(stringResource(Res.string.noir_customize_reset_confirm), style = NoirType.title(22.sp), color = c.text)
            },
            text = {
                Text(stringResource(Res.string.noir_customize_reset_sub), style = NoirType.body(14.sp), color = c.text2)
            },
            confirmButton = {
                NoirButton(
                    text = stringResource(Res.string.personalize_reset),
                    onClick = {
                        confirmReset = false
                        haptics.confirm()
                        onUpdate { it.copy(noir = NoirPrefs()) }
                    },
                    kind = NoirButtonKind.Danger,
                    height = 44.dp,
                )
            },
            dismissButton = {
                NoirButton(
                    text = stringResource(Res.string.action_cancel),
                    onClick = { confirmReset = false },
                    kind = NoirButtonKind.Ghost,
                    height = 44.dp,
                )
            },
        tonalElevation = 7.dp)
    }
}

@Composable
private fun NoirCustomizeBlock(number: Int, title: String, modifier: Modifier, content: @Composable () -> Unit) {
    val c = Noir.colors
    Column(modifier.fillMaxWidth().padding(top = 28.dp)) {
        NoirEyebrow(title, Modifier.padding(start = 22.dp, end = 22.dp, bottom = 10.dp)) {
            Text(number.toString().padStart(2, '0'), style = NoirType.mono(11.sp), color = c.text3, maxLines = 1)
        }
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            content()
        }
    }
}

@Composable
private fun NoirCustomizePanel(
    modifier: Modifier = Modifier,
    padding: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = Noir.colors
    val shape = NoirShapes.card()
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(c.raised)
            .border(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f), shape)
            .padding(padding),
        content = content,
    )
}

@Composable
private fun NoirCustomizeLabel(
    title: String,
    modifier: Modifier = Modifier,
    sub: String? = null,
    value: String? = null,
    valueColor: Color? = null,
) {
    val c = Noir.colors
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = NoirType.label(16.sp), color = c.text)
            if (sub != null) {
                Spacer(Modifier.height(3.dp))
                Text(sub, style = NoirType.body(13.sp), color = c.text2)
            }
        }
        if (value != null) {
            Spacer(Modifier.width(12.dp))
            Text(value, style = NoirType.mono(13.sp), color = valueColor ?: c.text2, maxLines = 1)
        }
    }
}

@Composable
private fun NoirCustomizeSliderRow(
    title: String,
    value: String,
    enabled: Boolean,
    slider: @Composable () -> Unit,
) {
    val c = Noir.colors
    val dim = if (enabled) 1f else 0.38f
    Column(Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 14.dp, bottom = 6.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = NoirType.label(16.sp), color = c.text.copy(alpha = dim), modifier = Modifier.weight(1f))
            Spacer(Modifier.width(12.dp))
            Text(value, style = NoirType.mono(13.sp), color = c.text2.copy(alpha = c.text2.alpha * dim), maxLines = 1)
        }
        slider()
    }
}

@Composable
private fun RowScope.NoirCustomizeOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    previewHeight: Dp = 92.dp,
    preview: @Composable BoxScope.() -> Unit,
) {
    val c = Noir.colors
    val haptics = rememberNoirHaptics()
    val interaction = remember { MutableInteractionSource() }
    val ring by animateFloatAsState(if (selected) 1f else 0f, Noir.motion.bouncy(), label = "noir-option-ring")
    val r = ring.coerceIn(0f, 1f)
    val outer = Noir.corner * 0.62f
    val gap = (r * 3f).dp
    Column(
        Modifier
            .weight(1f)
            .noirPress(interaction)
            .selectable(
                selected = selected,
                interactionSource = interaction,
                indication = null,
                role = Role.RadioButton,
                onClick = {
                    if (!selected) haptics.tick()
                    onClick()
                },
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(previewHeight)
                .border(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f), RoundedCornerShape(outer))
                .padding(gap)
                .clip(RoundedCornerShape((outer - gap).coerceAtLeast(0.dp)))
                .background(c.ground),
            contentAlignment = Alignment.Center,
            content = preview,
        )
        Text(
            label,
            style = NoirType.label(13.sp, if (selected) FontWeight.Bold else FontWeight.Medium),
            color = lerp(c.text2, c.text, r),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Black, white, or whichever the phone is in. */
@Composable
internal fun NoirThemeRow(mode: com.carbonvpn.app.domain.model.ThemeMode, flush: Boolean = false, onChange: (com.carbonvpn.app.domain.model.ThemeMode) -> Unit) {
    val fa = androidx.compose.ui.text.intl.Locale.current.language == "fa"
    NoirSettingsChoiceRow(
        title = if (fa) "حالت نمایش" else "Black or white",
        summary = null,
        options = listOf(
            com.carbonvpn.app.domain.model.ThemeMode.System to (if (fa) "خودکار" else "Like the phone"),
            com.carbonvpn.app.domain.model.ThemeMode.Dark to (if (fa) "تاریک" else "Black"),
            com.carbonvpn.app.domain.model.ThemeMode.Light to (if (fa) "روشن" else "White"),
        ),
        selected = mode,
        enabled = true,
        onSelected = onChange,
        flush = flush,
    )
}

/** The grounds have other names by day: what is black by night is white. */
@Composable
private fun groundLabel(ground: NoirGround): String {
    if (Noir.colors.dark) return stringResource(noirCustomizeGroundName(ground))
    val fa = androidx.compose.ui.text.intl.Locale.current.language == "fa"
    return when (ground) {
        NoirGround.Black -> if (fa) "سفید" else "White"
        NoirGround.Carbon -> if (fa) "کاغذی" else "Paper"
        NoirGround.Ink -> if (fa) "مه" else "Mist"
    }
}

@Composable
private fun NoirCustomizeColour(p: NoirPrefs, set: NoirCustomizeSet) {
    var picking by rememberSaveable { mutableStateOf(false) }
    NoirCustomizePanel {
        NoirCustomizeGlowPreview(p)
        Spacer(Modifier.height(18.dp))
        NoirCustomizeLabel(stringResource(Res.string.noir_customize_accent), value = noirSettingsAccentName(p.accent), valueColor = Color(0xFF0A84FF))
    }
    NoirSettingsStack {
        NoirSettingsSwitchRow(
            stringResource(Res.string.noir_customize_glow),
            stringResource(Res.string.noir_customize_glow_sub),
            p.glow,
            true,
        ) { v -> set { it.copy(glow = v) } }
        NoirCustomizeSliderRow(
            title = stringResource(Res.string.noir_customize_glow_strength),
            value = "${(p.glowStrength * 100).roundToInt()}%",
            enabled = p.glow,
        ) {
            NoirSettingsFractionSlider(p.glowStrength, p.glow, { v -> set { it.copy(glowStrength = v) } })
        }
        NoirSettingsSwitchRow(
            stringResource(Res.string.noir_customize_flag_glow),
            stringResource(Res.string.noir_customize_flag_glow_sub),
            p.flagGlow,
            p.glow,
        ) { v -> set { it.copy(flagGlow = v) } }
    }
    if (picking) {
        ColorPickerDialog(
            title = stringResource(Res.string.noir_customize_custom_colour),
            initial = Color(p.customAccent).copy(alpha = 1f),
            preview = { color -> NoirCustomizeAccentPill(color) },
            onPick = { color ->
                picking = false
                set { it.copy(accent = NoirAccent.Custom, customAccent = color.copy(alpha = 1f).toArgbLong()) }
            },
            onReset = {
                picking = false
                set { it.copy(accent = NoirAccent.Chalk, customAccent = NoirPrefs().customAccent) }
            },
            onDismiss = { picking = false },
        )
    }
}

@Composable
private fun NoirCustomizeHome(p: NoirPrefs, set: NoirCustomizeSet) {
    NoirCustomizePanel {
        NoirCustomizeLabel(stringResource(Res.string.noir_customize_hero))
        Spacer(Modifier.height(12.dp))
        Column(Modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf(listOf(NoirHero.Flag, NoirHero.Globe)).forEachIndexed { row, heroes ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    heroes.forEach { hero ->
                        NoirCustomizeOption(
                            label = stringResource(noirCustomizeHeroName(hero)),
                            selected = p.hero == hero,
                            onClick = { set { it.copy(hero = hero) } },
                            previewHeight = if (row == 0) 112.dp else 84.dp,
                        ) {
                            NoirCustomizeHeroArt(hero, p.stars, p.hero == hero, Modifier.matchParentSize())
                        }
                    }
                }
            }
        }
    }
    NoirSettingsStack {
        NoirSettingsSwitchRow(
            stringResource(Res.string.noir_customize_stars),
            stringResource(Res.string.noir_customize_stars_sub),
            p.stars,
            p.hero == NoirHero.Globe,
        ) { v -> set { it.copy(stars = v) } }
        NoirSettingsSwitchRow(
            stringResource(Res.string.noir_customize_flash),
            stringResource(Res.string.noir_customize_flash_sub),
            p.arrivalFlash,
            true,
        ) { v -> set { it.copy(arrivalFlash = v) } }
    }
    NoirCustomizePanel {
        NoirCustomizeLabel(stringResource(Res.string.noir_customize_board))
        Spacer(Modifier.height(12.dp))
        NoirCustomizeBoardDemo(p.board)
        Spacer(Modifier.height(12.dp))
        NoirSegmented(
            options = listOf(
                NoirBoard.Flap to stringResource(Res.string.noir_customize_board_flap),
                NoirBoard.Plain to stringResource(Res.string.noir_customize_board_plain),
            ),
            selected = p.board,
            onSelect = { b -> set { it.copy(board = b) } },
        )
    }
    NoirCustomizePanel {
        NoirCustomizeLabel(stringResource(Res.string.noir_customize_connect))
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NoirConnect.entries.forEach { connect ->
                NoirCustomizeOption(
                    label = stringResource(noirCustomizeConnectName(connect)),
                    selected = p.connect == connect,
                    onClick = { set { it.copy(connect = connect) } },
                    previewHeight = 76.dp,
                ) {
                    NoirCustomizeConnectArt(connect, p.connect == connect, Modifier.matchParentSize())
                }
            }
        }
    }
    NoirSettingsStack {
        Box(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 14.dp)) {
            NoirCustomizeLabel(
                stringResource(Res.string.noir_customize_blocks),
                sub = stringResource(Res.string.noir_customize_blocks_sub),
            )
        }
        val order = p.orderedBlocks
        order.forEachIndexed { index, block ->
            key(block) {
                NoirCustomizeBlockRow(
                    number = index + 1,
                    block = block,
                    shown = block !in p.hiddenBlocks,
                    first = index == 0,
                    last = index == order.lastIndex,
                    onMove = { by -> set { it.copy(blocks = it.orderedBlocks.movedBy(block, by)) } },
                    onShow = { on ->
                        set { it.copy(hiddenBlocks = if (on) it.hiddenBlocks - block else it.hiddenBlocks + block) }
                    },
                )
            }
        }
    }
}

private fun List<NoirBlock>.movedBy(block: NoirBlock, by: Int): List<NoirBlock> {
    val at = indexOf(block)
    if (at < 0) return this
    val target = (at + by).coerceIn(0, lastIndex)
    if (target == at) return this
    return toMutableList().apply { add(target, removeAt(at)) }
}

private class NoirCustomizeSlot {
    var y: Float? = null
}

@Composable
private fun Modifier.flip(): Modifier {
    val m = Noir.motion
    val slot = remember { NoirCustomizeSlot() }
    val shift = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    return this
        .onPlaced { coords ->
            val y = coords.positionInParent().y
            val before = slot.y
            slot.y = y
            if (before != null && before != y && m.animate) {
                scope.launch {
                    shift.snapTo(shift.value + before - y)
                    shift.animateTo(0f, m.bouncy())
                }
            }
        }
        .graphicsLayer { translationY = shift.value }
}

@Composable
private fun NoirCustomizeBlockRow(
    number: Int,
    block: NoirBlock,
    shown: Boolean,
    first: Boolean,
    last: Boolean,
    onMove: (Int) -> Unit,
    onShow: (Boolean) -> Unit,
) {
    val c = Noir.colors
    val name = stringResource(noirCustomizeBlockName(block))
    Row(
        Modifier
            .flip()
            .fillMaxWidth()
            .heightIn(min = 66.dp)
            .padding(start = 18.dp, end = 14.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            number.toString().padStart(2, '0'),
            style = NoirType.mono(12.sp),
            color = c.text3,
            maxLines = 1,
            modifier = Modifier.width(26.dp),
        )
        Column(Modifier.weight(1f)) {
            Text(
                name,
                style = NoirType.label(15.sp),
                color = if (shown) c.text else c.text2,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                stringResource(noirCustomizeBlockSub(block)),
                style = NoirType.body(12.sp),
                color = c.text3,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        NoirIconButton(
            icon = GlassIcons.Up,
            label = stringResource(Res.string.roya_move_earlier),
            onClick = { onMove(-1) },
            size = 36.dp,
            iconSize = 15.dp,
            tint = c.text2,
            container = c.raised2,
            outline = null,
            enabled = !first,
        )
        Spacer(Modifier.width(6.dp))
        NoirIconButton(
            icon = GlassIcons.Down,
            label = stringResource(Res.string.roya_move_later),
            onClick = { onMove(1) },
            size = 36.dp,
            iconSize = 15.dp,
            tint = c.text2,
            container = c.raised2,
            outline = null,
            enabled = !last,
        )
        Spacer(Modifier.width(10.dp))
        NoirSwitch(
            checked = shown,
            onCheckedChange = onShow,
            modifier = Modifier.semantics { contentDescription = name },
        )
    }
}

@Composable
private fun NoirCustomizeMotion(p: NoirPrefs, set: NoirCustomizeSet) {
    val c = Noir.colors
    val m = Noir.motion
    val haptics = rememberNoirHaptics()
    NoirCustomizePanel {
        NoirCustomizeLabel(stringResource(Res.string.noir_customize_speed), value = ltrIsolate("${speedText(p.speed)}×"))
        Spacer(Modifier.height(10.dp))
        NoirCustomizeSpeedDemo()
        NoirSlider(
            value = p.speed,
            onValueChange = { v -> if (v != p.speed) set { it.copy(motionSpeed = v) } },
            valueRange = NoirPrefs.SPEEDS.first()..NoirPrefs.SPEEDS.last(),
            stops = NoirPrefs.SPEEDS,
            enabled = m.animate,
        )
        if (!m.animate) {
            Spacer(Modifier.height(4.dp))
            Text(stringResource(Res.string.noir_customize_reduced_note), style = NoirType.body(13.sp), color = c.text2)
        }
    }
    NoirSettingsStack {
        NoirSettingsSwitchRow(
            stringResource(Res.string.noir_customize_press),
            stringResource(Res.string.noir_customize_press_sub),
            p.springPress,
            true,
        ) { v -> set { it.copy(springPress = v) } }
        Box(Modifier.fillMaxWidth().padding(16.dp)) {
            NoirCard(
                modifier = Modifier.fillMaxWidth(),
                color = c.raised2,
                outline = null,
                onClick = { haptics.tick() },
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(stringResource(Res.string.noir_customize_press_demo), style = NoirType.label(15.sp), color = c.text)
            }
        }
    }
    NoirSettingsStack {
        NoirSettingsSwitchRow(
            stringResource(Res.string.noir_customize_tilt),
            stringResource(Res.string.noir_customize_tilt_sub),
            p.tilt,
            true,
        ) { v -> set { it.copy(tilt = v) } }
        Box(Modifier.fillMaxWidth().padding(16.dp)) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(84.dp)
                    .noirTilt(8f)
                    .clip(NoirShapes.row())
                    .background(c.raised2)
                    .border(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f), NoirShapes.row()),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(GlassIcons.Hand, contentDescription = null, tint = c.accent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text(stringResource(Res.string.noir_customize_tilt_demo), style = NoirType.label(15.sp), color = c.text)
            }
        }
    }
    NoirSettingsStack {
        NoirSettingsSwitchRow(
            stringResource(Res.string.noir_customize_rolling),
            stringResource(Res.string.noir_customize_rolling_sub),
            p.rollingNumbers,
            true,
        ) { v -> set { it.copy(rollingNumbers = v) } }
        Box(Modifier.fillMaxWidth().padding(vertical = 18.dp), contentAlignment = Alignment.Center) {
            NoirCustomizeRollingDemo()
        }
    }
    NoirSettingsStack {
        NoirSettingsSwitchRow(
            stringResource(Res.string.noir_customize_blur),
            stringResource(Res.string.noir_customize_blur_sub),
            p.blur,
            true,
        ) { v -> set { it.copy(blur = v) } }
        NoirCustomizeSliderRow(
            title = stringResource(Res.string.noir_customize_blur_strength),
            value = "${(p.blurStrength * 100).roundToInt()}%",
            enabled = p.blur,
        ) {
            NoirSettingsFractionSlider(p.blurStrength, p.blur, { v -> set { it.copy(blurStrength = v) } })
        }
        Box(Modifier.fillMaxWidth().padding(16.dp)) {
            NoirCustomizeBlurDemo(p)
        }
    }
}

private fun speedText(v: Float): String {
    val t = (v * 100).roundToInt()
    val whole = t / 100
    val frac = t % 100
    return when {
        frac == 0 -> "$whole"
        frac % 10 == 0 -> "$whole.${frac / 10}"
        else -> "$whole.${frac.toString().padStart(2, '0')}"
    }
}

@Composable
private fun NoirCustomizeDock(p: NoirPrefs, set: NoirCustomizeSet, tabs: List<TopDestination>) {
    NoirCustomizePanel(padding = 12.dp) {
        NoirCustomizeDockDemo(p, tabs)
    }
    NoirSettingsStack {
        NoirSettingsSwitchRow(
            stringResource(Res.string.noir_customize_dock_labels),
            stringResource(Res.string.noir_customize_dock_labels_sub),
            p.dockLabels,
            true,
        ) { v -> set { it.copy(dockLabels = v) } }
        NoirSettingsSwitchRow(
            stringResource(Res.string.noir_customize_dock_autohide),
            stringResource(Res.string.noir_customize_dock_autohide_sub),
            p.dockAutoHide,
            true,
        ) { v -> set { it.copy(dockAutoHide = v) } }
        NoirSettingsSwitchRow(
            stringResource(Res.string.noir_customize_status_pill),
            stringResource(Res.string.noir_customize_status_pill_sub),
            p.statusPill,
            true,
        ) { v -> set { it.copy(statusPill = v) } }
    }
}

@Composable
private fun NoirCustomizeRows(p: NoirPrefs, set: NoirCustomizeSet) {
    NoirCustomizePanel(padding = 12.dp) {
        NoirCustomizeRowSample(p)
    }
    NoirSettingsStack {
        NoirSettingsSwitchRow(stringResource(Res.string.noir_customize_row_flag), stringResource(Res.string.noir_customize_row_flag_sub), p.rowFlag, true) { v ->
            set { it.copy(rowFlag = v) }
        }
        NoirSettingsSwitchRow(stringResource(Res.string.noir_customize_row_signal), null, p.rowSignal, true) { v ->
            set { it.copy(rowSignal = v) }
        }
        NoirSettingsSwitchRow(stringResource(Res.string.noir_customize_row_ping), null, p.rowPing, true) { v ->
            set { it.copy(rowPing = v) }
        }
        NoirSettingsSwitchRow(stringResource(Res.string.noir_customize_row_protocol), null, p.rowProtocol, true) { v ->
            set { it.copy(rowProtocol = v) }
        }
        NoirSettingsChoiceRow(
            title = stringResource(Res.string.noir_customize_density),
            summary = null,
            options = listOf(
                NoirDensity.Compact to stringResource(Res.string.noir_customize_density_compact),
                NoirDensity.Normal to stringResource(Res.string.noir_customize_density_normal),
                NoirDensity.Roomy to stringResource(Res.string.noir_customize_density_roomy),
            ),
            selected = p.density,
            enabled = true,
            onSelected = { d -> set { it.copy(density = d) } },
        )
    }
}

@Composable
private fun NoirCustomizeFeel(p: NoirPrefs, set: NoirCustomizeSet) {
    NoirSettingsStack {
        NoirSettingsSwitchRow(
            stringResource(Res.string.noir_customize_haptics),
            stringResource(Res.string.noir_customize_haptics_sub),
            p.haptics,
            true,
        ) { v -> set { it.copy(haptics = v) } }
    }
}

private fun noirCustomizeGroundName(ground: NoirGround): StringResource = when (ground) {
    NoirGround.Carbon -> Res.string.noir_customize_ground_carbon
    NoirGround.Black -> Res.string.noir_customize_ground_black
    NoirGround.Ink -> Res.string.noir_customize_ground_ink
}

private fun noirCustomizeHeroName(hero: NoirHero): StringResource = when (hero) {
    NoirHero.Flag -> Res.string.noir_customize_hero_flag
    NoirHero.Globe -> Res.string.noir_customize_hero_globe
}

private fun noirCustomizeConnectName(connect: NoirConnect): StringResource = when (connect) {
    NoirConnect.Pill -> Res.string.noir_customize_connect_pill
    NoirConnect.Ring -> Res.string.noir_customize_connect_ring
    NoirConnect.Slide -> Res.string.noir_customize_connect_slide
}

private fun noirCustomizeBlockName(block: NoirBlock): StringResource = when (block) {
    NoirBlock.Board -> Res.string.noir_customize_board
    NoirBlock.Speed -> Res.string.noir_customize_block_speed
    NoirBlock.Quick -> Res.string.noir_customize_block_quick
    NoirBlock.Plan -> Res.string.noir_customize_block_plan
}

private fun noirCustomizeBlockSub(block: NoirBlock): StringResource = when (block) {
    NoirBlock.Board -> Res.string.noir_customize_block_board_sub
    NoirBlock.Speed -> Res.string.noir_customize_block_speed_sub
    NoirBlock.Quick -> Res.string.noir_customize_block_quick_sub
    NoirBlock.Plan -> Res.string.noir_customize_block_plan_sub
}

private val ZedSecureZPath: androidx.compose.ui.graphics.Path by lazy {
    androidx.compose.ui.graphics.vector.PathParser()
        .parsePathString("M161 111 L413.5 111 L174.75 331 L351 331 L413.5 401 L98.5 401 L98.5 298.5 L226 181 L98.5 181 Z")
        .toPath()
}

/** ZedSecure's Z mark (their logo), drawn on the swatch of their lime. */
@Composable
private fun ZedSecureZ(color: Color, modifier: Modifier = Modifier) {
    androidx.compose.foundation.Canvas(modifier) {
        val scale = size.minDimension / 512f
        drawContext.transform.scale(scale, scale, androidx.compose.ui.geometry.Offset.Zero)
        drawPath(ZedSecureZPath, color)
    }
}


/** Widgets as in the video: one horizontally scrolling row — map, flag,
 *  speed graph, servers. Colours and pictures follow the app's design,
 *  and a tap asks the home screen to add the widget. */
@Composable
private fun NoirCustomizeWidgets() {
    val c = Noir.colors
    val platform = LocalPlatform.current
    val pinFailed = stringResource(Res.string.noir_customize_widget_pin_failed)
    Column(Modifier.fillMaxWidth()) {
        Text(
            stringResource(Res.string.noir_customize_widgets_sub),
            style = NoirType.body(15.sp),
            color = c.text2,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Spacer(Modifier.height(14.dp))
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            listOf(
                Triple("map", Res.string.noir_customize_widget_map, 248.dp),
                Triple("flag", Res.string.noir_customize_widget_flag, 118.dp),
                Triple("graph", Res.string.noir_customize_widget_graph, 248.dp),
                Triple("servers", Res.string.noir_customize_widget_servers, 208.dp),
            ).forEach { (kind, label, width) ->
                Column(Modifier.width(width)) {
                    NoirWidgetPreview(kind) {
                        if (!platform.pinWidget(kind)) platform.toast(pinFailed)
                    }
                    Text(
                        stringResource(label),
                        style = NoirType.body(15.sp),
                        color = c.text,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun NoirWidgetPreview(kind: String, onClick: () -> Unit) {
    val c = Noir.colors
    val look = remember(c) {
        com.carbonvpn.app.ui.widget.WidgetArt.Look(c.ground, c.text, c.text3.copy(alpha = 0.42f), c.accent)
    }
    val art by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, kind, look) {
        value = when (kind) {
            "map" -> com.carbonvpn.app.ui.widget.WidgetArt.world("NL", 640, 360, 72f, 2f, look)
            "flag" -> com.carbonvpn.app.ui.widget.WidgetArt.flag("NL", 360, 360, 72f, 2f, look)
            "graph" -> com.carbonvpn.app.ui.widget.WidgetArt.graph(
                listOf(2_000_000L, 5_000_000L, 9_000_000L, 6_000_000L, 12_000_000L, 8_000_000L, 15_000_000L, 10_000_000L, 7_000_000L, 13_000_000L, 9_000_000L, 16_000_000L),
                listOf(300_000L, 500_000L, 800_000L, 600_000L, 1_000_000L, 700_000L, 1_200_000L, 900_000L, 650_000L, 1_100_000L, 850_000L, 1_300_000L),
                640, 360, 72f, 2f, look, Color(0xFF30D158),
            )
            else -> null
        }
    }
    Box(
        Modifier.fillMaxWidth().height(118.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(c.ground)
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        art?.let {
            Image(it, contentDescription = null, modifier = Modifier.matchParentSize(),
                contentScale = androidx.compose.ui.layout.ContentScale.Crop)
        }
        when (kind) {
            "servers" -> Column(
                Modifier.align(Alignment.TopStart).padding(start = 14.dp, top = 12.dp, end = 52.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(stringResource(Res.string.noir_customize_widget_connected), style = NoirType.body(11.sp), color = c.text2, maxLines = 1)
                listOf("Roya VPN" to "131 ms", "Lantern" to "42 ms", "Psiphon" to "118 ms", "WebTunnel" to "180 ms").forEachIndexed { i, (name, ms) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(6.dp).clip(CircleShape).background(if (i == 0) Color(0xFF30D158) else c.text3))
                        Spacer(Modifier.width(7.dp))
                        Text(name, style = NoirType.body(12.sp), color = c.text, maxLines = 1, modifier = Modifier.weight(1f))
                        Text(ms, style = NoirType.body(11.sp), color = c.text2, maxLines = 1)
                    }
                }
            }
            "graph" -> Text(
                "\u2193 1.2 MB/s   \u2191 320 KB/s",
                style = NoirType.body(12.sp), color = c.text, maxLines = 1,
                modifier = Modifier.align(Alignment.TopStart).padding(start = 14.dp, top = 12.dp),
            )
            else -> Column(Modifier.align(Alignment.BottomStart).padding(start = 14.dp, bottom = 12.dp)) {
                Text("Roya VPN", style = NoirType.title(15.sp), color = c.text, maxLines = 1)
            }
        }
        Box(
            Modifier.align(if (kind == "servers") Alignment.TopEnd else Alignment.BottomEnd)
                .padding(end = 12.dp, top = 12.dp, bottom = 12.dp)
                .size(40.dp).clip(CircleShape).background(c.accent),
            contentAlignment = Alignment.Center,
        ) {
            Icon(GlassIcons.Power, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
        }
    }
}
