package com.carbonvpn.app.ui.servers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carbonvpn.app.core.LogBus
import com.carbonvpn.app.data.config.ConfigRepository
import com.carbonvpn.app.domain.config.AetherCommand
import com.carbonvpn.app.domain.config.AetherSettings
import com.carbonvpn.app.ui.components.PickerField
import com.carbonvpn.app.ui.platform.LocalPlatform
import com.carbonvpn.app.ui.settings.AiButton
import com.carbonvpn.app.ui.settings.AiLook
import com.carbonvpn.app.ui.settings.SettingsGroup
import com.carbonvpn.app.ui.settings.SettingsInfoRow
import com.carbonvpn.app.ui.settings.SettingsSegment
import kotlinx.coroutines.launch

/**
 * Full Aether customization (PattNG-style, Amir 2026-12-28), built only from
 * Carbon's own components: the Mozilla engine-page scaffold, SettingsGroup
 * cards, PickerField dropdowns and AiButton. Every selection is a real
 * libaether flag or a real app-level chain; the command preview is live.
 */
@Composable
internal fun AetherCustomizePage(
    repository: ConfigRepository,
    onDismiss: () -> Unit,
    onActivated: () -> Unit,
) {
    val fa = Locale.current.language == "fa"
    val platform = LocalPlatform.current
    val scope = rememberCoroutineScope()
    val look = AiLook.current()

    val existing = remember {
        repository.profiles.value.firstOrNull { it.carbonSettings()?.aether != null }
    }
    var remarks by remember { mutableStateOf(existing?.name ?: "Aether") }
    var s by remember { mutableStateOf(existing?.carbonSettings()?.aether ?: AetherSettings()) }
    var busy by remember { mutableStateOf<String?>(null) }
    var otherOpen by remember { mutableStateOf(false) }
    val logEntries by LogBus.entries.collectAsState()
    val logTail = remember(logEntries) {
        logEntries.takeLast(30).joinToString("\n") { "${it.level}/${it.source}: ${it.text}" }
    }

    fun t(en: String, faText: String) = if (fa) faText else en

    EnginePageShell(
        title = t("Aether", "اتر (Aether)"),
        subtitle = t("Free, no account needed · full customization", "رایگان، بدون ساخت اکانت · کاستومایز کامل"),
        onDismiss = onDismiss,
    ) {
        SettingsGroup {
            SettingsInfoRow(
                title = t("Why Aether?", "چرا اتر؟"),
                body = t(
                    "Aether uses MASQUE/WireGuard over Cloudflare WARP; its traffic looks like ordinary web browsing. Every option below is wired to the real engine.",
                    "اتر با MASQUE و WireGuard روی Cloudflare WARP کار می‌کند و ترافیکش شبیه وب‌گردی معمولی دیده می‌شود. همه گزینه‌های پایین واقعاً به موتور وصل‌اند.",
                ),
            )
        }
        run {
            val allProfiles by repository.profiles.collectAsState()
            val activeId by repository.activeId.collectAsState()
            val aetherModes = setOf("masque-h2", "masque-py", "mim-h2", "gool-h2", "masque-h3")
            val aetherProfiles = allProfiles.filter {
                it.carbonSettings()?.protocol?.let { proto -> proto in aetherModes } == true || it.carbonSettings()?.aether != null
            }
            SettingsGroup {
                SettingsSegment {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp)) {
                        EngineServerListSection(
                            title = t("Aether modes", "حالت‌های اتر (Aether)"),
                            rows = aetherProfiles.map { profile ->
                                EngineServerRow(
                                    id = profile.id,
                                    title = com.carbonvpn.app.domain.config.CarbonBuiltIns.displayName(profile, fa),
                                    subtitle = com.carbonvpn.app.domain.config.CarbonBuiltIns.displayLabel(profile, fa),
                                    countryCode = profile.countryCode,
                                    pingMs = profile.lastPingMs,
                                    active = profile.id == activeId,
                                )
                            },
                            emptyText = t("No Aether mode is available.", "حالت اتری در دسترس نیست."),
                            onPick = { row ->
                                aetherProfiles.firstOrNull { it.id == row.id }?.let { profile ->
                                    repository.setActive(profile.id)
                                    platform.toast(t("Aether is active; connect from Home", "اتر فعال شد؛ در خانه وصل کنید"))
                                    onActivated()
                                    onDismiss()
                                }
                            },
                        )
                    }
                }
            }
        }
        SettingsGroup(t("Aether settings", "تنظیمات Aether")) {
            SettingsSegment {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AiButton(
                        busy ?: t("Get new WARP keys...", "گرفتن کلید جدید WARP..."),
                        primary = false, enabled = busy == null, modifier = Modifier.fillMaxWidth(),
                    ) {
                        busy = t("Registering new keys...", "در حال گرفتن کلید جدید...")
                        scope.launch {
                            runCatching { platform.aetherNewWarpKeys() }
                                .onSuccess {
                                    platform.toast(t("New WARP keys registered; reconnect to use them", "کلید جدید WARP ثبت شد؛ برای استفاده دوباره وصل شوید"))
                                }
                                .onFailure { platform.toast(it.message ?: "Failed") }
                            busy = null
                        }
                    }
                    OutlinedTextField(
                        value = remarks, onValueChange = { remarks = it },
                        placeholder = { Text(t("Remarks", "نام (remarks)")) },
                        modifier = Modifier.fillMaxWidth(), singleLine = true,
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp), colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(focusedContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, unfocusedContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, disabledContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, focusedBorderColor = androidx.compose.ui.graphics.Color(0xFF0A84FF), unfocusedBorderColor = androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f)))
                    PickerField(
                        label = t("Protocol", "پروتکل (Protocol)"),
                        options = listOf(
                            "masque" to "MASQUE",
                            "wg" to "WireGuard",
                            "wiw" to "WARP-in-WARP",
                            "mim" to "MASQUE-in-MASQUE",
                            "wg-masque" to "WireGuard over MASQUE",
                        ),
                        selected = s.protocol,
                        onSelect = { s = s.copy(protocol = it) },
                    )
                    PickerField(
                        label = t("Scan mode", "حالت اسکن (Scan mode)"),
                        options = listOf(
                            "turbo" to "Turbo", "balanced" to "Balanced",
                            "thorough" to "Thorough", "verified" to "Verified",
                            "ironclad" to "Ironclad",
                        ),
                        selected = s.scan,
                        onSelect = { s = s.copy(scan = it) },
                    )
                    PickerField(
                        label = t("Obfuscation", "مبهم‌سازی (Obfuscation)"),
                        options = listOf(
                            "auto" to "Automatic", "off" to "Off", "light" to "Light",
                            "firewall" to "Firewall", "balanced" to "Balanced",
                            "gfw" to "GFW", "aggressive" to "Aggressive",
                        ),
                        selected = s.noize,
                        onSelect = { s = s.copy(noize = it) },
                    )
                    PickerField(
                        label = t("Exit node", "گره خروجی (exit-node)"),
                        options = listOf(
                            "freedom" to "freedom",
                            "custom" to t("Custom exit node...", "گره خروجی سفارشی..."),
                        ),
                        selected = s.exitNode,
                        onSelect = { s = s.copy(exitNode = it) },
                    )
                    if (s.exitNode == "custom") {
                        OutlinedTextField(
                            value = s.exitNodeName,
                            onValueChange = { s = s.copy(exitNodeName = it) },
                            placeholder = { Text("AMIR BOOST 🚀") },
                            modifier = Modifier.fillMaxWidth(), singleLine = true,
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp), colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(focusedContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, unfocusedContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, disabledContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, focusedBorderColor = androidx.compose.ui.graphics.Color(0xFF0A84FF), unfocusedBorderColor = androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f)))
                        OutlinedTextField(
                            value = s.exitNodeLink,
                            onValueChange = { s = s.copy(exitNodeLink = it) },
                            placeholder = { Text(t("Exit node link (vless/vmess/trojan/ss)", "لینک گره خروجی (vless/vmess/trojan/ss)")) },
                            modifier = Modifier.fillMaxWidth(),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp), colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(focusedContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, unfocusedContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, disabledContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, focusedBorderColor = androidx.compose.ui.graphics.Color(0xFF0A84FF), unfocusedBorderColor = androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f)))
                        PickerField(
                            label = "exit-node finalMask",
                            options = listOf(
                                "default" to "default",
                                "tlshello-0-len" to "tlshello-0-len (0-104-1-0-0-114-1-1-11)",
                                "tlshello" to "tlshello (6-98-1-0-0-114-1-1-11)",
                                "udp-noise" to "udp-noise (rnd-24-1200-1230)",
                                "merge" to "merge",
                                "raw" to t("Raw JSON { FinalMaskObject }", "JSON خام { FinalMaskObject }"),
                            ),
                            selected = s.finalMask,
                            onSelect = { s = s.copy(finalMask = it) },
                        )
                        if (s.finalMask == "merge" || s.finalMask == "raw") {
                            OutlinedTextField(
                                value = s.finalMaskJson,
                                onValueChange = { s = s.copy(finalMaskJson = it) },
                                placeholder = { Text("{ FinalMaskObject }") },
                                modifier = Modifier.fillMaxWidth(),
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp), colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(focusedContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, unfocusedContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, disabledContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, focusedBorderColor = androidx.compose.ui.graphics.Color(0xFF0A84FF), unfocusedBorderColor = androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f)))
                        }
                        PickerField(
                            label = "exit-node dialMode",
                            options = listOf(
                                "default" to "default",
                                "oob.0" to "oob.0",
                                "oob.0,0" to "oob.0,0",
                                "ttl.10" to "ttl.10",
                                "Decoy222.auto.chatgpt.com" to "Decoy222.auto.chatgpt.com",
                            ),
                            selected = s.dialMode,
                            onSelect = { s = s.copy(dialMode = it) },
                        )
                    }
                    PickerField(
                        label = t("Psiphon chain", "زنجیره Psiphon"),
                        options = listOf(
                            "off" to "Off",
                            "warp-psiphon" to "WARP → Psiphon",
                            "psiphon-warp" to "Psiphon → WARP",
                            "psiphon-only" to "Psiphon only",
                        ),
                        selected = s.psiphonChain,
                        onSelect = { s = s.copy(psiphonChain = it) },
                    )
                    PickerField(
                        label = t("Tor chain", "زنجیره Tor"),
                        options = listOf(
                            "off" to "Off",
                            "warp-tor" to "WARP → Tor",
                            "tor-warp" to "Tor → WARP",
                            "tor-only" to "Tor only",
                        ),
                        selected = s.torChain,
                        onSelect = { s = s.copy(torChain = it) },
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = s.address,
                            onValueChange = { s = s.copy(address = it) },
                            placeholder = { Text(t("Address", "آدرس (address)")) },
                            modifier = Modifier.weight(2f), singleLine = true,
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp), colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(focusedContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, unfocusedContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, disabledContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, focusedBorderColor = androidx.compose.ui.graphics.Color(0xFF0A84FF), unfocusedBorderColor = androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f)))
                        OutlinedTextField(
                            value = s.port,
                            onValueChange = { s = s.copy(port = it.filter { c -> c.isDigit() }) },
                            placeholder = { Text(t("Port", "پورت (port)")) },
                            modifier = Modifier.weight(1f), singleLine = true,
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp), colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(focusedContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, unfocusedContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, disabledContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, focusedBorderColor = androidx.compose.ui.graphics.Color(0xFF0A84FF), unfocusedBorderColor = androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f)))
                    }
                    PickerField(
                        label = t("IP version", "نسخه آی‌پی (IP version)"),
                        options = listOf(
                            "v4" to "IPv4", "v6" to "IPv6", "both" to "IPv4+IPv6",
                        ),
                        selected = s.ipVersion,
                        onSelect = { s = s.copy(ipVersion = it) },
                    )

                    // Other settings: collapsed by default on every entry.
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            t("Other settings", "تنظیمات دیگر (Other settings)"),
                            style = look.body.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                            color = look.text,
                            modifier = Modifier.weight(1f),
                        )
                        AiButton(
                            if (otherOpen) t("Close", "بستن") else t("Open", "باز کردن"),
                            primary = false, enabled = true,
                        ) { otherOpen = !otherOpen }
                    }
                    if (otherOpen) {
                        PickerField(
                            label = t("Transport", "ترنسپورت (Transport)"),
                            options = listOf("h2" to "HTTP/2", "h3" to "HTTP/3 (QUIC)"),
                            selected = s.transport,
                            onSelect = { s = s.copy(transport = it) },
                        )
                        ToggleRow(t("Fragment", "فرگمنت (Fragment)"), s.fragment, look) {
                            s = s.copy(fragment = it)
                        }
                        ToggleRow(t("Quick reconnect", "اتصال سریع دوباره (quick-reconnect)"), s.quickReconnect, look) {
                            s = s.copy(quickReconnect = it)
                        }
                        ToggleRow(t("Stats log", "لاگ آمار (stats)"), s.stats, look) {
                            s = s.copy(stats = it)
                        }
                        OutlinedTextField(
                            value = s.keepalive,
                            onValueChange = { s = s.copy(keepalive = it.filter { c -> c.isDigit() }) },
                            placeholder = { Text("keepalive (s)") },
                            modifier = Modifier.fillMaxWidth(), singleLine = true,
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp), colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(focusedContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, unfocusedContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, disabledContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, focusedBorderColor = androidx.compose.ui.graphics.Color(0xFF0A84FF), unfocusedBorderColor = androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f)))
                        OutlinedTextField(
                            value = s.dns,
                            onValueChange = { s = s.copy(dns = it) },
                            placeholder = { Text("DNS") },
                            modifier = Modifier.fillMaxWidth(), singleLine = true,
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp), colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(focusedContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, unfocusedContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, disabledContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, focusedBorderColor = androidx.compose.ui.graphics.Color(0xFF0A84FF), unfocusedBorderColor = androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f)))
                        PickerField(
                            label = t("MASQUE SNI preset", "پیش‌فرض SNI ماسک"),
                            options = listOf(
                                "" to "Automatic",
                                "www.cloudflare.com" to "www.cloudflare.com",
                                "www.aparat.ir" to "www.aparat.ir",
                                "chatgpt.com" to "chatgpt.com",
                                "www.chess.com" to "www.chess.com",
                            ),
                            selected = s.masqueSni,
                            onSelect = { s = s.copy(masqueSni = it) },
                        )
                        ToggleRow("ECH", s.ech, look) { s = s.copy(ech = it) }
                        OutlinedTextField(
                            value = s.masqueSni,
                            onValueChange = { s = s.copy(masqueSni = it) },
                            placeholder = { Text("MASQUE SNI") },
                            modifier = Modifier.fillMaxWidth(), singleLine = true,
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp), colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(focusedContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, unfocusedContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, disabledContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, focusedBorderColor = androidx.compose.ui.graphics.Color(0xFF0A84FF), unfocusedBorderColor = androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f)))
                        ExitCountriesField(
                            selected = s.exitLoc,
                            onSelect = { s = s.copy(exitLoc = it) },
                        )
                        PickerField(
                            label = t("Log level", "سطح لاگ (log-level)"),
                            options = listOf(
                                "" to "Automatic", "error" to "error", "warn" to "warn",
                                "info" to "info", "debug" to "debug",
                            ),
                            selected = s.logLevel,
                            onSelect = { s = s.copy(logLevel = it) },
                        )
                    }

                    AiButton(
                        busy ?: t("Scan for an endpoint", "اسکن برای endpoint"),
                        primary = false, enabled = busy == null, modifier = Modifier.fillMaxWidth(),
                    ) {
                        busy = t("Scanning...", "در حال اسکن...")
                        scope.launch {
                            runCatching { platform.aetherScanEndpoint(s.protocol, s.scan, s.ipVersion) }
                                .onSuccess { endpoint ->
                                    val host = endpoint.substringBeforeLast(':').trim('[', ']')
                                    val port = endpoint.substringAfterLast(':')
                                    s = s.copy(address = host, port = port)
                                    platform.toast(t("Endpoint applied: $endpoint", "endpoint اعمال شد: $endpoint"))
                                }
                                .onFailure { platform.toast(it.message ?: "Scan failed") }
                            busy = null
                        }
                    }

                    Text(
                        t("Aether command", "فرمان Aether"),
                        style = look.body.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                        color = look.text,
                    )
                    Text(
                        AetherCommand.preview(s),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            textDirection = TextDirection.Ltr,
                        ),
                        color = look.soft,
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            t("Log", "لاگ (Log)"),
                            style = look.body.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                            color = look.text,
                            modifier = Modifier.weight(1f),
                        )
                        AiButton(t("Copy", "کپی"), primary = false, enabled = true) {
                            platform.copyToClipboard(logTail)
                            platform.toast(t("Log copied", "لاگ کپی شد"))
                        }
                    }
                    Text(
                        logTail.ifBlank { t("No log yet", "هنوز لاگی نیست") },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            textDirection = TextDirection.Ltr,
                        ),
                        color = look.soft,
                        maxLines = 12,
                    )

                    Spacer(Modifier.height(4.dp))
                    AiButton(
                        t("Save and activate", "ذخیره و فعال‌سازی"),
                        primary = true, enabled = busy == null, modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (s.exitNode == "custom" && s.exitNodeLink.isBlank()) {
                            platform.toast(t("Paste the exit node link first", "اول لینک گره خروجی را وارد کنید"))
                        } else {
                            repository.addAether(remarks, s, existing?.id)
                            platform.toast(t("Saved and active; connect from Home", "ذخیره و فعال شد؛ در خانه وصل کنید"))
                            onActivated()
                            onDismiss()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    look: com.carbonvpn.app.ui.settings.AiLook,
    onChange: (Boolean) -> Unit,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            label,
            style = look.body.copy(fontSize = 14.sp),
            color = look.text,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
