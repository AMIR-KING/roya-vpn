@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.carbonvpn.app.ui.servers

import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import com.carbonvpn.app.ui.theme.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.carbonvpn.app.shared.resources.Res
import com.carbonvpn.app.shared.resources.*
import com.carbonvpn.app.domain.config.PsiphonRegions
import com.carbonvpn.app.ui.components.FlagBadge
import java.util.Locale
import com.carbonvpn.app.ui.platform.mouseDragScrollVertical
import androidx.compose.foundation.lazy.rememberLazyListState

@Composable
fun PsiphonCountryField(
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    displayOnly: Boolean = false,
) {
    var open by remember { mutableStateOf(false) }
    val arrowTurn by androidx.compose.animation.core.animateFloatAsState(
        if (open) -90f else 0f,
        androidx.compose.animation.core.tween(300, easing = androidx.compose.animation.core.FastOutSlowInEasing),
        label = "country-arrow",
    )
    val code = selected.trim().uppercase()

    Surface(
        onClick = { if (!displayOnly) open = true },
        shape = RoundedCornerShape(16.dp),
        color = if (MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White,
        modifier = modifier.fillMaxWidth(),
    shadowElevation = 7.dp, border = androidx.compose.foundation.BorderStroke(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f))) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (code.isEmpty()) {
                Icon(
                    painter = org.jetbrains.compose.resources.painterResource(Res.drawable.ic_public),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            } else {
                FlagBadge(countryCode = code, size = 26.dp)
            }
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(Res.string.psiphon_country),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    if (code.isEmpty()) stringResource(Res.string.psiphon_country_auto)
                    else countryName(code),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                )
            }
            if (!displayOnly) {
                Icon(
                    painter = org.jetbrains.compose.resources.painterResource(Res.drawable.ic_chevron_right),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.graphicsLayer { rotationZ = arrowTurn },
                )
            }
        }
    }

    if (open && !displayOnly) {
        CountryPickerSheet(
            selected = code,
            onPick = {
                onSelect(it)
                open = false
            },
            onDismiss = { open = false },
        )
    }
}

@Composable
private fun CountryPickerSheet(
    selected: String,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val autoLabel = stringResource(Res.string.psiphon_country_auto)

    val all = remember {
        listOf("") + PsiphonRegions.CODES.sortedBy { countryName(it).lowercase() }
    }
    val filtered by remember(all) {
        derivedStateOf {
            val q = query.trim().lowercase()
            if (q.isEmpty()) all
            else all.filter { c ->
                val name = if (c.isEmpty()) autoLabel else countryName(c)
                name.lowercase().contains(q) || c.lowercase().contains(q)
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(SheetValue.Expanded, setOf(SheetValue.Hidden, SheetValue.Expanded)),
    containerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, tonalElevation = 7.dp) {
        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 8.dp)) {
            Text(
                stringResource(Res.string.psiphon_country_pick),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 4.dp, bottom = 10.dp),
            )
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                placeholder = { Text(stringResource(Res.string.action_search)) },
                modifier = Modifier.fillMaxWidth(),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp), colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(focusedContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, unfocusedContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, disabledContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, focusedBorderColor = androidx.compose.ui.graphics.Color(0xFF0A84FF), unfocusedBorderColor = androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f)))
            val listState = rememberLazyListState()
            LazyColumn(Modifier.heightIn(max = 460.dp).padding(top = 8.dp).mouseDragScrollVertical(listState), state = listState) {
                items(filtered, key = { it }) { c ->
                    CountryRow(
                        code = c,
                        autoLabel = autoLabel,
                        selected = c == selected,
                        onClick = { onPick(c) },
                    )
                }
            }
        }
    }
}

@Composable
private fun CountryRow(
    code: String,
    autoLabel: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.padding(start = 4.dp)) {
            if (code.isEmpty()) {
                Icon(
                    painter = org.jetbrains.compose.resources.painterResource(Res.drawable.ic_public),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            } else {
                FlagBadge(countryCode = code, size = 26.dp)
            }
        }
        Text(
            if (code.isEmpty()) autoLabel else countryName(code),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        RadioButton(selected = selected, onClick = onClick)
    }
}

internal fun countryName(code: String): String {
    val name = runCatching { Locale.Builder().setRegion(code).build() }.getOrNull()
        ?.getDisplayCountry(Locale.getDefault()).orEmpty()
    return name.ifBlank { code }
}

/** WARP exit countries for Aether --exit-loc (allowlist of ISO codes). */
internal val AETHER_EXIT_COUNTRIES = listOf(
    "DE","NL","GB","FR","SE","CH","FI","US","CA","JP","SG","AU","PL","CZ","AT","BE",
    "DK","NO","IE","ES","IT","PT","RO","BG","HU","HR","RS","GR","TR","AE","IL","IN",
    "HK","KR","TW","BR","MX","ZA","NZ","LU","EE","LV","LT","SK","SI","IS","MT","CY",
)

/**
 * Multi-select exit-country picker (Amir 2026-12-28): flags, localized
 * names, search; selection becomes the real --exit-loc allowlist. Empty
 * selection = no restriction. Collapsed field, sheet on tap.
 */
@Composable
fun ExitCountriesField(selected: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    val arrowTurn by androidx.compose.animation.core.animateFloatAsState(
        if (open) -90f else 0f,
        androidx.compose.animation.core.tween(300, easing = androidx.compose.animation.core.FastOutSlowInEasing),
        label = "country-arrow",
    )
    val codes = selected.split(',').map { it.trim().uppercase() }.filter { it.length == 2 && !it.startsWith("!") }
    Surface(
        onClick = { open = true },
        shape = RoundedCornerShape(16.dp),
        color = if (MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White,
        modifier = modifier.fillMaxWidth(),
    shadowElevation = 7.dp, border = androidx.compose.foundation.BorderStroke(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f))) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (codes.isEmpty()) {
                Icon(
                    painter = org.jetbrains.compose.resources.painterResource(Res.drawable.ic_public),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            } else {
                FlagBadge(countryCode = codes.first(), size = 26.dp)
            }
            Column(Modifier.weight(1f)) {
                Text(
                    "کشور خروجی (exit-loc)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    if (codes.isEmpty()) "بدون محدودیت (هر کشوری)"
                    else codes.joinToString("، ") { countryName(it) },
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                )
            }
            Icon(
                painter = org.jetbrains.compose.resources.painterResource(Res.drawable.ic_chevron_right),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.graphicsLayer { rotationZ = arrowTurn },
            )
        }
    }
    if (open) {
        var query by remember { mutableStateOf("") }
        var picked by remember { mutableStateOf(codes.toSet()) }
        val all = remember { AETHER_EXIT_COUNTRIES.sortedBy { countryName(it).lowercase() } }
        val filtered = all.filter {
            query.isBlank() || countryName(it).lowercase().contains(query.trim().lowercase()) ||
                it.lowercase().contains(query.trim().lowercase())
        }
        ModalBottomSheet(
            onDismissRequest = { open = false },
            sheetState = rememberBottomSheetState(SheetValue.Expanded, setOf(SheetValue.Hidden, SheetValue.Expanded)),
        containerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, tonalElevation = 7.dp) {
            Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 12.dp)) {
                Text(
                    "کشورهای خروجی مجاز",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 4.dp, bottom = 4.dp),
                )
                Text(
                    "فقط خروجی این کشورها پذیرفته می‌شود؛ هیچ‌کدام یعنی بدون محدودیت. در اتصال بعدی اعمال می‌شود.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, bottom = 10.dp),
                )
                OutlinedTextField(
                    value = query, onValueChange = { query = it }, singleLine = true,
                    placeholder = { Text(stringResource(Res.string.action_search)) },
                    modifier = Modifier.fillMaxWidth(),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp), colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(focusedContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, unfocusedContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, disabledContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, focusedBorderColor = androidx.compose.ui.graphics.Color(0xFF0A84FF), unfocusedBorderColor = androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f)))
                val listState = rememberLazyListState()
                LazyColumn(Modifier.heightIn(max = 420.dp).padding(top = 8.dp).mouseDragScrollVertical(listState), state = listState) {
                    items(filtered, key = { it }) { c ->
                        Row(
                            Modifier.fillMaxWidth()
                                .clickable { picked = if (c in picked) picked - c else picked + c }
                                .padding(horizontal = 4.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            FlagBadge(countryCode = c, size = 26.dp)
                            Text(countryName(c), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                            Text(c, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            androidx.compose.material3.Checkbox(
                                checked = c in picked,
                                onCheckedChange = { picked = if (it) picked + c else picked - c },
                            )
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(
                        onClick = { picked = emptySet() },
                        shape = RoundedCornerShape(999.dp),
                        color = if (MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White,
                        modifier = Modifier.weight(1f),
                    shadowElevation = 7.dp, border = androidx.compose.foundation.BorderStroke(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f))) {
                        Text("بدون محدودیت", Modifier.padding(vertical = 12.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    }
                    Surface(
                        onClick = {
                            val value = AETHER_EXIT_COUNTRIES.filter { it in picked }.joinToString(",")
                            com.carbonvpn.app.core.LogBus.append(
                                "I/roya Aether exit countries selected: ${value.ifBlank { "any" }} (applies next connect)",
                            )
                            onSelect(value)
                            open = false
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = androidx.compose.ui.graphics.Color(0xFF0A84FF),
                        modifier = Modifier.weight(1f),
                    shadowElevation = 7.dp, border = androidx.compose.foundation.BorderStroke(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f))) {
                        Text(
                            "اعمال", Modifier.padding(vertical = 12.dp),
                            color = androidx.compose.ui.graphics.Color.White,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}
