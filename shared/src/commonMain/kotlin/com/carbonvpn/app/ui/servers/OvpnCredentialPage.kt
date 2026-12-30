package com.carbonvpn.app.ui.servers

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carbonvpn.app.core.LogBus
import com.carbonvpn.app.domain.config.ProfileSource
import com.carbonvpn.app.domain.config.SingBoxJson
import com.carbonvpn.app.domain.config.VpnProfile
import com.carbonvpn.app.ui.settings.AiButton
import com.carbonvpn.app.ui.settings.AiLook
import com.carbonvpn.app.ui.settings.SettingsGroup
import com.carbonvpn.app.ui.settings.SettingsInfoRow
import com.carbonvpn.app.ui.settings.SettingsSegment
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/**
 * True when [profile] is a stored OpenVPN (sing-box `openvpn-client`
 * endpoint) profile whose endpoint has no username/password yet — the
 * auth-user-pass case, e.g. a provider .ovpn imported by paste before this
 * prompt existed. Such a profile cannot authenticate until credentials are
 * injected into its endpoint JSON (see [withOvpnCredentials]).
 */
internal fun VpnProfile.needsOvpnCredentials(): Boolean {
    val json = when (val src = source) {
        is ProfileSource.SingBox -> src.json
        is ProfileSource.SingBoxConfig -> src.json
        else -> return false
    }
    val endpoint = ovpnEndpoint(json) ?: return false
    val user = (endpoint["username"] as? JsonPrimitive)?.contentOrNull.orEmpty()
    val pass = (endpoint["password"] as? JsonPrimitive)?.contentOrNull.orEmpty()
    return user.isBlank() || pass.isBlank()
}

private fun ovpnEndpoint(json: String): JsonObject? {
    val root = runCatching { Json.parseToJsonElement(json) }.getOrNull() as? JsonObject ?: return null
    val endpoints = root["endpoints"] as? JsonArray ?: return null
    return endpoints.mapNotNull { it as? JsonObject }.firstOrNull {
        val type = (it["type"] as? JsonPrimitive)?.contentOrNull
        type == SingBoxJson.OPENVPN_TYPE || type == "openvpn"
    }
}

/**
 * The same profile with username/password written into its sing-box
 * OpenVPN endpoint JSON — exactly the fields OvpnConfig.toSingBoxFragment
 * emits at import, so the connect path (sing-box endpoint) picks them up
 * on the next connect. Stored only on this device inside the profile;
 * never logged. Returns null when the profile has no OpenVPN endpoint.
 */
internal fun VpnProfile.withOvpnCredentials(username: String, password: String): VpnProfile? {
    val src = source
    val json = when (src) {
        is ProfileSource.SingBox -> src.json
        is ProfileSource.SingBoxConfig -> src.json
        else -> return null
    }
    val root = runCatching { Json.parseToJsonElement(json) }.getOrNull() as? JsonObject ?: return null
    val endpoints = root["endpoints"] as? JsonArray ?: return null
    var changed = false
    val fixed = JsonArray(endpoints.map { element ->
        val endpoint = element as? JsonObject
        val type = (endpoint?.get("type") as? JsonPrimitive)?.contentOrNull
        if (endpoint != null && (type == SingBoxJson.OPENVPN_TYPE || type == "openvpn")) {
            changed = true
            JsonObject(
                endpoint + mapOf(
                    "type" to JsonPrimitive(SingBoxJson.OPENVPN_TYPE),
                    "username" to JsonPrimitive(username.trim()),
                    "password" to JsonPrimitive(password),
                ),
            )
        } else {
            element
        }
    })
    if (!changed) return null
    val pretty = Json { prettyPrint = true }
    val newJson = pretty.encodeToString(JsonObject.serializer(), JsonObject(root + ("endpoints" to fixed)))
    return copy(
        source = when (src) {
            is ProfileSource.SingBox -> src.copy(json = newJson)
            is ProfileSource.SingBoxConfig -> src.copy(json = newJson)
            else -> src
        },
    )
}

/**
 * The OpenVPN username/password form, on the uniform Carbon engine page
 * (EnginePageShell + EngineAccountCard, the Mozilla page's components).
 * Used at .ovpn import (file, archive, paste, QR, account pages) whenever
 * the profile carries auth-user-pass without inline credentials — the
 * provider case. The values go into the sing-box endpoint JSON on this
 * device only and are never logged.
 */
@Composable
internal fun OvpnCredentialPage(
    profileName: String,
    onDismiss: () -> Unit,
    onSave: (username: String, password: String) -> Unit,
) {
    val fa = Locale.current.language == "fa"
    val look = AiLook.current()
    var username by remember(profileName) { mutableStateOf("") }
    var password by remember(profileName) { mutableStateOf("") }
    var reveal by remember(profileName) { mutableStateOf(false) }
    var error by remember(profileName) { mutableStateOf<String?>(null) }

    fun save() {
        when {
            username.isBlank() && password.isBlank() ->
                error = if (fa) "نام کاربری و رمز OpenVPN هر دو لازم‌اند." else "Both the OpenVPN username and password are required."
            username.isBlank() ->
                error = if (fa) "نام کاربری OpenVPN خالی است." else "The OpenVPN username is empty."
            password.isBlank() ->
                error = if (fa) "رمز OpenVPN خالی است." else "The OpenVPN password is empty."
            else -> {
                // Field names only — credential values are never logged.
                LogBus.append("I/roya OpenVPN credentials entered for import (username/password, values redacted)")
                onSave(username.trim(), password)
            }
        }
    }

    EnginePageShell(
        title = if (fa) "نام و رمز OpenVPN" else "OpenVPN credentials",
        subtitle = profileName,
        onDismiss = onDismiss,
    ) {
        EngineAccountCard(
            EngineAccountSection(
                title = if (fa) "این فایل OpenVPN نام و رمز می‌خواهد" else "This OpenVPN file needs a username and password",
                body = if (fa) {
                    "فایل ‏(.ovpn)‏ شما «auth-user-pass» دارد؛ بدون نام و رمز، سرور وصل نمی‌شود. " +
                        "نام و رمز OpenVPN جدا از رمز ورود به حساب است و در صفحه حساب ارائه‌دهنده " +
                        "(بخش OpenVPN / IKEv2) نوشته شده؛ همان دو مقدار را اینجا بزنید. " +
                        "نام و رمز فقط روی همین گوشی و داخل همین سرور ذخیره می‌شود و در لاگ نمی‌آید."
                } else {
                    "Your .ovpn file carries auth-user-pass; without credentials the server will not connect. " +
                        "The OpenVPN username/password are separate from your account password and are " +
                        "shown on your provider account page (OpenVPN / IKEv2 section); enter those two values here. " +
                        "They are stored only on this device, inside this server, and never appear in the log."
                },
            ),
        )
        SettingsGroup(if (fa) "نام و رمز" else "Credentials") {
            SettingsSegment {
                Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp)) {
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it; error = null },
                        singleLine = true,
                        placeholder = { Text(if (fa) "نام کاربری OpenVPN" else "OpenVPN username") },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            autoCorrectEnabled = false,
                            imeAction = ImeAction.Next,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp), colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(focusedContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, unfocusedContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, disabledContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, focusedBorderColor = androidx.compose.ui.graphics.Color(0xFF0A84FF), unfocusedBorderColor = androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f)))
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it; error = null },
                        singleLine = true,
                        placeholder = { Text(if (fa) "رمز OpenVPN" else "OpenVPN password") },
                        visualTransformation = if (reveal) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Done),
                        keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { save() }),
                        modifier = Modifier.fillMaxWidth(),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp), colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(focusedContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, unfocusedContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, disabledContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, focusedBorderColor = androidx.compose.ui.graphics.Color(0xFF0A84FF), unfocusedBorderColor = androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f)))
                    TextButton(onClick = { reveal = !reveal }) {
                        Text(if (reveal) (if (fa) "پنهان کردن رمز" else "Hide password") else (if (fa) "نمایش رمز" else "Show password"))
                    }
                    error?.let {
                        Text(it, style = look.body.copy(fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold), color = look.bad)
                        Spacer(Modifier.height(8.dp))
                    }
                    AiButton(
                        if (fa) "ذخیره و افزودن سرور" else "Save and add server",
                        primary = true,
                        enabled = true,
                        modifier = Modifier.fillMaxWidth(),
                    ) { save() }
                    Spacer(Modifier.height(8.dp))
                    AiButton(
                        if (fa) "انصراف" else "Cancel",
                        primary = false,
                        enabled = true,
                        modifier = Modifier.fillMaxWidth(),
                    ) { onDismiss() }
                }
            }
        }
        SettingsGroup {
            SettingsInfoRow(
                title = if (fa) "بعد از ذخیره" else "After saving",
                body = if (fa) {
                    "سرور با همین نام و رمز اضافه و فعال می‌شود؛ از صفحه خانه وصل کنید. " +
                        "بعداً هم از «ویرایش سرور» می‌توانید نام و رمز OpenVPN را عوض کنید."
                } else {
                    "The server is added and activated with these credentials; connect from Home. " +
                        "You can change the OpenVPN username/password later from Edit server."
                },
            )
        }
    }
}
