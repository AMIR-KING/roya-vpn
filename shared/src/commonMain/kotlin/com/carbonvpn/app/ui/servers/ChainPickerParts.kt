@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.carbonvpn.app.ui.servers

import com.carbonvpn.app.ui.components.seated

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import com.carbonvpn.app.ui.theme.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.carbonvpn.app.domain.config.VpnProfile
import com.carbonvpn.app.shared.resources.Res
import com.carbonvpn.app.shared.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

internal enum class ChainEngine { XRAY, PSIPHON, TOR }

internal val VpnProfile.chainEngine: ChainEngine
    get() = when {
        isTor -> ChainEngine.TOR
        isPsiphon -> ChainEngine.PSIPHON
        else -> ChainEngine.XRAY
    }

internal fun List<VpnProfile>.filterByChainQuery(query: String): List<VpnProfile> {
    val q = query.trim()
    if (q.isEmpty()) return this
    return filter { it.name.contains(q, ignoreCase = true) || it.address.contains(q, ignoreCase = true) }
}

@Composable
internal fun ChainSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(stringResource(Res.string.chain_search)) },
        singleLine = true,
        leadingIcon = { Icon(painterResource(Res.drawable.ic_search), contentDescription = null) },
        trailingIcon = {
            if (value.isNotEmpty()) {
                IconButton(onClick = { onValueChange("") }, modifier = androidx.compose.ui.Modifier.seated(androidx.compose.foundation.shape.CircleShape)) {
                    Icon(
                        painterResource(Res.drawable.ic_close),
                        contentDescription = stringResource(Res.string.chain_search_clear),
                        tint = androidx.compose.ui.graphics.Color(0xFF0A84FF),
                    )
                }
            }
        },
        modifier = modifier.fillMaxWidth(),
    shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp), colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(focusedContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, unfocusedContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, disabledContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, focusedBorderColor = androidx.compose.ui.graphics.Color(0xFF0A84FF), unfocusedBorderColor = androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f)))
}

@Composable
internal fun ChainGroupHeader(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 10.dp, bottom = 4.dp),
    )
}

@Composable
internal fun ChainCandidateRow(
    profile: VpnProfile,
    leading: String,
    picked: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        color = if (picked) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    shadowElevation = 7.dp, border = androidx.compose.foundation.BorderStroke(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f))) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(leading, style = MaterialTheme.typography.titleMedium)
            Column(Modifier.weight(1f)) {
                Text(
                    profile.name,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${profile.transportLabel}  ·  ${profile.address}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            profile.lastPingMs?.let { ms ->
                Text(
                    stringResource(Res.string.chain_ping_ms, ms),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

internal fun LazyListScope.chainCandidateItems(
    options: List<VpnProfile>,
    leading: (VpnProfile) -> String,
    picked: (VpnProfile) -> Boolean,
    onSelect: (VpnProfile) -> Unit,
) {
    val groups = ChainEngine.entries.mapNotNull { engine ->
        options.filter { it.chainEngine == engine }.takeIf { it.isNotEmpty() }?.let { engine to it }
    }
    val showHeaders = groups.size > 1
    groups.forEach { (engine, list) ->
        if (showHeaders) {
            item(key = "hdr-${engine.name}") {
                ChainGroupHeader(
                    stringResource(
                        when (engine) {
                            ChainEngine.XRAY -> Res.string.chain_group_xray
                            ChainEngine.PSIPHON -> Res.string.chain_group_psiphon
                            ChainEngine.TOR -> Res.string.chain_group_tor
                        },
                    ),
                )
            }
        }
        items(list.size, key = { "${engine.name}-${list[it].id}" }) { i ->
            val p = list[i]
            ChainCandidateRow(
                profile = p,
                leading = leading(p),
                picked = picked(p),
                onClick = { onSelect(p) },
            )
        }
    }
}

/** Same grouped candidate rows for a plain Column (the engine guide page
 *  already scrolls; a nested LazyColumn there collapses to zero height and
 *  the server list never appears — Amir phone report 2026-12-29). */
@Composable
internal fun ChainCandidateColumn(
    options: List<VpnProfile>,
    leading: (VpnProfile) -> String,
    picked: (VpnProfile) -> Boolean,
    onSelect: (VpnProfile) -> Unit,
) {
    val groups = ChainEngine.entries.mapNotNull { engine ->
        options.filter { it.chainEngine == engine }.takeIf { it.isNotEmpty() }?.let { engine to it }
    }
    val showHeaders = groups.size > 1
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        groups.forEach { (engine, list) ->
            if (showHeaders) {
                ChainGroupHeader(
                    stringResource(
                        when (engine) {
                            ChainEngine.XRAY -> Res.string.chain_group_xray
                            ChainEngine.PSIPHON -> Res.string.chain_group_psiphon
                            ChainEngine.TOR -> Res.string.chain_group_tor
                        },
                    ),
                )
            }
            list.forEach { profile ->
                ChainCandidateRow(
                    profile = profile,
                    leading = leading(profile),
                    picked = picked(profile),
                    onClick = { onSelect(profile) },
                )
            }
        }
    }
}
