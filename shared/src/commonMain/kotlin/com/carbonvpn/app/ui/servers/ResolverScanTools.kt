@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.carbonvpn.app.ui.servers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.carbonvpn.app.data.config.ConfigRepository
import com.carbonvpn.app.domain.config.VpnProfile
import com.carbonvpn.app.shared.resources.Res
import com.carbonvpn.app.shared.resources.*
import com.carbonvpn.app.ui.platform.LocalPlatform
import com.carbonvpn.app.ui.settings.DnsScannerPage
import com.carbonvpn.app.ui.settings.ScanPick
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ResolverScanTools(
    repository: ConfigRepository?,
    domain: String,
    recordType: String,
    current: String,
    profile: () -> VpnProfile?,
    onResolvers: (String) -> Unit,
) {
    val platform = LocalPlatform.current
    val scope = rememberCoroutineScope()
    var scanning by remember { mutableStateOf(false) }
    val canScan = platform.dnsScanner != null
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (canScan) {
            FilledTonalButton(
                onClick = { scanning = true },
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            elevation = androidx.compose.material3.ButtonDefaults.buttonElevation(defaultElevation = 7.dp), border = androidx.compose.foundation.BorderStroke(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f)), colors = androidx.compose.material3.ButtonDefaults.filledTonalButtonColors(containerColor = androidx.compose.ui.graphics.Color(0xFF0A84FF), contentColor = androidx.compose.ui.graphics.Color.White)) {
                Icon(painterResource(Res.drawable.ic_fill_radar), contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(Res.string.dnsscan_find), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        OutlinedButton(
            onClick = {
                scope.launch {
                    val local = withContext(Dispatchers.Default) { platform.systemDnsServers() }
                    if (local.isEmpty()) {
                        platform.toast(getString(Res.string.dnsscan_local_none))
                    } else {
                        val have = current.split('\n', ',').map { it.trim() }.filter { it.isNotEmpty() }
                        onResolvers((have + local).distinct().joinToString("\n"))
                        platform.toast(getString(Res.string.dnsscan_local_added, local.size))
                    }
                }
            },
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        elevation = androidx.compose.material3.ButtonDefaults.buttonElevation(defaultElevation = 7.dp), border = androidx.compose.foundation.BorderStroke(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f)), colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(containerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color(0xFF182131) else androidx.compose.ui.graphics.Color.White)) {
            Icon(painterResource(Res.drawable.ic_fill_router), contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(Res.string.dnsscan_local), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
    if (scanning) {
        val state = androidx.compose.material3.rememberBottomSheetState(androidx.compose.material3.SheetValue.Expanded, setOf(androidx.compose.material3.SheetValue.Hidden, androidx.compose.material3.SheetValue.Expanded))
        ModalBottomSheet(onDismissRequest = { scanning = false }, sheetState = state, containerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color(0xFF182131) else androidx.compose.ui.graphics.Color.White, tonalElevation = 7.dp) {
            DnsScannerPage(
                contentPadding = PaddingValues(bottom = 24.dp),
                modifier = Modifier.fillMaxWidth().fillMaxHeight(0.94f),
                repository = repository,
                pick = ScanPick(
                    domain = domain.trim(),
                    recordType = recordType,
                    profile = profile(),
                    onApply = { list ->
                        if (list.isNotEmpty()) onResolvers(list.joinToString("\n"))
                        scanning = false
                    },
                ),
            )
        }
    }
}
