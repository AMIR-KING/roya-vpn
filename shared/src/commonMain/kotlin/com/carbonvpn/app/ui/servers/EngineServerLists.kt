package com.carbonvpn.app.ui.servers

import com.carbonvpn.app.ui.components.seated

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carbonvpn.app.ui.components.FlagBadge
import com.carbonvpn.app.ui.glass.GlassIcons
import com.carbonvpn.app.ui.settings.AiLook
import com.carbonvpn.app.ui.theme.RoundedCornerShape
import com.carbonvpn.app.ui.theme.ZedLime
import kotlinx.coroutines.launch

/**
 * One real, tappable server inside an engine's own page (Amir 2026-12-28):
 * engine countries/bridges/relays live here, not scattered in the general
 * server list, which keeps only the user's own/imported/manual profiles.
 */
internal data class EngineServerRow(
    val id: String,
    val title: String,
    val subtitle: String = "",
    val countryCode: String? = null,
    /** Last real ping in ms; negative = tested and failed, null = not tested yet. */
    val pingMs: Int? = null,
    val active: Boolean = false,
)

/**
 * The expandable server list every engine page carries, in Carbon's own
 * AiLook components so it matches in all themes. Collapsed by default on
 * every entry (Amir's expandable-card rule); the open state is never
 * persisted. A search field appears when the list is long. Tapping a row
 * picks that server through the engine's real activation handler; the
 * optional ping button runs the caller's real ping for that row.
 */
@Composable
internal fun EngineServerListSection(
    title: String,
    rows: List<EngineServerRow>,
    emptyText: String,
    onPick: (EngineServerRow) -> Unit,
    modifier: Modifier = Modifier,
    collapsible: Boolean = true,
    onPingRow: (suspend (EngineServerRow) -> Int?)? = null,
) {
    val fa = Locale.current.language == "fa"
    val look = AiLook.current()
    val scope = rememberCoroutineScope()
    var open by remember(title) { mutableStateOf(!collapsible) }
    var query by remember(title) { mutableStateOf("") }
    var pinging by remember { mutableStateOf<Set<String>>(emptySet()) }
    var freshPings by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    val turn by animateFloatAsState(if (open) 180f else 0f, com.carbonvpn.app.ui.components.ExpandableCardMotion.chevronSpec(), label = "engine-list")
    val shape = RoundedCornerShape(18.dp)
    val needle = query.trim().lowercase()
    val visible = if (needle.isEmpty()) rows else rows.filter {
        it.title.lowercase().contains(needle) || it.subtitle.lowercase().contains(needle) ||
            (it.countryCode?.lowercase()?.contains(needle) == true)
    }
    Column(
        modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            Modifier.fillMaxWidth()
                .seated(shape = RoundedCornerShape(30.dp))
                .clickable(enabled = collapsible, role = Role.Button) { open = !open }
                .heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(GlassIcons.Server, null, tint = androidx.compose.ui.graphics.Color(0xFF0A84FF), modifier = Modifier.size(20.dp))
            Text(
                title,
                style = look.body.copy(fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold),
                color = look.text,
                modifier = Modifier.weight(1f),
            )
            Box(
                Modifier.clip(RoundedCornerShape(999.dp)).background(androidx.compose.ui.graphics.Color(0xFF0A84FF))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            ) {
                Text(
                    rows.size.toString(),
                    style = look.body.copy(fontSize = 11.5.sp, fontWeight = FontWeight.Bold),
                    color = androidx.compose.ui.graphics.Color.White,
                )
            }
            if (collapsible) {
                Icon(
                    GlassIcons.ChevronRight, null, tint = look.soft,
                    modifier = Modifier.size(14.dp).rotate(90f + turn),
                )
            }
        }
        com.carbonvpn.app.ui.components.ExpandableCardContent(visible = open) {
            // Shadow room so seated cards inside never overlap the
            // header or clip while the same expand animation runs.
            Column(
                Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (rows.size > 8) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        placeholder = { Text(if (fa) "جستجو در سرورها…" else "Search servers…") },
                        modifier = Modifier.fillMaxWidth().seated(shape = RoundedCornerShape(30.dp)),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp), colors = com.carbonvpn.app.ui.components.seatedTextFieldColors())
                }
                if (visible.isEmpty()) {
                    Text(
                        if (rows.isEmpty()) emptyText
                        else if (fa) "سروری با این جستجو پیدا نشد." else "No server matches this search.",
                        style = look.body.copy(fontSize = 13.5.sp, lineHeight = 20.sp),
                        color = look.soft,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                    )
                }
                // Bounded smooth list card (35 Psiphon countries): own
                // seated opaque card, scrolls inside, parent never clips.
                androidx.compose.foundation.lazy.LazyColumn(
                    Modifier.fillMaxWidth().heightIn(max = 432.dp)
                        .seated(shape = RoundedCornerShape(30.dp)),
                    contentPadding = PaddingValues(bottom = 8.dp),
                ) {
                items(visible.take(150).size) { index ->
                    val row = visible[index]
                    if (index > 0) HorizontalDivider(color = if (com.carbonvpn.app.ui.theme.LocalAppDarkTheme.current) androidx.compose.ui.graphics.Color(0xFF3D7BD9) else androidx.compose.ui.graphics.Color(0xFFE3ECF7), thickness = 1.dp, modifier = Modifier.padding(start = 62.dp))
                    val ping = freshPings[row.id] ?: row.pingMs
                    Row(
                        Modifier.fillMaxWidth().clickable(role = Role.Button) { onPick(row) }
                            .heightIn(min = 56.dp).padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (row.countryCode != null) {
                            FlagBadge(countryCode = row.countryCode, size = 22.dp)
                        } else {
                            Icon(GlassIcons.Globe, null, tint = look.soft, modifier = Modifier.size(20.dp))
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                cleanEngineLabel(row.title),
                                style = look.body.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium),
                                color = look.text,
                            )
                            if (row.subtitle.isNotBlank()) {
                                Text(
                                    cleanEngineLabel(row.subtitle),
                                    style = look.body.copy(fontSize = 12.5.sp, lineHeight = 17.sp),
                                    color = look.soft,
                                )
                            }
                        }
                        if (ping != null) {
                            Text(
                                if (ping > 0) "$ping ms" else if (fa) "جواب نداد" else "no answer",
                                style = look.body.copy(fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
                                color = if (ping > 0) look.accent else look.bad,
                                maxLines = 1, softWrap = false,
                            )
                        }
                        if (onPingRow != null) {
                            TextButton(
                                modifier = Modifier.heightIn(min = 48.dp),
                                enabled = row.id !in pinging,
                                onClick = {
                                    pinging = pinging + row.id
                                    scope.launch {
                                        val ms = runCatching { onPingRow(row) }.getOrNull()
                                        if (ms != null) freshPings = freshPings + (row.id to ms)
                                        pinging = pinging - row.id
                                    }
                                },
                            ) {
                                Text(
                                    if (row.id in pinging) "…" else if (fa) "پینگ" else "Ping",
                                    style = look.body.copy(fontSize = 12.5.sp),
                                )
                            }
                        }
                        if (row.active) {
                            Box(
                                Modifier.size(30.dp).seated(
                                    shape = androidx.compose.foundation.shape.CircleShape,
                                    fill = if (com.carbonvpn.app.ui.theme.LocalAppDarkTheme.current) androidx.compose.ui.graphics.Color(0xFF1D3A5F) else androidx.compose.ui.graphics.Color(0xFFEAF4FF),
                                ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(GlassIcons.CheckCircle, null, tint = look.accent, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
                }
                if (visible.size > 150) {
                    Text(
                        if (fa) "و ${visible.size - 150} سرور دیگر؛ با جستجو پیداشان کنید."
                        else "And ${visible.size - 150} more; use search to find them.",
                        style = look.body.copy(fontSize = 12.5.sp),
                        color = look.soft,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}

/** Decoded clean label for engine rows (Lantern countries, Geph, Aether):
 *  percent-encoded names show as readable text, flag clutter removed,
 *  full text wraps instead of ellipsizing. */
private fun cleanEngineLabel(raw: String): String {
    var value = raw.trim()
    repeat(2) {
        if (!value.contains('%')) return@repeat
        val bytes = mutableListOf<Byte>()
        var i = 0
        while (i < value.length) {
            val hex = if (value[i] == '%' && i + 2 < value.length) value.substring(i + 1, i + 3) else null
            val byte = hex?.toIntOrNull(16)
            if (byte != null) { bytes += byte.toByte(); i += 3 } else {
                value[i].toString().encodeToByteArray().forEach { bytes += it }; i++
            }
        }
        value = bytes.toByteArray().decodeToString()
    }
    return value.filterNot { it.code == 0xD83C || it.code in 0xDDE6..0xDDFF }
        .replace(Regex("\\s+"), " ").trim().trim('-', '·', '|', ' ').trim()
        .ifBlank { raw.trim() }
}
