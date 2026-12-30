@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.carbonvpn.app.ui.servers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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

private enum class CrossSlot { CARRIER, EXIT }

@Composable
fun CrossChainSheet(
    exits: List<VpnProfile>,
    carriers: List<VpnProfile>,

    pairError: (inner: VpnProfile, outer: VpnProfile) -> String?,
    onDismiss: () -> Unit,
    onSave: (name: String, innerId: String, outerId: String) -> Unit,
    initialName: String = "",
    initialInnerId: String = "",
    initialOuterId: String = "",
) {
    var name by remember { mutableStateOf(initialName) }
    var innerId by remember { mutableStateOf(initialInnerId) }
    var outerId by remember { mutableStateOf(initialOuterId) }
    var query by remember { mutableStateOf("") }

    var slot by remember {
        mutableStateOf(if (initialOuterId.isEmpty()) CrossSlot.CARRIER else CrossSlot.EXIT)
    }

    val inner = exits.firstOrNull { it.id == innerId }
    val outer = carriers.firstOrNull { it.id == outerId }

    val sameProfile = innerId.isNotEmpty() && innerId == outerId
    val incompatible = if (inner != null && outer != null && !sameProfile) pairError(inner, outer) else null
    val valid = inner != null && outer != null && !sameProfile && incompatible == null

    val options = (if (slot == CrossSlot.CARRIER) carriers else exits).filterByChainQuery(query)
    val emptyText = stringResource(
        if (slot == CrossSlot.CARRIER) Res.string.crosschain_no_carriers else Res.string.crosschain_no_exits,
    )

    val fa = androidx.compose.ui.text.intl.Locale.current.language == "fa"
    EngineGuidePage(
        title = stringResource(Res.string.crosschain_add_title),
        subtitle = if (fa) "یک موتور از داخل موتور دیگر" else "One engine inside another",
        whyBody = if (fa) "زنجیره متقاطع یک موتور را از داخل موتور دیگر رد می‌کند؛ مثلاً Xray از داخل تور، تا هر دو لایه با هم کار کنند." else "A cross chain runs one engine inside another, for example Xray inside Tor, so both layers work together.",
        steps = listOf(
            com.carbonvpn.app.ui.carbon.GuideStep(if (fa) "موتور بیرونی و خروجی را انتخاب کنید" else "Pick the carrier and the exit", if (fa) "اول موتوری که راه را باز می‌کند، بعد سرور خروجی را انتخاب کنید." else "First pick the engine that opens the road, then the exit server."),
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
                        modifier = Modifier.fillMaxWidth(),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp), colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(focusedContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, unfocusedContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, disabledContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, focusedBorderColor = androidx.compose.ui.graphics.Color(0xFF0A84FF), unfocusedBorderColor = androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f)))
                

                
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        SlotCard(
                            label = stringResource(Res.string.crosschain_carrier),
                            picked = outer,
                            active = slot == CrossSlot.CARRIER,
                            onClick = { slot = CrossSlot.CARRIER },
                            modifier = Modifier.weight(1f),
                        )
                        SlotCard(
                            label = stringResource(Res.string.crosschain_exit),
                            picked = inner,
                            active = slot == CrossSlot.EXIT,
                            onClick = { slot = CrossSlot.EXIT },
                            modifier = Modifier.weight(1f),
                        )
                    }
                

                
                    Text(
                        stringResource(
                            if (slot == CrossSlot.CARRIER) Res.string.crosschain_carrier_hint
                            else Res.string.crosschain_exit_hint,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                

                 ChainSearchField(value = query, onValueChange = { query = it }) 

                ChainCandidateColumn(
                    options = options,
                    leading = { p ->
                        val id = if (slot == CrossSlot.CARRIER) outerId else innerId
                        if (p.id == id) "●" else "○"
                    },
                    picked = { p -> p.id == (if (slot == CrossSlot.CARRIER) outerId else innerId) },
                    onSelect = { p ->
                        if (slot == CrossSlot.CARRIER) {
                            outerId = p.id

                            if (innerId.isEmpty()) { slot = CrossSlot.EXIT; query = "" }
                        } else {
                            innerId = p.id
                            if (outerId.isEmpty()) { slot = CrossSlot.CARRIER; query = "" }
                        }
                    },
                )

                if (options.isEmpty()) {
                    
                        Text(
                            if (query.isBlank()) emptyText
                            else stringResource(Res.string.chain_no_results, query),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (query.isBlank()) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    
                }
            }

            HorizontalDivider()
            Column(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (valid) {
                    Surface(
                        color = if (MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    shadowElevation = 7.dp, border = androidx.compose.foundation.BorderStroke(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f))) {
                        Text(
                            stringResource(Res.string.crosschain_summary, outer.name, inner.name),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
                if (incompatible != null) {
                    Text(
                        incompatible,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (sameProfile) {
                    Text(
                        stringResource(Res.string.crosschain_same_profile),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                if (inner?.isPsiphon == true) {
                    Text(
                        stringResource(Res.string.crosschain_psiphon_quic_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (inner?.isTor == true) {
                    Text(
                        stringResource(Res.string.crosschain_tor_bridge_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (inner != null && !inner.isManagedTunnel) {
                    Text(
                        stringResource(Res.string.crosschain_fragment_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Button(
                    onClick = { onSave(name.trim(), innerId, outerId) },
                    enabled = valid,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                elevation = androidx.compose.material3.ButtonDefaults.buttonElevation(defaultElevation = 7.dp), border = androidx.compose.foundation.BorderStroke(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f)), colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = androidx.compose.ui.graphics.Color(0xFF0A84FF), contentColor = androidx.compose.ui.graphics.Color.White)) { Text(stringResource(Res.string.action_save), fontWeight = FontWeight.SemiBold) }
            }
        }
    }
}

@Composable
private fun SlotCard(
    label: String,
    picked: VpnProfile?,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        color = if (active) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier,
    shadowElevation = 7.dp, border = androidx.compose.foundation.BorderStroke(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f))) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (active) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.primary,
            )
            Text(
                picked?.name ?: stringResource(Res.string.crosschain_not_set),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (picked == null) MaterialTheme.colorScheme.onSurfaceVariant
                else MaterialTheme.colorScheme.onSurface,
            )
            if (picked != null) {
                Text(
                    picked.transportLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
