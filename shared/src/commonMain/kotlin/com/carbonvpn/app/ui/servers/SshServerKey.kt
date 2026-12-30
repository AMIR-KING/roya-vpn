package com.carbonvpn.app.ui.servers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.carbonvpn.app.core.SshHostKeys
import com.carbonvpn.app.shared.resources.Res
import com.carbonvpn.app.shared.resources.*
import com.carbonvpn.app.ui.format.ltrIsolate
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SshServerKey(place: String, pin: String, onPinChange: (String) -> Unit) {
    val trusted by SshHostKeys.trusted.collectAsState()
    val refused by SshHostKeys.refused.collectAsState()
    val valid = SshHostKeys.isFingerprint(pin)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = pin,
            onValueChange = onPinChange,
            placeholder = { Text("SHA256:…") },
            supportingText = {
                Text(stringResource(if (valid) Res.string.ssh_server_key_hint else Res.string.ssh_server_key_invalid))
            },
            isError = !valid,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp), colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(focusedContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, unfocusedContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, disabledContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, focusedBorderColor = androidx.compose.ui.graphics.Color(0xFF0A84FF), unfocusedBorderColor = androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f)))
        if (pin.isBlank()) {
            trusted[place]?.takeIf { it.isNotEmpty() }?.let { keys ->
                KeyNote(
                    title = stringResource(Res.string.ssh_server_key_saved),
                    fingerprints = keys.map { it.fingerprint },
                    action = stringResource(Res.string.ssh_server_key_forget),
                    onAction = { SshHostKeys.forget(place) },
                )
            }
            refused[place]?.let { key ->
                KeyNote(
                    title = stringResource(Res.string.ssh_server_key_new),
                    fingerprints = listOf(key.fingerprint),
                    action = stringResource(Res.string.ssh_server_key_trust),
                    onAction = { SshHostKeys.trust(place, key) },
                )
            }
        }
    }
}

@Composable
private fun KeyNote(title: String, fingerprints: List<String>, action: String, onAction: () -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge)
            fingerprints.forEach { fingerprint ->
                Text(
                    ltrIsolate(fingerprint),
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        TextButton(onClick = onAction) { Text(action) }
    }
}
