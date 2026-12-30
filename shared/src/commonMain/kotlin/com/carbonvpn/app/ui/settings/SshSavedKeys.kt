package com.carbonvpn.app.ui.settings

import androidx.compose.ui.unit.dp

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.carbonvpn.app.core.SshHostKeys
import com.carbonvpn.app.shared.resources.Res
import com.carbonvpn.app.shared.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SshSavedKeys() {
    val keys by SshHostKeys.trusted.collectAsState()
    var asking by remember { mutableStateOf(false) }
    SettingsGroup {
        SettingsActionRow(
            title = stringResource(Res.string.ssh_saved_keys),
            summary = if (keys.isEmpty()) {
                stringResource(Res.string.ssh_saved_keys_none)
            } else {
                stringResource(Res.string.ssh_saved_keys_count, keys.size)
            },
            enabled = keys.isNotEmpty(),
            onClick = { asking = true },
        )
    }
    if (asking) {
        AlertDialog(
            onDismissRequest = { asking = false },
            title = { Text(stringResource(Res.string.ssh_saved_keys_forget_title)) },
            text = { Text(stringResource(Res.string.ssh_saved_keys_forget_body)) },
            confirmButton = {
                TextButton(onClick = {
                    SshHostKeys.forgetAll()
                    asking = false
                }) { Text(stringResource(Res.string.ssh_server_key_forget)) }
            },
            dismissButton = {
                TextButton(onClick = { asking = false }) { Text(stringResource(Res.string.action_cancel)) }
            },
        containerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color(0xFF182131) else androidx.compose.ui.graphics.Color.White, tonalElevation = 7.dp)
    }
}
