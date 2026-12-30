@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.carbonvpn.app.ui.servers

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import com.carbonvpn.app.shared.resources.Res
import com.carbonvpn.app.shared.resources.*
import com.carbonvpn.app.domain.config.MasterDnsProfile
import com.carbonvpn.app.data.config.ConfigRepository
import com.carbonvpn.app.ui.components.PickerField
import com.carbonvpn.app.ui.platform.appVerticalScroll

@Composable
fun MasterDnsSheet(
    initial: MasterDnsProfile? = null,
    initialName: String = "",
    repository: ConfigRepository? = null,
    onDismiss: () -> Unit,
    onSave: (name: String, MasterDnsProfile) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var domains by remember { mutableStateOf(initial?.domains ?: "") }
    var key by remember { mutableStateOf(initial?.encryptionKey ?: "") }
    var method by remember { mutableStateOf(initial?.encryptionMethod ?: MasterDnsProfile.ENC_XOR) }
    var resolvers by remember { mutableStateOf(initial?.resolvers ?: "") }
    var balancing by remember { mutableStateOf(initial?.balancingStrategy ?: 3) }
    var duplication by remember { mutableStateOf(initial?.packetDuplication ?: 3) }
    var compression by remember { mutableStateOf(initial?.compression ?: 0) }
    var autoDisable by remember { mutableStateOf(initial?.autoDisableDeadResolvers ?: true) }
    var advancedOpen by remember { mutableStateOf(false) }

    val valid = domains.isNotBlank() && key.isNotBlank() &&
        resolvers.split(',', '\n').any { it.trim().isNotEmpty() && !it.trim().startsWith("#") }

    val fa = androidx.compose.ui.text.intl.Locale.current.language == "fa"
    EngineGuidePage(
        title = stringResource(Res.string.master_dns_add_title),
        subtitle = if (fa) "تونل DNS با چند مسیر هم‌زمان" else "A DNS tunnel over several paths at once",
        whyBody = if (fa) "MasterDNS تونل DNS را روی چند مسیر هم‌زمان می‌برد تا هم سریع‌تر شود هم پایدارتر." else "MasterDNS runs the DNS tunnel over several paths at once, for more speed and stability.",
        account = EngineAccountSection(
            title = if (fa) "اکانت و کانفیگ MasterDNS شما" else "Your MasterDNS account and config",
            body = if (fa) "MasterDNS اکانت مرکزی ندارد؛ دامنه‌ها و کلید رمزنگاری را سرور خودتان می‌دهد. همان‌ها را در فرم پایین بنویسید." else "MasterDNS has no central account; the domains and encryption key come from your own server. Write them in the form below.",
        ),
        steps = listOf(
            com.carbonvpn.app.ui.carbon.GuideStep(if (fa) "دامنه‌ها و کلید را بنویسید" else "Write the domains and key", if (fa) "دامنه‌های تونل و کلید رمزنگاری سرور خودتان را وارد کنید." else "Enter your tunnel domains and your server encryption key."),
            com.carbonvpn.app.ui.carbon.GuideStep(if (fa) "ریزالورها را انتخاب کنید" else "Pick the resolvers", if (fa) "ریزالورهای DNS را بگذارید یا اسکن کنید." else "Set the DNS resolvers or scan for them."),
            com.carbonvpn.app.ui.carbon.GuideStep(if (fa) "ذخیره و وصل شوید" else "Save and connect", if (fa) "ذخیره را بزنید، بعد در خانه وصل کنید." else "Tap Save, then connect from Home."),
        ),
        onDismiss = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Field(name, Res.string.manual_remark) { name = it }
            Field(domains, Res.string.master_dns_domains, placeholder = "v.example.com") { domains = it }
            Field(key, Res.string.master_dns_key) { key = it }
            PickerField(
                label = stringResource(Res.string.master_dns_method),
                options = listOf(
                    MasterDnsProfile.ENC_NONE to "None",
                    MasterDnsProfile.ENC_XOR to "XOR",
                    MasterDnsProfile.ENC_CHACHA20 to "ChaCha20",
                    MasterDnsProfile.ENC_AES128 to "AES-128-GCM",
                    MasterDnsProfile.ENC_AES192 to "AES-192-GCM",
                    MasterDnsProfile.ENC_AES256 to "AES-256-GCM",
                ),
                selected = method,
                onSelect = { method = it },
            )

            val badResolvers = MasterDnsProfile.invalidResolvers(resolvers)
            val allBad = badResolvers.isNotEmpty() &&
                badResolvers.size == MasterDnsProfile.splitResolvers(resolvers).size
            Field(
                resolvers,
                Res.string.master_dns_resolvers,
                placeholder = "8.8.8.8\n1.1.1.1:53",
                minLines = 2,
                error = if (allBad) stringResource(Res.string.master_dns_resolvers_invalid) else null,
                supporting = if (badResolvers.isNotEmpty() && !allBad) {
                    stringResource(Res.string.master_dns_resolvers_skipped, badResolvers.joinToString(", "))
                } else null,
            ) { resolvers = it }
            ResolverScanTools(
                repository = repository,
                domain = domains.split(',', '\n').map { it.trim() }.firstOrNull { it.isNotEmpty() }.orEmpty(),
                recordType = "TXT",
                current = resolvers,
                profile = { null },
                onResolvers = { resolvers = it },
            )
            TextButton(onClick = { advancedOpen = !advancedOpen }) {
                Text(stringResource(Res.string.master_dns_advanced))
            }
            AnimatedVisibility(advancedOpen) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    PickerField(
                        label = stringResource(Res.string.master_dns_balancing),
                        options = listOf(
                            1 to "Random", 2 to "Round Robin", 3 to "Least Loss",
                            4 to "Lowest Latency", 5 to "Hybrid", 6 to "Loss then Latency",
                            7 to "Least Loss (top random)", 8 to "Least Loss (top round-robin)",
                        ),
                        selected = balancing,
                        onSelect = { balancing = it },
                    )
                    Stepper(Res.string.master_dns_duplication, duplication, min = 1, max = 10) { duplication = it }
                    PickerField(
                        label = stringResource(Res.string.master_dns_compression),
                        options = listOf(0 to "Off", 1 to "ZSTD", 2 to "LZ4", 3 to "ZLIB"),
                        selected = compression,
                        onSelect = { compression = it },
                    )
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(Res.string.master_dns_auto_disable),
                            Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Switch(checked = autoDisable, onCheckedChange = { autoDisable = it })
                    }
                }
            }

            Button(
                onClick = {
                    onSave(
                        name,
                        MasterDnsProfile(
                            domains = domains.trim(),
                            encryptionKey = key,
                            encryptionMethod = method,
                            resolvers = resolvers.trim(),

                            listenPort = initial?.listenPort ?: 18000,
                            balancingStrategy = balancing,
                            packetDuplication = duplication,
                            compression = compression,
                            autoDisableDeadResolvers = autoDisable,
                        ),
                    )
                },
                enabled = valid && !allBad,
                modifier = Modifier.fillMaxWidth(),
            elevation = androidx.compose.material3.ButtonDefaults.buttonElevation(defaultElevation = 7.dp), border = androidx.compose.foundation.BorderStroke(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f)), colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = androidx.compose.ui.graphics.Color(0xFF0A84FF), contentColor = androidx.compose.ui.graphics.Color.White)) {
                Text(stringResource(Res.string.action_save), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun Field(
    value: String,
    labelRes: StringResource,
    placeholder: String? = null,
    minLines: Int = 1,
    numeric: Boolean = false,
    error: String? = null,
    supporting: String? = null,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(if (numeric) it.filter { c -> c.isDigit() } else it) },
        placeholder = { Text(placeholder ?: stringResource(labelRes)) },
        singleLine = minLines == 1,
        minLines = minLines,
        isError = error != null,
        supportingText = (error ?: supporting)?.let { { Text(it) } },
        modifier = Modifier.fillMaxWidth(),
    shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp), colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(focusedContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, unfocusedContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, disabledContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, focusedBorderColor = androidx.compose.ui.graphics.Color(0xFF0A84FF), unfocusedBorderColor = androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f)))
}

@Composable
private fun Stepper(labelRes: StringResource, value: Int, min: Int, max: Int, onChange: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(labelRes), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        androidx.compose.material3.IconButton(
            onClick = { if (value > min) onChange(value - 1) },
            enabled = value > min,
        ) { Text("−", style = MaterialTheme.typography.titleLarge) }
        Text("$value", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        androidx.compose.material3.IconButton(
            onClick = { if (value < max) onChange(value + 1) },
            enabled = value < max,
        ) { Text("+", style = MaterialTheme.typography.titleLarge) }
    }
}
