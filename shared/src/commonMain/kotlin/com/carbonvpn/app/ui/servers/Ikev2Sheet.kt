@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.carbonvpn.app.ui.servers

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
import androidx.compose.material3.OutlinedButton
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
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import com.carbonvpn.app.shared.resources.Res
import com.carbonvpn.app.shared.resources.*
import com.carbonvpn.app.domain.config.CertFiles
import com.carbonvpn.app.domain.config.Ikev2Auth
import com.carbonvpn.app.domain.config.Ikev2Engine
import com.carbonvpn.app.domain.config.Ikev2Profile
import com.carbonvpn.app.domain.config.Ikev2SingBox
import com.carbonvpn.app.ui.components.PickerField
import com.carbonvpn.app.ui.platform.LocalPlatform
import com.carbonvpn.app.ui.platform.appVerticalScroll

@Composable
fun Ikev2Sheet(
    initial: Ikev2Profile? = null,
    initialName: String = "",
    onDismiss: () -> Unit,
    onSave: (name: String, Ikev2Profile) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val platform = LocalPlatform.current

    var name by remember { mutableStateOf(initialName) }
    var server by remember { mutableStateOf(initial?.server ?: "") }
    var remoteId by remember { mutableStateOf(initial?.remoteId ?: "") }
    var localId by remember { mutableStateOf(initial?.localId ?: "") }

    var authType by remember { mutableStateOf(initial?.effectiveAuth ?: Ikev2Auth.EAP_MSCHAPV2) }
    var username by remember { mutableStateOf(initial?.username ?: "") }

    var password by remember { mutableStateOf("") }
    var psk by remember { mutableStateOf("") }
    var caCertPem by remember { mutableStateOf(initial?.caCertPem ?: "") }
    var userCertAlias by remember { mutableStateOf(initial?.userCertAlias ?: "") }

    var engine by remember {
        mutableStateOf(
            initial?.engine
                ?: if (Ikev2CertBridge.systemEngineAvailable?.invoke() == false) Ikev2Engine.SING_BOX else Ikev2Engine.SYSTEM,
        )
    }
    var userCertPem by remember { mutableStateOf(initial?.userCertPem ?: "") }
    var userKeyPem by remember { mutableStateOf(initial?.userKeyPem ?: "") }
    var lockedFile by remember { mutableStateOf<ByteArray?>(null) }
    var filePassword by remember { mutableStateOf("") }

    var caCertLabel by remember { mutableStateOf(initial?.caCertPem?.let(CertFiles::labelOfPem).orEmpty()) }
    var certError by remember { mutableStateOf<String?>(null) }
    var caError by remember { mutableStateOf<String?>(null) }
    var ikeProposal by remember { mutableStateOf(initial?.ikeProposal ?: "") }
    var espProposal by remember { mutableStateOf(initial?.espProposal ?: "") }
    var mtu by remember { mutableStateOf((initial?.mtu ?: 1400).toString()) }
    var advancedOpen by remember { mutableStateOf(false) }

    val needsUser = authType == Ikev2Auth.EAP_MSCHAPV2
    val needsCert = authType == Ikev2Auth.CERTIFICATE
    val onSingBox = engine == Ikev2Engine.SING_BOX
    val systemTakesCerts = Ikev2CertBridge.pickClientCertAlias != null || CertImport.installToKeyChain != null

    val advancedIkeSupported = (Ikev2CertBridge.supportsAdvancedIke?.invoke() ?: true) &&
        authType != Ikev2Auth.EAP_MSCHAPV2
    val proposalFits: (String, Boolean) -> Boolean = { spec, child ->
        if (onSingBox) Ikev2SingBox.proposals(spec, child) != null
        else Ikev2CertBridge.validateProposal?.invoke(spec, child) != false
    }
    val ikeProposalBad = ikeProposal.isNotBlank() && !proposalFits(ikeProposal, false)
    val espProposalBad = espProposal.isNotBlank() && !proposalFits(espProposal, true)
    val valid = server.isNotBlank() && !ikeProposalBad && !espProposalBad && when (authType) {
        Ikev2Auth.EAP_MSCHAPV2 ->
            username.isNotBlank() && (password.isNotBlank() || initial?.password?.isNotBlank() == true)
        Ikev2Auth.CERTIFICATE ->
            if (onSingBox) userCertPem.isNotBlank() && userKeyPem.isNotBlank() else userCertAlias.isNotBlank()
        Ikev2Auth.EAP_TLS -> false
        Ikev2Auth.PSK -> psk.isNotBlank() || (initial?.psk?.isNotBlank() == true)
    }

    val fa = androidx.compose.ui.text.intl.Locale.current.language == "fa"
    EngineGuidePage(
        title = stringResource(Res.string.ikev2_add_title),
        subtitle = if (fa) "وی‌پی‌ان سازمانی با نام و رمز" else "A company VPN with a name and password",
        whyBody = if (fa) "IKEv2/IPsec وی‌پی‌ان استاندارد سازمانی است و روی بیشتر شبکه‌ها پایدار وصل می‌شود." else "IKEv2/IPsec is the standard company VPN and connects steadily on most networks.",
        account = EngineAccountSection(
            title = if (fa) "اکانت سرور IKEv2 شما" else "Your IKEv2 server account",
            body = if (fa) "مشخصات سرور و اکانت سازمانی خودتان را در فرم پایین بنویسید." else "Write your company server and account details in the form below.",
        ),
        steps = listOf(
            com.carbonvpn.app.ui.carbon.GuideStep(if (fa) "نشانی سرور را بنویسید" else "Write the server address", if (fa) "نشانی سرور IKEv2 و نوع احراز هویت را انتخاب کنید." else "Enter the IKEv2 server address and pick the authentication type."),
            com.carbonvpn.app.ui.carbon.GuideStep(if (fa) "نام کاربری و رمز اکانت" else "Account username and password", if (fa) "همان اکانتی که سازمان داده را وارد کنید." else "Enter the account your organization gave you."),
            com.carbonvpn.app.ui.carbon.GuideStep(if (fa) "ذخیره و وصل شوید" else "Save and connect", if (fa) "ذخیره را بزنید، بعد در خانه وصل کنید." else "Tap Save, then connect from Home."),
        ),
        onDismiss = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Field(name, Res.string.ikev2_profile_name) { name = it }
            Field(server, Res.string.ikev2_server, placeholder = "vpn.example.com") { server = it }

            CompactChoice(
                label = stringResource(Res.string.ikev2_vpn_type),
                options = listOf(
                    Ikev2Auth.EAP_MSCHAPV2 to stringResource(Res.string.ikev2_type_eap),
                    Ikev2Auth.CERTIFICATE to stringResource(Res.string.ikev2_type_cert),
                    Ikev2Auth.PSK to stringResource(Res.string.ikev2_type_psk),
                ),
                selected = authType,
                onSelect = { authType = it },
            )

            CompactChoice(
                label = stringResource(Res.string.ikev2_engine),
                options = listOf(
                    Ikev2Engine.SYSTEM to stringResource(
                        if (platform.isComputer) Res.string.ikev2_engine_computer else Res.string.ikev2_engine_android,
                    ),
                    Ikev2Engine.SING_BOX to "sing-box",
                ),
                selected = engine,
                onSelect = { engine = it },
            )
            if (onSingBox) Hint(stringResource(Res.string.ikev2_engine_singbox_note))

            if (needsUser) {
                Field(username, Res.string.ikev2_username) { username = it }
            }
            if (authType == Ikev2Auth.EAP_MSCHAPV2) {
                Field(
                    password, Res.string.ikev2_password, isPassword = true,

                    supporting = if (initial?.password?.isNotBlank() == true) {
                        stringResource(Res.string.ikev2_secret_stored)
                    } else null,
                ) { password = it }
            }
            if (authType == Ikev2Auth.PSK) {
                Field(
                    psk, Res.string.ikev2_psk, isPassword = true,
                    supporting = if (initial?.psk?.isNotBlank() == true) {
                        stringResource(Res.string.ikev2_secret_stored)
                    } else null,
                ) { psk = it }
            }

            if (needsCert && onSingBox) {
                val noKey = stringResource(Res.string.ikev2_file_no_key)
                val wrongPassword = stringResource(Res.string.ikev2_file_wrong_password)
                fun open(bytes: ByteArray, password: String) {
                    when (val opened = CertFiles.open(bytes, password)) {
                        is CertFiles.Opened.Ready -> {
                            userCertPem = opened.identity.chainPem
                            userKeyPem = opened.identity.keyPem
                            lockedFile = null
                            filePassword = ""
                            certError = null
                        }
                        CertFiles.Opened.PasswordNeeded -> {
                            lockedFile = bytes
                            certError = wrongPassword.takeIf { password.isNotEmpty() }
                        }
                        CertFiles.Opened.NoKey -> {
                            lockedFile = null
                            certError = noKey
                        }
                    }
                }
                CertSourceRow(
                    label = stringResource(Res.string.ikev2_user_cert),
                    value = userCertPem.takeIf { it.isNotBlank() }
                        ?.let { CertFiles.labelOfPem(it) ?: stringResource(Res.string.ikev2_ca_imported) },
                    emptyLabel = stringResource(Res.string.ikev2_file_none),
                    hint = stringResource(Res.string.ikev2_file_hint),
                    error = certError,
                    onImport = {
                        scope.launch {
                            certError = null
                            platform.pickFileBytes()?.let { open(it.bytes, "") }
                        }
                    },
                    onClear = { userCertPem = ""; userKeyPem = ""; lockedFile = null; certError = null },
                )
                lockedFile?.let { bytes ->
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Field(filePassword, Res.string.ikev2_file_password, isPassword = true) { filePassword = it }
                        }
                        OutlinedButton(onClick = { open(bytes, filePassword) }, enabled = filePassword.isNotEmpty(), elevation = androidx.compose.material3.ButtonDefaults.buttonElevation(defaultElevation = 7.dp), border = androidx.compose.foundation.BorderStroke(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f)), colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(containerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color(0xFF182131) else androidx.compose.ui.graphics.Color.White)) {
                            Text(stringResource(Res.string.ikev2_file_open))
                        }
                    }
                }
            } else if (needsCert && !systemTakesCerts) {
                Hint(stringResource(Res.string.ikev2_cert_needs_singbox))
            } else if (needsCert) {
                val notCert = stringResource(Res.string.cert_error_not_credential)
                val installFailed = stringResource(Res.string.cert_error_install_failed)
                CertSourceRow(
                    label = stringResource(Res.string.ikev2_user_cert),
                    value = userCertAlias,
                    emptyLabel = stringResource(Res.string.ikev2_client_cert_pick),
                    hint = stringResource(Res.string.cert_keychain_hint),
                    error = certError,
                    onChoose = Ikev2CertBridge.pickClientCertAlias?.let { pick ->
                        { scope.launch { certError = null; pick()?.let { userCertAlias = it } } }
                    },
                    onImport = CertImport.installToKeyChain?.let { installer ->
                        {
                            scope.launch {
                                certError = null
                                val file = platform.pickFileBytes()
                                if (file != null) {
                                    val info = CertImport.inspect?.invoke(file.bytes, file.name)
                                    if (info != null && info.kind != CertKind.Pkcs12) {
                                        certError = notCert
                                    } else {
                                        val suggested = file.name.substringBeforeLast('.')
                                        when (installer(file.bytes, suggested)) {
                                            CertInstallResult.Installed ->
                                                Ikev2CertBridge.pickClientCertAlias?.invoke()
                                                    ?.let { userCertAlias = it }
                                            CertInstallResult.Cancelled -> Unit
                                            CertInstallResult.Unsupported -> certError = installFailed
                                        }
                                    }
                                }
                            }
                        }
                    },
                    onClear = { userCertAlias = "" },
                )
            }

            val caNotCert = stringResource(Res.string.cert_error_not_certificate)
            CertSourceRow(
                label = stringResource(Res.string.ikev2_ca),
                value = when {
                    caCertPem.isBlank() -> null
                    caCertLabel.isNotBlank() -> caCertLabel
                    else -> stringResource(Res.string.ikev2_ca_imported)
                },
                emptyLabel = stringResource(Res.string.ikev2_ca_auto),
                hint = if (!onSingBox && CertImport.canInstallCaCert?.invoke() == false) {
                    stringResource(Res.string.cert_ca_file_only)
                } else null,
                error = caError,
                onImport = {
                    scope.launch {
                        caError = null
                        val file = platform.pickFileBytes() ?: return@launch
                        val pem = CertFiles.certificatesPem(file.bytes)
                        if (pem == null) {
                            caError = caNotCert
                        } else {
                            caCertPem = pem
                            caCertLabel = CertFiles.labelOfPem(pem).orEmpty()
                        }
                    }
                },
                onClear = { caCertPem = ""; caCertLabel = ""; caError = null },
            )

            TextButton(
                onClick = { advancedOpen = !advancedOpen },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text(
                    stringResource(
                        if (advancedOpen) Res.string.ikev2_advanced_title else Res.string.ikev2_show_advanced,
                    ),
                    modifier = Modifier.weight(1f),
                )
                Text(if (advancedOpen) "⌃" else "⌄")
            }
            AnimatedVisibility(advancedOpen) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Field(
                        remoteId,
                        Res.string.ikev2_server_identity,
                        placeholder = "vpn.example.com",
                        supporting = stringResource(Res.string.ikev2_server_identity_hint),
                    ) { remoteId = it }
                    Field(
                        localId,
                        Res.string.ikev2_client_identity,
                        supporting = stringResource(Res.string.ikev2_client_identity_hint),
                    ) { localId = it }
                    if (!onSingBox && !platform.isComputer && !advancedIkeSupported) {
                        Hint(stringResource(Res.string.ikev2_advanced_scope))
                    }

                    if (!onSingBox && !platform.isComputer) {
                        Field(mtu, Res.string.ikev2_mtu_label, numeric = true) { mtu = it }
                    }

                    SectionLabel(stringResource(Res.string.ikev2_algorithms))
                    Hint(stringResource(Res.string.ikev2_algorithms_intro))
                    Field(ikeProposal, Res.string.ikev2_ike_algorithms, placeholder = "aes256-sha256-modp2048") { ikeProposal = it }
                    if (ikeProposalBad) Hint(stringResource(Res.string.ikev2_proposal_invalid), error = true)
                    Field(espProposal, Res.string.ikev2_esp_algorithms, placeholder = "aes256-sha256") { espProposal = it }
                    if (espProposalBad) Hint(stringResource(Res.string.ikev2_proposal_invalid), error = true)

                    if (!onSingBox && !platform.isComputer) Hint(stringResource(Res.string.ikev2_platform_note))
                }
            }

            Button(
                onClick = {
                    val sealedPassword = if (password.isNotEmpty()) Ikev2Profile.sealPassword(password) else initial?.password ?: ""
                    val sealedPsk = if (psk.isNotEmpty()) Ikev2Profile.sealPsk(psk) else initial?.psk ?: ""
                    onSave(
                        name,
                        Ikev2Profile(
                            server = server.trim(),
                            remoteId = remoteId.trim(),
                            localId = localId.trim(),
                            authType = authType,
                            username = username.trim(),
                            password = sealedPassword,
                            psk = sealedPsk,
                            caCertPem = caCertPem,
                            userCertAlias = userCertAlias,
                            ikeProposal = ikeProposal.trim(),
                            espProposal = espProposal.trim(),

                            mtu = mtu.toIntOrNull()?.coerceIn(1280, 1500) ?: 1400,
                            engine = engine,
                            userCertPem = userCertPem,
                            userKeyPem = Ikev2Profile.sealUserKey(userKeyPem),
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
private fun Hint(text: String, error: Boolean = false) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 4.dp),
    )
}

@Composable
private fun SwitchRow(labelRes: StringResource, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(labelRes), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun Field(
    value: String,
    labelRes: StringResource,
    placeholder: String? = null,
    numeric: Boolean = false,
    isPassword: Boolean = false,
    supporting: String? = null,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(if (numeric) it.filter { c -> c.isDigit() } else it) },
        label = { Text(stringResource(labelRes)) },
        placeholder = placeholder?.let { { Text(it) } },
        supportingText = supporting?.let { { Text(it) } },
        singleLine = true,
        visualTransformation = if (isPassword) {
            androidx.compose.ui.text.input.PasswordVisualTransformation()
        } else {
            androidx.compose.ui.text.input.VisualTransformation.None
        },
        modifier = Modifier.fillMaxWidth().seated(),
    shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp), colors = com.carbonvpn.app.ui.components.seatedTextFieldColors())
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
