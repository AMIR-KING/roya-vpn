@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.carbonvpn.app.ui.servers

import org.jetbrains.compose.resources.painterResource

import com.carbonvpn.app.ui.components.SeatedIconButton

import com.carbonvpn.app.ui.components.seated

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import com.carbonvpn.app.ui.theme.RoundedCornerShape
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
            body = if (fa) "دامنه‌ها و کلید سرور خودتان را در فرم پایین بنویسید." else "Write your own server domains and key in the form below.",
        ),
        steps = listOf(
            com.carbonvpn.app.ui.carbon.GuideStep(if (fa) "دامنه‌ها و کلید را بنویسید" else "Write the domains and key", if (fa) "دامنه‌های تونل و کلید رمزنگاری سرور خودتان را وارد کنید." else "Enter your tunnel domains and your server encryption key."),
            com.carbonvpn.app.ui.carbon.GuideStep(if (fa) "ریزالورها را انتخاب کنید" else "Pick the resolvers", if (fa) "ریزالورهای DNS را بگذارید یا اسکن کنید." else "Set the DNS resolvers or scan for them."),
            com.carbonvpn.app.ui.carbon.GuideStep(if (fa) "ذخیره و وصل شوید" else "Save and connect", if (fa) "ذخیره را بزنید، بعد در خانه وصل کنید." else "Tap Save, then connect from Home."),
        ),
        onDismiss = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Field(name, Res.string.manual_remark) { name = it }
            Field(domains, Res.string.master_dns_domains, placeholder = "v.example.com") { domains = it }
            Field(key, Res.string.master_dns_key) { key = it }
            CompactChoice(
                label = stringResource(Res.string.master_dns_method),
                perRow = 3,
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
            TextButton(
                onClick = { advancedOpen = !advancedOpen },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text(stringResource(Res.string.master_dns_advanced), modifier = Modifier.weight(1f))
                Text(if (advancedOpen) "⌃" else "⌄")
            }
            AnimatedVisibility(advancedOpen) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                    CompactChoice(
                        label = stringResource(Res.string.master_dns_compression),
                        options = listOf(0 to "Off", 1 to "ZSTD", 2 to "LZ4", 3 to "ZLIB"),
                        selected = compression,
                        onSelect = { compression = it },
                    )
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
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
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp).height(54.dp),
            elevation = androidx.compose.material3.ButtonDefaults.buttonElevation(defaultElevation = 7.dp), border = androidx.compose.foundation.BorderStroke(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f)), colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = androidx.compose.ui.graphics.Color(0xFF0A84FF), contentColor = androidx.compose.ui.graphics.Color.White, disabledContainerColor = androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.45f), disabledContentColor = androidx.compose.ui.graphics.Color.White)) {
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
        label = { Text(stringResource(labelRes)) },
        placeholder = placeholder?.let { { Text(it) } },
        singleLine = minLines == 1,
        minLines = minLines,
        maxLines = if (minLines == 1) 1 else 5,
        isError = error != null,
        supportingText = (error ?: supporting)?.let { { Text(it) } },
        modifier = Modifier.fillMaxWidth().seated(),
    shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp), colors = com.carbonvpn.app.ui.components.seatedTextFieldColors())
}

@Composable
private fun Stepper(labelRes: StringResource, value: Int, min: Int, max: Int, onChange: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(labelRes), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        SeatedIconButton(
            painter = painterResource(Res.drawable.ic_remove),
            label = null,
            onClick = { if (value > min) onChange(value - 1) },
            size = 48.dp,
            iconSize = 16.dp,
            enabled = value > min,
        )
        Text("$value", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        SeatedIconButton(
            icon = com.carbonvpn.app.ui.glass.GlassIcons.Plus,
            label = null,
            onClick = { if (value < max) onChange(value + 1) },
            size = 48.dp,
            iconSize = 16.dp,
            enabled = value < max,
        )
    }
}

/** vc161: equal Roya capsules replacing the tall expandable picker for short
 * option sets; full centered labels wrap, never ellipsize, touch >= 52dp. */
@Composable
private fun <T> CompactChoice(
    label: String?,
    options: List<Pair<T, String>>,
    selected: T,
    perRow: Int = options.size,
    onSelect: (T) -> Unit,
) {
    val dark = com.carbonvpn.app.ui.theme.LocalAppDarkTheme.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (label != null) Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        options.chunked(perRow.coerceAtLeast(1)).forEach { rowOptions ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowOptions.forEach { (value, text) ->
                    val on = value == selected
                    androidx.compose.material3.Button(
                        onClick = { onSelect(value) },
                        modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                        shape = RoundedCornerShape(28.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = if (on) androidx.compose.ui.graphics.Color(0xFF0A84FF)
                                else if (dark) androidx.compose.ui.graphics.Color(0xFF182131) else androidx.compose.ui.graphics.Color.White,
                            contentColor = if (on) androidx.compose.ui.graphics.Color.White
                                else if (dark) androidx.compose.ui.graphics.Color(0xFFF2F5FA) else androidx.compose.ui.graphics.Color(0xFF16181D),
                        ),
                        border = androidx.compose.foundation.BorderStroke(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f)),
                    ) {
                        Text(
                            text, fontWeight = FontWeight.SemiBold,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                repeat(perRow.coerceAtLeast(1) - rowOptions.size) {
                    androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}
