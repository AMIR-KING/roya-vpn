@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.carbonvpn.app.ui.settings

import com.carbonvpn.app.ui.components.seated
import com.carbonvpn.app.ui.components.seatedCard

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import com.carbonvpn.app.ui.theme.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import com.carbonvpn.app.shared.resources.Res
import com.carbonvpn.app.shared.resources.*
import com.carbonvpn.app.domain.model.AppSettings
import com.carbonvpn.app.ui.components.PickerField
import com.carbonvpn.app.ui.platform.InstalledApp
import com.carbonvpn.app.ui.platform.LocalPlatform
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** vc62-perapp-fullheight-v1: while this page is open the dock hides
 *  completely so the list/apply use the bottom space; back returns it. */
object PerAppUi {
    var open by androidx.compose.runtime.mutableStateOf(false)
}

@Composable
fun PerAppProxyScreen(
    settings: AppSettings,
    contentPadding: PaddingValues,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit,
    modifier: Modifier = Modifier,
    onReconnect: () -> Unit = {},
) {
    val platform = LocalPlatform.current
    androidx.compose.runtime.DisposableEffect(Unit) {
        PerAppUi.open = true
        onDispose { PerAppUi.open = false }
    }
    var query by rememberSaveable { mutableStateOf("") }
    var showSystem by rememberSaveable { mutableStateOf(false) }

    if (!platform.supportsPerAppProxy) {
        Column(modifier.fillMaxSize().padding(contentPadding)) {
            Spacer(Modifier.height(8.dp))
            SettingsHeader(
                title = stringResource(Res.string.per_app_title),
                subtitle = stringResource(Res.string.per_app_subtitle),
                art = SettingsArts.PerApp,
            )
            Spacer(Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = com.carbonvpn.app.ui.glass.glassSurface(MaterialTheme.colorScheme.surfaceContainerHigh),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            shadowElevation = 7.dp, border = androidx.compose.foundation.BorderStroke(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f))) {
                Text(
                    stringResource(Res.string.per_app_unsupported),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                )
            }
        }
        return
    }

    val importFailMsg = stringResource(Res.string.per_app_import_failed)
    val exportOkMsg = stringResource(Res.string.per_app_export_ok)

    var imported by remember { mutableStateOf<Int?>(null) }
    imported?.let { count ->
        val msg = stringResource(Res.string.per_app_import_ok, count)
        LaunchedEffect(count) {
            platform.toast(msg)
            imported = null
        }
    }

    val scope = rememberCoroutineScope()

    val apps by produceState<List<InstalledApp>?>(initialValue = null) {
        value = withContext(Dispatchers.IO) { platform.installedApps() }
    }

    val mode = when {
        !settings.perAppProxyEnabled -> PerAppMode.Off
        settings.perAppBypassMode -> PerAppMode.Exclude
        else -> PerAppMode.Include
    }

    // Vc61: selected first from the snapshot taken when apps load;
    // toggling never re-sorts, so scroll position is preserved.
    val selectedSnapshot = remember(apps) { settings.perAppPackages }
    val visible = remember(apps, query, showSystem) {
        val all = apps.orEmpty()
        val known = all.mapTo(HashSet()) { it.packageName }
        val extra = selectedSnapshot.filter { it !in known }.map { id ->
            InstalledApp(packageName = id, label = id.substringAfterLast('/').substringAfterLast('\\'), isSystem = false)
        }
        val list = all.filter { showSystem || !it.isSystem } + extra
        val filtered = if (query.isBlank()) list else list.filter {
            it.label.contains(query, ignoreCase = true) ||
                it.packageName.contains(query, ignoreCase = true)
        }
        filtered.sortedWith(
            compareByDescending<InstalledApp> { it.packageName in selectedSnapshot }
                .thenBy { it.label.lowercase() },
        )
    }

    fun setSelection(next: Set<String>) {
        onUpdate { it.copy(perAppPackages = next) }
    }

    val direction = LocalLayoutDirection.current
    Column(
        modifier.fillMaxSize().padding(
            start = contentPadding.calculateStartPadding(direction),
            top = contentPadding.calculateTopPadding(),
            end = contentPadding.calculateEndPadding(direction),
        ),
    ) {
        Spacer(Modifier.height(4.dp))
        SettingsHeader(
            title = stringResource(Res.string.per_app_title),
            subtitle = stringResource(Res.string.per_app_subtitle),
            art = SettingsArts.PerApp,
        )
        Spacer(Modifier.height(6.dp))

        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp).seatedCard().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            PickerField(
                label = stringResource(Res.string.per_app_title),
                options = listOf(
                    PerAppMode.Off to stringResource(Res.string.per_app_mode_off),
                    PerAppMode.Include to stringResource(Res.string.per_app_mode_include),
                    PerAppMode.Exclude to stringResource(Res.string.per_app_mode_exclude),
                ),
                selected = mode,
                onSelect = { selected ->
                    onUpdate {
                        it.copy(
                            perAppProxyEnabled = selected != PerAppMode.Off,
                            perAppBypassMode = selected == PerAppMode.Exclude,
                        )
                    }
                },
            )
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(stringResource(Res.string.per_app_search)) },
                singleLine = true,
                shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
                modifier = Modifier.fillMaxWidth().height(40.dp).seated(),
            colors = com.carbonvpn.app.ui.components.seatedTextFieldColors())
            val fa = androidx.compose.ui.text.intl.Locale.current.language == "fa"
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(Res.string.per_app_bypass_iran), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f), maxLines = 1)
                Switch(
                    checked = settings.bypassIranApps,
                    enabled = settings.perAppProxyEnabled,
                    onCheckedChange = { enabled -> onUpdate { it.copy(bypassIranApps = enabled) } },
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(Res.string.per_app_show_system), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f), maxLines = 1)
                Switch(checked = showSystem, onCheckedChange = { showSystem = it })
            }
            Text(
                stringResource(Res.string.per_app_selected, settings.perAppPackages.size),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                androidx.compose.material3.OutlinedButton(onClick = { setSelection(settings.perAppPackages + visible.map { it.packageName }) }, enabled = settings.perAppProxyEnabled && visible.isNotEmpty(), modifier = Modifier.weight(1f).height(40.dp)) { Text(stringResource(Res.string.per_app_select_all), maxLines = 1) }
                androidx.compose.material3.OutlinedButton(onClick = { setSelection(settings.perAppPackages - visible.map { it.packageName }.toSet()) }, enabled = settings.perAppProxyEnabled && settings.perAppPackages.isNotEmpty(), modifier = Modifier.weight(1f).height(40.dp)) { Text(stringResource(Res.string.per_app_select_none), maxLines = 1) }
                androidx.compose.material3.OutlinedButton(onClick = { val shown = visible.map { it.packageName }.toSet(); setSelection((settings.perAppPackages - shown) + shown.filterNot { it in settings.perAppPackages }) }, enabled = settings.perAppProxyEnabled && visible.isNotEmpty(), modifier = Modifier.weight(1f).height(40.dp)) { Text(stringResource(Res.string.per_app_invert), maxLines = 1) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                androidx.compose.material3.OutlinedButton(onClick = {
                    val parsed = platform.readClipboard().orEmpty().split('\n', ',').map { it.trim() }.filter { it.isNotEmpty() && (platform.isComputer || it.none(Char::isWhitespace)) }
                    if (parsed.isEmpty()) platform.toast(importFailMsg) else { setSelection(parsed.toSet()); imported = parsed.size }
                }, enabled = settings.perAppProxyEnabled, modifier = Modifier.weight(1f).height(40.dp)) { Text(stringResource(Res.string.per_app_import), maxLines = 1) }
                androidx.compose.material3.OutlinedButton(onClick = { platform.copyToClipboard(settings.perAppPackages.sorted().joinToString("\n")); platform.toast(exportOkMsg) }, enabled = settings.perAppPackages.isNotEmpty(), modifier = Modifier.weight(1f).height(40.dp)) { Text(stringResource(Res.string.per_app_export), maxLines = 1) }
                if (platform.isComputer) {
                    androidx.compose.material3.OutlinedButton(onClick = { scope.launch { val picked = platform.pickProgram() ?: return@launch; onUpdate { it.copy(perAppPackages = it.perAppPackages + picked) } } }, enabled = settings.perAppProxyEnabled, modifier = Modifier.weight(1f).height(40.dp)) { Text(stringResource(Res.string.per_app_add_program), maxLines = 1) }
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        val faBottom = androidx.compose.ui.text.intl.Locale.current.language == "fa"
        if (apps == null) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                ContainedLoadingIndicator()
            }
        } else {
            val listState = androidx.compose.foundation.lazy.rememberLazyListState()
            val railScope = rememberCoroutineScope()
            Box(Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().padding(start = 20.dp, end = 38.dp),
                contentPadding = PaddingValues(top = 6.dp, bottom = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(visible, key = { it.packageName }) { app ->
                    Box(Modifier.animateItem()) {
                    val checked = app.packageName in settings.perAppPackages
                    AppRow(
                        app = app,
                        checked = checked,
                        enabled = settings.perAppProxyEnabled,
                        onToggle = {
                            onUpdate { current ->
                                val next = current.perAppPackages.toMutableSet()
                                if (checked) next.remove(app.packageName)
                                else next.add(app.packageName)
                                current.copy(perAppPackages = next)
                            }
                        },
                    )
                    }
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
            // Vc61 alphabet rail: tap a letter, list smooth-scrolls there.
            val letters = remember(visible) {
                visible.mapNotNull { it.label.firstOrNull()?.uppercaseChar() }
                    .filter { it in 'A'..'Z' }.distinct().sorted()
            }
            Column(
                Modifier.align(Alignment.CenterEnd).padding(end = 4.dp)
                    .seated(shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp))
                    .padding(vertical = 6.dp, horizontal = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                letters.forEach { letter ->
                    Text(
                        letter.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = androidx.compose.ui.graphics.Color(0xFF0A84FF),
                        modifier = Modifier.clickable {
                            val index = visible.indexOfFirst {
                                it.label.firstOrNull()?.uppercaseChar() == letter
                            }
                            if (index >= 0) railScope.launch { listState.animateScrollToItem(index) }
                        }.padding(horizontal = 4.dp, vertical = 1.dp),
                    )
                }
            }
            }
        }
        // Vc61 sticky bottom apply bar, seated shadow/border unclipped.
        Column(
            Modifier.fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 12.dp)
                .seatedCard().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(stringResource(Res.string.per_app_reconnect_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            androidx.compose.material3.Button(onClick = onReconnect, modifier = Modifier.fillMaxWidth().height(46.dp), colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = androidx.compose.ui.graphics.Color(0xFF0A84FF), contentColor = androidx.compose.ui.graphics.Color.White)) {
                Text((if (faBottom) "اعمال و اتصال دوباره" else "Apply & reconnect") + " · " + settings.perAppPackages.size)
            }
        }
    }
}

internal enum class PerAppMode { Off, Include, Exclude }

@Composable
private fun AppRow(
    app: InstalledApp,
    checked: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit,
) {
    // Single seated card: opaque white/dark, one border, one shadow —
    // no gray inner frame / double card.
    Box(
        Modifier.fillMaxWidth().padding(vertical = 4.dp)
            .seated(
                fill = if (checked) androidx.compose.ui.graphics.Color(0xFFEAF4FF) else null,
            ),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(enabled = enabled, onClick = onToggle)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val platform = LocalPlatform.current
            val icon by produceState<ByteArray?>(app.iconPng, app.packageName) {
                if (value == null) value = withContext(Dispatchers.IO) { platform.appIcon(app.packageName) }
            }
            AppIcon(iconPng = icon, label = app.label)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    app.label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    app.packageName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Checkbox(
                checked = checked, onCheckedChange = { onToggle() }, enabled = enabled,
                colors = androidx.compose.material3.CheckboxDefaults.colors(
                    checkedColor = androidx.compose.ui.graphics.Color(0xFF0A84FF),
                    checkmarkColor = androidx.compose.ui.graphics.Color.White,
                ),
            )
        }
    }
}

@Composable
private fun AppIcon(iconPng: ByteArray?, label: String) {
    if (iconPng != null) {
        val platformContext = LocalPlatformContext.current
        AsyncImage(
            model = remember(iconPng) {
                ImageRequest.Builder(platformContext).data(iconPng).build()
            },
            contentDescription = null,
            modifier = Modifier.size(34.dp).clip(RoundedCornerShape(9.dp)),
        )
    } else {
        Surface(
            shape = RoundedCornerShape(9.dp),
            color = if (MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color(0xFF182131) else androidx.compose.ui.graphics.Color.White,
            modifier = Modifier.size(34.dp),
        shadowElevation = 7.dp, border = androidx.compose.foundation.BorderStroke(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f))) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    label.firstOrNull()?.uppercase() ?: "?",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                )
            }
        }
    }
}

