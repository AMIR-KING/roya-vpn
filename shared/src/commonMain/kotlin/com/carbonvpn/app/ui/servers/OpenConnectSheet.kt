@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.carbonvpn.app.ui.servers

import com.carbonvpn.app.ui.components.seated

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.LaunchedEffect
import org.jetbrains.compose.resources.painterResource
import com.carbonvpn.app.shared.resources.ic_keyboard_arrow_down
import com.carbonvpn.app.shared.resources.ic_chevron_right
import com.carbonvpn.app.shared.resources.openconnect_port
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import com.carbonvpn.app.shared.resources.Res
import com.carbonvpn.app.shared.resources.*
import com.carbonvpn.app.domain.config.OpenConnectProfile
import com.carbonvpn.app.ui.components.PickerField
import kotlinx.coroutines.launch
import com.carbonvpn.app.ui.platform.LocalPlatform
import com.carbonvpn.app.ui.platform.appVerticalScroll

@Composable
fun OpenConnectSheet(
    initial: OpenConnectProfile? = null,
    initialName: String = "",
    onDismiss: () -> Unit,
    onSave: (name: String, OpenConnectProfile) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }

    var server by remember {
        mutableStateOf(OpenConnectProfile.splitPort(initial?.server ?: "").first)
    }
    var port by remember {
        mutableStateOf(OpenConnectProfile.splitPort(initial?.server ?: "").second?.toString() ?: "")
    }
    var protocol by remember { mutableStateOf(initial?.protocol ?: OpenConnectProfile.PROTO_ANYCONNECT) }
    var username by remember { mutableStateOf(initial?.username ?: "") }
    var password by remember { mutableStateOf(initial?.password ?: "") }
    var authgroup by remember { mutableStateOf(initial?.authgroup ?: "") }
    var userAgent by remember { mutableStateOf(initial?.userAgent ?: "") }
    var clientCert by remember { mutableStateOf(initial?.clientCertPem ?: "") }
    var clientKey by remember { mutableStateOf(initial?.clientKeyPem ?: "") }
    var keyPassword by remember { mutableStateOf(initial?.clientKeyPassword ?: "") }
    var caCert by remember { mutableStateOf(initial?.caCertPem ?: "") }
    var certPin by remember { mutableStateOf(initial?.serverCertSha256 ?: "") }
    var tokenMode by remember { mutableStateOf(initial?.tokenMode ?: OpenConnectProfile.TOKEN_NONE) }
    var tokenSecret by remember { mutableStateOf(initial?.tokenSecret ?: "") }
    var disableDtls by remember { mutableStateOf(initial?.disableDtls ?: false) }
    var reportedOs by remember { mutableStateOf(initial?.reportedOs ?: "android") }
    var certP12 by remember { mutableStateOf(initial?.clientCertP12Base64 ?: "") }
    var certP12Name by remember { mutableStateOf("") }
    var p12Error by remember { mutableStateOf<String?>(null) }
    var sni by remember { mutableStateOf(initial?.sni ?: "") }
    var mtu by remember { mutableStateOf(initial?.mtu?.takeIf { it > 0 }?.toString() ?: "") }
    var reconnect by remember {
        mutableStateOf(
            (initial?.reconnectTimeoutSec ?: OpenConnectProfile.DEFAULT_RECONNECT_TIMEOUT).toString(),
        )
    }
    var proxy by remember { mutableStateOf(initial?.proxy ?: "") }
    var disableIpv6 by remember { mutableStateOf(initial?.disableIpv6 ?: false) }
    var advancedOpen by remember { mutableStateOf(false) }

    val platform = LocalPlatform.current
    val scope = rememberCoroutineScope()

    val valid = server.isNotBlank()

    val scrollState = rememberScrollState()
    val fa = androidx.compose.ui.text.intl.Locale.current.language == "fa"
    EngineGuidePage(
        title = stringResource(if (initial == null) Res.string.openconnect_add_title else Res.string.openconnect_edit_title),
        subtitle = if (fa) "سرورهای Cisco AnyConnect و ocserv" else "Cisco AnyConnect and ocserv servers",
        whyBody = if (fa) "OpenConnect به سرورهای سازمانی AnyConnect و ocserv وصل می‌شود؛ همان وی‌پی‌انی که شرکت یا دانشگاه می‌دهد." else "OpenConnect connects to company AnyConnect and ocserv servers; the VPN your company or university gives you.",
        account = EngineAccountSection(
            title = if (fa) "اکانت سرور OpenConnect شما" else "Your OpenConnect server account",
            body = if (fa) "مشخصات سرور و اکانت سازمانی خودتان را در فرم پایین بنویسید." else "Write your company server and account details in the form below.",
        ),
        steps = listOf(
            com.carbonvpn.app.ui.carbon.GuideStep(if (fa) "نشانی سرور را بنویسید" else "Write the server address", if (fa) "نشانی و پورت سرور AnyConnect یا ocserv را وارد کنید." else "Enter the AnyConnect or ocserv server address and port."),
            com.carbonvpn.app.ui.carbon.GuideStep(if (fa) "نام کاربری و رمز اکانت" else "Account username and password", if (fa) "همان اکانتی که سازمان داده را وارد کنید." else "Enter the account your organization gave you."),
            com.carbonvpn.app.ui.carbon.GuideStep(if (fa) "ذخیره و وصل شوید" else "Save and connect", if (fa) "ذخیره را بزنید، بعد در خانه وصل کنید." else "Tap Save, then connect from Home."),
        ),
        onDismiss = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Field(name, Res.string.manual_remark) { name = it }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Field(server, Res.string.openconnect_server, placeholder = "vpn.example.com", modifier = Modifier.weight(1f)) { server = it }
                Field(port, Res.string.openconnect_port, placeholder = "443", numeric = true, modifier = Modifier.weight(0.42f)) {
                    port = it.filter(Char::isDigit).take(5)
                }
            }
            PickerField(
                label = stringResource(Res.string.openconnect_protocol),
                options = OpenConnectProfile.PROTOCOLS,
                selected = protocol,
                onSelect = { protocol = it },
            )
            Field(username, Res.string.openconnect_username) { username = it }
            Field(password, Res.string.openconnect_password, secret = true) { password = it }
            Field(authgroup, Res.string.openconnect_authgroup) { authgroup = it }
            Field(certPin, Res.string.openconnect_cert_pin, placeholder = "sha256:…", minLines = 2) { certPin = it }

            Text(
                stringResource(Res.string.openconnect_scope_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            TextButton(
                onClick = { advancedOpen = !advancedOpen },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text(stringResource(Res.string.openconnect_advanced), modifier = Modifier.weight(1f))
                Spacer(Modifier.width(6.dp))
                Icon(
                    painterResource(
                        if (advancedOpen) Res.drawable.ic_keyboard_arrow_down
                        else Res.drawable.ic_chevron_right,
                    ),
                    contentDescription = null,
                )
            }
            LaunchedEffect(advancedOpen) {
                if (advancedOpen) {
                    kotlinx.coroutines.delay(120)
                    scrollState.animateScrollTo(scrollState.maxValue)
                }
            }
            AnimatedVisibility(advancedOpen) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Field(sni, Res.string.openconnect_sni, placeholder = "vpn.example.com") { sni = it }
                    Field(proxy, Res.string.openconnect_proxy, placeholder = "socks5://127.0.0.1:1080") { proxy = it }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Field(mtu, Res.string.openconnect_mtu, placeholder = "1400", numeric = true, modifier = Modifier.weight(1f)) { mtu = it }
                        Field(reconnect, Res.string.openconnect_reconnect, placeholder = "300", numeric = true, modifier = Modifier.weight(1f)) { reconnect = it }
                    }
                    Field(userAgent, Res.string.openconnect_user_agent,
                        placeholder = OpenConnectProfile.defaultUserAgentFor(protocol)) { userAgent = it }

                    PickerField(
                        label = stringResource(Res.string.openconnect_reported_os),
                        options = OpenConnectProfile.REPORTED_OS_VALUES,
                        selected = reportedOs,
                        onSelect = { reportedOs = it },
                    )

                    val p12NotBundle = stringResource(Res.string.cert_error_not_bundle)
                    CertSourceRow(
                        label = stringResource(Res.string.openconnect_client_cert),
                        value = certP12.takeIf { it.isNotBlank() }
                            ?.let { certP12Name.ifBlank { null } }
                            ?: certP12.takeIf { it.isNotBlank() }
                                ?.let { stringResource(Res.string.openconnect_p12_loaded) },
                        emptyLabel = stringResource(Res.string.openconnect_p12_none),
                        hint = stringResource(Res.string.cert_file_hint),
                        error = p12Error,
                        onImport = {
                            scope.launch {
                                p12Error = null
                                val f = platform.pickFileBytes() ?: return@launch
                                val info = CertImport.inspect?.invoke(f.bytes, f.name)
                                if (info != null && info.kind != CertKind.Pkcs12) {
                                    p12Error = p12NotBundle
                                } else {
                                    certP12 = encodeBase64(f.bytes)
                                    certP12Name = f.name
                                }
                            }
                        },
                        onClear = { certP12 = ""; certP12Name = ""; p12Error = null },
                    )
                    if (certP12.isNotBlank()) {
                        Text(
                            stringResource(Res.string.openconnect_p12_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    CertFileRow(Res.string.openconnect_ca_cert, caCert, platform, scope) { caCert = it }
                    Field(caCert, Res.string.openconnect_ca_cert, minLines = 2) { caCert = it }
                    CertFileRow(Res.string.openconnect_client_cert, clientCert, platform, scope) { clientCert = it }
                    Field(clientCert, Res.string.openconnect_client_cert, minLines = 2) { clientCert = it }
                    CertFileRow(Res.string.openconnect_client_key, clientKey, platform, scope) { clientKey = it }
                    Field(clientKey, Res.string.openconnect_client_key, minLines = 2) { clientKey = it }
                    Field(keyPassword, Res.string.openconnect_key_password, secret = true) { keyPassword = it }
                    PickerField(
                        label = stringResource(Res.string.openconnect_token_mode),
                        options = OpenConnectProfile.TOKEN_MODES,
                        selected = tokenMode,
                        onSelect = { tokenMode = it },
                    )
                    if (tokenMode != OpenConnectProfile.TOKEN_NONE) {
                        Field(tokenSecret, Res.string.openconnect_token_secret, minLines = 2, secret = true) { tokenSecret = it }
                    }
                    SwitchRow(Res.string.openconnect_disable_dtls, disableDtls) { disableDtls = it }
                    SwitchRow(Res.string.openconnect_disable_ipv6, disableIpv6) { disableIpv6 = it }
                }
            }

            Button(
                onClick = {
                    onSave(
                        name.trim(),
                        OpenConnectProfile(
                            server = OpenConnectProfile.withPort(server.trim(), port.toIntOrNull()),
                            protocol = protocol,
                            username = username.trim(),
                            password = password,
                            authgroup = authgroup.trim(),
                            caCertPem = caCert.trim(),
                            serverCertSha256 = certPin.trim(),
                            clientCertPem = clientCert.trim(),
                            clientKeyPem = clientKey.trim(),
                            clientKeyPassword = keyPassword,

                            userAgent = userAgent.trim(),
                            reportedOs = reportedOs.trim().ifBlank { "android" },
                            tokenMode = tokenMode,
                            tokenSecret = tokenSecret.trim(),
                            disableDtls = disableDtls,
                            clientCertP12Base64 = certP12,
                            sni = sni.trim(),
                            mtu = mtu.trim().toIntOrNull()?.coerceAtLeast(0) ?: 0,
                            reconnectTimeoutSec = reconnect.trim().toIntOrNull()?.takeIf { it > 0 }
                                ?: OpenConnectProfile.DEFAULT_RECONNECT_TIMEOUT,
                            proxy = proxy.trim(),
                            disableIpv6 = disableIpv6,
                            formEntries = initial?.formEntries.orEmpty(),
                        ),
                    )
                },
                enabled = valid,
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

    secret: Boolean = false,
    numeric: Boolean = false,
    modifier: Modifier = Modifier.fillMaxWidth(),
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        keyboardOptions = KeyboardOptions(
            keyboardType = if (numeric) KeyboardType.Number else KeyboardType.Text,
        ),
        visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
        label = { Text(stringResource(labelRes)) },
        placeholder = placeholder?.let { { Text(it) } },
        singleLine = minLines == 1,
        minLines = minLines,
        maxLines = if (minLines == 1) 1 else 5,
        modifier = modifier.seated(),
    shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp), colors = com.carbonvpn.app.ui.components.seatedTextFieldColors())
}

@Composable
private fun SwitchRow(labelRes: StringResource, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(labelRes), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun CertFileRow(
    labelRes: StringResource,
    current: String,
    platform: com.carbonvpn.app.ui.platform.Platform,
    scope: kotlinx.coroutines.CoroutineScope,
    onLoaded: (String) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.End,
    ) {
        TextButton(
            onClick = {
                scope.launch {
                    platform.pickFileBytes()?.let { onLoaded(it.bytes.decodeToString()) }
                }
            },
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Text(
                stringResource(labelRes) + " · " + stringResource(Res.string.openconnect_load_file),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}

@OptIn(kotlin.io.encoding.ExperimentalEncodingApi::class)
private fun encodeBase64(bytes: ByteArray): String = kotlin.io.encoding.Base64.Default.encode(bytes)
