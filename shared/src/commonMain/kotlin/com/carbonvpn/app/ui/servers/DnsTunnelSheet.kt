@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.carbonvpn.app.ui.servers

import org.jetbrains.compose.resources.painterResource

import com.carbonvpn.app.ui.components.SeatedIconButton

import com.carbonvpn.app.ui.components.seated

import org.jetbrains.compose.resources.StringResource

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import com.carbonvpn.app.ui.theme.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.carbonvpn.app.shared.resources.Res
import com.carbonvpn.app.shared.resources.*
import com.carbonvpn.app.data.config.ConfigRepository
import com.carbonvpn.app.domain.config.DnsTunnelProfile
import com.carbonvpn.app.domain.config.VpnProfile
import com.carbonvpn.app.domain.config.DohPresets
import com.carbonvpn.app.ui.components.PickerField
import com.carbonvpn.app.ui.platform.draggableHorizontalScroll
import com.carbonvpn.app.ui.platform.appVerticalScroll

@Composable
fun DnsTunnelSheet(
    initial: DnsTunnelProfile? = null,
    initialName: String = "",
    repository: ConfigRepository? = null,
    onDismiss: () -> Unit,
    onSave: (name: String, DnsTunnelProfile) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var engine by remember { mutableStateOf(initial?.engine ?: DnsTunnelProfile.ENGINE_DNSTT) }
    var domain by remember { mutableStateOf(initial?.domain ?: "") }
    var publicKey by remember { mutableStateOf(initial?.publicKey ?: "") }
    var transport by remember { mutableStateOf(initial?.dnsTransport ?: DnsTunnelProfile.TRANSPORT_UDP) }
    var resolvers by remember { mutableStateOf(initial?.resolvers ?: "") }
    var dohUrl by remember { mutableStateOf(initial?.dohUrl ?: "") }
    var resolverMode by remember { mutableStateOf(initial?.resolverMode ?: DnsTunnelProfile.MODE_FANOUT) }
    var spread by remember { mutableStateOf(initial?.rrSpreadCount ?: 3) }
    var authoritative by remember { mutableStateOf(initial?.authoritative ?: false) }
    var autoTune by remember { mutableStateOf(initial?.autoTune ?: false) }
    var payloadSize by remember { mutableStateOf(initial?.dnsPayloadSize ?: 0) }
    var recordType by remember { mutableStateOf(initial?.recordType ?: "txt") }
    var qnameLen by remember { mutableStateOf(initial?.maxQnameLen ?: 101) }
    var rps by remember { mutableStateOf(initial?.rps?.takeIf { it > 0 }?.toString() ?: "") }
    var idleTimeout by remember { mutableStateOf(initial?.idleTimeout?.takeIf { it > 0 }?.toString() ?: "") }
    var keepalive by remember { mutableStateOf(initial?.keepalive?.takeIf { it > 0 }?.toString() ?: "") }
    var udpTimeout by remember { mutableStateOf(initial?.udpTimeout?.takeIf { it > 0 }?.toString() ?: "") }
    var maxLabels by remember { mutableStateOf(initial?.maxNumLabels?.takeIf { it > 0 }?.toString() ?: "") }
    var clientIdSize by remember { mutableStateOf(initial?.clientIdSize?.takeIf { it > 0 }?.toString() ?: "") }
    var socksUser by remember { mutableStateOf(initial?.socksUser ?: "") }
    var socksPass by remember { mutableStateOf(initial?.socksPass ?: "") }
    var advancedOpen by remember { mutableStateOf(false) }

    var sshEnabled by remember { mutableStateOf(initial?.sshEnabled ?: false) }
    var sshHost by remember { mutableStateOf(initial?.sshHost ?: "") }
    var sshPort by remember { mutableStateOf((initial?.sshPort ?: 22).toString()) }
    var sshUser by remember { mutableStateOf(initial?.sshUsername ?: "") }
    var sshAuth by remember { mutableStateOf(initial?.sshAuthType ?: DnsTunnelProfile.AUTH_PASSWORD) }
    var sshPass by remember { mutableStateOf(initial?.sshPassword ?: "") }
    var sshKey by remember { mutableStateOf(initial?.sshPrivateKey ?: "") }
    var sshKeyPass by remember { mutableStateOf(initial?.sshKeyPassphrase ?: "") }
    var sshServerKey by remember { mutableStateOf(initial?.sshHostKey ?: "") }
    var forwardDns by remember { mutableStateOf(initial?.forwardDnsThroughSsh ?: false) }

    fun current(): DnsTunnelProfile = DnsTunnelProfile(
        engine = engine,
        domain = domain.trim(),
        publicKey = publicKey.trim(),
        dnsTransport = transport,
        resolvers = resolvers.split('\n', ',')
            .map { it.trim() }.filter { it.isNotEmpty() }.joinToString(","),
        dohUrl = dohUrl.trim(),
        resolverMode = resolverMode,
        rrSpreadCount = spread,
        authoritative = authoritative,
        autoTune = autoTune,
        dnsPayloadSize = payloadSize,
        recordType = recordType,
        maxQnameLen = qnameLen,
        rps = rps.toDoubleOrNull() ?: 0.0,
        idleTimeout = idleTimeout.toIntOrNull() ?: 0,
        keepalive = keepalive.toIntOrNull() ?: 0,
        udpTimeout = udpTimeout.toIntOrNull() ?: 0,
        maxNumLabels = maxLabels.toIntOrNull() ?: 0,
        clientIdSize = clientIdSize.toIntOrNull() ?: 0,
        socksUser = socksUser.trim(),
        socksPass = socksPass,
        sshEnabled = sshEnabled,
        sshHost = sshHost.trim(),
        sshPort = sshPort.toIntOrNull() ?: 22,
        sshUsername = sshUser.trim(),
        sshAuthType = sshAuth,
        sshPassword = sshPass,
        sshPrivateKey = sshKey.trim(),
        sshKeyPassphrase = sshKeyPass,
        sshHostKey = com.carbonvpn.app.core.SshHostKeys.pinsOf(sshServerKey).joinToString(","),
        forwardDnsThroughSsh = forwardDns,
    )

    val isVaydns = engine == DnsTunnelProfile.ENGINE_VAYDNS
    val isDoh = transport == DnsTunnelProfile.TRANSPORT_DOH
    val multiResolver = resolvers.contains(",") || resolvers.contains("\n")

    val fa = androidx.compose.ui.text.intl.Locale.current.language == "fa"
    EngineGuidePage(
        title = stringResource(Res.string.dns_tunnel_add_title),
        subtitle = if (fa) "وقتی فقط DNS باز است" else "When only DNS gets out",
        whyBody = if (fa) "تونل DNS ترافیک را داخل پرس‌وجوهای DNS پنهان می‌کند؛ کند است ولی وقتی فقط DNS باز است، سمج‌ترین راه است." else "A DNS tunnel hides traffic inside DNS queries; slow, but the most stubborn route when only DNS gets out.",
        account = EngineAccountSection(
            title = if (fa) "اکانت و کانفیگ تونل DNS شما" else "Your DNS tunnel account and config",
            body = if (fa) "دامنه و کلید عمومی سرور خودتان را در فرم پایین بنویسید." else "Write your own server domain and public key in the form below.",
        ),
        steps = listOf(
            com.carbonvpn.app.ui.carbon.GuideStep(if (fa) "دامنه و کلید سرور را بنویسید" else "Write the server domain and key", if (fa) "دامنه تونل و کلید عمومی سرور خودتان را وارد کنید." else "Enter your tunnel domain and your server public key."),
            com.carbonvpn.app.ui.carbon.GuideStep(if (fa) "ریزالورها را انتخاب کنید" else "Pick the resolvers", if (fa) "ریزالورهای DNS را بگذارید یا اسکن کنید تا سریع‌ترین‌ها پیدا شوند." else "Set the DNS resolvers or scan to find the fastest."),
            com.carbonvpn.app.ui.carbon.GuideStep(if (fa) "ذخیره و وصل شوید" else "Save and connect", if (fa) "ذخیره را بزنید، بعد در خانه وصل کنید." else "Tap Save, then connect from Home."),
        ),
        onDismiss = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            CompactChoice(
                label = stringResource(Res.string.dns_tunnel_engine),
                options = listOf(
                    DnsTunnelProfile.ENGINE_DNSTT to "DNSTT",
                    DnsTunnelProfile.ENGINE_VAYDNS to "VayDNS",
                ),
                selected = engine,
                onSelect = { engine = it },
            )
            Field(name, Res.string.manual_remark) { name = it }
            Field(domain, Res.string.dns_tunnel_domain, placeholder = "t.example.com") { domain = it }
            Field(publicKey, Res.string.dns_tunnel_pubkey) { publicKey = it }

            Label(Res.string.dns_tunnel_transport)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                DnsTunnelProfile.TRANSPORTS.forEachIndexed { i, (value, display) ->
                    SegmentedButton(
                        selected = transport == value,
                        onClick = { transport = value },
                        shape = SegmentedButtonDefaults.itemShape(i, DnsTunnelProfile.TRANSPORTS.size),
                    colors = androidx.compose.material3.SegmentedButtonDefaults.colors(activeContainerColor = androidx.compose.ui.graphics.Color(0xFF0A84FF), activeContentColor = androidx.compose.ui.graphics.Color.White, inactiveContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color(0xFF182131) else androidx.compose.ui.graphics.Color.White), border = androidx.compose.foundation.BorderStroke(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f))) { Text(display) }
                }
            }

            if (isDoh) {
                PickerField(
                    label = stringResource(Res.string.dns_tunnel_doh_server),
                    options = DohPresets.SERVERS.map { it.url to it.name },
                    selected = DohPresets.SERVERS.firstOrNull { it.url == dohUrl }?.url ?: "",
                    onSelect = { dohUrl = it },
                )
                Field(dohUrl, Res.string.dns_tunnel_doh_url, placeholder = "https://dns.google/dns-query") { dohUrl = it }
            } else {
                Field(
                    resolvers, Res.string.dns_tunnel_resolver,
                    placeholder = "8.8.8.8, 1.1.1.1", minLines = 2,
                ) { resolvers = it }
                ResolverScanTools(
                    repository = repository,
                    domain = domain,
                    recordType = if (isVaydns) recordType.uppercase() else "TXT",
                    current = resolvers,
                    profile = {
                        current().takeIf { it.domain.isNotBlank() }
                            ?.let { VpnProfile.fromDnsTunnel(it, id = "scan-preview", addedAt = 0L, name = name.trim()) }
                    },
                    onResolvers = { resolvers = it },
                )

                if (multiResolver) {
                    Label(Res.string.dns_tunnel_resolver_mode)
                    CompactChoice(
                        label = null,
                        options = DnsTunnelProfile.RESOLVER_MODES,
                        selected = resolverMode,
                        onSelect = { resolverMode = it },
                    )
                    if (resolverMode == DnsTunnelProfile.MODE_ROUND_ROBIN) {
                        Stepper(
                            labelRes = Res.string.dns_tunnel_spread,
                            value = spread, min = 1, max = 5,
                            onChange = { spread = it },
                        )
                    }
                }
            }

            if (!isVaydns) {
                SwitchRow(Res.string.dns_tunnel_authoritative, authoritative) { authoritative = it }
                if (authoritative) Warn(Res.string.dns_tunnel_authoritative_warn)
            }

            if (isVaydns) {
                Label(Res.string.dns_tunnel_record_type)
                CompactChoice(
                    label = null,
                    options = DnsTunnelProfile.RECORD_TYPES.map { it to it.uppercase() },
                    selected = recordType,
                    perRow = 5,
                    onSelect = { recordType = it },
                )
                run {
                    Label(Res.string.dns_tunnel_query_len, suffix = "$qnameLen")
                    @Suppress("DEPRECATION")
                    val qnameState = androidx.compose.runtime.remember { androidx.compose.material3.SliderState(qnameLen.toFloat(), 0, 60f..253f) }
                    Slider(
                        state = qnameState,
                        onValueChange = { qnameLen = it.toInt() },
                        thumb = { androidx.compose.foundation.layout.Box(Modifier.size(20.dp).clip(com.carbonvpn.app.ui.theme.CircleShape).background(MaterialTheme.colorScheme.primary)) },
                    )
                    Field(rps, Res.string.dns_tunnel_rps, placeholder = "0", numeric = true) { rps = it }
                }

                Surface(
                    onClick = { advancedOpen = !advancedOpen },
                    color = if (MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color(0xFF182131) else androidx.compose.ui.graphics.Color.White,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                shadowElevation = 7.dp, border = androidx.compose.foundation.BorderStroke(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f))) {
                    Row(
                        Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            stringResource(Res.string.dns_tunnel_advanced),
                            modifier = Modifier.weight(1f),
                            fontWeight = FontWeight.Medium,
                        )
                        Icon(
                            painter = org.jetbrains.compose.resources.painterResource(
                                if (advancedOpen) Res.drawable.ic_keyboard_arrow_down else Res.drawable.ic_chevron_right,
                            ),
                            contentDescription = null,
                        )
                    }
                }
                AnimatedVisibility(advancedOpen) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Field(idleTimeout, Res.string.dns_tunnel_idle, placeholder = "10", numeric = true) { idleTimeout = it }
                        Field(keepalive, Res.string.dns_tunnel_keepalive, placeholder = "2", numeric = true) { keepalive = it }
                        Field(udpTimeout, Res.string.dns_tunnel_udp_timeout, placeholder = "500", numeric = true) { udpTimeout = it }
                        Field(maxLabels, Res.string.dns_tunnel_max_labels, placeholder = "0", numeric = true) { maxLabels = it }
                        Field(clientIdSize, Res.string.dns_tunnel_client_id, placeholder = "2", numeric = true) { clientIdSize = it }
                    }
                }
            } else {
                Label(Res.string.dns_tunnel_query_size, suffix = if (payloadSize == 0) "full" else "$payloadSize")
                CompactChoice(
                    label = null,
                    options = DnsTunnelProfile.PAYLOAD_PRESETS.map { it to if (it == 0) "Full" else "$it" },
                    selected = payloadSize,
                    onSelect = { payloadSize = it },
                )
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Field(socksUser, Res.string.dns_tunnel_socks_user, modifier = Modifier.weight(1f)) { socksUser = it }
                Field(socksPass, Res.string.dns_tunnel_socks_pass, modifier = Modifier.weight(1f)) { socksPass = it }
            }

            SwitchRow(Res.string.dns_ssh_enable, sshEnabled) { sshEnabled = it }
            AnimatedVisibility(sshEnabled) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Field(sshHost, Res.string.ssh_host, placeholder = "example.com", modifier = Modifier.weight(1f)) { sshHost = it }
                        Field(sshPort, Res.string.ssh_port, numeric = true, modifier = Modifier.weight(0.42f)) { sshPort = it }
                    }
                    Field(sshUser, Res.string.ssh_username) { sshUser = it }
                    CompactChoice(
                        label = stringResource(Res.string.ssh_auth),
                        options = listOf(
                            DnsTunnelProfile.AUTH_PASSWORD to stringResource(Res.string.ssh_auth_password),
                            DnsTunnelProfile.AUTH_KEY to stringResource(Res.string.ssh_auth_key),
                        ),
                        selected = sshAuth,
                        onSelect = { sshAuth = it },
                    )
                    if (sshAuth == DnsTunnelProfile.AUTH_KEY) {
                        Field(sshKey, Res.string.ssh_private_key, minLines = 3) { sshKey = it }
                        Field(sshKeyPass, Res.string.ssh_passphrase) { sshKeyPass = it }
                    } else {
                        Field(sshPass, Res.string.manual_password) { sshPass = it }
                    }
                    SshServerKey(
                        com.carbonvpn.app.core.SshHostKeys.placeOf(sshHost, sshPort.toIntOrNull() ?: 22, through = domain),
                        sshServerKey,
                    ) { sshServerKey = it }
                    SwitchRow(Res.string.dns_ssh_forward, forwardDns) { forwardDns = it }
                }
            }

            Button(
                enabled = domain.isNotBlank() && publicKey.isNotBlank() &&
                    (!sshEnabled || com.carbonvpn.app.core.SshHostKeys.isFingerprint(sshServerKey)),
                onClick = {
                    onSave(
                        name.trim(),
                        current(),
                    )
                },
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
    modifier: Modifier = Modifier.fillMaxWidth(),
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(if (numeric) it.filter { c -> c.isDigit() || c == '.' } else it) },
        label = { Text(stringResource(labelRes)) },
        placeholder = placeholder?.let { { Text(it) } },
        singleLine = minLines == 1,
        minLines = minLines,
        maxLines = if (minLines == 1) 1 else 5,
        modifier = modifier.seated(),
    shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp), colors = com.carbonvpn.app.ui.components.seatedTextFieldColors())
}

@Composable
private fun Label(res: StringResource, suffix: String? = null) {
    Text(
        text = stringResource(res) + (suffix?.let { "  ·  $it" } ?: ""),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun SwitchRow(labelRes: StringResource, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(labelRes), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun Warn(res: StringResource) {
    Text(
        stringResource(res),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
    )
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
