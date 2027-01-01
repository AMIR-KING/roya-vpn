@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.carbonvpn.app.ui.servers

import com.carbonvpn.app.ui.components.seated

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import com.carbonvpn.app.ui.theme.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.sp
import com.carbonvpn.app.domain.config.CarbonBuiltIns
import com.carbonvpn.app.domain.config.Subscription
import com.carbonvpn.app.ui.glass.GlassIcons
import com.carbonvpn.app.ui.settings.AiLook
import com.carbonvpn.app.ui.settings.AiSheet
import com.carbonvpn.app.ui.settings.SettingsBusyIndicator
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.heightIn
import com.carbonvpn.app.ui.theme.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.carbonvpn.app.shared.resources.Res
import com.carbonvpn.app.shared.resources.*
import com.carbonvpn.app.data.config.ConfigRepository
import com.carbonvpn.app.ui.platform.LocalPlatform
import org.jetbrains.compose.resources.getString
import com.carbonvpn.app.ui.format.formatBytes
import com.carbonvpn.app.ui.format.ltrIsolate
import androidx.compose.ui.graphics.luminance
import kotlinx.coroutines.launch
import com.carbonvpn.app.ui.platform.appVerticalScroll
import org.jetbrains.compose.resources.StringResource

@Composable
fun SubscriptionsSheet(
    repository: ConfigRepository,
    onDismiss: () -> Unit,
    // vc161: same delay-test settings the Servers page receives.
    delayTestUrl: String = "",
    detectServerLocation: Boolean = false,
) {
    val fa = androidx.compose.ui.text.intl.Locale.current.language == "fa"
    EngineGuidePage(
        title = stringResource(Res.string.subs_title),
        subtitle = if (fa) "یک لینک، همه سرورها" else "One link, all the servers",
        whyBody = if (fa) "سابسکریپشن یک لینک است که همه سرورها را می‌آورد و به‌روز نگه می‌دارد؛ سرور تازه که بیاید، خودش به لیست اضافه می‌شود." else "A subscription is one link that brings all the servers and keeps them fresh; new servers join the list by themselves.",
        account = EngineAccountSection(
            title = if (fa) "اکانت و لینک سابسکریپشن شما" else "Your subscription account and link",
            body = if (fa) "لینک سابسکریپشن خودتان را در فرم پایین بچسبانید." else "Paste your own subscription link in the form below.",
        ),
        steps = listOf(
            com.carbonvpn.app.ui.carbon.GuideStep(if (fa) "لینک سابسکریپشن را بچسبانید" else "Paste the subscription link", if (fa) "لینکی که ارائه‌دهنده داده را در کادر پایین بچسبانید." else "Paste the link your provider gave you below."),
            com.carbonvpn.app.ui.carbon.GuideStep(if (fa) "سرورها خودکار می‌آیند" else "Servers arrive automatically", if (fa) "همه سرورهای آن اکانت اضافه می‌شوند و با به‌روزرسانی تازه می‌مانند." else "All of that account servers are added and stay fresh with updates."),
            com.carbonvpn.app.ui.carbon.GuideStep(if (fa) "در خانه وصل شوید" else "Connect from Home", if (fa) "یک سرور را انتخاب کنید و در خانه وصل شوید." else "Pick a server and connect from Home."),
        ),
        onDismiss = onDismiss,
    ) {
        SubscriptionsPanel(
            repository = repository,
            onImported = onDismiss,
            modifier = Modifier.fillMaxWidth(),
            delayTestUrl = delayTestUrl,
            detectServerLocation = detectServerLocation,
        )
    }
}

@Composable
fun SubscriptionsPanel(
    repository: ConfigRepository,
    onImported: () -> Unit,
    modifier: Modifier = Modifier,
    delayTestUrl: String = "",
    detectServerLocation: Boolean = false,
) {
    val platform = LocalPlatform.current
    val scope = rememberCoroutineScope()
    val look = AiLook.current()
    val all by repository.subscriptions.collectAsStateWithLifecycle()
    // Carbon's own group is not a subscription: there is no link to update and nothing to edit.
    val subs = remember(all) { all.filter { !CarbonBuiltIns.isOwnGroup(it.id) } }
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var userAgent by remember { mutableStateOf("") }
    var openPanel by remember { mutableStateOf<String?>(null) }
    val more = openPanel == "more"
    var problem by remember { mutableStateOf<String?>(null) }
    var adding by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf<Set<String>>(emptySet()) }
    var open by remember { mutableStateOf<String?>(null) }
    var renameTarget by remember { mutableStateOf<Subscription?>(null) }
    var deleteTarget by remember { mutableStateOf<Subscription?>(null) }
    var qrTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    var busyId by remember { mutableStateOf<String?>(null) }
    var subQuery by remember { mutableStateOf("") }
    var subSort by remember { mutableStateOf("default") }
    var failReasons by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    val allProfiles by repository.profiles.collectAsStateWithLifecycle()
    val activeId by repository.activeId.collectAsStateWithLifecycle()

    fun update(ids: List<String>) {
        problem = null
        busy = busy + ids
        scope.launch {
            var failed = 0
            ids.forEach { id ->
                val result = repository.updateSubscription(id)
                if (result.isFailure) {
                    failed++
                    // Keep the real failure reason for the card + retry.
                    val reason = result.exceptionOrNull()?.message?.take(160).orEmpty()
                    if (reason.isNotBlank()) failReasons = failReasons + (id to reason)
                } else {
                    failReasons = failReasons - id
                }
                busy = busy - id
            }
            if (failed > 0) problem = getString(Res.string.subs_failed)
        }
    }
    fun add(link: String) {
        val clean = link.trim()
        if (adding) return
        if (!repository.looksLikeSubscriptionUrl(clean)) {
            scope.launch { problem = getString(Res.string.subs_not_link) }
            return
        }
        val existing = repository.subscriptions.value.firstOrNull { it.url.equals(clean, ignoreCase = true) }
        if (existing != null) {
            // Duplicate link: warn only, never re-add.
            scope.launch {
                problem = if (androidx.compose.ui.text.intl.Locale.current.language == "fa")
                    "این لینک قبلاً اضافه شده: ${existing.name}" else "This link is already added: ${existing.name}"
            }
            return
        }
        problem = null
        adding = true
        scope.launch {
            val before = false
            val sub = repository.addSubscription(name, clean, userAgent)
            repository.updateSubscription(sub.id)
                .onSuccess {
                    platform.toast(getString(Res.string.servers_imported, it))
                    name = ""; url = ""; userAgent = ""; openPanel = null
                    onImported()
                }
                .onFailure {
                    // It stays in the list, to be updated once the network allows.
                    problem = getString(Res.string.subs_saved_unreachable, sub.name)
                    if (!before) url = ""
                }
            adding = false
        }
    }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // vc112: account explanation card deleted; page stays clean.
        // vc112: ONE افزودن سابلینک capsule; menu holds link field,
        // paste/add, name/user-agent and new group. Theme-aware.
        val faAdd = androidx.compose.ui.text.intl.Locale.current.language == "fa"
        Pill(
            if (faAdd) "افزودن سابلینک" else "Add sublink", look, strong = true,
            icon = GlassIcons.Plus, open = openPanel == "add",
            modifier = Modifier.fillMaxWidth().height(56.dp),
        ) { openPanel = if (openPanel == "add") null else "add" }
        com.carbonvpn.app.ui.components.ExpandableCardContent(visible = openPanel == "add") {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 3.dp, vertical = 8.dp).seated().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth().seated().padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Field(url, stringResource(Res.string.subs_paste_hint), look, Modifier.weight(1f), onDone = { add(url) }) { url = it; problem = null }
                    when {
                        adding -> Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) { SettingsBusyIndicator() }
                        url.isBlank() -> Pill(stringResource(Res.string.json_paste), look, strong = true) {
                            url = platform.readClipboard().orEmpty().trim().take(4_000)
                            if (url.isNotBlank()) add(url)
                        }
                        else -> Pill(stringResource(Res.string.action_add), look, strong = true) { add(url) }
                    }
                }
                Field(name, stringResource(Res.string.subs_name), look, Modifier.fillMaxWidth()) { name = it }
                // vc137 simple form: advanced (User-Agent) collapsed by default.
                var advancedOpen by remember { mutableStateOf(false) }
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        .clickable(role = Role.Button) { advancedOpen = !advancedOpen }
                        .padding(horizontal = 4.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        if (faAdd) "تنظیمات پیشرفته" else "Advanced",
                        style = look.body.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                        color = look.text, modifier = Modifier.weight(1f), maxLines = 1,
                    )
                    Chevron(advancedOpen, look.soft)
                }
                com.carbonvpn.app.ui.components.ExpandableCardContent(visible = advancedOpen) {
                    UserAgentPicker(userAgent) { userAgent = it }
                }
                // Group creation is its own separate collapsed section.
                Box(Modifier.fillMaxWidth().height(1.dp).background(look.line))
                var groupOpen by remember { mutableStateOf(false) }
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        .clickable(role = Role.Button) { groupOpen = !groupOpen }
                        .padding(horizontal = 4.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        if (faAdd) "گروه تازه" else "New group",
                        style = look.body.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                        color = look.text, modifier = Modifier.weight(1f), maxLines = 1,
                    )
                    Chevron(groupOpen, look.soft)
                }
                com.carbonvpn.app.ui.components.ExpandableCardContent(visible = groupOpen) {
                    NewGroupForm(look) { repository.addGroup(it); openPanel = null }
                }
            }
        }
        problem?.let { Text(it, style = look.body.copy(fontSize = 13.5.sp, lineHeight = 19.sp), color = look.bad, modifier = Modifier.padding(horizontal = 6.dp)) }
        // vc112: search, sort pills and update-all row deleted; clean page.
        val shownSubs = subs
        shownSubs.forEach { sub -> val index = shownSubs.indexOf(sub); Box(Modifier.fillMaxWidth()) { SubscriptionCard(
                sub, look, busy = sub.id in busy || busyId == sub.id, open = open == sub.id,
                onOpen = { open = if (open == sub.id) null else sub.id },
                onUpdate = { update(listOf(sub.id)) },
                onAuto = { repository.setSubscriptionEnabled(sub.id, it) },
                onQr = { qrTarget = sub.name to sub.url },
                onEdit = { renameTarget = sub },
                onUp = if (index > 0) ({ repository.moveSubscription(sub.id, shownSubs[index - 1].id) }) else null,
                repository = repository,
                servers = allProfiles.filter { it.subscriptionId == sub.id },
                activeId = activeId,
                onConnectServer = { profile ->
                    repository.setActive(profile.id)
                    platform.toast(
                        if (androidx.compose.ui.text.intl.Locale.current.language == "fa")
                            "${profile.name} فعال شد؛ در خانه وصل کنید"
                        else "${profile.name} is active; connect from Home",
                    )
                },
                delayTestUrl = delayTestUrl,
                detectServerLocation = detectServerLocation,
                failReason = failReasons[sub.id],
                onRetry = { update(listOf(sub.id)) },
                onDelete = { deleteTarget = sub },
                onLink = platform::openUri,
            ) } }
    }

    qrTarget?.let { (qrTitle, qrText) ->
        com.carbonvpn.app.ui.components.QrDialog(
            title = qrTitle,
            text = qrText,
            copyLabel = stringResource(Res.string.action_copy),
            shareLabel = stringResource(Res.string.action_share),
            closeLabel = stringResource(Res.string.action_close),
            unsupportedLabel = stringResource(Res.string.qr_too_large),
            onCopy = { platform.copyToClipboard(qrText) },
            onShare = { platform.shareText(qrText) },
            onDismiss = { qrTarget = null },
        )
    }

    renameTarget?.let { target ->
        var newName by remember(target.id) { mutableStateOf(target.name) }
        var newUrl by remember(target.id) { mutableStateOf(target.url) }
        var newUa by remember(target.id) { mutableStateOf(target.userAgent.orEmpty()) }
        var preset by remember(target.id) { mutableStateOf(target.preset) }
        var presetOpen by remember(target.id) { mutableStateOf(!target.preset.isEmpty) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text(stringResource(Res.string.subs_edit)) },
            text = {
                Column(
                    Modifier.heightIn(max = 560.dp).appVerticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text(stringResource(Res.string.subs_name)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().seated(),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp), colors = com.carbonvpn.app.ui.components.seatedTextFieldColors())

                    OutlinedTextField(
                        value = newUrl,
                        onValueChange = { newUrl = it },
                        label = { Text(stringResource(Res.string.subs_url)) },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth().seated(),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp), colors = com.carbonvpn.app.ui.components.seatedTextFieldColors())
                    UserAgentPicker(newUa) { newUa = it }
                    TextButton(onClick = { presetOpen = !presetOpen }) {
                        Text(stringResource(Res.string.subs_preset_title))
                    }
                    if (presetOpen) {
                        Text(
                            stringResource(Res.string.subs_preset_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        PresetField(Res.string.subs_preset_address, preset.address) { preset = preset.copy(address = it) }
                        PresetField(Res.string.subs_preset_fingerprint, preset.fingerprint) { preset = preset.copy(fingerprint = it) }
                        PresetField(Res.string.subs_preset_alpn, preset.alpn) { preset = preset.copy(alpn = it) }
                        PresetField(Res.string.subs_preset_finalmask, preset.finalMask, singleLine = false) {
                            preset = preset.copy(finalMask = it)
                        }
                        PresetField(Res.string.subs_preset_ciphers, preset.cipherSuites) { preset = preset.copy(cipherSuites = it) }
                        PresetField(Res.string.subs_preset_ech, preset.echConfigList) { preset = preset.copy(echConfigList = it) }
                        com.carbonvpn.app.ui.components.PickerField(
                            label = stringResource(Res.string.subs_preset_core),
                            options = listOf(
                                "" to stringResource(Res.string.subs_preset_core_link),
                                com.carbonvpn.app.domain.config.SubscriptionPreset.CORE_XRAY to "Xray",
                                com.carbonvpn.app.domain.config.SubscriptionPreset.CORE_SINGBOX to stringResource(Res.string.subs_preset_core_singbox),
                            ),
                            selected = preset.core,
                            onSelect = { preset = preset.copy(core = it) },
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val changed = preset != target.preset
                    repository.editSubscription(target.id, newName, newUa, newUrl, preset)
                    renameTarget = null
                    if (changed) {
                        busyId = target.id
                        scope.launch {
                            repository.updateSubscription(target.id)
                            busyId = null
                        }
                    }
                }) { Text(stringResource(Res.string.action_save)) }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) {
                    Text(stringResource(Res.string.action_cancel))
                }
            },
        containerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color(0xFF182131) else androidx.compose.ui.graphics.Color.White, tonalElevation = 7.dp)
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            icon = { Icon(painterResource(Res.drawable.ic_delete), null) },
            title = { Text(stringResource(Res.string.subs_delete_confirm_title)) },
            text = { Text(stringResource(Res.string.subs_delete_confirm_body, target.name)) },
            confirmButton = {
                TextButton(onClick = {
                    repository.removeSubscription(target.id, alsoRemoveServers = true)
                    deleteTarget = null
                }) { Text(stringResource(Res.string.action_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text(stringResource(Res.string.action_cancel))
                }
            },
        containerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color(0xFF182131) else androidx.compose.ui.graphics.Color.White, tonalElevation = 7.dp)
    }
}

private val CARD get() = RoundedCornerShape(24.dp)

@Composable
private fun SubscriptionCard(
    sub: Subscription, look: AiLook, busy: Boolean, open: Boolean,
    onOpen: () -> Unit, onUpdate: () -> Unit, onAuto: (Boolean) -> Unit, onQr: () -> Unit, onEdit: () -> Unit,
    onUp: (() -> Unit)?, onDelete: () -> Unit, onLink: (String) -> Unit,
    repository: ConfigRepository? = null,
    servers: List<com.carbonvpn.app.domain.config.VpnProfile> = emptyList(),
    activeId: String? = null,
    onConnectServer: (com.carbonvpn.app.domain.config.VpnProfile) -> Unit = {},
    delayTestUrl: String = "",
    detectServerLocation: Boolean = false,
    failReason: String? = null, onRetry: () -> Unit = {},
) {
    val link = sub.url.isNotBlank()
    // vc161: per-server delay test state, profileId -> "tcp"/"real".
    val pingScope = rememberCoroutineScope()
    var pingTesting by remember(sub.id) { mutableStateOf<Map<String, String>>(emptyMap()) }
    fun pingServer(profile: com.carbonvpn.app.domain.config.VpnProfile, real: Boolean) {
        val repo = repository ?: return
        if (profile.id in pingTesting) return
        pingTesting = pingTesting + (profile.id to if (real) "real" else "tcp")
        pingScope.launch(kotlinx.coroutines.Dispatchers.Default) {
            try {
                // Exactly the Servers page per-server wiring: clear the old
                // number first, measure for real, store ms or FAILED_PING
                // (the card then shows the honest timeout, never a fake ms).
                repo.clearPings(listOf(profile.id), persist = false)
                val ms = runCatching {
                    if (real) {
                        com.carbonvpn.app.data.net.PingService.realDelay(
                            profile,
                            url = delayTestUrl.ifBlank { com.carbonvpn.app.data.net.NetworkInfoRepository.DELAY_TEST_URL },
                            chainConfig = repo::chainProbeConfig,
                        )
                    } else {
                        com.carbonvpn.app.data.net.PingService.tcpPing(profile.address, profile.port)
                    }
                }.getOrDefault(-1L)
                val cc = if (ms > 0 && detectServerLocation) {
                    runCatching { com.carbonvpn.app.data.net.PingService.exitCountry(profile) }.getOrNull()
                } else null
                repo.setPing(
                    profile.id,
                    if (ms > 0) ms.toInt() else com.carbonvpn.app.data.net.PingService.FAILED_PING,
                    cc,
                )
            } finally {
                pingTesting = pingTesting - profile.id
            }
        }
    }
    Column(Modifier.fillMaxWidth().seated()) {
        Row(
            Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onOpen).padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(if (link) GlassIcons.Cloud else GlassIcons.Folder, null, tint = look.soft, modifier = Modifier.size(22.dp))
            Column(Modifier.weight(1f)) {
                // vc136 clean one-line display name; raw URL only in details/menu.
                val faName = androidx.compose.ui.text.intl.Locale.current.language == "fa"
                val rawName = sub.title?.takeIf { it.isNotBlank() } ?: sub.name
                val displayName = when {
                    rawName.contains("://") || rawName.startsWith("www.") ->
                        sub.url.substringAfter("://").substringBefore("/").substringBefore(":")
                            .removePrefix("raw.").substringBefore(".").replaceFirstChar { it.uppercase() }
                            .takeIf { it.isNotBlank() } ?: if (faName) "اشتراک" else "Subscription"
                    rawName.equals("Subscription", true) || rawName == "اشتراک" ->
                        if (faName) "اشتراک" else "Subscription"
                    else -> rawName
                }
                Text(
                    displayName,
                    style = look.body.copy(fontWeight = FontWeight.SemiBold, lineHeight = 21.sp),
                    color = look.text, maxLines = 2, overflow = TextOverflow.Visible,
                )
                val health = run {
                    val nowH = com.carbonvpn.app.platform.currentTimeMillis()
                    val faH = androidx.compose.ui.text.intl.Locale.current.language == "fa"
                    val frac = if (sub.used != null && sub.total != null && sub.total > 0) sub.used!!.toDouble() / sub.total!! else null
                    val days = sub.expireAt?.let { ((it - nowH) / 86_400_000L).toInt() }
                    when {
                        (sub.expireAt != null && sub.expireAt <= nowH) || (frac != null && frac >= 1.0) -> if (faH) "منقضی" else "Expired"
                        (frac != null && frac > 0.8) || (days != null && days < 3) -> if (faH) "در حال تمام شدن" else "Ending"
                        else -> if (faH) "فعال" else "Active"
                    }
                }
                Text(
                    listOfNotNull(health, stringResource(Res.string.servers_count, sub.serverCount), if (link) updatedAgo(sub.lastUpdated) else null).joinToString(" · "),
                    style = look.body.copy(fontSize = 13.sp, lineHeight = 18.sp), color = look.soft, maxLines = 2, overflow = TextOverflow.Visible,
                )
            }
            if (busy) Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) { SettingsBusyIndicator() }
            else if (link) Box(
                Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onUpdate), contentAlignment = Alignment.Center,
            ) { Icon(GlassIcons.Refresh, stringResource(Res.string.subs_update), tint = androidx.compose.ui.graphics.Color(0xFF0A84FF), modifier = Modifier.size(20.dp)) }
            // vc137: expand arrow replaces the three-dot menu; actions live inside the card.
            Box(
                Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onOpen),
                contentAlignment = Alignment.Center,
            ) {
                Chevron(open, look.soft)
            }
        }
        SubscriptionUsage(sub, onOpen = onLink)
        // Vc58: exact Servers server-card expand/collapse (shared
        // ExpandableCardContent: spring 0.74/360 + fade, exit
        // 0.9/520); old instant if(open) deleted, no double
        // animation. Column layout moves lower cards smoothly in
        // the same frames; seated shadow is on the outer card and
        // is never clipped by the inner content animation.
        com.carbonvpn.app.ui.components.ExpandableCardContent(visible = open) {
        Column(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
            if (link) Text(
                sub.url,
                style = look.body.copy(fontSize = 12.sp, lineHeight = 17.sp), color = look.soft,
                maxLines = 3, overflow = TextOverflow.Visible,
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
            )
            if (link) Row(
                Modifier.fillMaxWidth().clickable(role = Role.Switch) { onAuto(!sub.enabled) }.padding(start = 16.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(Res.string.subs_auto), style = look.body, color = look.text, modifier = Modifier.weight(1f))
                if (com.carbonvpn.app.ui.noir.Noir.active) com.carbonvpn.app.ui.noir.NoirSwitch(checked = sub.enabled, onCheckedChange = onAuto)
                else Switch(checked = sub.enabled, onCheckedChange = onAuto)
            }
            if (failReason != null) Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(failReason, style = look.body.copy(fontSize = 12.5.sp, lineHeight = 17.sp), color = look.bad, modifier = Modifier.weight(1f))
                Pill(if (androidx.compose.ui.text.intl.Locale.current.language == "fa") "تلاش دوباره" else "Retry", look, strong = false, icon = GlassIcons.Refresh, enabled = !busy) { onRetry() }
            }
            if (servers.isNotEmpty()) Column(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val faServers = androidx.compose.ui.text.intl.Locale.current.language == "fa"
                val connState by com.carbonvpn.app.core.VpnManager.status.collectAsStateWithLifecycle()
                // Active first, then real ping ascending; untested, failed last.
                val sortedServers = servers.sortedWith(
                    compareByDescending<com.carbonvpn.app.domain.config.VpnProfile> { it.id == activeId }
                        .thenBy { val ms = it.lastPingMs; if (ms != null && ms > 0) 0 else if (ms == null) 1 else 2 }
                        .thenBy { it.lastPingMs ?: Int.MAX_VALUE },
                )
                var openServerId by remember { mutableStateOf<String?>(null) }
                val subPlatform = com.carbonvpn.app.ui.platform.LocalPlatform.current
                // vc161: every server of the sublink, no 20-row cap; the
                // whole Subscription page scrolls (parent scaffold), this
                // list itself never scrolls or clips a card.
                sortedServers.forEach { profile ->
                    // Vc61: exact Servers-page server card component,
                    // appearance and animation; old inner row deleted.
                    val active = profile.id == activeId
                    val shareLink = repository?.let { runCatching { it.shareLinkOf(profile) }.getOrNull() }
                    com.carbonvpn.app.ui.noir.NoirServersRow(
                        profile = profile,
                        displayName = profile.name.replace("\uD83C\uDDEE\uD83C\uDDF7", "").trim().ifBlank { profile.name },
                        detail = profile.transportLabel,
                        country = com.carbonvpn.app.domain.config.ProfileCountry.of(profile),
                        subscription = null,
                        active = active,
                        connection = connState.state,
                        selecting = false,
                        selected = false,
                        expanded = openServerId == profile.id,
                        onExpandedChange = { openServerId = if (it) profile.id else null },
                        onClick = {
                            if (active && connState.state.isActive) {
                                com.carbonvpn.app.core.VpnManager.disconnectRequest()
                            } else if (!active) onConnectServer(profile)
                        },
                        canShare = shareLink != null,
                        onPingReal = { pingServer(profile, real = true) },
                        onPingTcp = { pingServer(profile, real = false) },
                        pingTestingKind = pingTesting[profile.id],
                        onShare = { shareLink?.let { subPlatform.shareText(it) } },
                        onShareQr = { shareLink?.let { onQr() } },
                        onEdit = { subPlatform.toast(if (faServers) "ویرایش سرور از صفحهٔ سرورها" else "Edit this server from the Servers page") },
                        onRename = { subPlatform.toast(if (faServers) "تغییر نام از صفحهٔ سرورها" else "Rename from the Servers page") },
                        onMoveGroup = null,
                        onDelete = { repository?.remove(profile.id) },
                        onTogglePin = { repository?.togglePin(profile.id) },
                        onToggleCdnDecoy = null,
                    ) { }
                }
            }
            // vc137: labeled equal actions inside the expanded card; delete separated below.
            val faActions = androidx.compose.ui.text.intl.Locale.current.language == "fa"
            val actionPlatform = LocalPlatform.current
            val subActions = buildList<Triple<ImageVector, String, () -> Unit>> {
                if (sub.supportUrl != null) add(Triple(GlassIcons.Share, stringResource(Res.string.subs_support)) { onLink(sub.supportUrl) })
                if (sub.webPageUrl != null) add(Triple(GlassIcons.Globe, stringResource(Res.string.subs_website)) { onLink(sub.webPageUrl) })
                if (link) add(Triple(GlassIcons.Copy, if (faActions) "کپی لینک" else "Copy link") { actionPlatform.copyToClipboard(sub.url) })
                add(Triple(GlassIcons.Pencil, if (faActions) "تغییر نام / ویرایش" else "Rename / edit", onEdit))
                if (link) add(Triple(GlassIcons.Qr, if (faActions) "کد QR" else "QR code", onQr))
                if (onUp != null) add(Triple(GlassIcons.Up, if (faActions) "بردن به بالا" else "Move up", onUp))
            }
            Column(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 8.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(if (com.carbonvpn.app.ui.theme.LocalAppDarkTheme.current) Color.White.copy(alpha = 0.05f) else Color.White.copy(alpha = 0.55f))
                    .border(1.2.dp, Color(0xFF0A84FF).copy(alpha = 0.35f), RoundedCornerShape(28.dp))
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                subActions.chunked(3).forEach { rowActions ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        rowActions.forEach { (icon, label, act) ->
                            SubTool(icon, label, false, look, Modifier.weight(1f), act)
                        }
                        repeat(3 - rowActions.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(look.line))
                Row(
                    Modifier.fillMaxWidth().height(48.dp).seated(shape = CircleShape, fill = if (com.carbonvpn.app.ui.theme.LocalAppDarkTheme.current) Color(0xFF3A1D22) else Color(0xFFFDECEA))
                        .clickable(role = Role.Button, onClick = onDelete),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                ) {
                    Icon(GlassIcons.Trash, contentDescription = null, tint = look.bad, modifier = Modifier.size(18.dp))
                    Text(stringResource(Res.string.action_delete), style = look.body.copy(fontWeight = FontWeight.Bold), color = look.bad, maxLines = 1)
                }
            }
        }
        }
    }
}

/** vc137: subscription action — same seated circle as server tools, full centered label below. */
@Composable
private fun SubTool(icon: ImageVector, label: String, danger: Boolean, look: AiLook, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val dark = com.carbonvpn.app.ui.theme.LocalAppDarkTheme.current
    Column(
        modifier.heightIn(min = 76.dp).clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            Modifier.size(48.dp).clip(CircleShape).background(Color(0xFF0A84FF)).seated(
                shape = CircleShape,
                fill = if (danger) {
                    if (dark) Color(0xFF3A1D22) else Color(0xFFFDECEA)
                } else if (dark) Color(0xFF1D3A5F) else Color(0xFFEAF4FF),
                borderColor = if (danger && !dark) Color(0xFFF3B8B2) else null,
            ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
        }
        Text(
            label,
            style = look.body.copy(fontSize = 11.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold),
            color = if (danger) look.bad else look.soft,
            maxLines = 2, softWrap = true, overflow = TextOverflow.Visible,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.fillMaxWidth().heightIn(min = 30.dp).padding(horizontal = 2.dp),
        )
    }
}

/** When it was last fetched, in the words of a person. */
@Composable
private fun updatedAgo(at: Long): String {
    val minutes = (com.carbonvpn.app.platform.currentTimeMillis() - at) / 60_000L
    return when {
        at <= 0 -> stringResource(Res.string.subs_never)
        minutes < 1 -> stringResource(Res.string.subs_ago_now)
        minutes < 60 -> stringResource(Res.string.subs_ago_min, minutes.toInt())
        minutes < 48 * 60 -> stringResource(Res.string.subs_ago_hour, (minutes / 60).toInt())
        else -> stringResource(Res.string.subs_ago_day, (minutes / 1440).toInt())
    }
}

@Composable
private fun NewGroupForm(look: AiLook, onAdd: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    fun done() { if (name.isNotBlank()) { onAdd(name); name = "" } }
    Row(
        Modifier.fillMaxWidth().seated().padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Field(name, stringResource(Res.string.groups_name), look, Modifier.weight(1f), onDone = ::done) { name = it }
        Pill(stringResource(Res.string.action_add), look, strong = true, enabled = name.isNotBlank(), onClick = ::done)
    }
}

@Composable
private fun Field(value: String, hint: String, look: AiLook, modifier: Modifier, onDone: () -> Unit = {}, onChange: (String) -> Unit) {
    BasicTextField(
        value, onChange, modifier.heightIn(min = 48.dp).padding(vertical = 10.dp),
        textStyle = look.body.copy(color = look.text), cursorBrush = SolidColor(look.accent), singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { onDone() }),
        decorationBox = { inner ->
            Box(contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) Text(hint, style = look.body, color = look.soft, maxLines = 2, overflow = TextOverflow.Visible)
                inner()
            }
        },
    )
}

@Composable
private fun Pill(text: String, look: AiLook, strong: Boolean, icon: ImageVector? = null, enabled: Boolean = true, open: Boolean? = null, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val color = if (strong) look.onAccent else look.text
    Row(
        modifier.alpha(if (enabled) 1f else 0.4f).heightIn(min = 48.dp).seated(shape = CircleShape, fill = if (strong) look.accent else null)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick).padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        if (icon != null) Icon(icon, null, tint = color, modifier = Modifier.size(15.dp))
        Text(text, style = look.body.copy(fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold), color = color, maxLines = 2, overflow = TextOverflow.Visible, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        if (open != null) Chevron(open, color)
    }
}

/** Points down while closed and turns up when open; drawn, so a right-to-left page does not mirror it. */
@Composable
private fun Chevron(open: Boolean, color: Color, modifier: Modifier = Modifier) {
    val turn by androidx.compose.animation.core.animateFloatAsState(
        if (open) -1f else 1f,
        com.carbonvpn.app.ui.components.ExpandableCardMotion.chevronSpec(),
        label = "chevron",
    )
    androidx.compose.foundation.Canvas(modifier.size(width = 13.dp, height = 8.dp)) {
        val pen = 2.dp.toPx()
        val mid = androidx.compose.ui.geometry.Offset(size.width / 2, size.height / 2 + turn * (size.height / 2 - pen))
        val side = size.height / 2 - turn * (size.height / 2 - pen)
        drawLine(color, androidx.compose.ui.geometry.Offset(pen, side), mid, pen, androidx.compose.ui.graphics.StrokeCap.Round)
        drawLine(color, mid, androidx.compose.ui.geometry.Offset(size.width - pen, side), pen, androidx.compose.ui.graphics.StrokeCap.Round)
    }
}

@Composable
private fun PresetField(label: StringResource, value: String, singleLine: Boolean = true, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(stringResource(label)) },
        singleLine = singleLine,
        minLines = if (singleLine) 1 else 2,
        maxLines = if (singleLine) 1 else 4,
        modifier = Modifier.fillMaxWidth().seated(),
    shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp), colors = com.carbonvpn.app.ui.components.seatedTextFieldColors())
}

@Composable
private fun UserAgentPicker(value: String, onChange: (String) -> Unit) {
    val default = ConfigRepository.DEFAULT_UA
    val alt = ConfigRepository.ALT_UA
    val singBox = ConfigRepository.SING_BOX_UA
    val isDefault = value.isBlank() || value == default
    val isAlt = value == alt
    val isSingBox = value == singBox || value == ConfigRepository.LEGACY_SING_BOX_UA
    var custom by remember { mutableStateOf(!isDefault && !isAlt && !isSingBox) }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            stringResource(Res.string.subs_ua_preset),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        androidx.compose.foundation.layout.FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            com.carbonvpn.app.ui.components.SeatedChip(
                selected = isDefault && !custom,
                onClick = { custom = false; onChange("") },
                label = { Text(stringResource(Res.string.subs_ua_v2rayng), maxLines = 1) },)
            com.carbonvpn.app.ui.components.SeatedChip(
                selected = isAlt && !custom,
                onClick = { custom = false; onChange(alt) },
                label = { Text(stringResource(Res.string.subs_ua_carbon), maxLines = 1) },)
            com.carbonvpn.app.ui.components.SeatedChip(
                selected = isSingBox && !custom,
                onClick = { custom = false; onChange(singBox) },
                label = { Text("sing-box", maxLines = 1) },)
            com.carbonvpn.app.ui.components.SeatedChip(
                selected = custom,
                onClick = { custom = true },
                label = { Text(stringResource(Res.string.subs_ua_custom), maxLines = 1) },)
        }
        if (custom) {
            OutlinedTextField(
                value = value,
                onValueChange = onChange,
                placeholder = { Text(default) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().seated(),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp), colors = com.carbonvpn.app.ui.components.seatedTextFieldColors())
        }
        Text(
            stringResource(Res.string.subs_ua_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SubscriptionUsage(
    sub: com.carbonvpn.app.domain.config.Subscription,
    onOpen: (String) -> Unit,
) {
    val used = sub.used
    val total = sub.total
    val expireAt = sub.expireAt
    if (used == null && total == null && expireAt == null && sub.supportUrl == null && sub.webPageUrl == null) return

    val now = com.carbonvpn.app.platform.currentTimeMillis()
    val fraction = if (used != null && total != null && total > 0) (used.toDouble() / total).toFloat() else null
    val expired = expireAt != null && expireAt <= now
    val daysLeft = expireAt?.let { ((it - now) / 86_400_000L).toInt() }
    val exhausted = fraction != null && fraction >= 1f
    val warning = !expired && !exhausted && ((fraction != null && fraction > 0.8f) || (daysLeft != null && daysLeft < 3))
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val stateColor = when {
        expired || exhausted -> MaterialTheme.colorScheme.error
        warning -> if (dark) androidx.compose.ui.graphics.Color(0xFFFFB74D) else androidx.compose.ui.graphics.Color(0xFF9A5B00)
        else -> MaterialTheme.colorScheme.primary
    }

    Column(
        Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val faUsage = androidx.compose.ui.text.intl.Locale.current.language == "fa"
            val usageText = when {
                used != null && total != null && total > 0 -> {
                    val remaining = (total - used).coerceAtLeast(0)
                    if (faUsage) {
                        "باقی‌مانده ${ltrIsolate(formatBytes(remaining))} از ${ltrIsolate(formatBytes(total))} · مصرف ${ltrIsolate(formatBytes(used))}"
                    } else {
                        "${ltrIsolate(formatBytes(remaining))} left of ${ltrIsolate(formatBytes(total))} · ${ltrIsolate(formatBytes(used))} used"
                    }
                }
                used != null -> stringResource(Res.string.subs_usage_unlimited, ltrIsolate(formatBytes(used)))
                else -> null
            }
            Column(Modifier.weight(1f)) {
                if (used != null && total != null && total > 0) {
                    Text(
                        ltrIsolate(formatBytes((total - used).coerceAtLeast(0))),
                        style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface, maxLines = 1,
                    )
                }
                if (usageText != null) Text(
                    usageText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Visible,
                )
            }
            val expiryText = when {
                expired -> stringResource(Res.string.subs_expired)
                exhausted -> stringResource(Res.string.subs_quota_exhausted)
                daysLeft == null -> null
                daysLeft <= 0 -> stringResource(Res.string.subs_expires_today)
                daysLeft == 1 -> stringResource(Res.string.subs_one_day_left)
                else -> stringResource(Res.string.subs_days_left, daysLeft)
            }
            if (expiryText != null) {
                Box(
                    Modifier.clip(CircleShape)
                        .background(stateColor.copy(alpha = 0.12f))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Text(
                        expiryText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = stateColor, maxLines = 1,
                    )
                }
            }
        }
        if (fraction != null) {
            // Progress always fills left-to-right with the USED share,
            // matching the numbers above in both RTL and LTR.
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr,
            ) {
                androidx.compose.material3.LinearProgressIndicator(
                    progress = { fraction.coerceIn(0f, 1f) },
                    color = stateColor,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier.fillMaxWidth().height(4.dp),
                )
            }
        }
        // vc136: support/website moved into the card three-dot menu.

    }
}

