package com.carbonvpn.app.ui.roya

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carbonvpn.app.domain.model.AppSettings
import com.carbonvpn.app.domain.model.RoyaConnect
import com.carbonvpn.app.domain.model.RoyaCorners
import com.carbonvpn.app.domain.model.RoyaDensity
import com.carbonvpn.app.domain.model.RoyaPalette
import com.carbonvpn.app.domain.model.RoyaPrefs
import com.carbonvpn.app.domain.model.RoyaTitle
import com.carbonvpn.app.shared.resources.Res
import com.carbonvpn.app.shared.resources.roya_connect_button
import com.carbonvpn.app.shared.resources.roya_connect_hold
import com.carbonvpn.app.shared.resources.roya_connect_morph
import com.carbonvpn.app.shared.resources.roya_connect_rail
import com.carbonvpn.app.shared.resources.roya_connect_tile
import com.carbonvpn.app.shared.resources.roya_connect_slide
import com.carbonvpn.app.shared.resources.roya_connect_title
import com.carbonvpn.app.shared.resources.roya_corners_leaf
import com.carbonvpn.app.shared.resources.roya_corners_round
import com.carbonvpn.app.shared.resources.roya_corners_soft
import com.carbonvpn.app.shared.resources.roya_corners_title
import com.carbonvpn.app.shared.resources.roya_density_comfortable
import com.carbonvpn.app.shared.resources.roya_density_compact
import com.carbonvpn.app.shared.resources.roya_density_title
import com.carbonvpn.app.shared.resources.roya_group_board
import com.carbonvpn.app.shared.resources.roya_group_home
import com.carbonvpn.app.shared.resources.roya_group_look
import com.carbonvpn.app.shared.resources.roya_home_chips
import com.carbonvpn.app.shared.resources.roya_home_quick
import com.carbonvpn.app.shared.resources.roya_home_session
import com.carbonvpn.app.shared.resources.roya_home_speed
import com.carbonvpn.app.shared.resources.roya_indexes
import com.carbonvpn.app.shared.resources.roya_indexes_sum
import com.carbonvpn.app.shared.resources.roya_live_tiles
import com.carbonvpn.app.shared.resources.roya_live_tiles_sum
import com.carbonvpn.app.shared.resources.roya_motifs
import com.carbonvpn.app.shared.resources.roya_motifs_sum
import com.carbonvpn.app.shared.resources.roya_palette_accent
import com.carbonvpn.app.shared.resources.roya_palette_brand
import com.carbonvpn.app.shared.resources.roya_palette_mono
import com.carbonvpn.app.shared.resources.roya_palette_citrus
import com.carbonvpn.app.shared.resources.roya_palette_matcha
import com.carbonvpn.app.shared.resources.roya_palette_neon
import com.carbonvpn.app.shared.resources.roya_palette_pistachio
import com.carbonvpn.app.shared.resources.roya_palette_ocean
import com.carbonvpn.app.shared.resources.roya_palette_sunset
import com.carbonvpn.app.shared.resources.roya_palette_berry
import com.carbonvpn.app.shared.resources.roya_palette_pastel
import com.carbonvpn.app.shared.resources.roya_palette_title
import com.carbonvpn.app.shared.resources.roya_palette_vivid
import com.carbonvpn.app.shared.resources.roya_playful
import com.carbonvpn.app.shared.resources.roya_playful_sum
import com.carbonvpn.app.shared.resources.roya_reset_look
import com.carbonvpn.app.shared.resources.roya_reset_tiles
import com.carbonvpn.app.shared.resources.roya_title_compact
import com.carbonvpn.app.shared.resources.roya_title_huge
import com.carbonvpn.app.shared.resources.roya_title_large
import com.carbonvpn.app.shared.resources.roya_title_title
import com.carbonvpn.app.shared.resources.roya_wave
import com.carbonvpn.app.shared.resources.roya_wave_sum
import com.carbonvpn.app.shared.resources.ic_check
import com.carbonvpn.app.ui.settings.SettingsActionRow
import com.carbonvpn.app.ui.settings.SettingsChoiceRow
import com.carbonvpn.app.ui.settings.SettingsListRow
import com.carbonvpn.app.ui.settings.SettingsGroup
import com.carbonvpn.app.ui.settings.SettingsSegment
import com.carbonvpn.app.ui.settings.SettingsSwitchRow
import com.carbonvpn.app.ui.theme.accentSeed
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun RoyaLookSection(settings: AppSettings, onUpdate: ((AppSettings) -> AppSettings) -> Unit) {
    val prefs = settings.roya
    fun edit(change: (RoyaPrefs) -> RoyaPrefs) = onUpdate { it.copy(roya = change(it.roya)) }

    SettingsGroup(stringResource(Res.string.roya_group_look)) {
        PalettePicker(settings, prefs.palette) { p -> edit { it.copy(palette = p) } }
        SettingsChoiceRow(
            title = stringResource(Res.string.roya_corners_title),
            summary = null,
            options = listOf(
                RoyaCorners.Leaf to stringResource(Res.string.roya_corners_leaf),
                RoyaCorners.Round to stringResource(Res.string.roya_corners_round),
                RoyaCorners.Soft to stringResource(Res.string.roya_corners_soft),
            ),
            selected = prefs.corners,
            onSelected = { v -> edit { it.copy(corners = v) } },
        )
        SettingsChoiceRow(
            title = stringResource(Res.string.roya_title_title),
            summary = null,
            options = listOf(
                RoyaTitle.Huge to stringResource(Res.string.roya_title_huge),
                RoyaTitle.Large to stringResource(Res.string.roya_title_large),
                RoyaTitle.Compact to stringResource(Res.string.roya_title_compact),
            ),
            selected = prefs.title,
            onSelected = { v -> edit { it.copy(title = v) } },
        )
        SettingsChoiceRow(
            title = stringResource(Res.string.roya_density_title),
            summary = null,
            options = listOf(
                RoyaDensity.Comfortable to stringResource(Res.string.roya_density_comfortable),
                RoyaDensity.Compact to stringResource(Res.string.roya_density_compact),
            ),
            selected = prefs.density,
            onSelected = { v -> edit { it.copy(density = v) } },
        )
        SettingsSwitchRow(
            title = stringResource(Res.string.roya_motifs),
            summary = stringResource(Res.string.roya_motifs_sum),
            checked = prefs.motifs,
            onCheckedChange = { v -> edit { it.copy(motifs = v) } },
        )
        SettingsSwitchRow(
            title = stringResource(Res.string.roya_playful),
            summary = stringResource(Res.string.roya_playful_sum),
            checked = prefs.playfulTouch,
            onCheckedChange = { v -> edit { it.copy(playfulTouch = v) } },
        )
    }

    SettingsGroup(stringResource(Res.string.roya_group_board)) {
        SettingsSwitchRow(
            title = stringResource(Res.string.roya_indexes),
            summary = stringResource(Res.string.roya_indexes_sum),
            checked = prefs.indexes,
            onCheckedChange = { v -> edit { it.copy(indexes = v) } },
        )
        SettingsSwitchRow(
            title = stringResource(Res.string.roya_live_tiles),
            summary = stringResource(Res.string.roya_live_tiles_sum),
            checked = prefs.liveTiles,
            onCheckedChange = { v -> edit { it.copy(liveTiles = v) } },
        )
        SettingsActionRow(title = stringResource(Res.string.roya_reset_tiles)) { edit { it.copy(tiles = "") } }
    }

    // Carbon 3's "Dashboard style": how the home looks.
    com.carbonvpn.app.ui.carbon.CarbonHomeStylePicker(
        selected = prefs.carbonHome,
        fa = androidx.compose.ui.text.intl.Locale.current.language == "fa",
    ) { style -> edit { it.copy(carbonHome = style) } }

    SettingsGroup(stringResource(Res.string.roya_group_home)) {
        // Only the tiles home has a connect control to choose; the others are one themselves.
        if (prefs.carbonHome == com.carbonvpn.app.domain.model.CarbonHomeStyle.Tiles) {
            SettingsListRow(
                title = stringResource(Res.string.roya_connect_title),
                options = listOf(
                    RoyaConnect.Slide to stringResource(Res.string.roya_connect_slide),
                    RoyaConnect.Button to stringResource(Res.string.roya_connect_button),
                    RoyaConnect.Morph to stringResource(Res.string.roya_connect_morph),
                    RoyaConnect.Rail to stringResource(Res.string.roya_connect_rail),
                    RoyaConnect.Hold to stringResource(Res.string.roya_connect_hold),
                    RoyaConnect.Tile to stringResource(Res.string.roya_connect_tile),
                ),
                selected = prefs.connect,
                onSelected = { v -> edit { it.copy(connect = v) } },
            )
            if (prefs.connect == RoyaConnect.Slide) {
                SettingsSwitchRow(
                    title = stringResource(Res.string.roya_wave),
                    summary = stringResource(Res.string.roya_wave_sum),
                    checked = prefs.wave,
                    onCheckedChange = { v -> edit { it.copy(wave = v) } },
                )
            }
        }
        if (prefs.carbonHome != com.carbonvpn.app.domain.model.CarbonHomeStyle.Crest && prefs.carbonHome != com.carbonvpn.app.domain.model.CarbonHomeStyle.Easy) {
        SettingsSwitchRow(
            title = stringResource(Res.string.roya_home_speed),
            checked = prefs.homeSpeed,
            onCheckedChange = { v -> edit { it.copy(homeSpeed = v) } },
        )
        SettingsSwitchRow(
            title = stringResource(Res.string.roya_home_session),
            checked = prefs.homeSession,
            onCheckedChange = { v -> edit { it.copy(homeSession = v) } },
        )
        SettingsSwitchRow(
            title = stringResource(Res.string.roya_home_quick),
            checked = prefs.homeQuick,
            onCheckedChange = { v -> edit { it.copy(homeQuick = v) } },
        )
        SettingsSwitchRow(
            title = stringResource(Res.string.roya_home_chips),
            checked = prefs.homeChips,
            onCheckedChange = { v -> edit { it.copy(homeChips = v) } },
        )
        }
        SettingsActionRow(title = stringResource(Res.string.roya_reset_look)) {
            edit { RoyaPrefs(tiles = it.tiles, carbonHome = it.carbonHome) }
        }
    }
}

@Composable
internal fun PalettePicker(settings: AppSettings, selected: RoyaPalette, onSelect: (RoyaPalette) -> Unit) {
    val dark = Roya.colors.dark
    val seed = accentSeed(settings.accentColor)
    val options = listOf(
        RoyaPalette.Brand to stringResource(Res.string.roya_palette_brand),
        RoyaPalette.Accent to stringResource(Res.string.roya_palette_accent),
        RoyaPalette.Pastel to stringResource(Res.string.roya_palette_pastel),
        RoyaPalette.Vivid to stringResource(Res.string.roya_palette_vivid),
        RoyaPalette.Mono to stringResource(Res.string.roya_palette_mono),
        RoyaPalette.Citrus to stringResource(Res.string.roya_palette_citrus),
        RoyaPalette.Matcha to stringResource(Res.string.roya_palette_matcha),
        RoyaPalette.Neon to stringResource(Res.string.roya_palette_neon),
        RoyaPalette.Pistachio to stringResource(Res.string.roya_palette_pistachio),
        RoyaPalette.Ocean to stringResource(Res.string.roya_palette_ocean),
        RoyaPalette.Sunset to stringResource(Res.string.roya_palette_sunset),
        RoyaPalette.Berry to stringResource(Res.string.roya_palette_berry),
    )
    SettingsSegment {
        Column(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 16.dp)) {
            Text(
                stringResource(Res.string.roya_palette_title),
                style = MaterialTheme.typography.bodyLargeEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            Spacer(Modifier.height(12.dp))
            LazyRow(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(options, key = { it.first.name }) { (palette, label) ->
                    val colors = remember(palette, dark, seed) { RoyaPalettes.of(palette, dark, seed, amoled = false) }
                    PaletteSwatch(label, colors, palette == selected) { onSelect(palette) }
                }
            }
        }
    }
}

@Composable
private fun PaletteSwatch(label: String, colors: RoyaColors, selected: Boolean, onClick: () -> Unit) {
    val ring = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier
            .width(92.dp)
            .clip(shape)
            .then(if (selected) Modifier.border(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f), shape) else Modifier)
            .semantics { this.selected = selected }
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(colors.ground)
                .padding(5.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Box(Modifier.weight(1f).height(26.dp).clip(RoundedCornerShape(8.dp)).background(colors.stage))
                    Box(Modifier.size(26.dp).clip(RoundedCornerShape(8.dp)).background(colors.lime))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    listOf(colors.cyan.container, colors.pink.container, colors.blue.container).forEach { tone ->
                        Box(Modifier.weight(1f).height(23.dp).clip(RoundedCornerShape(7.dp)).background(tone))
                    }
                }
            }
            if (selected) {
                Box(
                    Modifier.align(Alignment.TopEnd).size(18.dp).clip(CircleShape).background(ring),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(painterResource(Res.drawable.ic_check), contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(12.dp))
                }
            }
        }
        Text(
            label,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun RoyaDesignPreview() {
    val c = Roya.colors
    Column(
        Modifier.fillMaxWidth().padding(7.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(Modifier.size(width = 44.dp, height = 9.dp).clip(RoundedCornerShape(4.dp)).background(c.ink.copy(alpha = 0.85f)))
        Box(Modifier.fillMaxWidth().height(30.dp).clip(RoundedCornerShape(10.dp)).background(c.stage))
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            Box(Modifier.weight(1f).height(24.dp).clip(RoundedCornerShape(8.dp)).background(c.blue.container))
            Box(Modifier.weight(1f).height(24.dp).clip(RoundedCornerShape(8.dp)).background(c.violet.container))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            Box(Modifier.weight(1f).height(14.dp).clip(RoundedCornerShape(6.dp)).background(c.surface))
            Box(Modifier.weight(1f).height(14.dp).clip(RoundedCornerShape(6.dp)).background(c.surface))
        }
        Box(Modifier.fillMaxWidth().height(20.dp).clip(RoundedCornerShape(8.dp)).background(c.lime))
        Box(
            Modifier.align(Alignment.CenterHorizontally).size(width = 54.dp, height = 12.dp).clip(RoundedCornerShape(6.dp)).background(c.dock),
        ) {
            Box(Modifier.align(Alignment.CenterStart).padding(2.dp).size(width = 18.dp, height = 8.dp).clip(RoundedCornerShape(4.dp)).background(c.lime))
        }
    }
}
