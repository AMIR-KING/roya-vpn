@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.carbonvpn.app.ui.servers

import com.carbonvpn.app.ui.components.SeatedIconButton

import com.carbonvpn.app.ui.components.seated

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import com.carbonvpn.app.ui.theme.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.carbonvpn.app.domain.config.VpnProfile
import com.carbonvpn.app.shared.resources.Res
import com.carbonvpn.app.shared.resources.*
import org.jetbrains.compose.resources.stringResource
import com.carbonvpn.app.ui.platform.mouseDragScrollVertical
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.layout.offset
import kotlin.math.roundToInt
import com.carbonvpn.app.ui.platform.rememberAppSheetState

@Composable
fun ProxyChainSheet(
    candidates: List<VpnProfile>,
    onDismiss: () -> Unit,
    onSave: (name: String, memberIds: List<String>) -> Unit,
    initialName: String = "",
    initialMemberIds: List<String> = emptyList(),
) {
    var name by remember { mutableStateOf(initialName) }
    var query by remember { mutableStateOf("") }
    val byId = remember(candidates) { candidates.associateBy { it.id } }

    val selected = remember {
        mutableStateListOf<String>().apply { addAll(initialMemberIds.filter { byId.containsKey(it) }) }
    }

    val droppedCount = remember(initialMemberIds, byId) {
        initialMemberIds.count { !byId.containsKey(it) }
    }

    val udpWarning = remember(selected.toList(), byId) {
        selected.withIndex().firstOrNull { (i, id) ->
            i > 0 && byId[id]?.needsUdpHop == true && byId[selected[i - 1]]?.carriesUdpHop == false
        }?.let { (i, id) -> byId[id]?.name to byId[selected[i - 1]]?.name }
    }
    val available = candidates.filter { it.id !in selected }.filterByChainQuery(query)

    val fa = androidx.compose.ui.text.intl.Locale.current.language == "fa"
    EngineGuidePage(
        title = stringResource(Res.string.proxychain_add_title),
        subtitle = if (fa) "دو سرور پشت سر هم" else "Two servers, one after the other",
        whyBody = if (fa) "زنجیره پروکسی ترافیک را از دو یا چند سرور پشت سر هم رد می‌کند؛ خروجی نهایی آی‌پی سرور آخر است." else "A proxy chain sends traffic through two or more servers in a row; the final exit is the last server IP.",
        steps = listOf(
            com.carbonvpn.app.ui.carbon.GuideStep(if (fa) "سرورها را به ترتیب انتخاب کنید" else "Pick the servers in order", if (fa) "دست‌کم دو سرور را به همان ترتیبی که ترافیک رد می‌شود انتخاب کنید." else "Pick at least two servers in the order traffic passes through them."),
            com.carbonvpn.app.ui.carbon.GuideStep(if (fa) "ذخیره و وصل شوید" else "Save and connect", if (fa) "ذخیره را بزنید، بعد در خانه وصل کنید." else "Tap Save, then connect from Home."),
        ),
        onDismiss = onDismiss,
    ) {
        Column(Modifier.fillMaxWidth()) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        placeholder = { Text(stringResource(Res.string.manual_remark)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().seated(),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp), colors = com.carbonvpn.app.ui.components.seatedTextFieldColors())
                

                if (candidates.isEmpty()) {
                    
                        Text(
                            stringResource(Res.string.proxychain_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                    
                }

                if (selected.isNotEmpty()) {
                    
                        Text(
                            stringResource(Res.string.proxychain_selected),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    
                    
                        Text(
                            if (fa) "با نگه‌داشتن و کشیدن ترتیب را عوض کن؛ آخری خروجی نهایی است"
                            else "Long-press and drag to reorder; the last one is the final exit",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            selected.forEachIndexed { i, id ->
                                val p = byId[id] ?: return@forEachIndexed
                                var dragY by remember(id) { mutableStateOf(0f) }
                                Surface(
                                    color = if (MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color(0xFF182131) else androidx.compose.ui.graphics.Color.White,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                        .offset { IntOffset(0, dragY.roundToInt()) }
                                        .pointerInput(id, selected.size) {
                                            val step = 64.dp.toPx()
                                            detectDragGesturesAfterLongPress(
                                                onDragEnd = { dragY = 0f },
                                                onDragCancel = { dragY = 0f },
                                            ) { change, drag ->
                                                change.consume()
                                                dragY += drag.y
                                                val from = selected.indexOf(id)
                                                if (dragY > step && from >= 0 && from < selected.lastIndex) {
                                                    selected.swap(from, from + 1); dragY -= step
                                                } else if (dragY < -step && from > 0) {
                                                    selected.swap(from, from - 1); dragY += step
                                                }
                                            }
                                        },
                                shadowElevation = 7.dp, border = androidx.compose.foundation.BorderStroke(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f))) {
                                    Row(
                                        Modifier.fillMaxWidth().padding(start = 12.dp, top = 6.dp, bottom = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                "${i + 1}.  ${chainDisplayName(p.name)}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                (if (i == selected.lastIndex) {
                                                    if (fa) "خروجی نهایی" else "final exit"
                                                } else {
                                                    p.transportLabel
                                                }) + (p.lastPingMs?.let { "  ·  $it ms" } ?: ""),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        SeatedIconButton(icon = com.carbonvpn.app.ui.glass.GlassIcons.Up, label = null, onClick = { if (i > 0) selected.swap(i, i - 1) }, size = 36.dp, iconSize = 16.dp)
                                        SeatedIconButton(icon = com.carbonvpn.app.ui.glass.GlassIcons.Down, label = null, onClick = { if (i < selected.lastIndex) selected.swap(i, i + 1) }, size = 36.dp, iconSize = 16.dp)
                                        SeatedIconButton(icon = com.carbonvpn.app.ui.glass.GlassIcons.Close, label = null, onClick = { selected.removeAt(i) }, size = 36.dp, iconSize = 16.dp)
                                    }
                                }
                            }
                        }
                    
                if (candidates.any { it.id !in selected }) {
                    
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                stringResource(Res.string.proxychain_available),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                            ChainSearchField(value = query, onValueChange = { query = it })
                        }
                    
                }

                ChainCandidateColumn(
                    options = available,
                    leading = { "＋" },
                    picked = { false },
                    onSelect = { picked ->
                        if (picked.isServerless) {
                            selected.removeAll { id -> byId[id]?.isServerless == true }
                            selected.add(0, picked.id)
                        } else {
                            selected.add(picked.id)
                        }
                    },
                )

                if (available.isEmpty() && query.isNotBlank()) {
                    
                        Text(
                            stringResource(Res.string.chain_no_results, query),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    
                }
            }

            HorizontalDivider()
            Column(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (droppedCount > 0) {
                    Text(
                        stringResource(Res.string.proxychain_members_dropped, droppedCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (udpWarning != null) {
                    Text(
                        stringResource(
                            Res.string.proxychain_udp_hop_warning,
                            udpWarning.first.orEmpty(),
                            udpWarning.second.orEmpty(),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (selected.size < 2) {
                    Text(
                        if (fa) "ذخیره بعد از انتخاب دست‌کم ۲ سرور فعال می‌شود؛ الان ${selected.size} تا انتخاب شده"
                        else "Save activates after at least 2 servers are picked; ${selected.size} picked now",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else if (udpWarning == null) {
                    Text(
                        if (fa) "${selected.size} سرور به ترتیب ۱ تا ${selected.size}؛ خروجی نهایی: ${byId[selected.last()]?.let { chainDisplayName(it.name) } ?: ""}"
                        else "${selected.size} servers in order 1 to ${selected.size}; final exit: ${byId[selected.last()]?.let { chainDisplayName(it.name) } ?: ""}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Button(
                    onClick = { onSave(name.trim(), selected.toList()) },
                    enabled = selected.size >= 2 && udpWarning == null,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                elevation = androidx.compose.material3.ButtonDefaults.buttonElevation(defaultElevation = 7.dp), border = androidx.compose.foundation.BorderStroke(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f)), colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = androidx.compose.ui.graphics.Color(0xFF0A84FF), contentColor = androidx.compose.ui.graphics.Color.White)) { Text(stringResource(Res.string.action_save), fontWeight = FontWeight.SemiBold) }
            }
        }
    }
}

}

private fun <T> androidx.compose.runtime.snapshots.SnapshotStateList<T>.swap(a: Int, b: Int) {
    val tmp = this[a]
    this[a] = this[b]
    this[b] = tmp
}
