package com.carbonvpn.app.ui.servers

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carbonvpn.app.core.LogBus
import com.carbonvpn.app.data.config.ConfigRepository
import com.carbonvpn.app.domain.config.AetherSettings
import com.carbonvpn.app.domain.config.AwgConfig
import com.carbonvpn.app.domain.config.CarbonBuiltIns
import com.carbonvpn.app.domain.config.CarbonEngineProfile
import com.carbonvpn.app.domain.config.ConfigParser
import com.carbonvpn.app.domain.config.DnsTunnelProfile
import com.carbonvpn.app.domain.config.Ikev2Auth
import com.carbonvpn.app.domain.config.Ikev2Engine
import com.carbonvpn.app.domain.config.ProfileSource
import com.carbonvpn.app.domain.config.Protocol
import com.carbonvpn.app.domain.config.PsiphonProfile
import com.carbonvpn.app.domain.config.ServerConfig
import com.carbonvpn.app.domain.config.ShareLink
import com.carbonvpn.app.domain.config.SingBoxJson
import com.carbonvpn.app.domain.config.SingBoxLinks
import com.carbonvpn.app.domain.config.SniSpoofProfile
import com.carbonvpn.app.domain.config.SshProfile
import com.carbonvpn.app.domain.config.VpnProfile
import com.carbonvpn.app.shared.resources.Res
import com.carbonvpn.app.shared.resources.ic_chevron_right
import com.carbonvpn.app.shared.resources.ic_keyboard_arrow_down
import com.carbonvpn.app.ui.components.PickerField
import com.carbonvpn.app.ui.settings.AiButton
import com.carbonvpn.app.ui.settings.AiLook
import com.carbonvpn.app.ui.settings.SettingsEditRow
import com.carbonvpn.app.ui.settings.SettingsGroup
import com.carbonvpn.app.ui.settings.SettingsInfoRow
import com.carbonvpn.app.ui.settings.SettingsRow
import com.carbonvpn.app.ui.settings.SettingsSegment
import com.carbonvpn.app.ui.settings.SettingsSwitchRow
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import org.jetbrains.compose.resources.painterResource

/**
 * The full server/profile editor: one Carbon page (EnginePageShell, the
 * Mozilla page's scaffold) for every profile kind. Groups are expandable
 * cards, collapsed on every entry; fields are Carbon's own SettingsEditRow
 * (secrets masked with a show toggle in its dialog), SettingsSwitchRow and
 * PickerField, so every theme (Noir/Glass/Roya/material) renders through
 * AiLook/Settings components exactly like the rest of the app.
 *
 * Save persists through ConfigRepository.update (same id, ping/usage kept)
 * and applies on the next connect. Link profiles are rebuilt with
 * ShareLink.build and re-parsed with VpnProfile.fromAnyLink; JSON/sing-box
 * profiles edit their endpoint/outbound fields plus the raw JSON; engine
 * profiles edit their settings data class. Secrets are never logged —
 * LogBus only gets the protocol and the names of changed fields.
 */

private class EdField(
    val key: String,
    val fa: String,
    val en: String = fa,
    val secret: Boolean = false,
    val numeric: Boolean = false,
    val multi: Boolean = false,
    val hint: String? = null,
    val options: List<Pair<String, String>>? = null,
    /** Non-null: shown disabled with this reason (fa). */
    val disabledFa: String? = null,
    val disabledEn: String? = null,
    val value: String = "",
)

private class EdToggle(
    val key: String,
    val fa: String,
    val en: String = fa,
    val summaryFa: String? = null,
    val summaryEn: String? = null,
    val checked: Boolean = false,
)

private class EdGroup(
    val fa: String,
    val en: String = fa,
    val summaryFa: String? = null,
    val summaryEn: String? = null,
    val fields: List<EdField> = emptyList(),
    val toggles: List<EdToggle> = emptyList(),
)

private class EdSpec(
    val groups: List<EdGroup>,
    /** Shown at the top when something needs the user's attention. */
    val noticeFa: String? = null,
    val noticeEn: String? = null,
)

@Composable
internal fun ProfileEditorPage(
    repository: ConfigRepository,
    profile: VpnProfile,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
    onDuplicated: () -> Unit,
    onDeleted: () -> Unit,
) {
    val fa = Locale.current.language == "fa"
    val look = AiLook.current()
    val spec = remember(profile.id) { editorSpec(profile, repository) }
    val initialTexts = remember(profile.id) {
        spec.groups.flatMap { it.fields }.associate { it.key to it.value }
    }
    val initialBools = remember(profile.id) {
        spec.groups.flatMap { it.toggles }.associate { it.key to it.checked }
    }
    val texts: SnapshotStateMap<String, String> = remember(profile.id) {
        mutableStateMapOf<String, String>().apply { putAll(initialTexts) }
    }
    val bools: SnapshotStateMap<String, Boolean> = remember(profile.id) {
        mutableStateMapOf<String, Boolean>().apply { putAll(initialBools) }
    }
    var errors by remember(profile.id) { mutableStateOf<List<String>>(emptyList()) }
    var confirmDelete by remember(profile.id) { mutableStateOf(false) }
    val builtIn = CarbonBuiltIns.isBuiltIn(profile)

    fun build(): VpnProfile? {
        val errs = mutableListOf<String>()
        val built = buildEdited(profile, texts, bools, initialTexts, repository, fa, errs)
        errors = errs
        return if (errs.isEmpty()) built else null
    }

    fun changedFieldNames(): String {
        val changed = initialTexts.keys.filter { texts[it].orEmpty() != initialTexts[it].orEmpty() } +
            initialBools.keys.filter { (bools[it] ?: false) != (initialBools[it] ?: false) }
        return changed.joinToString(",").ifBlank { "none" }
    }

    EnginePageShell(
        title = if (fa) "ویرایش سرور" else "Edit server",
        subtitle = "${profile.transportLabel} · ${profile.address}${if (profile.port > 0) ":${profile.port}" else ""}",
        onDismiss = onDismiss,
    ) {
        if (profile.needsOvpnCredentials()) {
            SettingsGroup {
                SettingsInfoRow(
                    title = if (fa) "نام و رمز OpenVPN ندارد" else "No OpenVPN username/password yet",
                    body = if (fa) {
                        "این سرور OpenVPN بدون نام و رمز وصل نمی‌شود. گروه «OpenVPN» را باز کنید، " +
                            "نام کاربری و رمز OpenVPN حساب‌تان را بزنید و ذخیره کنید؛ از اتصال بعدی اعمال می‌شود. " +
                            "نام و رمز فقط روی همین گوشی ذخیره می‌شود و در لاگ نمی‌آید."
                    } else {
                        "This OpenVPN server cannot connect without credentials. Open the OpenVPN " +
                            "group, enter your account's OpenVPN username/password and save; it applies on the next " +
                            "connect. Credentials stay on this device and never appear in the log."
                    },
                )
            }
        }
        spec.noticeFa?.let { notice ->
            SettingsGroup {
                SettingsInfoRow(
                    title = if (fa) "توجه" else "Note",
                    body = if (fa) notice else (spec.noticeEn ?: notice),
                )
            }
        }
        if (errors.isNotEmpty()) {
            SettingsGroup {
                SettingsSegment {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp)) {
                        Text(
                            if (fa) "این موارد را درست کنید:" else "Fix these first:",
                            style = look.body.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                            color = look.bad,
                        )
                        errors.forEach { e ->
                            Text("• $e", style = look.body.copy(fontSize = 13.5.sp, lineHeight = 20.sp), color = look.bad)
                        }
                    }
                }
            }
        }

        spec.groups.forEach { group ->
            EditorGroupCard(group, fa, texts, bools)
        }

        SettingsGroup(if (fa) "عملیات" else "Actions") {
            SettingsSegment {
                Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp)) {
                    AiButton(
                        if (fa) "ذخیره (از اتصال بعدی اعمال می‌شود)" else "Save (applies on next connect)",
                        primary = true, enabled = true, modifier = Modifier.fillMaxWidth(),
                    ) {
                        val built = build() ?: return@AiButton
                        repository.update(built)
                        LogBus.append(
                            "I/roya profile edited: protocol=${built.protocol} fields=${changedFieldNames()} (values redacted)",
                        )
                        onSaved()
                    }
                    Spacer(Modifier.height(8.dp))
                    AiButton(
                        if (fa) "ساخت کپی از این سرور" else "Duplicate this server",
                        primary = false, enabled = true, modifier = Modifier.fillMaxWidth(),
                    ) {
                        val built = build() ?: return@AiButton
                        val copy = repository.duplicate(built, if (fa) " (کپی)" else " (copy)")
                        LogBus.append(
                            "I/roya profile duplicated: protocol=${copy.protocol} fields=${changedFieldNames()} (values redacted)",
                        )
                        onDuplicated()
                    }
                    Spacer(Modifier.height(8.dp))
                    if (builtIn) {
                        Text(
                            if (fa) "سرور داخلی برنامه حذف نمی‌شود؛ اگر نمی‌خواهیدش، سرور دیگری را فعال کنید."
                            else "Built-in servers cannot be deleted; activate another server instead.",
                            style = look.body.copy(fontSize = 13.sp, lineHeight = 19.sp),
                            color = look.soft,
                        )
                    } else {
                        AiButton(
                            if (fa) "حذف این سرور" else "Delete this server",
                            primary = false, enabled = true, modifier = Modifier.fillMaxWidth(),
                        ) { confirmDelete = true }
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(if (fa) "حذف سرور" else "Delete server") },
            text = {
                Text(
                    if (fa) "«${profile.name}» حذف شود؟ این کار برگشت ندارد."
                    else "Delete “${profile.name}”? This cannot be undone.",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    repository.remove(profile.id)
                    LogBus.append("I/roya profile deleted: protocol=${profile.protocol}")
                    onDeleted()
                }) { Text(if (fa) "حذف" else "Delete", color = look.bad) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(if (fa) "انصراف" else "Cancel") }
            },
        containerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, tonalElevation = 7.dp)
    }
}

/** One expandable card, collapsed on every entry; header tap toggles. */
@Composable
private fun EditorGroupCard(
    group: EdGroup,
    fa: Boolean,
    texts: SnapshotStateMap<String, String>,
    bools: SnapshotStateMap<String, Boolean>,
) {
    var open by remember(group.fa) { mutableStateOf(false) }
    SettingsGroup {
        SettingsRow(
            title = if (fa) group.fa else group.en,
            description = if (fa) group.summaryFa else (group.summaryEn ?: group.summaryFa),
            trailing = {
                val arrowTurn by androidx.compose.animation.core.animateFloatAsState(
                    if (open) -90f else 0f,
                    androidx.compose.animation.core.tween(300, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                    label = "editor-group-arrow",
                )
                Icon(
                    painterResource(Res.drawable.ic_chevron_right),
                    contentDescription = null,
                    modifier = Modifier.graphicsLayer { rotationZ = arrowTurn },
                )
            },
        ) { open = !open }
        AnimatedVisibility(open) {
            Column {
                group.fields.forEach { field -> EditorFieldRow(field, fa, texts) }
                group.toggles.forEach { toggle ->
                    SettingsSwitchRow(
                        title = if (fa) toggle.fa else toggle.en,
                        summary = if (fa) toggle.summaryFa else (toggle.summaryEn ?: toggle.summaryFa),
                        checked = bools[toggle.key] ?: false,
                    ) { bools[toggle.key] = it }
                }
            }
        }
    }
}

@Composable
private fun EditorFieldRow(field: EdField, fa: Boolean, texts: SnapshotStateMap<String, String>) {
    val look = AiLook.current()
    val label = if (fa) field.fa else field.en
    val value = texts[field.key].orEmpty()
    when {
        field.disabledFa != null -> {
            SettingsSegment {
                Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp)) {
                    Text(label, style = look.body.copy(fontSize = 15.sp), color = look.soft)
                    if (value.isNotBlank()) {
                        Text(
                            if (field.secret) "••••••" else value,
                            style = look.body.copy(fontSize = 13.5.sp),
                            color = look.soft,
                        )
                    }
                    Text(
                        if (fa) field.disabledFa else (field.disabledEn ?: field.disabledFa),
                        style = look.body.copy(fontSize = 12.5.sp, lineHeight = 18.sp),
                        color = look.soft,
                    )
                }
            }
        }
        field.options != null -> {
            SettingsSegment {
                Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp)) {
                    PickerField(
                        label = label,
                        options = field.options,
                        selected = value,
                        onSelect = { texts[field.key] = it },
                    )
                }
            }
        }
        field.multi -> {
            var reveal by remember(field.key) { mutableStateOf(false) }
            SettingsSegment {
                Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp)) {
                    OutlinedTextField(
                        value = value,
                        onValueChange = { texts[field.key] = it },
                        placeholder = { Text(field.hint ?: label) },
                        minLines = 4,
                        textStyle = look.body.copy(fontSize = 13.sp, fontFamily = FontFamily.Monospace),
                        visualTransformation = if (field.secret && !reveal) {
                            PasswordVisualTransformation()
                        } else {
                            VisualTransformation.None
                        },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.None,
                            autoCorrectEnabled = false,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp), colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(focusedContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, unfocusedContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, disabledContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, focusedBorderColor = androidx.compose.ui.graphics.Color(0xFF0A84FF), unfocusedBorderColor = androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f)))
                    if (field.secret) {
                        Row {
                            TextButton(onClick = { reveal = !reveal }) {
                                Text(
                                    if (reveal) (if (fa) "پنهان کردن" else "Hide")
                                    else (if (fa) "نمایش" else "Show"),
                                )
                            }
                        }
                    }
                }
            }
        }
        else -> SettingsEditRow(
            title = label,
            value = value,
            isPassword = field.secret,
            numeric = field.numeric,
            placeholder = field.hint,
        ) { texts[field.key] = it }
    }
}

// ---------------------------------------------------------------------------
// Field specs per profile kind. Inapplicable groups are omitted per protocol
// (e.g. no TLS group on WireGuard, no AWG group outside AmneziaWG); fields
// that exist but cannot be persisted are shown disabled with the reason.
// ---------------------------------------------------------------------------

private fun commonGroup(profile: VpnProfile, withAddressPort: Boolean): EdGroup {
    val fields = mutableListOf(
        EdField("name", "نام سرور", "Server name", value = profile.name),
        EdField(
            "protocolDisplay", "پروتکل", "Protocol", value = profile.transportLabel,
            disabledFa = "پروتکل از خود کانفیگ می‌آید و اینجا عوض نمی‌شود؛ برای پروتکل دیگر، کانفیگ تازه اضافه کنید.",
            disabledEn = "The protocol comes from the config itself; add a new config for another protocol.",
        ),
    )
    if (withAddressPort) {
        fields += EdField("address", "آدرس سرور", "Server address", value = profile.address)
        fields += EdField(
            "port", "پورت", "Port", numeric = true,
            value = if (profile.port > 0) profile.port.toString() else "",
        )
    }
    fields += EdField("note", "یادداشت", "Note", hint = "—", value = profile.note.orEmpty())
    val toggles = mutableListOf(
        EdToggle(
            "pinned", "سنجاق‌شده بالای لیست", "Pinned to top",
            summaryFa = "سرور سنجاق‌شده همیشه بالای لیست می‌ماند",
            summaryEn = "Pinned servers stay at the top of the list",
            checked = profile.pinned,
        ),
    )
    if (profile.source is ProfileSource.Link) {
        toggles += EdToggle(
            "cdnDecoy", "عبور از کلادفلر (ضد فیلتر)", "Through Cloudflare (anti-filter)",
            summaryFa = "رسیدن به سرور از مسیر Cloudflare با SNI فریب",
            summaryEn = "Reach the server via Cloudflare with a decoy SNI",
            checked = profile.cdnDecoy,
        )
    }
    return EdGroup(
        "اطلاعات پایه", "Basics",
        summaryFa = "${profile.name} · ${profile.transportLabel}",
        fields = fields, toggles = toggles,
    )
}

private fun opts(vararg pairs: Pair<String, String>, current: String): List<Pair<String, String>> {
    val list = pairs.toList()
    return if (current.isBlank() || list.any { it.first == current }) list else list + (current to current)
}

private val NETWORKS = listOf("tcp", "ws", "grpc", "httpupgrade", "xhttp", "kcp", "xdrive", "quic", "http")
private val FINGERPRINTS = listOf(
    "", "chrome", "hellochrome_155", "firefox", "safari", "ios", "android", "edge", "360", "qq",
    "random", "randomized", "unsafe",
)
private val SS_METHODS = listOf(
    "aes-256-gcm", "aes-128-gcm", "chacha20-poly1305", "chacha20-ietf-poly1305",
    "xchacha20-poly1305", "xchacha20-ietf-poly1305",
    "2022-blake3-aes-128-gcm", "2022-blake3-aes-256-gcm", "2022-blake3-chacha20-poly1305",
)

private fun linkSpec(profile: VpnProfile, s: ServerConfig): EdSpec {
    val p = s.protocol
    val cred = mutableListOf<EdField>()
    when (p) {
        Protocol.VLESS -> {
            cred += EdField("userId", "UUID", secret = true, value = s.userId)
            cred += EdField("encryption", "Encryption", value = s.encryption)
            cred += EdField(
                "flow", "Flow", value = s.flow.orEmpty(),
                options = opts(
                    "" to "None", "xtls-rprx-vision" to "xtls-rprx-vision",
                    "xtls-rprx-vision-udp443" to "xtls-rprx-vision-udp443",
                    current = s.flow.orEmpty(),
                ),
            )
        }
        Protocol.VMESS -> {
            cred += EdField("userId", "UUID", secret = true, value = s.userId)
            cred += EdField("alterId", "AlterId", numeric = true, value = (s.alterId ?: 0).toString())
            cred += EdField(
                "vmessSecurity", "امنیت VMess", "VMess security", value = s.vmessSecurity,
                options = opts(
                    *listOf("auto", "aes-128-gcm", "chacha20-poly1305", "none", "zero")
                        .map { it to it }.toTypedArray(),
                    current = s.vmessSecurity,
                ),
            )
        }
        Protocol.TROJAN ->
            cred += EdField("userId", "رمز Trojan", "Trojan password", secret = true, value = s.userId)
        Protocol.SHADOWSOCKS -> {
            cred += EdField(
                "ssMethod", "روش رمزنگاری", "Cipher method", value = s.shadowsocksMethod ?: "aes-256-gcm",
                options = opts(*SS_METHODS.map { it to it }.toTypedArray(), current = s.shadowsocksMethod.orEmpty()),
            )
            cred += EdField("userId", "رمز Shadowsocks", "Shadowsocks password", secret = true, value = s.userId)
        }
        Protocol.SOCKS, Protocol.HTTP -> {
            cred += EdField("username", "نام کاربری", "Username", value = s.username)
            cred += EdField("userId", "رمز عبور", "Password", secret = true, value = s.userId)
        }
        Protocol.HYSTERIA -> {
            cred += EdField(
                "secretKey", "رمز Hysteria", "Hysteria password", secret = true,
                value = s.secretKey.ifBlank { s.userId },
            )
            cred += EdField("obfsPassword", "رمز Obfuscation (Salamander)", "Obfs password", secret = true, value = s.obfsPassword.orEmpty())
            cred += EdField("portHopping", "پورت‌های پرش (mport)", "Port hopping (mport)", hint = "20000-30000", value = s.portHopping.orEmpty())
            cred += EdField("hopInterval", "فاصله پرش پورت", "Hop interval", hint = "30s", value = s.hopInterval.orEmpty())
            cred += EdField("bandwidthUp", "پهنای باند آپلود (Mbps)", "Upload bandwidth (Mbps)", numeric = true, value = s.bandwidthUp.orEmpty())
            cred += EdField("bandwidthDown", "پهنای باند دانلود (Mbps)", "Download bandwidth (Mbps)", numeric = true, value = s.bandwidthDown.orEmpty())
        }
        Protocol.WIREGUARD, Protocol.AMNEZIAWG -> {
            cred += EdField("secretKey", "کلید خصوصی", "Private key", secret = true, value = s.secretKey)
            cred += EdField("peerPublicKey", "کلید عمومی سرور", "Peer public key", secret = true, value = s.peerPublicKey)
            cred += EdField("preSharedKey", "کلید پیش‌اشتراکی (PSK)", "Pre-shared key", secret = true, value = s.preSharedKey.orEmpty())
            cred += EdField("localAddresses", "آدرس‌های محلی (با ویرگول)", "Local addresses (comma separated)", hint = "10.2.0.2/32", value = s.localAddresses.joinToString(","))
            cred += EdField("allowedIps", "AllowedIPs (با ویرگول)", "AllowedIPs (comma separated)", hint = "0.0.0.0/0,::/0", value = s.allowedIps.joinToString(","))
            cred += EdField("reserved", "Reserved", value = s.reserved.orEmpty())
            cred += EdField("wireguardMtu", "MTU", numeric = true, hint = "1280", value = s.wireguardMtu?.toString().orEmpty())
            cred += EdField("wireguardKeepalive", "Keepalive (ثانیه)", "Keepalive (seconds)", numeric = true, value = s.wireguardKeepalive?.toString().orEmpty())
            cred += EdField("dnsServers", "DNS (با ویرگول)", "DNS (comma separated)", hint = "1.1.1.1,8.8.8.8", value = s.dnsServers.joinToString(","))
        }
        Protocol.MASQUE -> {
            cred += EdField("username", "نام کاربری", "Username", value = s.username)
            cred += EdField("userId", "شناسه/رمز MASQUE", "MASQUE id/password", secret = true, value = s.userId)
            cred += EdField("secretKey", "کلید خصوصی WARP", "WARP private key", secret = true, value = s.secretKey)
            cred += EdField("peerPublicKey", "کلید عمومی", "Public key", secret = true, value = s.peerPublicKey)
            cred += EdField("localAddresses", "آدرس‌های محلی (با ویرگول)", "Local addresses (comma separated)", value = s.localAddresses.joinToString(","))
            cred += EdField("dnsServers", "DNS (با ویرگول)", "DNS (comma separated)", value = s.dnsServers.joinToString(","))
        }
    }

    val groups = mutableListOf(commonGroup(profile, withAddressPort = true))
    groups += EdGroup("اعتبارنامه و کلیدها", "Credentials & keys", fields = cred)

    if (p.supportsTransport || p == Protocol.SOCKS || p == Protocol.HTTP || p == Protocol.MASQUE) {
        val t = s.transport
        val fields = mutableListOf<EdField>()
        if (p.supportsTransport) {
            fields += EdField(
                "network", "نوع انتقال (Network)", "Transport network", value = t.network,
                options = opts(*NETWORKS.map { it to it.uppercase() }.toTypedArray(), current = t.network),
            )
        }
        fields += EdField("host", "Host", value = t.host.orEmpty())
        fields += EdField("path", "Path", value = t.path.orEmpty())
        if (p.supportsTransport) {
            fields += EdField("serviceName", "نام سرویس gRPC", "gRPC service name", value = t.serviceName.orEmpty())
            fields += EdField("authority", "Authority", value = t.authority.orEmpty())
            fields += EdField("mode", "Mode", hint = "gun / multi / packet-up…", value = t.mode.orEmpty())
            fields += EdField("headerType", "Header type", hint = "none / http / srtp…", value = t.headerType.orEmpty())
            fields += EdField("seed", "Seed (KCP)", value = t.seed.orEmpty())
            fields += EdField("kcpMtu", "KCP MTU", numeric = true, value = t.kcpMtu?.toString().orEmpty())
            fields += EdField("kcpTti", "KCP TTI", numeric = true, value = t.kcpTti?.toString().orEmpty())
            fields += EdField(
                "quicSecurity", "QUIC security", value = t.quicSecurity.orEmpty(),
                disabledFa = "در لینک سرور ذخیره نمی‌شود؛ برای تغییرش کانفیگ JSON را ویرایش کنید.",
                disabledEn = "Not stored in the server link; edit the JSON config to change it.",
            )
            fields += EdField(
                "quicKey", "QUIC key", secret = true, value = t.quicKey.orEmpty(),
                disabledFa = "در لینک سرور ذخیره نمی‌شود؛ برای تغییرش کانفیگ JSON را ویرایش کنید.",
                disabledEn = "Not stored in the server link; edit the JSON config to change it.",
            )
        }
        fields += EdField("xhttpExtra", "XHTTP Extra (JSON)", multi = true, value = t.xhttpExtra.orEmpty())
        fields += EdField("headers", "Headers (JSON)", multi = true, value = t.headers.orEmpty())
        if (p.supportsTransport) {
            fields += EdField("xdriveSettings", "XDrive settings (JSON)", multi = true, value = t.xdriveSettings.orEmpty())
        }
        fields += EdField("finalMask", "FinalMask / Fragment (fm)", value = t.finalMask.orEmpty())
        if (p.supportsTransport) {
            fields += EdField("dialMode", "Dial mode", hint = "Decoy222.auto.… / oob.0,0", value = t.dialMode.orEmpty())
        }
        groups += EdGroup("انتقال", "Transport", fields = fields)
    }

    if (p.supportsTransport || p == Protocol.HYSTERIA || p == Protocol.MASQUE ||
        p == Protocol.SOCKS || p == Protocol.HTTP
    ) {
        val tls = s.tls
        val fields = mutableListOf<EdField>()
        if (p != Protocol.HYSTERIA && p != Protocol.MASQUE) {
            val secs = if (p == Protocol.VLESS || p == Protocol.VMESS || p == Protocol.TROJAN) {
                listOf("" to "None", "tls" to "TLS", "reality" to "REALITY")
            } else {
                listOf("" to "None", "tls" to "TLS")
            }
            fields += EdField(
                "security", "امنیت (Security)", "Security", value = tls.security,
                options = opts(*secs.toTypedArray(), current = tls.security),
            )
        }
        fields += EdField("sni", "SNI", value = tls.sni.orEmpty())
        fields += EdField(
            "fingerprint", "اثر انگشت TLS (Fingerprint)", "TLS fingerprint", value = tls.fingerprint.orEmpty(),
            options = opts(
                *FINGERPRINTS.map { it to it.ifBlank { "None" } }.toTypedArray(),
                current = tls.fingerprint.orEmpty(),
            ),
        )
        fields += EdField("alpn", "ALPN", hint = "h3,h2,http/1.1", value = tls.alpn.orEmpty())
        if (p == Protocol.VLESS || p == Protocol.VMESS || p == Protocol.TROJAN) {
            fields += EdField("publicKey", "کلید عمومی REALITY (pbk)", "REALITY public key (pbk)", secret = true, value = tls.publicKey.orEmpty())
            fields += EdField("shortId", "Short ID (sid)", value = tls.shortId.orEmpty())
            fields += EdField("spiderX", "SpiderX (spx)", value = tls.spiderX.orEmpty())
            fields += EdField("mldsa65Verify", "ML-DSA-65 verify (pqv)", secret = true, value = tls.mldsa65Verify.orEmpty())
        }
        fields += EdField("ech", "ECH config list", secret = true, value = tls.echConfigList.orEmpty())
        fields += EdField("cipherSuites", "Cipher suites", value = tls.cipherSuites.orEmpty())
        fields += EdField("verifyPeerCertByName", "Verify peer cert by name (vcn)", value = tls.verifyPeerCertByName.orEmpty())
        fields += EdField("pinnedCert", "اثر انگشت گواهی پین‌شده (SHA256)", "Pinned cert SHA256", value = s.pinnedCertSha256.orEmpty())
        groups += EdGroup(
            "امنیت و TLS", "Security & TLS", fields = fields,
            toggles = listOf(
                EdToggle(
                    "allowInsecure", "Allow insecure", summaryFa = "رد کردن بررسی گواهی TLS (ناامن)",
                    summaryEn = "Skip TLS certificate verification (unsafe)", checked = tls.allowInsecure,
                ),
            ),
        )
    }

    if (p == Protocol.AMNEZIAWG) {
        groups += EdGroup(
            "ضد فیلتر AmneziaWG", "AmneziaWG obfuscation",
            summaryFa = "Jc/Jmin/Jmax و بقیه پارامترهای AWG؛ خالی یعنی بدون آن پارامتر",
            summaryEn = "AWG junk/header parameters; empty means unset",
            fields = AwgConfig.KEYS.map { key ->
                EdField(
                    "awg:$key", AwgConfig.CONF_NAME[key] ?: key,
                    numeric = key !in listOf("i1", "i2", "i3", "i4", "i5", "header_protection_key"),
                    secret = key == "header_protection_key",
                    value = s.awg[key],
                )
            },
        )
    }
    if (p.isWireguardFamily) {
        groups += EdGroup(
            "موتور اجرا", "Core",
            fields = listOf(
                EdField("finalMaskWg", "FinalMask (fm)", value = s.transport.finalMask.orEmpty()),
            ),
            toggles = listOf(
                EdToggle(
                    "runOnSingBox", "اجرا روی sing-box", "Run on sing-box",
                    summaryFa = "WireGuard ساده روی sing-box اجرا می‌شود؛ AmneziaWG روی Xray",
                    summaryEn = "Plain WireGuard runs on sing-box; AmneziaWG on Xray",
                    checked = s.runOnSingBox,
                ),
            ),
        )
    } else {
        groups += EdGroup(
            "موتور اجرا", "Core",
            toggles = listOf(
                EdToggle(
                    "runOnSingBox", "اجرا روی sing-box", "Run on sing-box",
                    summaryFa = "به‌جای Xray با هسته sing-box وصل شود",
                    summaryEn = "Connect with the sing-box core instead of Xray",
                    checked = s.runOnSingBox,
                ),
            ),
        )
    }
    return EdSpec(groups)
}

// --- JSON / sing-box profiles ------------------------------------------------

private val SECRET_JSON_KEYS = listOf("password", "private_key", "uuid", "token", "secret", "key", "psk")
private val NUMERIC_JSON_KEYS = setOf(
    "server_port", "port", "mtu", "persistent_keepalive_interval", "alter_id", "version",
    "up_mbps", "down_mbps", "fragment", "mss_fix", "replay_window",
)

/** The first server object (endpoint or outbound) inside a sing-box JSON text. */
private fun jsonTarget(root: JsonElement): JsonObject? = when (root) {
    is JsonObject -> {
        val endpoints = (root["endpoints"] as? JsonArray)?.mapNotNull { it as? JsonObject }.orEmpty()
        val outbounds = (root["outbounds"] as? JsonArray)?.mapNotNull { it as? JsonObject }.orEmpty()
        endpoints.firstOrNull()
            ?: outbounds.firstOrNull {
                (it["type"] as? JsonPrimitive)?.contentOrNull !in
                    setOf("direct", "block", "dns", "selector", "urltest", "bridge")
            }
            ?: root.takeIf { it.containsKey("type") }
    }
    is JsonArray -> root.mapNotNull { it as? JsonObject }.firstOrNull()
    else -> null
}

private fun scalarFields(prefix: String, obj: JsonObject, skip: Set<String>): Pair<List<EdField>, List<EdToggle>> {
    val fields = mutableListOf<EdField>()
    val toggles = mutableListOf<EdToggle>()
    obj.entries.sortedBy { it.key }.forEach { (key, el) ->
        if (key in skip) return@forEach
        val prim = el as? JsonPrimitive ?: return@forEach
        val fullKey = "json:$prefix$key"
        when {
            prim.booleanOrNull != null -> toggles += EdToggle(fullKey, prefix + key, checked = prim.booleanOrNull == true)
            prim.isString -> fields += EdField(
                fullKey, prefix + key,
                secret = SECRET_JSON_KEYS.any { key.contains(it) },
                numeric = key in NUMERIC_JSON_KEYS,
                value = prim.contentOrNull.orEmpty(),
            )
            else -> fields += EdField(
                fullKey, prefix + key, numeric = true, value = prim.contentOrNull.orEmpty(),
            )
        }
    }
    return fields to toggles
}

private fun jsonSpec(profile: VpnProfile, json: String, singBox: Boolean): EdSpec {
    val root = runCatching { Json.parseToJsonElement(json) }.getOrNull()
    val target = root?.let { jsonTarget(it) }
    val type = (target?.get("type") as? JsonPrimitive)?.contentOrNull.orEmpty()
    val isOvpn = type == SingBoxJson.OPENVPN_TYPE || type == "openvpn"
    val groups = mutableListOf(commonGroup(profile, withAddressPort = true))
    if (target != null) {
        val (fields, toggles) = scalarFields("", target, skip = setOf("type"))
        val allFields = fields.toMutableList()
        // OpenVPN: username/password always present as fields, even when the
        // stored endpoint has none yet (the auth-user-pass case).
        if (isOvpn) {
            if (allFields.none { it.key == "json:username" }) {
                allFields += EdField("json:username", "نام کاربری OpenVPN", "OpenVPN username", value = "")
            }
            if (allFields.none { it.key == "json:password" }) {
                allFields += EdField("json:password", "رمز OpenVPN", "OpenVPN password", secret = true, value = "")
            }
            if (allFields.none { it.key == "json:network" }) {
                allFields += EdField(
                    "json:network", "شبکه (UDP/TCP)", "Network (UDP/TCP)", value = "udp",
                    options = listOf("udp" to "UDP", "tcp" to "TCP"),
                )
            }
        }
        val nested = mutableListOf<EdField>()
        val nestedToggles = mutableListOf<EdToggle>()
        listOf("tls", "transport", "multiplex", "obfs", "udp_over_tcp").forEach { section ->
            (target[section] as? JsonObject)?.let { obj ->
                val (f, t) = scalarFields("$section.", obj, skip = emptySet())
                nested += f; nestedToggles += t
            }
        }
        ((target["peers"] as? JsonArray)?.firstOrNull() as? JsonObject)?.let { peer ->
            val (f, t) = scalarFields("peer.", peer, skip = emptySet())
            nested += f; nestedToggles += t
        }
        val sorted = allFields.sortedWith(
            compareBy(
                {
                    when (it.key) {
                        "json:username" -> 0; "json:password" -> 1; "json:server" -> 2
                        "json:server_port" -> 3; "json:tag" -> 4; else -> 5
                    }
                },
                { it.key },
            ),
        )
        groups += EdGroup(
            if (isOvpn) "OpenVPN" else "فیلدهای سرور", if (isOvpn) "OpenVPN" else "Server fields",
            summaryFa = if (isOvpn) "نام و رمز OpenVPN، آدرس، پورت، شبکه و MTU همین‌جا ویرایش می‌شود"
            else "فیلدهای همین ${if (singBox) "sing-box" else "JSON"}؛ خالی کردن یک فیلد آن را حذف می‌کند",
            summaryEn = "Fields of this config; clearing a field removes it",
            fields = sorted, toggles = toggles,
        )
        if (nested.isNotEmpty() || nestedToggles.isNotEmpty()) {
            groups += EdGroup("TLS و انتقال", "TLS & transport", fields = nested, toggles = nestedToggles)
        }
    }
    groups += EdGroup(
        if (singBox) "JSON کامل sing-box" else "JSON کامل", if (singBox) "Full sing-box JSON" else "Full JSON",
        summaryFa = "اگر JSON را دستی عوض کنید، همان نسخه ذخیره می‌شود و فیلدهای بالا روی آن اعمال نمی‌شوند",
        summaryEn = "If you edit the JSON by hand, that exact text is saved",
        fields = listOf(EdField("rawJson", "JSON", multi = true, secret = true, value = json)),
    )
    return EdSpec(groups)
}

// --- Engine settings profiles --------------------------------------------------

private fun engineSpec(profile: VpnProfile): EdSpec {
    val groups = mutableListOf(commonGroup(profile, withAddressPort = false))
    when (val src = profile.source) {
        is ProfileSource.Psiphon -> groups += EdGroup(
            "تنظیمات Psiphon", "Psiphon settings",
            fields = listOf(
                EdField("country", "کشور (کد دوحرفی)", "Country (2-letter code)", hint = "DE", value = src.settings.country),
                EdField(
                    "mode", "حالت", "Mode", value = src.settings.mode,
                    options = opts("auto" to "Auto", "cdn" to "CDN", "direct" to "Direct", current = src.settings.mode),
                ),
                EdField("cdnIps", "IPهای CDN (با ویرگول)", "CDN IPs (comma separated)", value = src.settings.cdnIps),
                EdField("cdnSni", "SNI CDN", "CDN SNI", value = src.settings.cdnSni),
            ),
        )
        is ProfileSource.DnsTunnel -> {
            val s = src.settings
            groups += EdGroup(
                "تونل DNS", "DNS tunnel",
                fields = listOf(
                    EdField(
                        "engine", "موتور", "Engine", value = s.engine,
                        options = opts(
                            DnsTunnelProfile.ENGINE_DNSTT to "DNSTT",
                            DnsTunnelProfile.ENGINE_VAYDNS to "VayDNS", current = s.engine,
                        ),
                    ),
                    EdField("domain", "دامنه تونل", "Tunnel domain", value = s.domain),
                    EdField("publicKey", "کلید عمومی", "Public key", secret = true, value = s.publicKey),
                    EdField(
                        "dnsTransport", "انتقال DNS", "DNS transport", value = s.dnsTransport,
                        options = opts(*DnsTunnelProfile.TRANSPORTS.toTypedArray(), current = s.dnsTransport),
                    ),
                    EdField("resolvers", "Resolverها (هر خط یکی)", "Resolvers (one per line)", multi = true, value = s.resolvers),
                    EdField("dohUrl", "آدرس DoH", "DoH URL", value = s.dohUrl),
                    EdField(
                        "resolverMode", "حالت Resolver", "Resolver mode", value = s.resolverMode,
                        options = opts(*DnsTunnelProfile.RESOLVER_MODES.toTypedArray(), current = s.resolverMode),
                    ),
                    EdField(
                        "recordType", "نوع رکورد", "Record type", value = s.recordType,
                        options = opts(*DnsTunnelProfile.RECORD_TYPES.map { it to it.uppercase() }.toTypedArray(), current = s.recordType),
                    ),
                    EdField("rrSpreadCount", "پخش Round-robin", "Round-robin spread", numeric = true, value = s.rrSpreadCount.toString()),
                    EdField("dnsPayloadSize", "اندازه Payload DNS", "DNS payload size", numeric = true, value = s.dnsPayloadSize.toString()),
                    EdField("maxQnameLen", "حداکثر طول QNAME", "Max QNAME length", numeric = true, value = s.maxQnameLen.toString()),
                    EdField("rps", "درخواست در ثانیه (RPS)", "Requests per second", value = s.rps.toString()),
                    EdField("socksUser", "نام کاربری SOCKS", "SOCKS username", value = s.socksUser),
                    EdField("socksPass", "رمز SOCKS", "SOCKS password", secret = true, value = s.socksPass),
                ),
                toggles = listOf(
                    EdToggle("dnsttCompat", "سازگاری DNSTT", "DNSTT compat", checked = s.dnsttCompat),
                    EdToggle("authoritative", "Resolver معتبر (Authoritative)", "Authoritative", checked = s.authoritative),
                    EdToggle("autoTune", "تنظیم خودکار (Auto-tune)", "Auto-tune", checked = s.autoTune),
                ),
            )
            groups += EdGroup(
                "اسکن و زمان‌بندی", "Scan & timing",
                summaryFa = "0 یعنی پیش‌فرض موتور",
                summaryEn = "0 means the engine default",
                fields = listOf(
                    EdField("idleTimeout", "Idle timeout", numeric = true, value = s.idleTimeout.toString()),
                    EdField("keepalive", "Keepalive", numeric = true, value = s.keepalive.toString()),
                    EdField("udpTimeout", "UDP timeout", numeric = true, value = s.udpTimeout.toString()),
                    EdField("maxNumLabels", "حداکثر Label", "Max labels", numeric = true, value = s.maxNumLabels.toString()),
                    EdField("clientIdSize", "اندازه Client ID", "Client ID size", numeric = true, value = s.clientIdSize.toString()),
                ),
            )
            groups += EdGroup(
                "SSH داخل تونل", "SSH over tunnel",
                fields = listOf(
                    EdField("sshHost", "میزبان SSH", "SSH host", value = s.sshHost),
                    EdField("sshPort", "پورت SSH", "SSH port", numeric = true, value = s.sshPort.toString()),
                    EdField("sshUsername", "نام کاربری SSH", "SSH username", value = s.sshUsername),
                    EdField(
                        "sshAuthType", "نوع احراز هویت SSH", "SSH auth type", value = s.sshAuthType,
                        options = opts(
                            DnsTunnelProfile.AUTH_PASSWORD to "Password",
                            DnsTunnelProfile.AUTH_KEY to "Key", current = s.sshAuthType,
                        ),
                    ),
                    EdField("sshPassword", "رمز SSH", "SSH password", secret = true, value = s.sshPassword),
                    EdField("sshPrivateKey", "کلید خصوصی SSH", "SSH private key", multi = true, secret = true, value = s.sshPrivateKey),
                    EdField("sshKeyPassphrase", "رمز کلید SSH", "SSH key passphrase", secret = true, value = s.sshKeyPassphrase),
                    EdField("sshHostKey", "Host key SSH", "SSH host key", value = s.sshHostKey),
                ),
                toggles = listOf(
                    EdToggle("sshEnabled", "SSH روشن", "SSH enabled", checked = s.sshEnabled),
                    EdToggle("forwardDnsThroughSsh", "عبور DNS از SSH", "Forward DNS through SSH", checked = s.forwardDnsThroughSsh),
                ),
            )
        }
        is ProfileSource.MasterDns -> {
            val s = src.settings
            groups += EdGroup(
                "تنظیمات MasterDNS", "MasterDNS settings",
                fields = listOf(
                    EdField("domains", "دامنه‌ها (هر خط یکی)", "Domains (one per line)", multi = true, value = s.domains),
                    EdField("encryptionKey", "کلید رمزنگاری", "Encryption key", secret = true, value = s.encryptionKey),
                    EdField("encryptionMethod", "روش رمزنگاری", "Encryption method", numeric = true, value = s.encryptionMethod.toString()),
                    EdField("resolvers", "Resolverها (هر خط یکی)", "Resolvers (one per line)", multi = true, value = s.resolvers),
                    EdField("listenPort", "پورت محلی", "Listen port", numeric = true, value = s.listenPort.toString()),
                    EdField("balancingStrategy", "استراتژی توازن", "Balancing strategy", numeric = true, value = s.balancingStrategy.toString()),
                    EdField("packetDuplication", "تکثیر بسته", "Packet duplication", numeric = true, value = s.packetDuplication.toString()),
                    EdField("compression", "فشرده‌سازی", "Compression", numeric = true, value = s.compression.toString()),
                    EdField("logLevel", "سطح لاگ", "Log level", value = s.logLevel),
                ),
                toggles = listOf(
                    EdToggle("autoDisableDeadResolvers", "غیرفعال‌کردن خودکار Resolver مرده", "Auto-disable dead resolvers", checked = s.autoDisableDeadResolvers),
                ),
            )
        }
        is ProfileSource.OpenConnect -> {
            val s = src.settings
            groups += EdGroup(
                "تنظیمات OpenConnect", "OpenConnect settings",
                fields = listOf(
                    EdField("server", "سرور", "Server", value = s.server),
                    EdField("protocol", "پروتکل", "Protocol", value = s.protocol),
                    EdField("username", "نام کاربری", "Username", value = s.username),
                    EdField("password", "رمز عبور", "Password", secret = true, value = s.password),
                    EdField("authgroup", "گروه احراز هویت", "Auth group", value = s.authgroup),
                    EdField("sni", "SNI", value = s.sni),
                    EdField("mtu", "MTU (0 = پیش‌فرض)", "MTU (0 = default)", numeric = true, value = s.mtu.toString()),
                    EdField("reconnectTimeoutSec", "مهلت اتصال مجدد (ثانیه)", "Reconnect timeout (s)", numeric = true, value = s.reconnectTimeoutSec.toString()),
                    EdField("proxy", "پروکسی", "Proxy", value = s.proxy),
                    EdField("proxyAuth", "احراز هویت پروکسی", "Proxy auth", secret = true, value = s.proxyAuth),
                    EdField("userAgent", "User-Agent", value = s.userAgent),
                    EdField("reportedOs", "سیستم‌عامل گزارش‌شده", "Reported OS", value = s.reportedOs),
                    EdField("tokenMode", "حالت توکن", "Token mode", value = s.tokenMode),
                    EdField("tokenSecret", "راز توکن", "Token secret", secret = true, value = s.tokenSecret),
                ),
                toggles = listOf(
                    EdToggle("disableDtls", "غیرفعال‌کردن DTLS", "Disable DTLS", checked = s.disableDtls),
                    EdToggle("disableIpv6", "غیرفعال‌کردن IPv6", "Disable IPv6", checked = s.disableIpv6),
                ),
            )
            groups += EdGroup(
                "گواهی‌ها", "Certificates",
                fields = listOf(
                    EdField("caCertPem", "گواهی CA (PEM)", "CA certificate (PEM)", multi = true, value = s.caCertPem),
                    EdField("serverCertSha256", "اثر انگشت گواهی سرور", "Server cert SHA256", value = s.serverCertSha256),
                    EdField("clientCertPem", "گواهی کاربر (PEM)", "Client certificate (PEM)", multi = true, value = s.clientCertPem),
                    EdField("clientKeyPem", "کلید کاربر (PEM)", "Client key (PEM)", multi = true, secret = true, value = s.clientKeyPem),
                    EdField("clientKeyPassword", "رمز کلید کاربر", "Client key password", secret = true, value = s.clientKeyPassword),
                    EdField("clientCertP12Base64", "گواهی P12 (Base64)", "Client P12 (Base64)", multi = true, secret = true, value = s.clientCertP12Base64),
                ),
            )
        }
        is ProfileSource.Ikev2 -> {
            val s = src.settings
            groups += EdGroup(
                "تنظیمات IKEv2", "IKEv2 settings",
                fields = listOf(
                    EdField("server", "سرور", "Server", value = s.server),
                    EdField("remoteId", "شناسه سرور (Remote ID)", "Remote ID", value = s.remoteId),
                    EdField("localId", "شناسه محلی (Local ID)", "Local ID", value = s.localId),
                    EdField(
                        "authType", "نوع احراز هویت", "Auth type", value = s.authType.name,
                        options = Ikev2Auth.entries.map { it.name to it.name },
                    ),
                    EdField("username", "نام کاربری", "Username", value = s.username),
                    EdField("password", "رمز عبور", "Password", secret = true, value = s.password),
                    EdField("psk", "کلید پیش‌اشتراکی (PSK)", "Pre-shared key", secret = true, value = s.psk),
                    EdField("userCertAlias", "نام مستعار گواهی کاربر", "User cert alias", value = s.userCertAlias),
                    EdField("ikeProposal", "پیشنهاد IKE", "IKE proposal", value = s.ikeProposal),
                    EdField("espProposal", "پیشنهاد ESP", "ESP proposal", value = s.espProposal),
                    EdField("mtu", "MTU", numeric = true, value = s.mtu.toString()),
                    EdField(
                        "engine", "موتور اجرا", "Engine", value = s.engine.name,
                        options = Ikev2Engine.entries.map { it.name to it.name },
                    ),
                ),
            )
            groups += EdGroup(
                "گواهی‌ها", "Certificates",
                fields = listOf(
                    EdField("caCertPem", "گواهی CA (PEM)", "CA certificate (PEM)", multi = true, value = s.caCertPem),
                    EdField("userCertPem", "گواهی کاربر (PEM)", "User certificate (PEM)", multi = true, value = s.userCertPem),
                    EdField("userKeyPem", "کلید کاربر (PEM)", "User key (PEM)", multi = true, secret = true, value = s.userKeyPem),
                ),
            )
        }
        is ProfileSource.Ssh -> {
            val s = src.settings
            groups += EdGroup(
                "تنظیمات SSH", "SSH settings",
                fields = listOf(
                    EdField("host", "میزبان", "Host", value = s.host),
                    EdField("port", "پورت", "Port", numeric = true, value = s.port.toString()),
                    EdField("username", "نام کاربری", "Username", value = s.username),
                    EdField(
                        "authType", "نوع احراز هویت", "Auth type", value = s.authType,
                        options = opts(
                            SshProfile.AUTH_PASSWORD to "Password",
                            SshProfile.AUTH_KEY to "Key", current = s.authType,
                        ),
                    ),
                    EdField("password", "رمز عبور", "Password", secret = true, value = s.password),
                    EdField("privateKey", "کلید خصوصی", "Private key", multi = true, secret = true, value = s.privateKey),
                    EdField("keyPassphrase", "رمز کلید", "Key passphrase", secret = true, value = s.keyPassphrase),
                    EdField("hostKey", "Host key", value = s.hostKey),
                ),
            )
        }
        is ProfileSource.SniSpoof -> {
            val s = src.settings
            groups += EdGroup(
                "تنظیمات SNI Spoof", "SNI spoof settings",
                fields = listOf(
                    EdField("fakeSni", "SNI جعلی", "Fake SNI", value = s.fakeSni),
                    EdField("cleanIp", "IP تمیز", "Clean IP", value = s.cleanIp),
                    EdField("link", "لینک/کانفیگ زیرین", "Underlying link/config", multi = true, secret = true, value = s.link),
                ),
            )
        }
        is ProfileSource.Carbon -> {
            val s = src.settings
            groups += EdGroup(
                "تنظیمات موتور", "Engine settings",
                fields = listOf(
                    EdField(
                        "engineProtocol", "موتور", "Engine", value = s.protocol,
                        disabledFa = "موتور داخلی برنامه است و اینجا عوض نمی‌شود.",
                        disabledEn = "Built-in engine; it cannot be changed here.",
                    ),
                    EdField("peer", "Endpoint / همتا", "Endpoint / peer", value = s.peer),
                    EdField("secondaryDns", "DNS دوم", "Secondary DNS", value = s.secondaryDns),
                ),
            )
            s.aether?.let { a ->
                groups += EdGroup(
                    "تنظیمات Aether و اسکن", "Aether & scan settings",
                    summaryFa = "پروتکل، اسکن، نویز، گره خروجی و زنجیره‌ها",
                    summaryEn = "Protocol, scan, noize, exit node and chains",
                    fields = listOf(
                        EdField("aetherProtocol", "پروتکل Aether", "Aether protocol", value = a.protocol),
                        EdField("scan", "حالت اسکن", "Scan mode", value = a.scan),
                        EdField("noize", "نویز (Noize)", "Noize", value = a.noize),
                        EdField("exitNode", "گره خروجی", "Exit node", value = a.exitNode),
                        EdField("exitNodeName", "نام گره خروجی", "Exit node name", value = a.exitNodeName),
                        EdField("exitNodeLink", "لینک گره خروجی", "Exit node link", secret = true, value = a.exitNodeLink),
                        EdField("finalMask", "FinalMask / Fragment", value = a.finalMask),
                        EdField("finalMaskJson", "FinalMask JSON", multi = true, value = a.finalMaskJson),
                        EdField("dialMode", "Dial mode", value = a.dialMode),
                        EdField("psiphonChain", "زنجیره Psiphon", "Psiphon chain", value = a.psiphonChain),
                        EdField("torChain", "زنجیره Tor", "Tor chain", value = a.torChain),
                        EdField("aetherAddress", "آدرس Endpoint", "Endpoint address", value = a.address),
                        EdField("aetherPort", "پورت Endpoint", "Endpoint port", numeric = true, value = a.port),
                        EdField("ipVersion", "نسخه IP", "IP version", value = a.ipVersion),
                        EdField("aetherTransport", "انتقال (h2/h3)", "Transport (h2/h3)", value = a.transport),
                        EdField("keepalive", "Keepalive", value = a.keepalive),
                        EdField("aetherDns", "DNS", value = a.dns),
                        EdField("masqueSni", "SNI MASQUE", "MASQUE SNI", value = a.masqueSni),
                        EdField("exitLoc", "موقعیت خروجی", "Exit location", value = a.exitLoc),
                        EdField("logLevel", "سطح لاگ", "Log level", value = a.logLevel),
                    ),
                    toggles = listOf(
                        EdToggle("fragment", "Fragment", checked = a.fragment),
                        EdToggle("quickReconnect", "اتصال مجدد سریع", "Quick reconnect", checked = a.quickReconnect),
                        EdToggle("stats", "آمار", "Stats", checked = a.stats),
                        EdToggle("ech", "ECH", checked = a.ech),
                    ),
                )
            }
        }
        is ProfileSource.ProxyChain -> groups += EdGroup(
            "زنجیره پروکسی", "Proxy chain",
            summaryFa = "شناسه سرورهای عضو، به ترتیب عبور، با ویرگول جدا شوند",
            summaryEn = "Member server ids in hop order, comma separated",
            fields = listOf(
                EdField("memberIds", "شناسه اعضا", "Member ids", multi = true, value = src.memberIds.joinToString(",")),
            ),
        )
        is ProfileSource.CrossChain -> groups += EdGroup(
            "زنجیره متقاطع", "Cross chain",
            summaryFa = "سرور داخلی از داخل سرور بیرونی وصل می‌شود",
            summaryEn = "The inner server connects through the outer one",
            fields = listOf(
                EdField("innerId", "شناسه سرور داخلی (خروجی)", "Inner (exit) server id", value = src.innerId),
                EdField("outerId", "شناسه سرور بیرونی (حامل)", "Outer (carrier) server id", value = src.outerId),
            ),
        )
        is ProfileSource.AutoSelect -> groups += EdGroup(
            "انتخاب خودکار", "Auto-select",
            fields = listOf(
                EdField(
                    "subscriptionId", "اشتراک", "Subscription", value = src.subscriptionId.orEmpty(),
                    disabledFa = "گروه انتخاب خودکار از لیست سرورها ساخته می‌شود و اینجا عوض نمی‌شود.",
                    disabledEn = "The auto-select group is built from the server list.",
                ),
            ),
        )
        is ProfileSource.Tor -> groups += EdGroup(
            "Tor",
            summaryFa = "Tor تنظیم سروری ندارد؛ پل‌ها از صفحه Tor عوض می‌شوند",
            summaryEn = "Tor has no server settings; bridges live on the Tor page",
        )
        is ProfileSource.Sealed -> groups += EdGroup(
            "کانفیگ قفل‌شده", "Sealed config",
            summaryFa = "محتوای کانفیگ قفل‌شده قابل ویرایش نیست؛ فقط نام، یادداشت و سنجاق عوض می‌شود",
            summaryEn = "Sealed contents cannot be edited; only name, note and pin change",
        )
        else -> Unit
    }
    return EdSpec(groups)
}

private fun editorSpec(profile: VpnProfile, repository: ConfigRepository): EdSpec {
    if (CarbonBuiltIns.isBuiltIn(profile)) {
        // merge() restores built-ins from ENTRIES on every start (only ping,
        // pin and usage survive), so editing their settings here would lie.
        val common = commonGroup(profile, withAddressPort = false)
        val lockedCommon = EdGroup(
            common.fa, common.en, common.summaryFa, common.summaryEn,
            fields = common.fields.map { field ->
                if (field.key == "name" || field.key == "note") {
                    EdField(
                        field.key, field.fa, field.en, value = field.value,
                        disabledFa = "سرور داخلی است؛ نام و یادداشتش با باز شدن برنامه برمی‌گردد.",
                        disabledEn = "Built-in server; name and note reset on restart.",
                    )
                } else {
                    field
                }
            },
            toggles = common.toggles,
        )
        return EdSpec(
            listOf(
                lockedCommon,
                EdGroup(
                    "سرور داخلی", "Built-in server",
                    summaryFa = "تنظیمات این موتور از صفحه خودش عوض می‌شود؛ اینجا فقط سنجاق و ساخت کپی کار می‌کند",
                    summaryEn = "This engine is configured on its own page; here only pin and duplicate work",
                ),
            ),
            noticeFa = "این سرور داخلی برنامه است و با هر بار باز شدن برنامه به تنظیمات خودش برمی‌گردد؛ " +
                "برای نسخه قابل ویرایش، «ساخت کپی» را بزنید.",
            noticeEn = "This is a built-in server and resets to its own settings on restart; " +
                "use Duplicate for an editable copy.",
        )
    }
    val linkServer = profile.linkServer
    return when {
        linkServer != null -> linkSpec(profile, linkServer)
        profile.source is ProfileSource.SingBox ->
            jsonSpec(profile, (profile.source as ProfileSource.SingBox).json, singBox = true)
        profile.source is ProfileSource.SingBoxConfig ->
            jsonSpec(profile, (profile.source as ProfileSource.SingBoxConfig).json, singBox = true)
        profile.source is ProfileSource.RawJson ->
            jsonSpec(profile, (profile.source as ProfileSource.RawJson).json, singBox = false)
        profile.source is ProfileSource.Link -> {
            // A link ConfigParser cannot read (sing-box-only scheme etc.):
            // edit the raw link text itself, validated by re-parsing on save.
            EdSpec(
                listOf(
                    commonGroup(profile, withAddressPort = true),
                    EdGroup(
                        "لینک سرور", "Server link",
                        fields = listOf(
                            EdField(
                                "rawLink", "لینک", "Link", multi = true, secret = true,
                                value = (profile.source as ProfileSource.Link).link,
                            ),
                        ),
                    ),
                ),
            )
        }
        else -> engineSpec(profile)
    }
}

// --- Build + validate ----------------------------------------------------------

private class Validator(val fa: Boolean, val errors: MutableList<String>) {
    fun err(faMsg: String, enMsg: String) {
        errors += if (fa) faMsg else enMsg
    }

    fun req(value: String, faLabel: String, enLabel: String): String {
        if (value.isBlank()) err("«$faLabel» خالی است و لازم است.", "“$enLabel” is empty and required.")
        return value.trim()
    }

    fun port(value: String, faLabel: String = "پورت", enLabel: String = "Port"): Int {
        val n = normalizeDigits(value).toIntOrNull()
        if (n == null || n !in 1..65535) {
            err("«$faLabel» باید عددی بین 1 تا 65535 باشد.", "“$enLabel” must be a number between 1 and 65535.")
            return 0
        }
        return n
    }

    /** Optional int: blank = null, garbage = named error. */
    fun optInt(value: String, faLabel: String, enLabel: String, range: IntRange? = null): Int? {
        if (value.isBlank()) return null
        val n = normalizeDigits(value).toIntOrNull()
        if (n == null || (range != null && n !in range)) {
            err(
                "«$faLabel» عدد معتبر نیست${range?.let { " (بین ${it.first} تا ${it.last})" } ?: ""}.",
                "“$enLabel” is not a valid number${range?.let { " (${it.first}–${it.last})" } ?: ""}.",
            )
            return null
        }
        return n
    }

    fun intOr(value: String, fallback: Int, faLabel: String, enLabel: String): Int =
        optInt(value, faLabel, enLabel) ?: fallback
}

private fun normalizeDigits(value: String): String = value.trim().map { c ->
    when (c) {
        in '۰'..'۹' -> '0' + (c - '۰')
        in '٠'..'٩' -> '0' + (c - '٠')
        else -> c
    }
}.joinToString("")

private fun VpnProfile.preserveFrom(old: VpnProfile, name: String, note: String?, pinned: Boolean): VpnProfile =
    copy(
        name = name,
        note = note?.takeIf { it.isNotBlank() },
        pinned = pinned,
        subscriptionId = old.subscriptionId,
        addedAt = old.addedAt,
        lastPingMs = old.lastPingMs,
        countryCode = old.countryCode,
        bytesDown = old.bytesDown,
        bytesUp = old.bytesUp,
        isLocked = old.isLocked,
        cdnDecoy = old.cdnDecoy,
    )

private fun buildEdited(
    profile: VpnProfile,
    texts: Map<String, String>,
    bools: Map<String, Boolean>,
    initialTexts: Map<String, String>,
    repository: ConfigRepository,
    fa: Boolean,
    errors: MutableList<String>,
): VpnProfile? {
    val v = Validator(fa, errors)
    fun t(key: String): String = texts[key].orEmpty()
    fun has(key: String): Boolean = texts.containsKey(key)
    val name = v.req(t("name"), "نام سرور", "Server name")
    val note = t("note").trim().takeIf { it.isNotBlank() }
    val pinned = bools["pinned"] ?: profile.pinned

    if (CarbonBuiltIns.isBuiltIn(profile)) {
        // Only the pin survives merge(); everything else is disabled in the UI.
        return profile.copy(pinned = pinned)
    }

    val linkServer = profile.linkServer
    if (linkServer != null) {
        return buildLinkEdited(profile, linkServer, texts, bools, name, note, pinned, v)
    }

    return when (val src = profile.source) {
        is ProfileSource.SingBox, is ProfileSource.SingBoxConfig, is ProfileSource.RawJson ->
            buildJsonEdited(profile, texts, bools, initialTexts, name, note, pinned, v)
        is ProfileSource.Link -> {
            val link = v.req(t("rawLink"), "لینک", "Link")
            val address = v.req(t("address"), "آدرس سرور", "Server address")
            v.port(t("port"))
            if (errors.isNotEmpty()) return null
            val rebuilt = runCatching {
                VpnProfile.fromAnyLink(link, profile.id, profile.addedAt, subscriptionId = profile.subscriptionId, name = name)
            }.getOrNull()
            if (rebuilt == null) {
                v.err("لینک ویرایش‌شده معتبر نیست؛ لینک را بررسی کنید.", "The edited link is not valid; check the link.")
                null
            } else {
                rebuilt.preserveFrom(profile, name, note, pinned)
                    .copy(address = address, cdnDecoy = bools["cdnDecoy"] ?: profile.cdnDecoy)
            }
        }
        else -> buildEngineEdited(profile, texts, bools, name, note, pinned, repository, v)
    }
}

private fun buildLinkEdited(
    profile: VpnProfile,
    s: ServerConfig,
    texts: Map<String, String>,
    bools: Map<String, Boolean>,
    name: String,
    note: String?,
    pinned: Boolean,
    v: Validator,
): VpnProfile? {
    fun t(key: String): String = texts[key].orEmpty()
    fun has(key: String): Boolean = texts.containsKey(key)
    fun opt(key: String, old: String?): String? =
        if (has(key)) t(key).trim().takeIf { it.isNotBlank() } else old

    val address = v.req(t("address"), "آدرس سرور", "Server address")
    val port = v.port(t("port"))
    when (s.protocol) {
        Protocol.VLESS, Protocol.VMESS -> v.req(t("userId"), "UUID", "UUID")
        Protocol.TROJAN -> v.req(t("userId"), "رمز Trojan", "Trojan password")
        Protocol.SHADOWSOCKS -> v.req(t("userId"), "رمز Shadowsocks", "Shadowsocks password")
        Protocol.HYSTERIA -> v.req(t("secretKey"), "رمز Hysteria", "Hysteria password")
        Protocol.WIREGUARD, Protocol.AMNEZIAWG -> {
            v.req(t("secretKey"), "کلید خصوصی", "Private key")
            v.req(t("peerPublicKey"), "کلید عمومی سرور", "Peer public key")
        }
        Protocol.MASQUE ->
            if (t("secretKey").isBlank() && t("userId").isBlank()) {
                v.err("برای MASQUE یا «کلید خصوصی WARP» یا «شناسه/رمز» لازم است.", "MASQUE needs a WARP private key or an id/password.")
            }
        Protocol.SOCKS, Protocol.HTTP -> Unit
    }
    val mtu = if (has("wireguardMtu")) v.optInt(t("wireguardMtu"), "MTU", "MTU", 576..9000) else s.wireguardMtu
    val keepalive = if (has("wireguardKeepalive")) {
        v.optInt(t("wireguardKeepalive"), "Keepalive", "Keepalive", 0..3600)
    } else {
        s.wireguardKeepalive
    }
    val alterId = if (has("alterId")) v.optInt(t("alterId"), "AlterId", "AlterId", 0..65535) else s.alterId
    val kcpMtu = if (has("kcpMtu")) v.optInt(t("kcpMtu"), "KCP MTU", "KCP MTU") else s.transport.kcpMtu
    val kcpTti = if (has("kcpTti")) v.optInt(t("kcpTti"), "KCP TTI", "KCP TTI") else s.transport.kcpTti
    if (has("bandwidthUp")) v.optInt(t("bandwidthUp"), "پهنای باند آپلود", "Upload bandwidth")
    if (has("bandwidthDown")) v.optInt(t("bandwidthDown"), "پهنای باند دانلود", "Download bandwidth")
    if (v.errors.isNotEmpty()) return null

    fun csv(key: String, old: List<String>): List<String> =
        if (has(key)) t(key).split(',', '\n').map { it.trim() }.filter { it.isNotEmpty() } else old

    val edited = s.copy(
        remark = name,
        address = address,
        port = port,
        userId = if (has("userId")) t("userId").trim() else s.userId,
        alterId = alterId,
        encryption = if (has("encryption")) t("encryption").trim().ifBlank { "none" } else s.encryption,
        vmessSecurity = if (has("vmessSecurity")) t("vmessSecurity").trim().ifBlank { "auto" } else s.vmessSecurity,
        flow = opt("flow", s.flow),
        shadowsocksMethod = if (has("ssMethod")) t("ssMethod").trim().ifBlank { "aes-256-gcm" } else s.shadowsocksMethod,
        username = if (has("username")) t("username").trim() else s.username,
        secretKey = if (has("secretKey")) t("secretKey").trim() else s.secretKey,
        peerPublicKey = if (has("peerPublicKey")) t("peerPublicKey").trim() else s.peerPublicKey,
        preSharedKey = opt("preSharedKey", s.preSharedKey),
        reserved = opt("reserved", s.reserved),
        wireguardMtu = mtu,
        wireguardKeepalive = keepalive,
        awg = if (s.protocol == Protocol.AMNEZIAWG) {
            AwgConfig(
                AwgConfig.KEYS.mapNotNull { key ->
                    t("awg:$key").trim().takeIf { it.isNotBlank() }?.let { key to it }
                }.toMap(),
            )
        } else {
            s.awg
        },
        obfsPassword = opt("obfsPassword", s.obfsPassword),
        portHopping = opt("portHopping", s.portHopping),
        hopInterval = opt("hopInterval", s.hopInterval),
        pinnedCertSha256 = opt("pinnedCert", s.pinnedCertSha256),
        localAddresses = csv("localAddresses", s.localAddresses),
        dnsServers = csv("dnsServers", s.dnsServers),
        allowedIps = csv("allowedIps", s.allowedIps),
        bandwidthUp = opt("bandwidthUp", s.bandwidthUp),
        bandwidthDown = opt("bandwidthDown", s.bandwidthDown),
        runOnSingBox = bools["runOnSingBox"] ?: s.runOnSingBox,
        transport = s.transport.copy(
            network = if (has("network")) t("network").trim().ifBlank { "tcp" } else s.transport.network,
            headerType = opt("headerType", s.transport.headerType),
            host = opt("host", s.transport.host),
            path = opt("path", s.transport.path),
            seed = opt("seed", s.transport.seed),
            mode = opt("mode", s.transport.mode),
            serviceName = opt("serviceName", s.transport.serviceName),
            authority = opt("authority", s.transport.authority),
            xhttpExtra = opt("xhttpExtra", s.transport.xhttpExtra),
            kcpMtu = kcpMtu,
            kcpTti = kcpTti,
            finalMask = when {
                has("finalMask") -> t("finalMask").trim().takeIf { it.isNotBlank() }
                has("finalMaskWg") -> t("finalMaskWg").trim().takeIf { it.isNotBlank() }
                else -> s.transport.finalMask
            },
            dialMode = opt("dialMode", s.transport.dialMode),
            headers = opt("headers", s.transport.headers),
            xdriveSettings = opt("xdriveSettings", s.transport.xdriveSettings),
        ),
        tls = s.tls.copy(
            security = if (has("security")) t("security").trim() else s.tls.security,
            sni = opt("sni", s.tls.sni),
            fingerprint = opt("fingerprint", s.tls.fingerprint),
            alpn = opt("alpn", s.tls.alpn),
            publicKey = opt("publicKey", s.tls.publicKey),
            shortId = opt("shortId", s.tls.shortId),
            spiderX = opt("spiderX", s.tls.spiderX),
            echConfigList = opt("ech", s.tls.echConfigList),
            cipherSuites = opt("cipherSuites", s.tls.cipherSuites),
            verifyPeerCertByName = opt("verifyPeerCertByName", s.tls.verifyPeerCertByName),
            mldsa65Verify = opt("mldsa65Verify", s.tls.mldsa65Verify),
            allowInsecure = bools["allowInsecure"] ?: s.tls.allowInsecure,
        ),
    )

    val link = ShareLink.build(edited)
    // The rebuilt link must parse back; never persist a link the app cannot read.
    val reparsed = runCatching { ConfigParser.parse(link) }.getOrNull()
    if (reparsed == null) {
        v.err(
            "از مقادیر ویرایش‌شده لینک معتبر ساخته نشد؛ فیلدها را بررسی کنید.",
            "The edited values do not build a valid link; check the fields.",
        )
        return null
    }
    var rebuilt = runCatching {
        VpnProfile.fromAnyLink(link, profile.id, profile.addedAt, subscriptionId = profile.subscriptionId, name = name)
    }.getOrNull()
    if (rebuilt == null) {
        v.err("لینک ساخته‌شده در برنامه خوانده نشد.", "The built link could not be read back.")
        return null
    }
    // Keep sing-box fragment extras (dns/route) the link itself does not carry.
    val oldSingBox = profile.source as? ProfileSource.SingBox
    val newSingBox = rebuilt.source as? ProfileSource.SingBox
    if (oldSingBox != null && newSingBox != null) {
        SingBoxLinks.fragmentExtras(oldSingBox.json)?.let { extras ->
            rebuilt = rebuilt.copy(source = newSingBox.copy(json = SingBoxLinks.withExtras(newSingBox.json, extras)))
        }
    }
    val rb = rebuilt ?: return null
    return rb.preserveFrom(profile, name, note, pinned)
        .copy(cdnDecoy = bools["cdnDecoy"] ?: profile.cdnDecoy)
}

private fun replaceJsonTarget(root: JsonElement, newTarget: JsonObject): JsonElement = when (root) {
    is JsonArray -> JsonArray(root.mapIndexed { i, el -> if (i == 0) newTarget else el })
    is JsonObject -> {
        val endpoints = (root["endpoints"] as? JsonArray)?.mapNotNull { it as? JsonObject }.orEmpty()
        val outbounds = (root["outbounds"] as? JsonArray)?.mapNotNull { it as? JsonObject }.orEmpty()
        when {
            endpoints.isNotEmpty() -> {
                val arr = root["endpoints"] as JsonArray
                var done = false
                JsonObject(root + ("endpoints" to JsonArray(arr.map { el ->
                    if (!done && el is JsonObject) { done = true; newTarget } else el
                })))
            }
            outbounds.isNotEmpty() -> {
                val arr = root["outbounds"] as JsonArray
                var done = false
                JsonObject(root + ("outbounds" to JsonArray(arr.map { el ->
                    val type = ((el as? JsonObject)?.get("type") as? JsonPrimitive)?.contentOrNull
                    if (!done && el is JsonObject &&
                        type !in setOf("direct", "block", "dns", "selector", "urltest", "bridge")
                    ) {
                        done = true; newTarget
                    } else {
                        el
                    }
                })))
            }
            else -> newTarget
        }
    }
    else -> newTarget
}

/** Patch address/port inside an Xray raw JSON (settings.vnext[0] / servers[0]). */
private fun patchRawAddressPort(root: JsonElement, address: String, port: Int): JsonElement? {
    val obj = root as? JsonObject ?: return null
    val outbounds = (obj["outbounds"] as? JsonArray) ?: return null
    var patched = false
    val fixed = JsonArray(outbounds.map { el ->
        val outbound = el as? JsonObject ?: return@map el
        if (patched) return@map el
        val settings = outbound["settings"] as? JsonObject ?: return@map el
        val listKey = when {
            settings["vnext"] is JsonArray -> "vnext"
            settings["servers"] is JsonArray -> "servers"
            else -> return@map el
        }
        val list = settings[listKey] as JsonArray
        val first = list.firstOrNull() as? JsonObject ?: return@map el
        patched = true
        val newFirst = JsonObject(
            first + mapOf("address" to JsonPrimitive(address), "port" to JsonPrimitive(port)),
        )
        JsonObject(
            outbound + ("settings" to JsonObject(
                settings + (listKey to JsonArray(list.mapIndexed { i, e -> if (i == 0) newFirst else e })),
            )),
        )
    })
    return if (patched) JsonObject(obj + ("outbounds" to fixed)) else null
}

private fun buildJsonEdited(
    profile: VpnProfile,
    texts: Map<String, String>,
    bools: Map<String, Boolean>,
    initialTexts: Map<String, String>,
    name: String,
    note: String?,
    pinned: Boolean,
    v: Validator,
): VpnProfile? {
    fun t(key: String): String = texts[key].orEmpty()
    val src = profile.source
    val singBox = src is ProfileSource.SingBox || src is ProfileSource.SingBoxConfig
    val originalJson = when (src) {
        is ProfileSource.SingBox -> src.json
        is ProfileSource.SingBoxConfig -> src.json
        is ProfileSource.RawJson -> src.json
        else -> ""
    }
    val rawEdited = t("rawJson").trim() != originalJson.trim()
    val address = v.req(t("address"), "آدرس سرور", "Server address")
    val portText = t("port")
    val port = if (portText.isBlank()) profile.port else v.port(portText)

    val finalJson: String
    if (rawEdited) {
        finalJson = t("rawJson").trim()
        if (runCatching { Json.parseToJsonElement(finalJson) }.getOrNull() == null) {
            v.err("JSON ویرایش‌شده معتبر نیست.", "The edited JSON is not valid.")
            return null
        }
    } else {
        val root = runCatching { Json.parseToJsonElement(originalJson) }.getOrNull()
        val target = root?.let { jsonTarget(it) }
        if (root == null || target == null) {
            v.err("JSON ذخیره‌شده خوانده نشد؛ خود JSON را ویرایش کنید.", "The stored JSON could not be read; edit the JSON itself.")
            return null
        }
        val type = (target["type"] as? JsonPrimitive)?.contentOrNull.orEmpty()
        val isOvpn = type == SingBoxJson.OPENVPN_TYPE || type == "openvpn"
        if (isOvpn) {
            v.req(t("json:username"), "نام کاربری OpenVPN", "OpenVPN username")
            v.req(t("json:password"), "رمز OpenVPN", "OpenVPN password")
        }
        // Apply scalar fields; a cleared field removes its key.
        val newTarget = target.toMutableMap()
        val nested = mutableMapOf<String, MutableMap<String, JsonElement>>()
        texts.keys.filter { it.startsWith("json:") }.forEach { key ->
            val path = key.removePrefix("json:")
            val value = t(key).trim()
            val section = path.substringBefore('.', "")
            val leaf = path.substringAfter('.', path)
            val into: MutableMap<String, JsonElement> = if (section.isEmpty() || section == leaf) {
                newTarget
            } else {
                nested.getOrPut(section) {
                    ((target[section] as? JsonObject)?.toMutableMap() ?: mutableMapOf())
                }
            }
            val jsonKey = if (section.isEmpty() || section == leaf) path else leaf
            when {
                value.isBlank() -> into.remove(jsonKey)
                jsonKey in NUMERIC_JSON_KEYS || jsonKey == "server_port" -> {
                    val n = normalizeDigits(value).toIntOrNull()
                    if (n == null) {
                        v.err("«$path» باید عدد باشد.", "“$path” must be a number.")
                    } else {
                        into[jsonKey] = JsonPrimitive(n)
                    }
                }
                else -> into[jsonKey] = JsonPrimitive(value)
            }
        }
        bools.keys.filter { it.startsWith("json:") }.forEach { key ->
            val path = key.removePrefix("json:")
            val section = path.substringBefore('.', "")
            val leaf = path.substringAfter('.', path)
            if (section.isEmpty() || section == leaf) {
                newTarget[path] = JsonPrimitive(bools[key] ?: false)
            } else {
                nested.getOrPut(section) {
                    ((target[section] as? JsonObject)?.toMutableMap() ?: mutableMapOf())
                }[leaf] = JsonPrimitive(bools[key] ?: false)
            }
        }
        nested.forEach { (section, map) ->
            if (section == "peer") {
                val peers = (target["peers"] as? JsonArray)?.toMutableList() ?: mutableListOf()
                if (peers.isNotEmpty()) {
                    peers[0] = JsonObject(map)
                    newTarget["peers"] = JsonArray(peers)
                }
            } else {
                newTarget[section] = JsonObject(map)
            }
        }
        // Common address/port fields win over the JSON copies of themselves.
        val addressChanged = address != profile.address
        val portChanged = port != profile.port && port > 0
        if (addressChanged || portChanged) {
            when {
                newTarget.containsKey("server") || isOvpn -> {
                    newTarget["server"] = JsonPrimitive(address)
                    if (port > 0) newTarget["server_port"] = JsonPrimitive(port)
                }
                newTarget.containsKey("peers") -> {
                    val peers = (newTarget["peers"] as? JsonArray)?.toMutableList()
                    val peer = peers?.firstOrNull() as? JsonObject
                    if (peers != null && peer != null) {
                        peers[0] = JsonObject(
                            peer + mapOf(
                                "address" to JsonPrimitive(address),
                                "port" to JsonPrimitive(port),
                            ),
                        )
                        newTarget["peers"] = JsonArray(peers)
                    }
                }
                !singBox -> {
                    // Raw Xray JSON: patched below, outside the target object.
                }
                else -> v.err(
                    "آدرس/پورت در این JSON پیدا نشد؛ خود JSON را ویرایش کنید.",
                    "Address/port not found in this JSON; edit the JSON itself.",
                )
            }
        }
        if (v.errors.isNotEmpty()) return null
        var newRoot = replaceJsonTarget(root, JsonObject(newTarget))
        if (!singBox && (addressChanged || portChanged)) {
            val patched = patchRawAddressPort(newRoot, address, port)
            if (patched == null) {
                v.err(
                    "آدرس/پورت در این JSON پیدا نشد؛ خود JSON را ویرایش کنید.",
                    "Address/port not found in this JSON; edit the JSON itself.",
                )
                return null
            }
            newRoot = patched
        }
        val pretty = Json { prettyPrint = true }
        finalJson = pretty.encodeToString(JsonElement.serializer(), newRoot)
    }
    if (v.errors.isNotEmpty()) return null

    val rebuilt: VpnProfile? = when (src) {
        is ProfileSource.SingBox -> {
            if (SingBoxJson.shapeOf(finalJson) == SingBoxJson.Shape.None) {
                v.err("JSON sing-box معتبر نیست.", "Not a valid sing-box JSON.")
                null
            } else {
                val server = SingBoxJson.servers(finalJson).firstOrNull()
                if (server == null) {
                    v.err("در JSON سروری پیدا نشد.", "No server found in the JSON.")
                    null
                } else {
                    // The stored fragment is the first server's fragment, as at import.
                    VpnProfile.fromSingBox(server, profile.id, profile.addedAt, profile.subscriptionId, name)
                }
            }
        }
        is ProfileSource.SingBoxConfig -> {
            if (SingBoxJson.shapeOf(finalJson) == SingBoxJson.Shape.None) {
                v.err("JSON sing-box معتبر نیست.", "Not a valid sing-box JSON.")
                null
            } else {
                VpnProfile.fromSingBoxConfig(finalJson, profile.id, profile.addedAt, name, profile.subscriptionId)
            }
        }
        is ProfileSource.RawJson -> {
            val built = VpnProfile.fromRawJson(finalJson, profile.id, profile.addedAt, name, profile.subscriptionId)
            if (runCatching { built.toXrayConfigJson() }.isFailure) {
                v.err("این JSON کانفیگ Xray معتبر نمی‌سازد.", "This JSON does not build a valid Xray config.")
                null
            } else {
                built
            }
        }
        else -> null
    }
    return rebuilt?.preserveFrom(profile, name, note, pinned)
}

private fun buildEngineEdited(
    profile: VpnProfile,
    texts: Map<String, String>,
    bools: Map<String, Boolean>,
    name: String,
    note: String?,
    pinned: Boolean,
    repository: ConfigRepository,
    v: Validator,
): VpnProfile? {
    fun t(key: String): String = texts[key].orEmpty()
    fun b(key: String, fallback: Boolean): Boolean = bools[key] ?: fallback
    val built: VpnProfile? = when (val src = profile.source) {
        is ProfileSource.Psiphon -> VpnProfile.fromPsiphon(
            PsiphonProfile(
                country = t("country").trim().uppercase(),
                mode = t("mode").trim().ifBlank { "auto" },
                cdnIps = t("cdnIps").trim(),
                cdnSni = t("cdnSni").trim(),
            ),
            profile.id, profile.addedAt, name,
        )
        is ProfileSource.DnsTunnel -> {
            v.req(t("domain"), "دامنه تونل", "Tunnel domain")
            v.req(t("publicKey"), "کلید عمومی", "Public key")
            val rps = normalizeDigits(t("rps")).toDoubleOrNull()
            if (rps == null) v.err("«درخواست در ثانیه» عدد معتبر نیست.", "“Requests per second” is not a valid number.")
            VpnProfile.fromDnsTunnel(
                src.settings.copy(
                    engine = t("engine").trim().ifBlank { src.settings.engine },
                    domain = t("domain").trim(),
                    publicKey = t("publicKey").trim(),
                    dnsttCompat = b("dnsttCompat", src.settings.dnsttCompat),
                    dnsTransport = t("dnsTransport").trim().ifBlank { src.settings.dnsTransport },
                    resolvers = t("resolvers").trim(),
                    dohUrl = t("dohUrl").trim(),
                    resolverMode = t("resolverMode").trim().ifBlank { src.settings.resolverMode },
                    rrSpreadCount = v.intOr(t("rrSpreadCount"), src.settings.rrSpreadCount, "پخش Round-robin", "Round-robin spread"),
                    authoritative = b("authoritative", src.settings.authoritative),
                    autoTune = b("autoTune", src.settings.autoTune),
                    dnsPayloadSize = v.intOr(t("dnsPayloadSize"), src.settings.dnsPayloadSize, "اندازه Payload DNS", "DNS payload size"),
                    recordType = t("recordType").trim().ifBlank { src.settings.recordType },
                    maxQnameLen = v.intOr(t("maxQnameLen"), src.settings.maxQnameLen, "حداکثر طول QNAME", "Max QNAME length"),
                    rps = rps ?: src.settings.rps,
                    idleTimeout = v.intOr(t("idleTimeout"), src.settings.idleTimeout, "Idle timeout", "Idle timeout"),
                    keepalive = v.intOr(t("keepalive"), src.settings.keepalive, "Keepalive", "Keepalive"),
                    udpTimeout = v.intOr(t("udpTimeout"), src.settings.udpTimeout, "UDP timeout", "UDP timeout"),
                    maxNumLabels = v.intOr(t("maxNumLabels"), src.settings.maxNumLabels, "حداکثر Label", "Max labels"),
                    clientIdSize = v.intOr(t("clientIdSize"), src.settings.clientIdSize, "اندازه Client ID", "Client ID size"),
                    socksUser = t("socksUser").trim(),
                    socksPass = t("socksPass"),
                    sshEnabled = b("sshEnabled", src.settings.sshEnabled),
                    sshHost = t("sshHost").trim(),
                    sshPort = v.port(t("sshPort"), "پورت SSH", "SSH port"),
                    sshUsername = t("sshUsername").trim(),
                    sshPassword = t("sshPassword"),
                    sshAuthType = t("sshAuthType").trim().ifBlank { src.settings.sshAuthType },
                    sshPrivateKey = t("sshPrivateKey").trim(),
                    sshKeyPassphrase = t("sshKeyPassphrase"),
                    sshHostKey = t("sshHostKey").trim(),
                    forwardDnsThroughSsh = b("forwardDnsThroughSsh", src.settings.forwardDnsThroughSsh),
                ),
                profile.id, profile.addedAt, name,
            )
        }
        is ProfileSource.MasterDns -> {
            v.req(t("domains"), "دامنه‌ها", "Domains")
            VpnProfile.fromMasterDns(
                src.settings.copy(
                    domains = t("domains").trim(),
                    encryptionKey = t("encryptionKey").trim(),
                    encryptionMethod = v.intOr(t("encryptionMethod"), src.settings.encryptionMethod, "روش رمزنگاری", "Encryption method"),
                    resolvers = t("resolvers").trim(),
                    listenPort = v.port(t("listenPort"), "پورت محلی", "Listen port"),
                    balancingStrategy = v.intOr(t("balancingStrategy"), src.settings.balancingStrategy, "استراتژی توازن", "Balancing strategy"),
                    packetDuplication = v.intOr(t("packetDuplication"), src.settings.packetDuplication, "تکثیر بسته", "Packet duplication"),
                    compression = v.intOr(t("compression"), src.settings.compression, "فشرده‌سازی", "Compression"),
                    autoDisableDeadResolvers = b("autoDisableDeadResolvers", src.settings.autoDisableDeadResolvers),
                    logLevel = t("logLevel").trim().ifBlank { src.settings.logLevel },
                ),
                profile.id, profile.addedAt, name,
            )
        }
        is ProfileSource.OpenConnect -> {
            v.req(t("server"), "سرور", "Server")
            VpnProfile.fromOpenConnect(
                src.settings.copy(
                    server = t("server").trim(),
                    protocol = t("protocol").trim().ifBlank { src.settings.protocol },
                    username = t("username").trim(),
                    password = t("password"),
                    authgroup = t("authgroup").trim(),
                    caCertPem = t("caCertPem").trim(),
                    serverCertSha256 = t("serverCertSha256").trim(),
                    clientCertPem = t("clientCertPem").trim(),
                    clientKeyPem = t("clientKeyPem").trim(),
                    clientKeyPassword = t("clientKeyPassword"),
                    userAgent = t("userAgent").trim(),
                    reportedOs = t("reportedOs").trim().ifBlank { src.settings.reportedOs },
                    tokenMode = t("tokenMode").trim().ifBlank { src.settings.tokenMode },
                    tokenSecret = t("tokenSecret"),
                    disableDtls = b("disableDtls", src.settings.disableDtls),
                    clientCertP12Base64 = t("clientCertP12Base64").trim(),
                    sni = t("sni").trim(),
                    mtu = v.intOr(t("mtu"), src.settings.mtu, "MTU", "MTU"),
                    reconnectTimeoutSec = v.intOr(t("reconnectTimeoutSec"), src.settings.reconnectTimeoutSec, "مهلت اتصال مجدد", "Reconnect timeout"),
                    proxy = t("proxy").trim(),
                    proxyAuth = t("proxyAuth"),
                    disableIpv6 = b("disableIpv6", src.settings.disableIpv6),
                ),
                profile.id, profile.addedAt, name,
            )
        }
        is ProfileSource.Ikev2 -> {
            v.req(t("server"), "سرور", "Server")
            val auth = runCatching { Ikev2Auth.valueOf(t("authType").trim()) }.getOrNull()
            val engine = runCatching { Ikev2Engine.valueOf(t("engine").trim()) }.getOrNull()
            if (auth == null) v.err("«نوع احراز هویت» معتبر نیست.", "“Auth type” is not valid.")
            if (engine == null) v.err("«موتور اجرا» معتبر نیست.", "“Engine” is not valid.")
            VpnProfile.fromIkev2(
                src.settings.copy(
                    server = t("server").trim(),
                    remoteId = t("remoteId").trim(),
                    localId = t("localId").trim(),
                    authType = auth ?: src.settings.authType,
                    username = t("username").trim(),
                    password = t("password"),
                    psk = t("psk"),
                    caCertPem = t("caCertPem").trim(),
                    userCertAlias = t("userCertAlias").trim(),
                    ikeProposal = t("ikeProposal").trim(),
                    espProposal = t("espProposal").trim(),
                    mtu = v.intOr(t("mtu"), src.settings.mtu, "MTU", "MTU"),
                    engine = engine ?: src.settings.engine,
                    userCertPem = t("userCertPem").trim(),
                    userKeyPem = t("userKeyPem").trim(),
                ),
                profile.id, profile.addedAt, name,
            )
        }
        is ProfileSource.Ssh -> {
            v.req(t("host"), "میزبان", "Host")
            VpnProfile.fromSsh(
                src.settings.copy(
                    host = t("host").trim(),
                    port = v.port(t("port")),
                    username = t("username").trim(),
                    authType = t("authType").trim().ifBlank { src.settings.authType },
                    password = t("password"),
                    privateKey = t("privateKey").trim(),
                    keyPassphrase = t("keyPassphrase"),
                    hostKey = t("hostKey").trim(),
                ),
                profile.id, profile.addedAt, name,
            )
        }
        is ProfileSource.SniSpoof -> {
            v.req(t("fakeSni"), "SNI جعلی", "Fake SNI")
            v.req(t("link"), "لینک/کانفیگ زیرین", "Underlying link/config")
            VpnProfile.fromSniSpoof(
                SniSpoofProfile(link = t("link").trim(), fakeSni = t("fakeSni").trim(), cleanIp = t("cleanIp").trim()),
                profile.id, profile.addedAt, name,
            )
        }
        is ProfileSource.Carbon -> {
            val aether = src.settings.aether?.let { a ->
                AetherSettings(
                    protocol = t("aetherProtocol").trim().ifBlank { a.protocol },
                    scan = t("scan").trim().ifBlank { a.scan },
                    noize = t("noize").trim().ifBlank { a.noize },
                    exitNode = t("exitNode").trim().ifBlank { a.exitNode },
                    exitNodeName = t("exitNodeName").trim(),
                    exitNodeLink = t("exitNodeLink").trim(),
                    finalMask = t("finalMask").trim().ifBlank { a.finalMask },
                    finalMaskJson = t("finalMaskJson").trim(),
                    dialMode = t("dialMode").trim().ifBlank { a.dialMode },
                    psiphonChain = t("psiphonChain").trim().ifBlank { a.psiphonChain },
                    torChain = t("torChain").trim().ifBlank { a.torChain },
                    address = t("aetherAddress").trim(),
                    port = normalizeDigits(t("aetherPort")),
                    ipVersion = t("ipVersion").trim().ifBlank { a.ipVersion },
                    transport = t("aetherTransport").trim().ifBlank { a.transport },
                    fragment = b("fragment", a.fragment),
                    quickReconnect = b("quickReconnect", a.quickReconnect),
                    keepalive = t("keepalive").trim(),
                    dns = t("aetherDns").trim(),
                    masqueSni = t("masqueSni").trim(),
                    exitLoc = t("exitLoc").trim(),
                    logLevel = t("logLevel").trim(),
                    stats = b("stats", a.stats),
                    ech = b("ech", a.ech),
                )
            }
            profile.copy(
                source = ProfileSource.Carbon(
                    CarbonEngineProfile(
                        protocol = src.settings.protocol,
                        peer = t("peer").trim(),
                        secondaryDns = t("secondaryDns").trim(),
                        aether = aether,
                    ),
                ),
            )
        }
        is ProfileSource.ProxyChain -> {
            val memberIds = t("memberIds").split(',', '\n').map { it.trim() }.filter { it.isNotEmpty() }
            if (memberIds.size < 2) {
                v.err("زنجیره پروکسی دست‌کم 2 عضو می‌خواهد.", "A proxy chain needs at least 2 members.")
            }
            val known = repository.profiles.value.map { it.id }.toSet()
            val missing = memberIds.filter { it !in known }
            if (missing.isNotEmpty()) {
                v.err(
                    "این شناسه‌ها در لیست سرورها نیستند: ${missing.joinToString(", ")}",
                    "These ids are not in the server list: ${missing.joinToString(", ")}",
                )
            }
            VpnProfile.fromProxyChain(memberIds, profile.id, profile.addedAt, name)
        }
        is ProfileSource.CrossChain -> {
            val innerId = v.req(t("innerId"), "شناسه سرور داخلی", "Inner server id")
            val outerId = v.req(t("outerId"), "شناسه سرور بیرونی", "Outer server id")
            val byId = repository.profiles.value.associateBy { it.id }
            if (innerId.isNotBlank() && innerId !in byId) {
                v.err("سرور داخلی با این شناسه پیدا نشد.", "No inner server with that id.")
            }
            if (outerId.isNotBlank() && outerId !in byId) {
                v.err("سرور بیرونی با این شناسه پیدا نشد.", "No outer server with that id.")
            }
            if (innerId == outerId && innerId.isNotBlank()) {
                v.err("سرور داخلی و بیرونی نمی‌توانند یکی باشند.", "Inner and outer cannot be the same server.")
            }
            VpnProfile.fromCrossChain(
                innerId, outerId, profile.id, profile.addedAt, name,
                innerName = byId[innerId]?.name.orEmpty(),
                outerName = byId[outerId]?.name.orEmpty(),
            )
        }
        is ProfileSource.AutoSelect, is ProfileSource.Tor, is ProfileSource.Sealed -> profile
        else -> profile
    }
    if (v.errors.isNotEmpty()) return null
    return built?.preserveFrom(profile, name, note, pinned)
}
