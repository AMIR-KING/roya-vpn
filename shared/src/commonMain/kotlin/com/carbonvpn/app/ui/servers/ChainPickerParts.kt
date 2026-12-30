@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.carbonvpn.app.ui.servers

import com.carbonvpn.app.ui.components.SeatedIconButton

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
    return filter {
        it.name.contains(q, ignoreCase = true) ||
            it.address.contains(q, ignoreCase = true) ||
            it.protocol.contains(q, ignoreCase = true) ||
            it.transportLabel.contains(q, ignoreCase = true) ||
            (it.countryCode?.contains(q, ignoreCase = true) == true)
    }
}

/** Same server imported twice (same protocol + address + port) shows once. */
internal fun VpnProfile.chainDupKey(): String =
    "${protocol.lowercase()}|${address.lowercase()}|$port"

internal fun List<VpnProfile>.dedupedForChain(): List<VpnProfile> =
    distinctBy { it.chainDupKey() }

internal fun List<VpnProfile>.chainDuplicateKeys(): Set<String> =
    groupBy { it.chainDupKey() }.filterValues { it.size > 1 }.keys

/** A name that carries the same flag twice (e.g. two Iran flags) shows it once. */
internal fun chainDisplayName(name: String): String {
    var out = name.trim()
    // Regional-indicator pairs are flag emoji; collapse exact repeats at the start.
    while (out.length >= 8) {
        val first = out.substring(0, 4)
        val rest = out.substring(4).trimStart()
        if (rest.startsWith(first)) out = first + " " + rest.substring(4).trimStart() else break
    }
    return out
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
                SeatedIconButton(
                    painter = painterResource(Res.drawable.ic_close),
                    label = stringResource(Res.string.chain_search_clear),
                    onClick = { onValueChange("") },
                    size = 40.dp,
                )
            }
        },
        modifier = modifier.fillMaxWidth().seated(),
    shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp), colors = com.carbonvpn.app.ui.components.seatedTextFieldColors())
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
    duplicate: Boolean = false,
) {
    Surface(
        onClick = onClick,
        color = if (picked) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    shadowElevation = 7.dp, border = androidx.compose.foundation.BorderStroke(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f))) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(leading, style = MaterialTheme.typography.titleMedium)
            Column(Modifier.weight(1f)) {
                Text(
                    chainDisplayName(profile.name),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${profile.transportLabel}  ·  ${profile.address}" +
                        (profile.countryCode?.takeIf { it.isNotBlank() }?.let { "  ·  $it" } ?: "") +
                        if (duplicate) {
                            if (androidx.compose.ui.text.intl.Locale.current.language == "fa") "  ·  تکراری" else "  ·  duplicate"
                        } else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            profile.lastPingMs?.let { ms ->
                Text(
                    "$ms ms",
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
    val dupKeys = options.chainDuplicateKeys()
    val deduped = options.dedupedForChain()
    val groups = ChainEngine.entries.mapNotNull { engine ->
        deduped.filter { it.chainEngine == engine }.takeIf { it.isNotEmpty() }?.let { engine to it }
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
                    duplicate = profile.chainDupKey() in dupKeys,
                )
            }
        }
    }
}
