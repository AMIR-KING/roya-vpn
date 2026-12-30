@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.carbonvpn.app.ui.servers

import org.jetbrains.compose.resources.StringResource

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import com.carbonvpn.app.ui.theme.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.carbonvpn.app.shared.resources.Res
import com.carbonvpn.app.shared.resources.*
import com.carbonvpn.app.core.SshHostKeys
import com.carbonvpn.app.domain.config.SshProfile
import com.carbonvpn.app.ui.components.PickerField
import com.carbonvpn.app.ui.platform.appVerticalScroll

@Composable
fun SshSheet(
    onDismiss: () -> Unit,
    onSave: (name: String, SshProfile) -> Unit,
    initial: SshProfile? = null,
    initialName: String = "",
) {
    var name by remember { mutableStateOf(initialName) }
    var host by remember { mutableStateOf(initial?.host ?: "") }
    var port by remember { mutableStateOf((initial?.port ?: 22).toString()) }
    var username by remember { mutableStateOf(initial?.username ?: "") }
    var authType by remember { mutableStateOf(initial?.authType ?: SshProfile.AUTH_PASSWORD) }
    var password by remember { mutableStateOf(initial?.password ?: "") }
    var privateKey by remember { mutableStateOf(initial?.privateKey ?: "") }
    var passphrase by remember { mutableStateOf(initial?.keyPassphrase ?: "") }
    var serverKey by remember { mutableStateOf(initial?.hostKey ?: "") }

    val isKey = authType == SshProfile.AUTH_KEY

    val fa = androidx.compose.ui.text.intl.Locale.current.language == "fa"
    EngineGuidePage(
        title = stringResource(Res.string.ssh_add_title),
        subtitle = if (fa) "تونل از راه سرور لینوکسی خودتان" else "Through your own Linux server",
        whyBody = if (fa) "ترافیک از راه یک سرور لینوکسی که به آن دسترسی SSH دارید رد می‌شود؛ وقتی بقیه راه‌ها بسته‌اند، SSH روی پورت‌های معمولی گاهی رد می‌شود." else "Traffic goes through a Linux server you can reach over SSH; when other routes are blocked, SSH on ordinary ports sometimes gets through.",
        account = EngineAccountSection(
            title = if (fa) "اکانت سرور SSH شما" else "Your SSH server account",
            body = if (fa) "SSH اکانت مرکزی ندارد؛ نام کاربری و رمز یا کلید خصوصی را سرور خودتان می‌دهد. همان‌ها را در فرم پایین بنویسید؛ ساخت اکانت تازه‌ای در کار نیست." else "SSH has no central account; the username and password or private key come from your own server. Write them in the form below; there is no new account to create.",
        ),
        steps = listOf(
            com.carbonvpn.app.ui.carbon.GuideStep(if (fa) "مشخصات سرور را بنویسید" else "Write the server details", if (fa) "نشانی، پورت و نام کاربری سرور لینوکسی خودتان را وارد کنید." else "Enter your Linux server address, port and username."),
            com.carbonvpn.app.ui.carbon.GuideStep(if (fa) "رمز یا کلید را بدهید" else "Give the password or key", if (fa) "رمز اکانت سرور یا کلید خصوصی SSH را وارد کنید و اثر انگشت کلید سرور را تأیید کنید." else "Enter the server account password or SSH private key and confirm the server key fingerprint."),
            com.carbonvpn.app.ui.carbon.GuideStep(if (fa) "ذخیره و وصل شوید" else "Save and connect", if (fa) "ذخیره را بزنید، بعد در خانه وصل کنید." else "Tap Save, then connect from Home."),
        ),
        onDismiss = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            F(name, Res.string.manual_remark) { name = it }
            F(host, Res.string.ssh_host, "example.com") { host = it }
            F(port, Res.string.ssh_port, numeric = true) { port = it }
            F(username, Res.string.ssh_username) { username = it }
            PickerField(
                label = stringResource(Res.string.ssh_auth),
                options = listOf(
                    SshProfile.AUTH_PASSWORD to stringResource(Res.string.ssh_auth_password),
                    SshProfile.AUTH_KEY to stringResource(Res.string.ssh_auth_key),
                ),
                selected = authType,
                onSelect = { authType = it },
            )
            if (isKey) {
                F(privateKey, Res.string.ssh_private_key, minLines = 4) { privateKey = it }
                F(passphrase, Res.string.ssh_passphrase) { passphrase = it }
            } else {
                F(password, Res.string.manual_password) { password = it }
            }
            SshServerKey(SshHostKeys.placeOf(host, port.toIntOrNull() ?: 22), serverKey) { serverKey = it }

            Button(
                enabled = SshHostKeys.isFingerprint(serverKey),
                onClick = {
                    onSave(
                        name.trim(),
                        SshProfile(
                            host = host.trim(),
                            port = port.toIntOrNull() ?: 22,
                            username = username.trim(),
                            authType = authType,
                            password = password,
                            privateKey = privateKey.trim(),
                            keyPassphrase = passphrase,
                            hostKey = SshHostKeys.pinsOf(serverKey).joinToString(","),
                        ),
                    )
                },
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth().height(54.dp),
            elevation = androidx.compose.material3.ButtonDefaults.buttonElevation(defaultElevation = 7.dp), border = androidx.compose.foundation.BorderStroke(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f)), colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = androidx.compose.ui.graphics.Color(0xFF0A84FF), contentColor = androidx.compose.ui.graphics.Color.White)) { Text(stringResource(Res.string.action_save), fontWeight = FontWeight.SemiBold) }
        }
    }
}

@Composable
private fun F(value: String, labelRes: StringResource, placeholder: String? = null, minLines: Int = 1, numeric: Boolean = false, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(if (numeric) it.filter { c -> c.isDigit() } else it) },
        placeholder = { Text(placeholder ?: stringResource(labelRes)) },
        singleLine = minLines == 1,
        minLines = minLines,
        modifier = Modifier.fillMaxWidth(),
    shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp), colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(focusedContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, unfocusedContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, disabledContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, focusedBorderColor = androidx.compose.ui.graphics.Color(0xFF0A84FF), unfocusedBorderColor = androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f)))
}
