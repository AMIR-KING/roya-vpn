@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.foundation.ExperimentalFoundationApi::class,
)

package com.carbonvpn.app.ui.servers

import com.carbonvpn.app.ui.components.SeatedIconButton
import com.carbonvpn.app.ui.components.seatedCard

import androidx.compose.ui.unit.sp

import com.carbonvpn.app.ui.components.seated

import androidx.compose.foundation.border
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyGridState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.rememberScrollState
import com.carbonvpn.app.ui.theme.CircleShape
import com.carbonvpn.app.ui.theme.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.foundation.verticalScroll
import com.carbonvpn.app.ui.carbon.GuideStep
import com.carbonvpn.app.ui.carbon.GuideSteps
import com.carbonvpn.app.ui.settings.AiButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.graphicsLayer
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.carbonvpn.app.shared.resources.Res
import com.carbonvpn.app.shared.resources.*
import com.carbonvpn.app.data.config.ConfigRepository
import com.carbonvpn.app.data.net.GeoLookup
import com.carbonvpn.app.data.net.PingCoordinator
import com.carbonvpn.app.data.net.PingService
import com.carbonvpn.app.core.AutoSelect
import com.carbonvpn.app.domain.config.AutoSelectIds
import com.carbonvpn.app.domain.config.ConfigParseException
import com.carbonvpn.app.domain.config.VpnProfile
import com.carbonvpn.app.ui.onboarding.TourTargets
import com.carbonvpn.app.ui.onboarding.tourTarget
import com.carbonvpn.app.ui.glass.glassChrome
import com.carbonvpn.app.ui.platform.LocalPlatform
import com.carbonvpn.app.ui.format.formatBytes
import com.carbonvpn.app.ui.components.MorphingBlob
import com.carbonvpn.app.ui.components.PageHeader
import com.carbonvpn.app.ui.theme.Personalization
import com.carbonvpn.app.ui.theme.readableOn
import com.carbonvpn.app.ui.theme.CarbonGradients
import com.carbonvpn.app.ui.theme.pingColor
import com.carbonvpn.app.ui.theme.ZedLime
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.carbonvpn.app.ui.platform.mouseDragScroll
import com.carbonvpn.app.ui.platform.mouseWheelScroll
import com.carbonvpn.app.ui.platform.onSecondaryClick
import com.carbonvpn.app.ui.platform.GridScrollbar
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.draw.clip
import androidx.compose.material3.CircularProgressIndicator
import com.carbonvpn.app.ui.platform.appVerticalScroll
import com.carbonvpn.app.ui.platform.mouseDragScrollVertical
import com.carbonvpn.app.ui.platform.rememberAppSheetState
import com.carbonvpn.app.ui.noir.noirServersRise

@Composable
fun ServersScreen(
    repository: ConfigRepository,
    contentPadding: PaddingValues,
    onServerActivated: () -> Unit,
    onFreeEngineActivated: () -> Unit = onServerActivated,
    modifier: Modifier = Modifier,
    twoColumns: Boolean = false,
    showAllGroup: Boolean = true,
    confirmRemove: Boolean = true,

    realPingConcurrency: Int = 16,
    delayTestUrl: String = "",
    autoTestAfterUpdate: Boolean = false,
    autoRemoveInvalidAfterTest: Boolean = false,
    autoSortAfterTest: Boolean = false,

    personalization: Personalization = Personalization.Default,
    reduceMotion: Boolean = false,
    screenTransition: com.carbonvpn.app.domain.model.ScreenTransition = com.carbonvpn.app.domain.model.ScreenTransition.Push,
    detectServerLocation: Boolean = false,
    onDetectServerLocation: ((Boolean) -> Unit)? = null,
    // WebTunnel: null = built-in Tor bridges, otherwise the user's own webtunnel bridge line.
    onUseWebTunnel: (String?) -> Unit = {},
    // Tor page bridge pick: the bundled bridge line + its transport, stored as own bridges.
    onUseTorBridge: (transport: String, line: String) -> Unit = { _, _ -> },
    addPrefs: com.carbonvpn.app.domain.model.NoirPrefs = com.carbonvpn.app.domain.model.NoirPrefs(),
    onAddPrefsChange: (com.carbonvpn.app.domain.model.NoirPrefs) -> Unit = {},
) {
    val platform = LocalPlatform.current
    // Carbon: one list of every server, no group tabs (subscriptions live in the menu).
    @Suppress("NAME_SHADOWING") val showAllGroup = true
    val scope = rememberCoroutineScope()
    val entranceStart = remember { System.currentTimeMillis() }
    val design = com.carbonvpn.app.ui.theme.LocalAppDesign.current
    val roya = design == com.carbonvpn.app.domain.model.AppDesign.Noir
    val glass = false
    val noir = design.noirLayout
    val modern = roya || glass || noir
    val springIn = !reduceMotion && (design == com.carbonvpn.app.domain.model.AppDesign.Noir || modern)
    var query by rememberSaveable { mutableStateOf("") }
    // Vc58 quick filters: all / fastest / connected / country / protocol.
    var quickFilter by rememberSaveable { mutableStateOf("all") }
    var filterProtocol by rememberSaveable { mutableStateOf("") }
    var filterCountry by rememberSaveable { mutableStateOf("") }
    var filterPanel by rememberSaveable { mutableStateOf<String?>(null) }
    // vc161: never restored open after tab/process return; closed by default.
    var subMenuOpen by remember { mutableStateOf(false) }
    var subCols by rememberSaveable { mutableIntStateOf(2) }
    var noirOpenId by rememberSaveable { mutableStateOf<String?>(null) }
    val noirConnection = if (noir) com.carbonvpn.app.ui.noir.rememberNoirServersConnection()
    else com.carbonvpn.app.domain.model.ConnectionState.Idle
    val lockedCannotShare = stringResource(Res.string.locked_cannot_share)

    fun toastImportFailure(e: Throwable) {
        if (e is ConfigRepository.SubscriptionNotFetchedException) {
            scope.launch {
                platform.toast(
                    if (e.savedForLater) getString(Res.string.subs_saved_unreachable, e.name)
                    else getString(Res.string.subs_failed),
                )
            }
            return
        }
        val ovpn = (e as? com.carbonvpn.app.domain.config.OvpnConfig.UnsupportedException)?.reason
        val res = when {
            ovpn != null -> when (ovpn) {
                com.carbonvpn.app.domain.config.OvpnConfig.Reason.NoRemote -> Res.string.import_err_ovpn_no_remote
                com.carbonvpn.app.domain.config.OvpnConfig.Reason.Tap -> Res.string.import_err_ovpn_tap
                com.carbonvpn.app.domain.config.OvpnConfig.Reason.ExternalFiles -> Res.string.import_err_ovpn_files
                com.carbonvpn.app.domain.config.OvpnConfig.Reason.UnsupportedCredentials ->
                    Res.string.import_err_ovpn_creds
            }

            e is com.carbonvpn.app.domain.config.AmneziaLink.UnsupportedException -> when (e.reason) {
                com.carbonvpn.app.domain.config.AmneziaLink.Reason.Backup ->
                    Res.string.import_err_amnezia_backup
                com.carbonvpn.app.domain.config.AmneziaLink.Reason.Subscription ->
                    Res.string.import_err_amnezia_subscription
                com.carbonvpn.app.domain.config.AmneziaLink.Reason.NoRunnableContainer ->
                    Res.string.import_err_amnezia_unsupported
            }
            else -> when ((e as? ConfigParseException)?.reason) {
                ConfigParseException.Reason.UnsupportedSsCipher -> Res.string.import_err_ss_cipher
                ConfigParseException.Reason.MissingSsCipher -> Res.string.import_err_ss_no_cipher
                ConfigParseException.Reason.UnsupportedSsPlugin -> Res.string.import_err_ss_plugin
                else -> Res.string.config_invalid
            }
        }
        scope.launch { platform.toast(getString(res)) }
    }

    fun toastRes(res: StringResource, vararg args: Any) {
        scope.launch { platform.toast(getString(res, *args)) }
    }

    val customJsonInvalid = stringResource(Res.string.custom_json_invalid)
    val singBoxJsonInvalid = stringResource(Res.string.singbox_json_invalid)

    var obfuscateCandidates by remember { mutableStateOf<List<String>>(emptyList()) }

    var ovpnPrompt by remember { mutableStateOf<OvpnPrompt?>(null) }
    // Paste/QR imports of an auth-user-pass .ovpn must ask for the
    // OpenVPN username/password too, like file/archive import already did;
    // otherwise the profile is stored without credentials and cannot connect.
    fun ovpnCredentialPromptFor(text: String): OvpnPrompt? {
        val info = runCatching {
            com.carbonvpn.app.domain.config.OvpnConfig
                .takeIf { it.looksLikeOvpn(text) }?.inspect(text)
        }.getOrNull() ?: return null
        return if (info.needsCredentials && !info.hasInlineCredentials) {
            OvpnPrompt(text = text, name = info.name)
        } else {
            null
        }
    }
    var archivePick by remember { mutableStateOf<List<com.carbonvpn.app.data.config.ConfigArchive.Entry>?>(null) }

    suspend fun offerObfuscationAfter(block: suspend () -> Unit) {
        val before = repository.profiles.value.map { it.id }.toSet()
        block()
        val fresh = repository.profiles.value.map { it.id }.filterNot { it in before }
        if (fresh.isNotEmpty()) obfuscateCandidates = repository.plainWireguardAmong(fresh)
    }

    fun importScanned(text: String) {
        if (com.carbonvpn.app.domain.config.RoyaLink.isRoyaLink(text)) {
            com.carbonvpn.app.core.DeepLinkBus.request(
                com.carbonvpn.app.domain.config.DeepLinkRequest.Roya(text.trim()))
            return
        }
        ovpnCredentialPromptFor(text)?.let { ovpnPrompt = it; return }
        scope.launch(kotlinx.coroutines.Dispatchers.Default) {
            var outcome: Result<com.carbonvpn.app.data.config.ConfigRepository.PastedImport>? = null
            offerObfuscationAfter { outcome = repository.importPasted(text) }
            outcome!!
                .onSuccess { r ->
                    platform.toast(
                        when {
                            r.subscription -> getString(Res.string.subs_imported, r.subscriptionName, r.count)
                            r.count > 0 -> getString(Res.string.servers_imported, r.count)

                            r.duplicates > 0 -> getString(Res.string.servers_already_added, r.duplicates)
                            else -> getString(Res.string.config_invalid)
                        },
                    )
                }
                .onFailure { toastImportFailure(it) }
        }
    }

    suspend fun importArchive(bytes: ByteArray) {
        val entries = withContext(kotlinx.coroutines.Dispatchers.Default) {
            com.carbonvpn.app.data.config.ConfigArchive.entries(bytes)
        }
        if (entries.isEmpty()) {
            toastRes(Res.string.archive_no_configs)
            return
        }
        val credentialOvpn = entries.filter { e ->
            (e.isOvpn || com.carbonvpn.app.domain.config.OvpnConfig.looksLikeOvpn(e.text)) &&
                runCatching { com.carbonvpn.app.domain.config.OvpnConfig.inspect(e.text) }
                    .getOrNull()?.let { it.needsCredentials && !it.hasInlineCredentials } == true
        }
        if (credentialOvpn.isNotEmpty() && credentialOvpn.size == entries.size) {
            archivePick = credentialOvpn
            return
        }
        var outcome: com.carbonvpn.app.data.config.ConfigRepository.ArchiveImport? = null
        withContext(kotlinx.coroutines.Dispatchers.Default) {
            offerObfuscationAfter { outcome = repository.importArchive(entries) }
        }
        val r = outcome ?: return
        platform.toast(
            when {
                r.added > 0 -> getString(Res.string.archive_imported, r.added, entries.size)
                r.duplicates > 0 -> getString(Res.string.servers_already_added, r.duplicates)
                else -> getString(Res.string.archive_no_configs)
            },
        )
    }

    suspend fun importPicked(picked: com.carbonvpn.app.ui.platform.FilePick) {
        if (com.carbonvpn.app.data.config.ConfigArchive.isZip(picked.bytes)) {
            importArchive(picked.bytes)
            return
        }
        // vc69 decryptor: locked/special config files from other apps are
        // opened on-device and standard configs extracted for import.
        val decrypted = if (com.carbonvpn.app.domain.config.ConfigDecryptor.isSupportedName(picked.name)) {
            com.carbonvpn.app.domain.config.ConfigDecryptor.extract(picked.bytes)
        } else null
        if (com.carbonvpn.app.domain.config.ConfigDecryptor.isSupportedName(picked.name) &&
            picked.name.substringAfterLast('.', "").lowercase() !in setOf("conf", "json", "txt") &&
            decrypted == null
        ) {
            platform.toast(if (androidx.compose.ui.text.intl.Locale.current.language == "fa") "این فایل قفل‌شده باز نشد؛ فرمتش پشتیبانی نمی‌شود یا به حساب برنامه اصلی وابسته است" else "This locked file could not be opened; its format is unsupported or bound to the original app account")
            return
        }
        val text = decrypted ?: picked.bytes.decodeToString()
        if (text.isBlank()) {
            toastRes(Res.string.config_invalid)
            return
        }
        val fileName = picked.name.substringBeforeLast('.').takeIf { it.isNotBlank() }

        val namedOvpn = picked.name.endsWith(".ovpn", ignoreCase = true)
        val info = runCatching {
            com.carbonvpn.app.domain.config.OvpnConfig
                .takeIf { namedOvpn || it.looksLikeOvpn(text) }?.inspect(text)
        }
        info.onFailure {
            toastImportFailure(it)

            if (namedOvpn) return
        }
        val ovpn = info.getOrNull()
        if (ovpn != null && ovpn.needsCredentials && !ovpn.hasInlineCredentials) {
            ovpnPrompt = OvpnPrompt(text = text, name = fileName ?: ovpn.name)
            return
        }
        if (ovpn != null) {
            val beforeIds = repository.profiles.value.map { it.id }.toSet()
            repository.addOvpn(text, name = fileName ?: ovpn.name)
                .onSuccess {
                    repository.profiles.value.firstOrNull { it.id !in beforeIds }
                        ?.let { repository.setActive(it.id) }
                    platform.toast(getString(Res.string.servers_imported, 1))
                }
                .onFailure { toastImportFailure(it) }
            return
        }
        val beforeIds = repository.profiles.value.map { it.id }.toSet()
        withContext(kotlinx.coroutines.Dispatchers.Default) { repository.importPasted(text) }
            .onSuccess { r ->
                if (r.count > 0) repository.profiles.value.firstOrNull { it.id !in beforeIds }
                    ?.let { repository.setActive(it.id) }
                platform.toast(
                    when {
                        r.subscription -> getString(Res.string.subs_imported, r.subscriptionName, r.count)
                        r.count > 0 -> getString(Res.string.servers_imported, r.count)
                        r.duplicates > 0 -> getString(Res.string.servers_already_added, r.duplicates)
                        else -> getString(Res.string.config_invalid)
                    },
                )
            }
            .onFailure { toastImportFailure(it) }
    }

    fun importFromFile() {
        scope.launch {
            importPicked(platform.pickFileBytes() ?: return@launch)
        }
    }

    androidx.compose.runtime.LaunchedEffect(platform) {
        platform.droppedFiles.collect { pending ->
            if (pending.isEmpty()) return@collect
            platform.takeDroppedFiles().forEach { file ->
                androidx.compose.runtime.snapshotFlow { ovpnPrompt }.first { it == null }
                importPicked(file)
            }
        }
    }

    fun importFromClipboard() {
        val text = platform.readClipboard()
        if (text.isNullOrBlank()) {
            toastRes(Res.string.paste_empty)
            return
        }
        if (com.carbonvpn.app.domain.config.RoyaLink.isRoyaLink(text)) {
            com.carbonvpn.app.core.DeepLinkBus.request(
                com.carbonvpn.app.domain.config.DeepLinkRequest.Roya(text.trim()))
            return
        }
        ovpnCredentialPromptFor(text)?.let { ovpnPrompt = it; return }

        scope.launch(kotlinx.coroutines.Dispatchers.Default) {
            var outcome: Result<com.carbonvpn.app.data.config.ConfigRepository.PastedImport>? = null
            offerObfuscationAfter { outcome = repository.importPasted(text) }
            outcome!!
                .onSuccess { r ->
                    platform.toast(
                        when {
                            r.subscription -> getString(Res.string.subs_imported, r.subscriptionName, r.count)
                            r.count > 0 -> getString(Res.string.servers_imported, r.count)

                            r.duplicates > 0 -> getString(Res.string.servers_already_added, r.duplicates)
                            else -> getString(Res.string.config_invalid)
                        },
                    )
                }
                .onFailure { toastImportFailure(it) }
        }
    }
    val profiles by repository.profiles.collectAsStateWithLifecycle()
    val subscriptions by repository.subscriptions.collectAsStateWithLifecycle()
    val activeId by repository.activeId.collectAsStateWithLifecycle()

    var showAddSheet by remember { mutableStateOf(false) }
    // Add Server navigation: open the chosen page immediately, no artificial
    // delay (Amir 2026-12-28: the options page came up late).
    var returnToAdd by remember { mutableStateOf(false) }
    var addExitToLeft by remember { mutableStateOf(true) }
    // ONE shared opener for every Add Server option (Amir 2026-12-29):
    // the destination opens FIRST underneath, then the Add Server page
    // slides+ fades away over it (250ms, right-to-left) — Servers never
    // flashes and no option jumps without animation.
    // ONE stack Servers -> Add -> option (vc54): the Add list stays in
    // the stack underneath; back from any option returns to it with its
    // scroll preserved. Only a successful save goes to Servers.
    fun openAddOption(action: () -> Unit) {
        returnToAdd = true
        addExitToLeft = true
        action()
        com.carbonvpn.app.core.LogBus.log(com.carbonvpn.app.core.LogSource.App, 'D', "Roya/AddServer stack Servers>Add>option")
    }
    fun savedToServers() {
        returnToAdd = false
        showAddSheet = false
        com.carbonvpn.app.core.LogBus.log(com.carbonvpn.app.core.LogSource.App, 'D', "Roya/AddServer save -> Servers")
        onServerActivated()
    }
    fun freeSavedToServers() {
        returnToAdd = false
        showAddSheet = false
        com.carbonvpn.app.core.LogBus.log(com.carbonvpn.app.core.LogSource.App, 'D', "Roya/AddServer save -> Servers")
        onFreeEngineActivated()
    }
    var showManual by remember { mutableStateOf(false) }
    var manualProtocolKey by remember { mutableStateOf<String?>(null) }

    var fanOpen by remember { mutableStateOf(false) }
    var showSubs by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<VpnProfile?>(null) }
    var deleteTarget by remember { mutableStateOf<VpnProfile?>(null) }
    var updating by remember { mutableStateOf(false) }
    var pingMenu by remember { mutableStateOf(false) }
    // vc161: per-server delay test in flight, profileId -> "tcp"/"real"
    // (same loading state the Subscription page shows).
    var pingTesting by remember { mutableStateOf<Map<String, String>>(emptyMap()) }

    val pingProgress by PingCoordinator.progress.collectAsStateWithLifecycle()
    val testing = pingProgress != null

    var showRealDelayNote by remember { mutableStateOf(false) }
    var overflowOpen by remember { mutableStateOf(false) }
    var confirmDeleteAll by remember { mutableStateOf(false) }

    var confirmDeleteInvalid by remember { mutableStateOf<Int?>(null) }
    var editTarget by remember { mutableStateOf<VpnProfile?>(null) }

    var moveTarget by remember { mutableStateOf<VpnProfile?>(null) }

    var qrTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    var royaLinkTarget by remember { mutableStateOf<com.carbonvpn.app.domain.config.VpnProfile?>(null) }
    var showCustomJson by remember { mutableStateOf(false) }
    var showPsiphon by remember { mutableStateOf(false) }
    var simpleEngine by remember { mutableStateOf<String?>(null) }
    var showDnsTunnel by remember { mutableStateOf(false) }
    var showMasterDns by remember { mutableStateOf(false) }
    var showOpenConnect by remember { mutableStateOf(false) }
    var showIkev2 by remember { mutableStateOf(false) }
    var showSsh by remember { mutableStateOf(false) }
    var showProxyChain by remember { mutableStateOf(false) }
    var showCrossChain by remember { mutableStateOf(false) }
    var showGeph by remember { mutableStateOf(false) }
    var accountEngine by remember { mutableStateOf<String?>(null) }
    var showTelegramProxy by remember { mutableStateOf(false) }
    var showProxySystem by remember { mutableStateOf(false) }
    var showProton by remember { mutableStateOf(false) }
    var showRoyaFree by remember { mutableStateOf(false) }
    var showUrnetwork by remember { mutableStateOf(false) }
    // Back from any Add Server page returns to Add Server (Amir 2026-12-28).
    val anyAddPageOpen = showManual || showCustomJson || showPsiphon || simpleEngine != null ||
        showDnsTunnel || showMasterDns || showOpenConnect || showIkev2 || showSsh ||
        showProxyChain || showCrossChain ||
        showGeph || accountEngine != null || showTelegramProxy || showProxySystem || showProton || showRoyaFree || showUrnetwork || showSubs
    // System/predictive back: option -> Add Server -> Servers, one step
    // each, Add list scroll preserved (sheet stays composed underneath).
    com.carbonvpn.app.ui.platform.BackHandler(enabled = anyAddPageOpen || showAddSheet) {
        if (anyAddPageOpen) {
            showManual = false; showCustomJson = false; showPsiphon = false
            simpleEngine = null; showDnsTunnel = false; showMasterDns = false
            showOpenConnect = false; showIkev2 = false; showSsh = false
            showProxyChain = false; showCrossChain = false; showGeph = false
            accountEngine = null; showTelegramProxy = false; showProxySystem = false; showProton = false; showRoyaFree = false; showUrnetwork = false; showSubs = false
            com.carbonvpn.app.core.LogBus.log(com.carbonvpn.app.core.LogSource.App, 'D', "Roya/AddServer gesture back option>Add")
        } else {
            returnToAdd = false; showAddSheet = false
            com.carbonvpn.app.core.LogBus.log(com.carbonvpn.app.core.LogSource.App, 'D', "Roya/AddServer gesture back Add>Servers")
        }
    }
    var wasAddPageOpen by remember { mutableStateOf(false) }
    // vc161: dock stays fixed on the Subscription page too, so opening it
    // (manage sublinks / overflow / Add) never hides the dock; every other
    // Add page keeps the old dock-hiding behaviour.
    androidx.compose.runtime.LaunchedEffect(anyAddPageOpen, showAddSheet, showSubs) {
        AddPageUi.open = (anyAddPageOpen || showAddSheet) && !showSubs
    }
    // Dock must never vanish: if Servers leaves composition (tab switch,
    // process recreation) while an Add page was open, AddPageUi.open stayed
    // true forever and hid the dock on Home until force-stop (Amir 2026-12-29).
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { AddPageUi.open = false }
    }
    androidx.compose.runtime.LaunchedEffect(anyAddPageOpen) {
        if (anyAddPageOpen) wasAddPageOpen = true
        else if (wasAddPageOpen) {
            wasAddPageOpen = false
            if (returnToAdd) {
                // Back (top or phone) from an option: one step to Add.
                showAddSheet = true
                com.carbonvpn.app.core.LogBus.log(com.carbonvpn.app.core.LogSource.App, 'D', "Roya/AddServer back option>Add")
            }
        }
    }

    val servers = profiles.filterNot { it.isLocked }

    val chainCandidates = servers.filter {
        it.rawPayload() != null && (!it.isCustom || it.isServerless) && !it.isManagedTunnel && !it.isProxyChain &&
            !it.isSingBoxConfig
    }

    val spoofCandidates = servers.filter {
        it.rawPayload() != null && !it.isManagedTunnel && !it.isProxyChain &&
            !it.isCrossChain && !it.isSniSpoof && !it.isIkev2
    }
    val crossCarriers = servers.filter { it.canCarryChain && !it.isCrossChain }
    val crossExits = servers.filter { it.canDialThroughProxy && !it.isCrossChain }

    val udpMismatchTemplate = stringResource(Res.string.crosschain_udp_unsupported)
    val crossPairError: (VpnProfile, VpnProfile) -> String? = { inner, outer ->
        repository.udpMismatch(inner, outer)?.let {
            udpMismatchTemplate.replace("%1\$s", it.protocol).replace("%2\$s", it.carrier)
        }
    }

    val activeGroupIndex: () -> Int = {
        val active = when {
            activeId != null && AutoSelectIds.isAuto(activeId) ->
                runCatching { AutoSelectIds.subscriptionOf(activeId!!) }.getOrNull().orEmpty()
            else -> profiles.firstOrNull { it.id == activeId }?.subscriptionId.orEmpty()
        }
        when {
            // Built-in engine servers live in their engine pages, not in a
            // general-list group: an active built-in lands on All.
            active.isEmpty() -> if (showAllGroup) 0 else 1
            else -> subscriptions.indexOfFirst { it.id == active }.takeIf { it >= 0 }?.plus(2)
                ?: if (showAllGroup) 0 else 1
        }
    }

    var groupIndex by rememberSaveable { mutableIntStateOf(0) }
    var updatingSubId by remember { mutableStateOf<String?>(null) }
    val openSubscription = subscriptions.getOrNull(groupIndex - 2)
    var openSubscriptionId by remember { mutableStateOf(openSubscription?.id) }
    LaunchedEffect(groupIndex) { openSubscriptionId = subscriptions.getOrNull(groupIndex - 2)?.id }
    LaunchedEffect(subscriptions) {
        val id = openSubscriptionId ?: return@LaunchedEffect
        val index = subscriptions.indexOfFirst { it.id == id }
        when {
            index >= 0 && index + 2 != groupIndex -> groupIndex = index + 2
            index < 0 -> groupIndex = activeGroupIndex()
        }
    }

    fun afterUpdatePlan() = com.carbonvpn.app.data.config.SubscriptionAutoUpdate.AfterUpdate(
        test = autoTestAfterUpdate,
        removeInvalid = autoRemoveInvalidAfterTest,
        sort = autoSortAfterTest,
        concurrency = realPingConcurrency,
        delayUrl = delayTestUrl,
        detectCountry = detectServerLocation,
    )

    fun updateSubscription(sub: com.carbonvpn.app.domain.config.Subscription) {
        if (updatingSubId != null) return
        updatingSubId = sub.id
        scope.launch {
            repository.updateSubscription(sub.id)
                .onSuccess {
                    platform.toast(getString(Res.string.servers_imported, it))
                    if (autoTestAfterUpdate) {
                        com.carbonvpn.app.data.config.SubscriptionAutoUpdate.startTest(repository, afterUpdatePlan())
                    }
                }
                .onFailure { platform.toast(getString(Res.string.subs_failed)) }
            updatingSubId = null
        }
    }

    LaunchedEffect(Unit) { groupIndex = activeGroupIndex() }
    LaunchedEffect(showAllGroup) {
        if (!showAllGroup && groupIndex == 0) groupIndex = activeGroupIndex()
    }

    val globalSignedIn = com.carbonvpn.app.ui.carbon.CarbonGlobal.state.collectAsStateWithLifecycle().value.signedIn
    // Carbon: Automatic, pinned, then by ping with timeouts last.
    // Amir 2026-12-28: the general list holds only the user's own/imported/
    // manual profiles. Built-in engine servers (Lantern countries, Aether
    // modes, Mozilla cities, Psiphon/Turbo, DNS/Serverless/SNI) are not
    // scattered here any more; each lives in its engine page's own list.
    // The profiles themselves stay in the repository, so the active engine
    // and Home connect flow are untouched.
    // Amir 2026-12-29: Mozilla and Lantern servers appear in the Servers
    // section and are selectable there; other built-in engines stay in
    // their own engine pages.
    fun isMozillaOrLantern(profile: com.carbonvpn.app.domain.config.VpnProfile): Boolean {
        val id = profile.id
        val prefix = com.carbonvpn.app.domain.config.CarbonBuiltIns.ID_PREFIX
        return id == prefix + "lantern" || id.startsWith(prefix + "lantern-") ||
            id == prefix + "foxy" || id.startsWith(com.carbonvpn.app.domain.config.CarbonBuiltIns.FOXY_PREFIX) ||
            id == prefix + com.carbonvpn.app.domain.config.CarbonBuiltIns.MOZILLA_MASQUE
    }
    val userServers = servers.filter { !com.carbonvpn.app.domain.config.CarbonBuiltIns.isBuiltIn(it) || isMozillaOrLantern(it) }
    val shownOrdered = com.carbonvpn.app.domain.config.CarbonBuiltIns.listOrder(when {
        subscriptions.isEmpty() || groupIndex == 0 -> userServers
        groupIndex == 1 -> userServers.filter { it.subscriptionId.isEmpty() && !com.carbonvpn.app.domain.config.CarbonBuiltIns.isBuiltIn(it) }
        else -> subscriptions.getOrNull(groupIndex - 2)?.let { sub ->
            userServers.filter { it.subscriptionId == sub.id }
        } ?: userServers
    })
    // Connected server first, then auto/pinned order from listOrder.
    // vc61-unified-filter-row-v1: one filter row only; quickFilter really filters.
    val quickShown = when (quickFilter) {
        "fastest" -> shownOrdered.filter { (it.lastPingMs ?: 0) > 0 }
            .sortedBy { it.lastPingMs ?: Int.MAX_VALUE }
        "connected" -> shownOrdered.filter { it.id == activeId }
        "country" -> if (filterCountry.isBlank()) shownOrdered
            else shownOrdered.filter { it.countryCode?.uppercase() == filterCountry }
        "protocol" -> if (filterProtocol.isBlank()) shownOrdered
            else shownOrdered.filter { it.engineLabel == filterProtocol }
        else -> shownOrdered
    }
    val shown = if (noirConnection == com.carbonvpn.app.domain.model.ConnectionState.Connected) {
        quickShown.sortedBy { if (it.id == activeId) 0 else 1 }
    } else quickShown
    val duplicateIds = remember(profiles) { repository.duplicateIds() }
    val invalidIds = remember(profiles) { repository.invalidIds() }

    val headerCount = shown.size

    // Engine-internal server lists (Amir 2026-12-28): rows are real profiles,
    // picking one activates it through the same setActive path as the general
    // list, and the ping button runs the same real-delay test as a card.
    val faLocale = androidx.compose.ui.text.intl.Locale.current.language == "fa"
    fun profileRow(profile: VpnProfile) = EngineServerRow(
        id = profile.id,
        title = com.carbonvpn.app.domain.config.CarbonBuiltIns.displayName(profile, faLocale),
        subtitle = listOfNotNull(
            profile.countryCode?.let { countryName(it) },
            com.carbonvpn.app.domain.config.CarbonBuiltIns.displayLabel(profile, faLocale),
        ).joinToString(" · "),
        countryCode = profile.countryCode,
        pingMs = profile.lastPingMs,
        active = profile.id == activeId,
    )
    fun pickEngineProfile(profile: VpnProfile, close: () -> Unit) {
        repository.setActive(profile.id)
        close()
        platform.toast(
            if (faLocale) "${com.carbonvpn.app.domain.config.CarbonBuiltIns.displayName(profile, true)} فعال شد؛ در خانه وصل کنید"
            else "${profile.name} is active; connect from Home",
        )
        freeSavedToServers()
    }
    suspend fun pingEngineProfile(profile: VpnProfile): Int? {
        repository.clearPings(listOf(profile.id), persist = false)
        val ms = PingService.realDelay(
            profile,
            url = delayTestUrl.ifBlank { com.carbonvpn.app.data.net.NetworkInfoRepository.DELAY_TEST_URL },
        )
        val cc = if (ms > 0 && detectServerLocation) PingService.exitCountry(profile) else null
        repository.setPing(profile.id, if (ms > 0) ms.toInt() else PingService.FAILED_PING, cc)
        return if (ms > 0) ms.toInt() else PingService.FAILED_PING
    }

    val autoScope: String? = when {
        subscriptions.isEmpty() || groupIndex == 0 -> null
        groupIndex == 1 -> ""
        else -> subscriptions.getOrNull(groupIndex - 2)?.id
    }
    val autoId = AutoSelectIds.of(autoScope)
    val autoMembers = remember(profiles, autoScope) { repository.autoSelectMembers(autoScope) }
    val autoSession by AutoSelect.session.collectAsStateWithLifecycle()
    val autoLive = autoSession?.takeIf { it.profileId == autoId }
    val autoLabel = when (autoScope) {
        null -> stringResource(Res.string.auto_group_all)
        "" -> stringResource(Res.string.group_manual)
        else -> subscriptions.firstOrNull { it.id == autoScope }?.name.orEmpty()
    }

    var selecting by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf(setOf<String>()) }

    var moveSelectionTo by remember { mutableStateOf(false) }
    var confirmDeleteSelection by remember { mutableStateOf(false) }
    val shownIds = shown.map { it.id }

    androidx.compose.runtime.LaunchedEffect(shownIds) {
        if (selecting) selected = selected.intersect(shownIds.toSet())
    }
    var showAutoSheet by remember { mutableStateOf(false) }
    if (showAutoSheet) {
        AutoSelectSheet(
            groupLabel = autoLabel,
            members = autoMembers,
            live = autoLive,
            onDismiss = { showAutoSheet = false },
        )
    }

    if (showRealDelayNote) {
        AlertDialog(
            onDismissRequest = { showRealDelayNote = false },
            confirmButton = {
                TextButton(onClick = { showRealDelayNote = false }) {
                    Text(stringResource(Res.string.action_ok))
                }
            },
            icon = { Icon(painterResource(Res.drawable.ic_speed), contentDescription = null) },
            title = { Text(stringResource(Res.string.real_delay_note_title)) },
            text = {
                Text(
                    stringResource(Res.string.real_delay_note_body),

                    textAlign = androidx.compose.ui.text.style.TextAlign.Start,
                    lineHeight = androidx.compose.material3.MaterialTheme.typography.bodyMedium
                        .fontSize * 1.55f,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
        containerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color(0xFF182131) else androidx.compose.ui.graphics.Color.White, tonalElevation = 7.dp)
    }

    // Carbon: the ping button runs the real delay test at once (no TCP option, no menu).
    val startRealPing: () -> Unit = {
        PingCoordinator.start(
            profiles = shown,
            useRealDelay = true,
            concurrency = realPingConcurrency,
            delayUrl = delayTestUrl,
            chainConfig = repository::chainProbeConfig,

            clearPings = { repository.clearPings(it, persist = false) },
            detectCountry = detectServerLocation,
            onResult = { id, ms, cc -> repository.setPing(id, ms, cc, persist = false) },
            flush = { repository.flushProfiles() },

            onFinished = {
                com.carbonvpn.app.data.config.SubscriptionAutoUpdate
                    .afterTest(repository, autoRemoveInvalidAfterTest, autoSortAfterTest)
            },
        )
    }

    val pingMenuItems: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit = {
        com.carbonvpn.app.ui.glass.CarbonMenuItem(
            text = stringResource(Res.string.ping_tcp_all),
            icon = null,
            glassIcon = com.carbonvpn.app.ui.glass.GlassIcons.Speed,
            onClick = {
                pingMenu = false

                PingCoordinator.start(
                    profiles = shown,
                    useRealDelay = false,
                    concurrency = realPingConcurrency,
                    delayUrl = delayTestUrl,
                    chainConfig = repository::chainProbeConfig,

                    clearPings = { repository.clearPings(it, persist = false) },
                    detectCountry = detectServerLocation,
                    onResult = { id, ms, cc -> repository.setPing(id, ms, cc, persist = false) },
                    flush = { repository.flushProfiles() },

                    onFinished = { if (autoSortAfterTest) repository.sortByTestResults() },
                )
            },
        )
        com.carbonvpn.app.ui.glass.CarbonMenuItem(
            text = stringResource(Res.string.ping_real_all),
            divider = false,
            icon = null,
            glassIcon = com.carbonvpn.app.ui.glass.GlassIcons.Bolt,
            onClick = {
                pingMenu = false
                PingCoordinator.start(
                    profiles = shown,
                    useRealDelay = true,
                    concurrency = realPingConcurrency,
                    delayUrl = delayTestUrl,
                    chainConfig = repository::chainProbeConfig,

                    clearPings = { repository.clearPings(it, persist = false) },
                    detectCountry = detectServerLocation,
                    onResult = { id, ms, cc -> repository.setPing(id, ms, cc, persist = false) },
                    flush = { repository.flushProfiles() },

                    onFinished = {
                        com.carbonvpn.app.data.config.SubscriptionAutoUpdate
                            .afterTest(repository, autoRemoveInvalidAfterTest, autoSortAfterTest)
                    },
                )
            },
        )
    }
    if (overflowOpen) {
        // Anchored under the ⋯ button: every theme header puts ⋯ at the end
        // side of the toolbar row, so the menu's anchor box sits top-end,
        // just below that row (ZedSecure-style compact dropdown).
        Box(
            Modifier.fillMaxSize().zIndex(10f)
                .background(Color.Black.copy(alpha = 0.10f))
                .clickable { overflowOpen = false }
                .padding(top = contentPadding.calculateTopPadding() + 78.dp, end = 12.dp),
        ) {
        ServerListSheet(
            modifier = Modifier.align(Alignment.TopEnd),
            onDismiss = { overflowOpen = false },
            canUpdate = subscriptions.isNotEmpty() && !updating,
            canSelect = shown.isNotEmpty(),
            canDelete = servers.any(repository::isUsersOwn),
            showPlace = detectServerLocation.takeIf { onDetectServerLocation != null },
            countDuplicates = repository::duplicateCount,
            countDead = repository::invalidCount,
            onUpdate = {
                overflowOpen = false
                updating = true

                scope.launch(kotlinx.coroutines.Dispatchers.Default) {
                    val n = repository.updateAllSubscriptions()
                    updating = false
                    toastRes(Res.string.subs_updated, n)
                    if (autoTestAfterUpdate) {
                        com.carbonvpn.app.data.config.SubscriptionAutoUpdate.startTest(repository, afterUpdatePlan())
                    }
                }
            },
            onSelect = {
                overflowOpen = false
                selecting = true
                selected = emptySet()
            },
            onSort = {
                overflowOpen = false
                repository.sortByTestResults()
            },
            onShowPlace = { onDetectServerLocation?.invoke(it) },
            onExport = {
                overflowOpen = false
                val payload = repository.exportAllPayloads()
                if (payload.isBlank()) toastRes(Res.string.nothing_to_export) else platform.shareText(payload)
            },
            onDuplicates = {
                overflowOpen = false
                toastRes(Res.string.removed_count, repository.removeDuplicates())
            },
            onDead = {
                overflowOpen = false
                scope.launch {
                    confirmDeleteInvalid = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { repository.invalidCount() }
                }
            },
            onDeleteAll = {
                overflowOpen = false
                confirmDeleteAll = true
            },
            onSubscriptions = {
                overflowOpen = false
                showSubs = true
            },
        )
        }
    }

    Box(modifier.fillMaxSize()) {
        if (subMenuOpen) Box(Modifier.fillMaxSize().zIndex(8f).clickable { subMenuOpen = false })
        Column(Modifier.fillMaxSize().padding(top = contentPadding.calculateTopPadding())) {
            Spacer(Modifier.height(8.dp))
            if (noir) {
                com.carbonvpn.app.ui.noir.NoirServersTopBar(
                    title = stringResource(Res.string.nav_servers),
                    count = null,
                    testing = testing,
                    pingDone = pingProgress?.done ?: 0,
                    pingTotal = pingProgress?.total ?: 0,
                    // vc62-ping-menu-tap-v1: TAP opens پینگ TCP همه
                    // سرورها / تأخیر واقعی همه سرورها (both real,
                    // parallel, progressive; failures show dash).
                    onPing = { if (testing) PingCoordinator.cancel() else pingMenu = true },
                    pingMenuOpen = pingMenu,
                    onPingMenuDismiss = { pingMenu = false },
                    pingMenu = pingMenuItems,
                    onAdd = { showAddSheet = true },
                    onAddLongPress = { importFromClipboard() },
                    onMore = { overflowOpen = true },
                )
                // vc112: Servers search bar deleted at Amir order.
            } else if (glass) {
                val gc = com.carbonvpn.app.ui.glass.Glass.colors
                Row(
                    Modifier.fillMaxWidth().padding(start = 0.dp, end = 16.dp, top = 6.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Carbon: the title sits on the toolbar row instead of below it.
                    com.carbonvpn.app.ui.glass.GlassLargeTitle(stringResource(Res.string.nav_servers), Modifier.weight(1f))
                    Row(
                        Modifier
                            .height(44.dp)
                            .glassChrome(gc, com.carbonvpn.app.ui.glass.GlassShapes.capsule)
                            .padding(horizontal = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box {
                            com.carbonvpn.app.ui.glass.GlassToolIcon(
                                icon = if (testing) com.carbonvpn.app.ui.glass.GlassIcons.Stop else com.carbonvpn.app.ui.glass.GlassIcons.Bolt,
                                label = stringResource(if (testing) Res.string.ping_stop else Res.string.ping_test),
                                onClick = { if (testing) PingCoordinator.cancel() else startRealPing() },
                                modifier = Modifier.tourTarget(TourTargets.SERVERS_PING),
                            )
                            com.carbonvpn.app.ui.glass.CarbonDropdownMenu(
                                expanded = pingMenu,
                                onDismissRequest = { pingMenu = false },
                            ) {
                                pingMenuItems()
                            }
                        }
                        com.carbonvpn.app.ui.glass.GlassToolIcon(
                            icon = com.carbonvpn.app.ui.glass.GlassIcons.Plus,
                            label = stringResource(Res.string.servers_add),
                            onClick = { showAddSheet = true },
                            modifier = Modifier.tourTarget(TourTargets.SERVERS_ADD),
                        )
                        Box {
                            com.carbonvpn.app.ui.glass.GlassToolIcon(
                                icon = com.carbonvpn.app.ui.glass.GlassIcons.More,
                                label = stringResource(Res.string.servers_actions),
                                onClick = { overflowOpen = true },
                                modifier = Modifier.tourTarget(TourTargets.SERVERS_MORE),
                            )
                        }
                    }
                }
            } else if (roya) {
                com.carbonvpn.app.ui.roya.RoyaTopBar(title = stringResource(Res.string.nav_servers)) {
                    Box {
                        if (testing) {
                            com.carbonvpn.app.ui.roya.RoyaIconButton(
                                Res.drawable.ic_close,
                                stringResource(Res.string.ping_stop),
                                { PingCoordinator.cancel() },
                            )
                        } else {
                            com.carbonvpn.app.ui.roya.RoyaIconButton(
                                Res.drawable.ic_speed,
                                stringResource(Res.string.ping_test),
                                { if (testing) PingCoordinator.cancel() else startRealPing() },
                                modifier = Modifier.tourTarget(TourTargets.SERVERS_PING),
                            )
                        }
                        com.carbonvpn.app.ui.glass.CarbonDropdownMenu(
                            expanded = pingMenu,
                            onDismissRequest = { pingMenu = false },
                        ) {
                            pingMenuItems()
                        }
                    }
                    Box {
                        com.carbonvpn.app.ui.roya.RoyaIconButton(
                            Res.drawable.ic_more_vert,
                            stringResource(Res.string.servers_actions),
                            { overflowOpen = true },
                            modifier = Modifier.tourTarget(TourTargets.SERVERS_MORE),
                        )
                    }
                    com.carbonvpn.app.ui.roya.MotifButton(
                        shape = androidx.compose.material3.MaterialShapes.Clover4Leaf,
                        container = com.carbonvpn.app.ui.roya.Roya.colors.lime,
                        content = com.carbonvpn.app.ui.roya.Roya.colors.onLime,
                        icon = Res.drawable.ic_add,
                        label = stringResource(Res.string.servers_add),
                        onClick = { showAddSheet = true },
                        onLongClick = { importFromClipboard() },
                        modifier = Modifier.tourTarget(TourTargets.SERVERS_ADD),
                    )
                }
                // vc112: Servers search bar deleted at Amir order.
            } else Row(
                Modifier.fillMaxWidth().padding(end = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f)) {
                    PageHeader(
                        title = stringResource(Res.string.nav_servers),
                        subtitle = null,

                        singleLine = true,
                    )
                }
                Box {
                    SeatedIconButton(
                        painter = painterResource(Res.drawable.ic_speed),
                        label = stringResource(Res.string.ping_test),
                        onClick = { if (testing) PingCoordinator.cancel() else startRealPing() },
                        modifier = Modifier.tourTarget(TourTargets.SERVERS_PING),
                        enabled = !testing,
                        size = 48.dp, iconSize = 20.dp,
                        onLongClick = { platform.toast(if (testing) "توقف تست پینگ" else "تست پینگ همه سرورها") },
                    )
                    com.carbonvpn.app.ui.glass.CarbonDropdownMenu(
                        expanded = pingMenu,
                        onDismissRequest = { pingMenu = false },
                    ) {
                        pingMenuItems()
                    }
                }

                if (testing) {
                    SeatedIconButton(
                        painter = painterResource(Res.drawable.ic_close),
                        label = stringResource(Res.string.ping_stop),
                        onClick = { PingCoordinator.cancel() },
                    )
                }

                if (openSubscription != null) {
                    if (updatingSubId == openSubscription.id) {
                        Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        }
                    } else {
                        SeatedIconButton(
                            painter = painterResource(Res.drawable.ic_sync),
                            label = stringResource(Res.string.subs_update),
                            onClick = { updateSubscription(openSubscription) },
                            enabled = updatingSubId == null,
                        )
                    }
                } else {
                    SeatedIconButton(
                        painter = painterResource(Res.drawable.ic_info),
                        label = stringResource(Res.string.real_delay_note_title),
                        onClick = { showRealDelayNote = true },
                        size = 48.dp, iconSize = 20.dp,
                        onLongClick = { platform.toast("توضیح تست پینگ واقعی") },
                    )
                }
                if (false) SeatedIconButton(
                    painter = painterResource(Res.drawable.ic_add_link),
                    label = stringResource(Res.string.subs_title),
                    onClick = { showSubs = true },
                    modifier = Modifier.tourTarget(TourTargets.SERVERS_SUBS),
                )
                Box {
                    SeatedIconButton(
                        painter = painterResource(Res.drawable.ic_more_vert),
                        label = stringResource(Res.string.servers_actions),
                        onClick = { overflowOpen = true },
                        modifier = Modifier.tourTarget(TourTargets.SERVERS_MORE),
                        size = 48.dp, iconSize = 20.dp,
                        onLongClick = { platform.toast("گزینه‌های بیشتر سرورها") },
                    )
                }
            }

            pingProgress?.let { p ->
                if (noir) {
                    com.carbonvpn.app.ui.noir.NoirServersPingProgress(real = p.real, done = p.done, total = p.total)
                    return@let
                }
                Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp)) {
                    Text(
                        stringResource(
                            if (p.real) Res.string.ping_progress_real else Res.string.ping_progress_tcp,
                            p.done,
                            p.total,
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(

                        progress = { if (p.total <= 0) 0f else (p.done.toFloat() / p.total).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            // vc169: sublinks card scrolls with content (grid item), not fixed.
            val sublinksCard: @Composable () -> Unit = {
            // vc61: ONE horizontal filter row for every theme. The old
            // quick-filter row and the old group-tabs row are deleted, so
            // همه / دستی / Roya Server Free each appear exactly once.
            if (servers.isNotEmpty()) {
                val faF = androidx.compose.ui.text.intl.Locale.current.language == "fa"
                val counts = remember(userServers) { userServers.groupingBy { it.subscriptionId }.eachCount() }
                val manualCount = counts[""] ?: 0
                val royaIndex = subscriptions.indexOfFirst {
                    it.id == com.carbonvpn.app.domain.config.CarbonBuiltIns.ROYA_ID
                }
                val protocols = remember(userServers) {
                    userServers.map { it.engineLabel }.filter { it.isNotBlank() }.distinct()
                }
                val countries = remember(userServers) {
                    userServers.mapNotNull { it.countryCode?.uppercase()?.takeIf { c -> c.length == 2 } }
                        .distinct().sorted()
                }
                // vc112: ONE سابلینک‌ها button; tapping opens a large rounded
                // dropdown (like the ⋯ menu screenshot), theme-aware, with
                // sublink capsules inside, 2 or 3 per row adjustable.
                var subMenuAnchorH by remember { mutableIntStateOf(0) }
                BoxWithConstraints(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp).zIndex(9f)
                        .onSizeChanged { subMenuAnchorH = it.height },
                ) {
                    val subMenuWidth = maxWidth
                    ManageGroups(Modifier.fillMaxWidth().tourTarget(TourTargets.SERVERS_SUBS),
                        label = if (faF) "سابلینک‌ها" else "Sublinks",
                        count = userServers.size) { subMenuOpen = !subMenuOpen }
                    if (subMenuOpen) {
                        val darkMenu = MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f
                        // vc161: floating overlay anchored to the measured
                        // button box (its height includes the 6dp vertical
                        // padding, so the menu starts 6dp below the button
                        // even when its label wraps) — it never pushes or
                        // overlaps the button/cards layout, it floats over.
                        val subMenuOffsetY = if (subMenuAnchorH > 0) subMenuAnchorH
                            else with(LocalDensity.current) { 68.dp.roundToPx() }
                        // Menu scrolling must not drive the Servers dock
                        // hide/show underneath it.
                        val subMenuScrollGate = remember {
                            object : NestedScrollConnection {
                                override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset = consumed
                            }
                        }
                        Popup(
                            alignment = Alignment.TopCenter,
                            offset = IntOffset(0, subMenuOffsetY),
                            onDismissRequest = { subMenuOpen = false },
                            properties = PopupProperties(focusable = true, usePlatformDefaultWidth = false),
                        ) {
                        Column(
                            Modifier.width(subMenuWidth).nestedScroll(subMenuScrollGate)
                                .shadow(14.dp, RoundedCornerShape(28.dp))
                                .background(if (darkMenu) androidx.compose.ui.graphics.Color(0xFF101A2C) else androidx.compose.ui.graphics.Color.White, RoundedCornerShape(28.dp))
                                .border(1.5.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.55f), RoundedCornerShape(28.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    if (faF) "سابلینک‌ها" else "Sublinks",
                                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                                    color = if (darkMenu) Color(0xFFF2F5FA) else Color(0xFF16181D),
                                    modifier = Modifier.weight(1f),
                                )
                                listOf(2, 3).forEach { n ->
                                    Box(
                                        Modifier.size(48.dp).clip(CircleShape)
                                            .background(if (subCols == n) androidx.compose.ui.graphics.Color(0xFF0A84FF) else androidx.compose.ui.graphics.Color.Transparent)
                                            .clickable(role = androidx.compose.ui.semantics.Role.Button) { subCols = n },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(n.toString(), color = if (subCols == n) Color.White else if (darkMenu) Color(0xFFF2F5FA) else Color(0xFF16181D), fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            val capsules = buildList<Triple<String, Int, () -> Unit>> {
                                add(Triple(if (faF) "همه" else "All", userServers.size) { groupIndex = 0; quickFilter = "all"; filterPanel = null; subMenuOpen = false })
                                add(Triple(if (faF) "سریع‌ترین" else "Fastest", userServers.count { (it.lastPingMs ?: 0) > 0 }) { groupIndex = 0; quickFilter = "fastest"; filterPanel = null; subMenuOpen = false })
                                add(Triple(if (faF) "متصل" else "Connected", userServers.count { it.id == activeId }) { groupIndex = 0; quickFilter = "connected"; filterPanel = null; subMenuOpen = false })
                                add(Triple(if (filterCountry.isNotBlank()) filterCountry else if (faF) "کشور" else "Country", countries.size) { subMenuOpen = false; filterPanel = "country" })
                                add(Triple(if (filterProtocol.isNotBlank()) filterProtocol else if (faF) "پروتکل" else "Protocol", protocols.size) { subMenuOpen = false; filterPanel = "protocol" })
                                add(Triple(if (faF) "دستی" else "Manual", manualCount) { groupIndex = 1; quickFilter = "all"; filterPanel = null; subMenuOpen = false })
                                subscriptions.forEachIndexed { idx, sub ->
                                    val nm = sub.name.takeIf { it.isNotBlank() && !it.startsWith("http") } ?: (if (faF) "سابلینک" else "Sublink")
                                    add(Triple(nm, counts[sub.id] ?: 0) { groupIndex = idx + 2; quickFilter = "all"; filterPanel = null; subMenuOpen = false })
                                }
                            }
                            // vc161: internal scroll viewport is an exact
                            // whole number of measured capsule rows (labels
                            // may wrap, so rows are not one fixed height) —
                            // no clipped half-row at rest or at the bottom.
                            // Manage-sublinks below stays pinned outside it.
                            val capsuleRows = capsules.chunked(subCols)
                            var capsuleRowH by remember(subCols, capsules.size) {
                                mutableStateOf<Map<Int, Int>>(emptyMap())
                            }
                            val menuDensity = LocalDensity.current
                            val capsuleViewportPx = run {
                                if (capsuleRows.isEmpty() || capsuleRowH.size < capsuleRows.size) return@run null
                                val gapPx = with(menuDensity) { 8.dp.roundToPx() }
                                val capPx = with(menuDensity) { 260.dp.roundToPx() }
                                var used = 0
                                var whole = 0
                                for (i in capsuleRows.indices) {
                                    val next = used + (if (i == 0) 0 else gapPx) + (capsuleRowH[i] ?: 0)
                                    if (next > capPx && i > 0) break
                                    used = next
                                    whole = used
                                }
                                whole.takeIf { it > 0 }
                            }
                            Column(
                                Modifier.fillMaxWidth()
                                    .then(
                                        if (capsuleViewportPx != null) {
                                            Modifier.height(with(menuDensity) { capsuleViewportPx.toDp() })
                                        } else {
                                            Modifier.heightIn(max = 260.dp)
                                        },
                                    )
                                    .clip(RoundedCornerShape(21.dp)).verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                capsuleRows.forEachIndexed { rowIndex, rowItems ->
                                    Row(
                                        Modifier.fillMaxWidth().onSizeChanged { size ->
                                            if (capsuleRowH[rowIndex] != size.height) {
                                                capsuleRowH = capsuleRowH + (rowIndex to size.height)
                                            }
                                        },
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        rowItems.forEach { (label, count, act) ->
                                            SublinkCapsule(label, count, act, Modifier.weight(1f))
                                        }
                                        repeat(subCols - rowItems.size) { Spacer(Modifier.weight(1f)) }
                                    }
                                }
                            }
                            Box(
                                Modifier.fillMaxWidth().heightIn(min = 52.dp)
                                    .seated(shape = RoundedCornerShape(28.dp), fill = androidx.compose.ui.graphics.Color(0xFF0A84FF))
                                    .clickable(role = androidx.compose.ui.semantics.Role.Button) { subMenuOpen = false; showSubs = true }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    if (faF) "مدیریت سابلینک‌ها" else "Manage sublinks",
                                    color = androidx.compose.ui.graphics.Color.White, fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                        }
                    }
                }
                // vc161: country/protocol panel is a floating overlay like the
                // sublink menu; it never pushes the server cards down.
                BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                val filterWidth = maxWidth
                if (filterPanel != null) {
                    val darkFilter = MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f
                    Popup(
                        alignment = Alignment.TopCenter,
                        // Anchor sits directly under the sublink button box,
                        // so 0 = same 6dp gap as the sublink menu.
                        offset = IntOffset(0, 0),
                        onDismissRequest = { filterPanel = null },
                        properties = PopupProperties(focusable = true, usePlatformDefaultWidth = false),
                    ) {
                    Column(
                        Modifier.width(filterWidth)
                            .background(if (darkFilter) Color(0xFF101A2C) else Color.White, RoundedCornerShape(28.dp))
                            .border(1.5.dp, Color(0xFF0A84FF).copy(alpha = 0.55f), RoundedCornerShape(28.dp))
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .heightIn(max = 340.dp)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        if (filterPanel == "country") {
                            countries.forEachIndexed { index, code ->
                                com.carbonvpn.app.ui.glass.CarbonMenuItem(
                                    text = countryName(code), icon = null, glassIcon = null, flagCode = code,
                                    checked = filterCountry == code, divider = index < countries.lastIndex,
                                    onClick = {
                                        filterCountry = code; groupIndex = 0
                                        quickFilter = "country"; filterPanel = null
                                    },
                                )
                            }
                        } else if (filterPanel == "protocol") {
                            protocols.forEachIndexed { index, proto ->
                                com.carbonvpn.app.ui.glass.CarbonMenuItem(
                                    text = proto, icon = null, glassIcon = com.carbonvpn.app.ui.glass.GlassIcons.Layers,
                                    checked = filterProtocol == proto, divider = index < protocols.lastIndex,
                                    onClick = {
                                        filterProtocol = proto; groupIndex = 0
                                        quickFilter = "protocol"; filterPanel = null
                                    },
                                )
                            }
                        }
                    }
                    }
                }
                }
            }

            }
            if (noir) com.carbonvpn.app.ui.noir.NoirServersSelectionBar(
                visible = selecting,
                count = selected.size,
                allSelected = selected.size == shownIds.size && shownIds.isNotEmpty(),
                canMove = subscriptions.isNotEmpty(),
                onToggleAll = { selected = if (selected.size == shownIds.size) emptySet() else shownIds.toSet() },
                onMove = { moveSelectionTo = true },
                onDelete = { confirmDeleteSelection = true },
                onClose = {
                    selecting = false
                    selected = emptySet()
                },
            ) else androidx.compose.animation.AnimatedVisibility(visible = selecting) {
                Surface(
                    color = if (MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color(0xFF182131) else androidx.compose.ui.graphics.Color.White,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
                shadowElevation = 7.dp, border = androidx.compose.foundation.BorderStroke(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f))) {
                    Row(
                        Modifier.fillMaxWidth().padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            stringResource(Res.string.select_count, selected.size),
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = {
                            selected = if (selected.size == shownIds.size) emptySet() else shownIds.toSet()
                        }) {
                            Text(
                                stringResource(
                                    if (selected.size == shownIds.size && shownIds.isNotEmpty()) {
                                        Res.string.select_none
                                    } else {
                                        Res.string.select_all
                                    },
                                ),
                            )
                        }
                        SeatedIconButton(
                            icon = com.carbonvpn.app.ui.glass.GlassIcons.Folder,
                            label = stringResource(Res.string.groups_move),
                            onClick = { moveSelectionTo = true },
                            enabled = selected.isNotEmpty() && subscriptions.isNotEmpty(),
                            fill = androidx.compose.ui.graphics.Color(0xFFFFF4CC),
                            iconTint = androidx.compose.ui.graphics.Color(0xFFFFC400),
                        )
                        SeatedIconButton(
                            icon = com.carbonvpn.app.ui.glass.GlassIcons.Trash,
                            label = stringResource(Res.string.action_delete),
                            onClick = { confirmDeleteSelection = true },
                            enabled = selected.isNotEmpty(),
                            fill = androidx.compose.ui.graphics.Color(0xFFFDECEA),
                            iconTint = androidx.compose.ui.graphics.Color(0xFFEF4337),
                        )
                        SeatedIconButton(
                            painter = painterResource(Res.drawable.ic_close),
                            label = stringResource(Res.string.action_cancel),
                            onClick = { selecting = false; selected = emptySet() },
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            val swipeLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
            val swipeThreshold = with(LocalDensity.current) { 64.dp.toPx() }
            val groupSwipe = if (true) {
                Modifier
            } else {
                Modifier.pointerInput(subscriptions.size, showAllGroup, swipeLtr) {
                    var travelled = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { _: androidx.compose.ui.geometry.Offset -> travelled = 0f },
                        onDragEnd = {
                            val lowest = if (showAllGroup) 0 else 1
                            val highest = subscriptions.size + 1
                            val forward = if (swipeLtr) travelled <= -swipeThreshold else travelled >= swipeThreshold
                            val back = if (swipeLtr) travelled >= swipeThreshold else travelled <= -swipeThreshold
                            when {
                                forward -> groupIndex = (groupIndex + 1).coerceAtMost(highest)
                                back -> groupIndex = (groupIndex - 1).coerceAtLeast(lowest)
                            }
                        },
                    ) { _: androidx.compose.ui.input.pointer.PointerInputChange, delta: Float ->
                        travelled += delta
                    }
                }
            }

            if (shown.isEmpty() && noir) {
                com.carbonvpn.app.ui.noir.NoirServersEmptyState(
                    onAdd = { showAddSheet = true },
                    onPaste = { importFromClipboard() },
                    modifier = Modifier.fillMaxSize().then(groupSwipe)
                        .padding(bottom = contentPadding.calculateBottomPadding()),
                )
            } else if (shown.isEmpty()) {
                EmptyState(
                    Modifier.fillMaxSize().then(groupSwipe)
                        .padding(bottom = contentPadding.calculateBottomPadding()),
                )
            } else {
                val gridPadding = PaddingValues(
                    start = if (modern) 16.dp else 20.dp,
                    end = if (modern) 16.dp else 20.dp,
                    top = 0.dp,
                    bottom = contentPadding.calculateBottomPadding() + if (modern) 16.dp else 88.dp,
                )

                val card: @Composable (VpnProfile, Int, Int) -> Unit = { profile, position, count ->
                    val onCardClick = {
                        if (selecting) {
                            selected = if (profile.id in selected) selected - profile.id
                            else selected + profile.id
                        } else if (profile.id == activeId && com.carbonvpn.app.core.VpnManager.status.value.state.isActive) {
                            com.carbonvpn.app.core.VpnManager.disconnectRequest()
                        } else if (com.carbonvpn.app.domain.config.CarbonMethods.kindOf(profile) != null) {
                            com.carbonvpn.app.ui.carbon.CarbonMethodUi.open(com.carbonvpn.app.domain.config.CarbonMethods.kindOf(profile)!!)
                        } else {
                            repository.setActive(profile.id)
                            savedToServers()
                        }
                    }
                    val shareLink = runCatching { repository.shareLinkOf(profile) }.getOrNull()
                    val onShare = {
                        val pl = runCatching { repository.shareLinkOf(profile) }.getOrNull()
                        if (pl == null) platform.toast(lockedCannotShare) else platform.shareText(pl)
                    }
                    val onShareQr = {
                        // vc172: QR share goes through the roya:// generator
                        // (expiry, auto-connect, public/protected).
                        if (profile.rawPayload() == null) platform.toast(lockedCannotShare)
                        else royaLinkTarget = profile
                    }
                    val onRename = { renameTarget = profile }
                    val onEdit = {
                        val method = com.carbonvpn.app.domain.config.CarbonMethods.kindOf(profile)
                        if (method != null) com.carbonvpn.app.ui.carbon.CarbonMethodUi.open(method) else editTarget = profile
                    }
                    val onMoveGroup = { moveTarget = profile }
                    val onPingTcp: () -> Unit = {
                        if (profile.id !in pingTesting) {
                            pingTesting = pingTesting + (profile.id to "tcp")
                            scope.launch(kotlinx.coroutines.Dispatchers.Default) {
                                try {
                                    repository.clearPings(listOf(profile.id), persist = false)
                                    val ms = runCatching { PingService.tcpPing(profile.address, profile.port) }.getOrDefault(-1L)
                                    val cc = if (ms > 0 && detectServerLocation) runCatching { PingService.exitCountry(profile) }.getOrNull() else null
                                    repository.setPing(profile.id, if (ms > 0) ms.toInt() else PingService.FAILED_PING, cc)
                                } finally {
                                    pingTesting = pingTesting - profile.id
                                }
                            }
                        }
                    }
                    val onPingReal: () -> Unit = {
                        if (profile.id !in pingTesting) {
                            pingTesting = pingTesting + (profile.id to "real")
                            scope.launch(kotlinx.coroutines.Dispatchers.Default) {
                                try {
                                    repository.clearPings(listOf(profile.id), persist = false)
                                    val ms = runCatching {
                                        PingService.realDelay(
                                            profile,
                                            url = delayTestUrl.ifBlank { com.carbonvpn.app.data.net.NetworkInfoRepository.DELAY_TEST_URL },
                                            chainConfig = repository::chainProbeConfig,
                                        )
                                    }.getOrDefault(-1L)
                                    val cc = if (ms > 0 && detectServerLocation) runCatching { PingService.exitCountry(profile) }.getOrNull() else null
                                    repository.setPing(profile.id, if (ms > 0) ms.toInt() else PingService.FAILED_PING, cc)
                                } finally {
                                    pingTesting = pingTesting - profile.id
                                }
                            }
                        }
                    }
                    val onDelete = {
                        if (confirmRemove) deleteTarget = profile else repository.remove(profile.id)
                    }
                    val subscriptionName: String? = null // Carbon: no subscription label on rows
                    val isFaLocale = androidx.compose.ui.text.intl.Locale.current.language == "fa"
                    val shownName = com.carbonvpn.app.domain.config.CarbonBuiltIns.displayName(profile, isFaLocale)
                    val shownTransport = com.carbonvpn.app.domain.config.CarbonBuiltIns.displayLabel(profile, isFaLocale)
                    if (noir) {
                        val typeLabel = if (profile.isCustom) stringResource(Res.string.servers_custom_config) else shownTransport
                        val moveGroup = if (subscriptions.isNotEmpty()) onMoveGroup else null
                        com.carbonvpn.app.ui.noir.NoirServersRow(
                            profile = profile,
                            displayName = shownName,
                            detail = listOfNotNull(
                                com.carbonvpn.app.domain.config.ProfileCountry.of(profile)?.let { countryName(it) },
                                typeLabel.takeIf { it.isNotBlank() },
                            ).joinToString(" · "),
                            country = com.carbonvpn.app.domain.config.ProfileCountry.of(profile), // Amir 2026-12-29: flag always
                            subscription = subscriptionName,
                            active = profile.id == activeId,
                            connection = noirConnection,
                            selecting = selecting,
                            selected = profile.id in selected,
                            expanded = noirOpenId == profile.id,
                            onExpandedChange = { noirOpenId = if (it) profile.id else null },
                            onClick = onCardClick,
                            canShare = shareLink != null,
                            onPingReal = onPingReal,
                            onPingTcp = onPingTcp,
                            onShare = onShare,
                            onShareQr = onShareQr,
                            onEdit = onEdit,
                            onRename = onRename,
                            onMoveGroup = moveGroup,
                            onDelete = onDelete,
                            tag = listOfNotNull(
                                if (com.carbonvpn.app.domain.config.CarbonBuiltIns.keepsIp(profile)) stringResource(Res.string.carbon_same_ip) else null,
                                if (profile.id in duplicateIds) (if (isFaLocale) "تکراری" else "Duplicate") else null,
                                if (profile.id in invalidIds) (if (isFaLocale) "نامعتبر" else "Invalid") else null,
                            ).joinToString(" · ").takeIf { it.isNotBlank() },
                            onTogglePin = { repository.togglePin(profile.id) },
                            onToggleCdnDecoy = { repository.toggleCdnDecoy(profile.id) },
                            pingTestingKind = pingTesting[profile.id],
                        ) { close ->
                            ServerMenuItems(
                                profile = profile,
                                shareLink = shareLink,
                                onShare = onShare,
                                onShareQr = onShareQr,
                                onEdit = onEdit,
                                onRename = onRename,
                                onMoveGroup = moveGroup,
                                onPingTcp = onPingTcp,
                                onPingReal = onPingReal,
                                onDelete = onDelete,
                                close = close,
                                onTogglePin = { repository.togglePin(profile.id) },
                                onToggleCdnDecoy = { repository.toggleCdnDecoy(profile.id) },
                            )
                        }
                    } else if (glass) {
                        val typeLabel = if (profile.isCustom) stringResource(Res.string.servers_custom_config) else shownTransport
                        com.carbonvpn.app.ui.glass.GlassServerRow(
                            name = shownName,
                            detail = if (groupIndex == 0 && subscriptionName != null) {
                                typeLabel.removeSuffix(" · sing-box") + " · " + subscriptionName +
                                    if (typeLabel.endsWith(" · sing-box")) " · sing-box" else ""
                            } else {
                                typeLabel
                            },
                            country = com.carbonvpn.app.domain.config.ProfileCountry.of(profile), // Amir 2026-12-29: flag always
                            pingMs = profile.lastPingMs,
                            active = profile.id == activeId,
                            selecting = selecting,
                            selected = profile.id in selected,
                            position = position,
                            count = count,
                            twoColumns = twoColumns,
                            onClick = onCardClick,
                            modifier = if (twoColumns) Modifier.fillMaxHeight() else Modifier,
                            emoji = com.carbonvpn.app.domain.config.CarbonBuiltIns.emojiOf(profile, withFlag = detectServerLocation),
                            tag = if (com.carbonvpn.app.domain.config.CarbonBuiltIns.keepsIp(profile)) stringResource(Res.string.carbon_same_ip) else null,
                            pinned = profile.pinned,
                        ) { close ->
                            ServerMenuItems(
                                profile = profile,
                                shareLink = shareLink,
                                onShare = onShare,
                                onShareQr = onShareQr,
                                onEdit = onEdit,
                                onRename = onRename,
                                onMoveGroup = onMoveGroup,
                                onPingTcp = onPingTcp,
                                onPingReal = onPingReal,
                                onDelete = onDelete,
                                close = close,
                                onTogglePin = { repository.togglePin(profile.id) },
                                onToggleCdnDecoy = { repository.toggleCdnDecoy(profile.id) },
                            )
                        }
                    } else if (roya) {
                        val typeLabel = if (profile.isCustom) stringResource(Res.string.servers_custom_config) else shownTransport
                        com.carbonvpn.app.ui.roya.RoyaServerRow(
                            name = shownName,
                            detail = if (groupIndex == 0 && subscriptionName != null) {
                                typeLabel.removeSuffix(" · sing-box") + " · " + subscriptionName +
                                    if (typeLabel.endsWith(" · sing-box")) " · sing-box" else ""
                            } else {
                                typeLabel
                            },
                            country = com.carbonvpn.app.domain.config.ProfileCountry.of(profile), // Amir 2026-12-29: flag always
                            pingMs = profile.lastPingMs,
                            showPing = personalization.showServerPing,
                            active = profile.id == activeId,
                            selecting = selecting,
                            selected = profile.id in selected,
                            shape = if (twoColumns) com.carbonvpn.app.ui.roya.RoyaShapes.small()
                            else com.carbonvpn.app.ui.roya.RoyaShapes.row(position, count),
                            onClick = onCardClick,
                            modifier = if (twoColumns) Modifier.fillMaxHeight() else Modifier,
                            tag = if (com.carbonvpn.app.domain.config.CarbonBuiltIns.keepsIp(profile)) stringResource(Res.string.carbon_same_ip) else null,
                            pinned = profile.pinned,
                        ) { close ->
                            ServerMenuItems(
                                profile = profile,
                                shareLink = shareLink,
                                onShare = onShare,
                                onShareQr = onShareQr,
                                onEdit = onEdit,
                                onRename = onRename,
                                onMoveGroup = onMoveGroup,
                                onPingTcp = onPingTcp,
                                onPingReal = onPingReal,
                                onDelete = onDelete,
                                close = close,
                                onTogglePin = { repository.togglePin(profile.id) },
                                onToggleCdnDecoy = { repository.toggleCdnDecoy(profile.id) },
                            )
                        }
                    } else {
                        ServerCard(
                            modifier = if (twoColumns) Modifier.fillMaxHeight() else Modifier,
                            profile = profile,
                            active = profile.id == activeId,
                            personalization = personalization,
                            subscriptionName = subscriptionName,
                            selecting = selecting,
                            isSelected = profile.id in selected,
                            onClick = onCardClick,
                            shareLink = shareLink,
                            onShare = onShare,
                            onShareQr = onShareQr,
                            onRename = onRename,
                            onEdit = onEdit,
                            onMoveGroup = onMoveGroup,
                            onPingTcp = onPingTcp,
                            onPingReal = onPingReal,
                            onDelete = onDelete,
                        )
                    }
                }

                val gridState = rememberLazyGridState()
                val noirEntrance = remember(groupIndex) { System.currentTimeMillis() }
                var order by remember { mutableStateOf(shown) }
                LaunchedEffect(shown) { order = shown }
                val reorderState = rememberReorderableLazyGridState(gridState) { from, to ->

                    val fromIndex = order.indexOfFirst { it.id == from.key }
                    val toIndex = order.indexOfFirst { it.id == to.key }
                    if (fromIndex >= 0 && toIndex >= 0) {
                        order = order.toMutableList().apply { add(toIndex, removeAt(fromIndex)) }
                    }
                }
                Box(Modifier.fillMaxSize()) {
                    LazyVerticalGrid(
                        state = gridState,
                        columns = if (noir) com.carbonvpn.app.ui.noir.NoirServersColumns(twoColumns) else GridCells.Fixed(if (twoColumns) 2 else 1),
                        modifier = Modifier.fillMaxSize().then(groupSwipe).mouseDragScrollVertical(gridState),
                        contentPadding = gridPadding,
                        horizontalArrangement = Arrangement.spacedBy(if (modern) 8.dp else personalization.density.gapDp.dp),
                        verticalArrangement = Arrangement.spacedBy(
                            when {
                                noir -> com.carbonvpn.app.ui.noir.noirServersGap()
                                glass && !twoColumns -> 0.dp
                                roya && !twoColumns -> 2.dp
                                modern -> 8.dp
                                else -> personalization.density.gapDp.dp
                            },
                        ),
                    ) {
                        if (false && noir && openSubscription != null) { // Carbon: no subscription card
                            item(key = "provider-${openSubscription.id}", span = { GridItemSpan(maxLineSpan) }) {
                                com.carbonvpn.app.ui.noir.NoirServersProviderCard(
                                    sub = openSubscription,
                                    serverCount = shown.size,
                                    updatedAgo = com.carbonvpn.app.ui.roya.royaUpdatedAgo(openSubscription.lastUpdated),
                                    updating = updatingSubId == openSubscription.id,
                                    onUpdate = { updateSubscription(openSubscription) },
                                    onManage = { showSubs = true },
                                    onOpenUrl = { platform.openUri(it) },
                                    modifier = Modifier.padding(bottom = 8.dp),
                                )
                            }
                        }
                        if (false && glass && openSubscription != null) { // Carbon: no subscription card
                            item(key = "provider-${openSubscription.id}", span = { GridItemSpan(maxLineSpan) }) {
                                com.carbonvpn.app.ui.glass.GlassProviderCard(
                                    sub = openSubscription,
                                    serverCount = shown.size,
                                    updatedAgo = com.carbonvpn.app.ui.roya.royaUpdatedAgo(openSubscription.lastUpdated),
                                    updating = updatingSubId == openSubscription.id,
                                    animate = !reduceMotion,
                                    onUpdate = { updateSubscription(openSubscription) },
                                    onManage = { showSubs = true },
                                    onOpenUrl = { platform.openUri(it) },
                                    modifier = Modifier.padding(bottom = 12.dp),
                                )
                            }
                        }
                        if (false && roya && openSubscription != null) { // Carbon: no subscription card
                            item(key = "provider-${openSubscription.id}", span = { GridItemSpan(maxLineSpan) }) {
                                com.carbonvpn.app.ui.roya.RoyaProviderCard(
                                    sub = openSubscription,
                                    serverCount = shown.size,
                                    updatedAgo = com.carbonvpn.app.ui.roya.royaUpdatedAgo(openSubscription.lastUpdated),
                                    updating = updatingSubId == openSubscription.id,
                                    onUpdate = { updateSubscription(openSubscription) },
                                    onManage = { showSubs = true },
                                    onOpenUrl = { platform.openUri(it) },
                                    modifier = Modifier.padding(bottom = 8.dp),
                                )
                            }
                        }
                        if (!globalSignedIn) { // Carbon: once signed in, Mozilla lives in Settings only
                            item(key = "global-sign-in", span = { GridItemSpan(maxLineSpan) }) {
                                com.carbonvpn.app.ui.carbon.CarbonGlobalSignInRow(Modifier.padding(bottom = 10.dp))
                            }
                        }
                        item(key = "sublinks-card", span = { GridItemSpan(maxLineSpan) }) {
                            sublinksCard()
                        }
                        if (autoMembers.size >= 2) {
                            item(key = "auto-select", span = { GridItemSpan(maxLineSpan) }) {
                                AutoSelectCard(
                                    groupLabel = autoLabel,
                                    memberCount = autoMembers.size,
                                    active = activeId == autoId,
                                    live = autoLive,
                                    memberName = { id -> profiles.firstOrNull { it.id == id }?.name },
                                    onSelect = {
                                        repository.setActive(autoId)
                                        savedToServers()
                                    },
                                    onDetails = { showAutoSheet = true },
                                    personalization = personalization,
                                    modifier = if (modern) Modifier.padding(bottom = if (glass) 12.dp else 8.dp) else Modifier,
                                )
                            }
                        }
                        val needle = query.trim().lowercase()
                        val searched = if (needle.isEmpty()) order else order.filter { p ->
                            p.name.lowercase().contains(needle) || p.address.lowercase().contains(needle) ||
                                p.transportLabel.lowercase().contains(needle) || p.protocol.lowercase().contains(needle) ||
                                p.engineLabel.lowercase().contains(needle) ||
                                (p.countryCode?.lowercase()?.contains(needle) == true) ||
                                (p.countryCode?.let { countryName(it).lowercase().contains(needle) } == true) ||
                                p.port.toString() == needle
                        }
                        val visibleOrder = when (quickFilter) {
                            "fastest" -> searched.filter { (it.lastPingMs ?: 0) > 0 && it.failStreak < 3 }
                            "connected" -> searched.filter { it.id == activeId }
                            "country" -> searched.filter { it.countryCode?.uppercase() == filterCountry }
                            "protocol" -> searched.filter { it.engineLabel == filterProtocol }
                            "manual" -> searched.filter { it.subscriptionId.isBlank() }
                            "roya" -> searched.filter { it.name.contains("Roya", true) || it.subscriptionId.startsWith("carbon:") }
                            else -> searched
                        }
                        if (noir && needle.isNotEmpty() && visibleOrder.isEmpty()) {
                            item(key = "noir-no-match", span = { GridItemSpan(maxLineSpan) }) {
                                com.carbonvpn.app.ui.noir.NoirServersNoMatch(onClear = { query = "" })
                            }
                        }
                        gridItemsIndexed(visibleOrder, key = { _, p -> p.id }) { position, profile ->
                            ReorderableItem(reorderState, key = profile.id) {
                                Box(

                                    // vc105 card entrance = selected page
                                    // transition system/timing/easing.
                                    Modifier.cardEntrance(position, entranceStart, !reduceMotion, screenTransition)
                                        .animateItem(
                                            placementSpec = com.carbonvpn.app.ui.components.ExpandableCardMotion.placementSpec(),
                                        )
                                        .then(if (twoColumns && !noir) Modifier.fillMaxHeight() else Modifier)

                                        .then(if (position == 0) Modifier.tourTarget(TourTargets.SERVER_CARD) else Modifier)
                                        .then(

                                            if (selecting || needle.isNotEmpty()) Modifier
                                            else Modifier.longPressDraggableHandle(
                                                onDragStopped = { repository.reorder(order.map { it.id }) },
                                            ),
                                        ),
                                ) {
                                    card(profile, position, visibleOrder.size)
                                }
                            }
                        }
                    }
                    GridScrollbar(
                        state = gridState,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .fillMaxHeight()
                            .padding(
                                top = gridPadding.calculateTopPadding(),
                                bottom = gridPadding.calculateBottomPadding(),
                                end = 2.dp,
                            ),
                    )
                }
            }
        }

        androidx.compose.animation.AnimatedVisibility(
            visible = fanOpen,
            enter = androidx.compose.animation.fadeIn(),
            exit = androidx.compose.animation.fadeOut(),
            modifier = Modifier.align(Alignment.Center),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f))
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null,
                    ) { fanOpen = false },
            )
        }

        if (!modern) Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = contentPadding.calculateBottomPadding() + 14.dp),
        ) {
            SpeedDialAction(
                visible = fanOpen,
                delayMs = 90,
                icon = Res.drawable.ic_edit,
                label = stringResource(Res.string.servers_add_manual),
            ) {
                fanOpen = false
                showManual = true
            }
            SpeedDialAction(
                visible = fanOpen,
                delayMs = 45,
                icon = Res.drawable.ic_content_paste,
                label = stringResource(Res.string.servers_add_clipboard),
            ) {
                fanOpen = false
                importFromClipboard()
            }
            SpeedDialAction(
                visible = fanOpen,
                delayMs = 0,
                icon = Res.drawable.ic_more_vert,
                label = stringResource(Res.string.servers_add_more),
            ) {
                fanOpen = false
                showAddSheet = true
            }

            val rotation by androidx.compose.animation.core.animateFloatAsState(
                if (fanOpen) 45f else 0f, label = "fabRotation",
            )
            Surface(
                shape = MaterialTheme.shapes.large,
                color = if (MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color(0xFF182131) else androidx.compose.ui.graphics.Color.White,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .size(56.dp)
                    .tourTarget(TourTargets.SERVERS_ADD)
                    .combinedClickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null,
                        onClick = { showAddSheet = true },
                        onLongClick = { fanOpen = true },
                    ),
            border = androidx.compose.foundation.BorderStroke(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f))) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painterResource(Res.drawable.ic_add),
                        stringResource(Res.string.servers_add),
                        modifier = Modifier.graphicsLayer { rotationZ = rotation },
                    )
                }
            }
        }
    }

    archivePick?.let { entries ->
        val faPick = androidx.compose.ui.text.intl.Locale.current.language == "fa"
        AlertDialog(
            onDismissRequest = { archivePick = null },
            title = { Text(if (faPick) "کشور را انتخاب کنید" else "Choose a country") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(if (faPick) "این فایل زیپ رسمی چند کشور دارد؛ کشور را بزنید، بعد ایمیل و رمز اکانتتان خواسته می‌شود." else "This official zip has several countries; tap one, then your account email and password are asked.")
                    Spacer(Modifier.height(8.dp))
                    entries.forEach { entry ->
                        TextButton(onClick = {
                            archivePick = null
                            ovpnPrompt = OvpnPrompt(text = entry.text, name = entry.baseName)
                        }, modifier = Modifier.fillMaxWidth()) {
                            Text(entry.baseName, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { archivePick = null }) { Text(stringResource(Res.string.action_cancel)) } },
        containerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color(0xFF182131) else androidx.compose.ui.graphics.Color.White, tonalElevation = 7.dp)
    }

    ovpnPrompt?.let { prompt ->
        OvpnCredentialPage(
            profileName = prompt.name,
            onDismiss = { ovpnPrompt = null },
            onSave = { user, pass ->
                val text = prompt.text
                val name = prompt.name
                ovpnPrompt = null
                scope.launch {
                    val beforeIds = repository.profiles.value.map { it.id }.toSet()
                    repository.addOvpn(text, name = name, username = user, password = pass)
                        .onSuccess {
                            repository.profiles.value.firstOrNull { it.id !in beforeIds }
                                ?.let { repository.setActive(it.id) }
                            platform.toast(getString(Res.string.servers_imported, 1))
                        }
                        .onFailure { toastImportFailure(it) }
                }
            },
        )
    }

    if (simpleEngine == "aether") {
        AetherCustomizePage(
            repository = repository,
            onDismiss = { simpleEngine = null },
            onActivated = { freeSavedToServers() },
        )
    } else simpleEngine?.let { engine ->
        val fa = androidx.compose.ui.text.intl.Locale.current.language == "fa"
        val title = when (engine) {
            "tor" -> if (fa) "تور (Tor)" else "Tor"
            "aether" -> if (fa) "اتر (Aether)" else "Aether"
            "wireguard" -> "WireGuard"
            else -> if (fa) "لنترن (Lantern)" else "Lantern"
        }
        val why = when (engine) {
            "tor" -> if (fa) "تور ترافیک را از چند رله داوطلبانه رد می‌کند و آی‌پی واقعی شما را پنهان می‌کند؛ رایگان و بدون حساب است، ولی معمولاً از بقیه موتورها کندتر است. برای دور زدن فیلترینگ سنگین و ناشناس‌ماندن خوب است، برای ویدیو و دانلود سنگین نه."
                else "Tor routes traffic through several volunteer relays and hides your real IP; free with no account, but usually slower than the other engines. Good for heavy filtering and anonymity, not for video or large downloads."
            "aether" -> if (fa) "اتر با پروتکل MASQUE روی HTTPS کار می‌کند و ترافیکش شبیه وب‌گردی معمولی دیده می‌شود؛ بدون حساب و آماده اتصال است. وقتی موتورهای دیگر وصل نمی‌شوند، یکی از اولین گزینه‌هایی است که ارزش امتحان دارد."
                else "Aether uses the MASQUE protocol over HTTPS, so its traffic looks like ordinary web browsing; no account needed and ready to connect. When other engines fail, it is one of the first worth trying."
            "wireguard" -> if (fa) "WireGuard پروتکل سریع و سبک داخلی برنامه است؛ این گزینه سرور آماده داخلی را فعال می‌کند و بدون حساب وصل می‌شود. اگر کانفیگ WireGuard خودتان را دارید، از «وارد کردن» در لیست افزودن سرور اضافه‌اش کنید."
                else "WireGuard is the fast, light built-in protocol; this activates the built-in ready server and connects without an account. If you have your own WireGuard config, add it from Import in the Add-server list."
            else -> if (fa) "لنترن یک فیلترشکن رایگان و بدون حساب است که خودش بهترین مسیر را پیدا می‌کند؛ روی گوشی شما قبلاً وصل شده و کار کرده است. کشور خروجی را از لیست «کشورهای لنترن» پایین همین صفحه انتخاب کنید، یا بگذارید خودش بهترین کشور را بردارد."
                else "Lantern is a free, no-account circumvention tool that finds its own best route; it has already connected and worked on your phone. Pick the exit country from the Lantern countries list below, or let it take the best country itself."
        }
        fun activate() {
            when (engine) {
                "tor" -> {
                    val existing = repository.profiles.value.firstOrNull { it.isTor }
                    repository.setActive((existing ?: repository.addTor("Tor")).id)
                }
                "aether" -> repository.setActive(com.carbonvpn.app.domain.config.CarbonBuiltIns.ID_PREFIX + "masque-h2")
                "wireguard" -> repository.setActive(com.carbonvpn.app.domain.config.CarbonBuiltIns.ID_PREFIX + "wireguard")
                else -> repository.setActive(com.carbonvpn.app.domain.config.CarbonBuiltIns.ID_PREFIX + "lantern")
            }
            simpleEngine = null
            platform.toast(if (fa) "$title فعال شد؛ در خانه وصل کنید" else "$title is active; connect from Home")
            freeSavedToServers()
        }
        EngineGuidePage(
            title = title,
            subtitle = if (fa) "رایگان، بدون ساخت اکانت" else "Free, no account needed",
            whyBody = why,
            steps = listOf(
                com.carbonvpn.app.ui.carbon.GuideStep(
                    title = if (fa) "فعالش کنید" else "Activate it",
                    body = if (fa) "دکمه «فعال‌سازی» پایین صفحه را بزنید؛ حساب و تنظیمات لازم ندارد." else "Tap Activate at the bottom; no account or settings needed.",
                ),
                com.carbonvpn.app.ui.carbon.GuideStep(
                    title = if (fa) "در خانه وصل کنید" else "Connect from Home",
                    body = if (fa) "به صفحه خانه برگردید و دکمه اتصال را بزنید؛ وضعیت و پینگ واقعی همان‌جا دیده می‌شود." else "Go back Home and tap Connect; real status and ping show there.",
                ),
                com.carbonvpn.app.ui.carbon.GuideStep(
                    title = if (fa) "اگر وصل نشد" else "If it does not connect",
                    body = if (fa) "از همین لیست یک موتور دیگر را امتحان کنید؛ هر موتور مسیر متفاوتی دارد و یکی از آن‌ها معمولاً رد می‌شود." else "Try another engine from this list; each takes a different route and one usually gets through.",
                ),
            ),
            onDismiss = { simpleEngine = null },
        ) {
            when (engine) {
                "lantern" -> {
                    val lanternProfiles = profiles.filter {
                        it.id == com.carbonvpn.app.domain.config.CarbonBuiltIns.ID_PREFIX + "lantern" ||
                            it.id.startsWith(com.carbonvpn.app.domain.config.CarbonBuiltIns.ID_PREFIX + "lantern-")
                    }
                    EngineServerListSection(
                        title = if (fa) "کشورهای لنترن (${lanternProfiles.size} کشور)" else "Lantern countries (${lanternProfiles.size})",
                        rows = lanternProfiles.map(::profileRow),
                        emptyText = if (fa) "موتور Lantern روی این گوشی در دسترس نیست." else "The Lantern engine is not available on this phone.",
                        onPick = { row ->
                            lanternProfiles.firstOrNull { it.id == row.id }
                                ?.let { pickEngineProfile(it) { simpleEngine = null } }
                        },
                        onPingRow = { row ->
                            lanternProfiles.firstOrNull { it.id == row.id }?.let { pingEngineProfile(it) }
                        },
                    )
                }
                "tor" -> {
                    var bridges by remember { mutableStateOf<List<com.carbonvpn.app.core.tor.TorBridges.Bridge>>(emptyList()) }
                    LaunchedEffect(Unit) {
                        bridges = listOf("obfs4", "conjure", "webtunnel", "meek_lite", "obfs3")
                            .flatMap { com.carbonvpn.app.core.tor.TorBridges.load(it) }
                    }
                    EngineServerListSection(
                        title = if (fa) "پل‌های تور (داخل برنامه)" else "Tor bridges (built in)",
                        rows = bridges.map { b ->
                            EngineServerRow(
                                id = b.line,
                                title = b.transport,
                                subtitle = b.address,
                            )
                        },
                        emptyText = if (fa) "در حال خواندن پل‌های داخل برنامه…" else "Reading the built-in bridges…",
                        onPick = { row ->
                            val bridge = bridges.firstOrNull { it.line == row.id } ?: return@EngineServerListSection
                            onUseTorBridge(bridge.transport, bridge.line)
                            val existing = repository.profiles.value.firstOrNull { it.isTor }
                            repository.setActive((existing ?: repository.addTor("Tor")).id)
                            simpleEngine = null
                            platform.toast(if (fa) "تور با پل ${bridge.transport} فعال شد؛ در خانه وصل کنید" else "Tor with a ${bridge.transport} bridge is active; connect from Home")
                            freeSavedToServers()
                        },
                        onPingRow = { row ->
                            bridges.firstOrNull { it.line == row.id }
                                ?.let { com.carbonvpn.app.core.tor.TorBridges.ping(it).toInt() }
                        },
                    )
                }
                "wireguard" -> {
                    val wgProfiles = profiles.filter {
                        it.id == com.carbonvpn.app.domain.config.CarbonBuiltIns.ID_PREFIX + "wireguard" ||
                            it.wireguardServer != null
                    }
                    EngineServerListSection(
                        title = if (fa) "سرورهای WireGuard" else "WireGuard servers",
                        rows = wgProfiles.map(::profileRow),
                        emptyText = if (fa) "سرور WireGuard آماده‌ای نیست؛ کانفیگ خودتان را از «وارد کردن» اضافه کنید." else "No ready WireGuard server; add your own config from Import.",
                        onPick = { row ->
                            wgProfiles.firstOrNull { it.id == row.id }
                                ?.let { pickEngineProfile(it) { simpleEngine = null } }
                        },
                        onPingRow = { row ->
                            wgProfiles.firstOrNull { it.id == row.id }?.let { pingEngineProfile(it) }
                        },
                    )
                }
            }
            AiButton(
                if (engine == "lantern") {
                    if (fa) "فعال‌سازی لنترن (بهترین کشور خودکار)" else "Activate Lantern (best country, automatic)"
                } else if (fa) "فعال‌سازی $title" else "Activate $title",
                primary = true, enabled = true, modifier = Modifier.fillMaxWidth(),
            ) { activate() }
        }
    }


    if (showTelegramProxy) {
        TelegramProxyPage(repository = repository, onDismiss = { showTelegramProxy = false })
    }
    if (showProxySystem) {
        ProxySystemPage(repository = repository, onDismiss = { showProxySystem = false }, onSaved = { showProxySystem = false; savedToServers() })
    }
    if (showProton) {
        ProtonPage(repository = repository, onDismiss = { showProton = false }, onSaved = { showProton = false; savedToServers() })
    }
    if (showRoyaFree) {
        RoyaFreePage(repository = repository, onDismiss = { showRoyaFree = false }, onSaved = { showRoyaFree = false; savedToServers() })
    }
    if (showUrnetwork) {
        UrnetworkPage(repository = repository, onDismiss = { showUrnetwork = false }, onSaved = { showUrnetwork = false; savedToServers() })
    }


    if (showGeph) {
        var gephUser by remember { mutableStateOf("") }
        var gephPass by remember { mutableStateOf("") }
        var gephSecret by remember { mutableStateOf("") }
        var gephCreating by remember { mutableStateOf(false) }
        var gephProgress by remember { mutableStateOf(0.0) }
        var gephError by remember { mutableStateOf<String?>(null) }
        var gephJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
        val fa = androidx.compose.ui.text.intl.Locale.current.language == "fa"
        fun createGephAccount() {
            if (gephCreating) return
            gephCreating = true; gephProgress = 0.0; gephError = null
            gephJob = scope.launch {
                runCatching { platform.registerGephAccount { gephProgress = it } }
                    .onSuccess { secret ->
                        gephSecret = secret
                        repository.addGephSecret(secret)
                        platform.toast(if (fa) "اکانت رایگان Geph ساخته و فعال شد؛ کلید را نگه دارید" else "Free Geph account created and active; keep the secret")
                    }
                    .onFailure { if (it !is kotlinx.coroutines.CancellationException) gephError = it.message }
                gephCreating = false
            }
        }
        fun activateGeph() {
            if (gephSecret.isBlank() && (gephUser.isBlank() || gephPass.isEmpty())) {
                platform.toast(if (fa) "اول اکانت رایگان بسازید یا کلید محرمانه اکانت را بچسبانید" else "Create a free account first, or paste your account secret")
                return
            }
            if (gephSecret.isNotBlank()) repository.addGephSecret(gephSecret) else repository.addGeph(gephUser, gephPass)
            showGeph = false
            platform.toast(if (fa) "گف (Geph) فعال شد؛ در خانه وصل کنید" else "Geph is active; connect from Home")
            freeSavedToServers()
        }
        EngineGuidePage(
            title = if (fa) "گف (Geph)" else "Geph",
            subtitle = if (fa) "اکانت رایگان داخل برنامه ساخته می‌شود" else "Free account created in-app",
            whyBody = if (fa) "سرورهای رایگان گف آی‌پی خارج می‌دهند و موتور واقعی Geph داخل برنامه است. اکانت‌های رایگان جدید گف نام کاربری ندارند؛ یک «کلید محرمانه اکانت» دارند." else "Its free servers give an IP abroad and the real Geph engine is inside the app. New free Geph accounts have no username; they have an account secret.",
            account = EngineAccountSection(
                title = if (fa) "ساخت اکانت رایگان Geph" else "Create a free Geph account",
                body = if (fa) "یک دکمه: اکانت رایگان ساخته و فعال می‌شود. کلید محرمانه‌اش تنها راه ورود است؛ نگهش دارید." else "One tap: a free account is created and activated. Its secret is the only way in; keep it safe.",
                action = if (fa) "ساخت اکانت رایگان Geph" else "Create a free Geph account",
                onAction = {
                    if (platform.supportsGephRegistration) createGephAccount()
                    else platform.openOfficialPage("https://geph.io/en/accounts/signup")
                },
            ),
            steps = listOf(
                        GuideStep(if (fa) "کلید محرمانه اکانت را بگیرید" else "Get your account secret", if (fa) "در برنامه یا سایت رسمی Geph یک اکانت رایگان بسازید؛ کلید محرمانه‌ای که می‌دهد را کپی کنید و نگه دارید، چون تنها راه ورود شماست." else "Create a free account in the official Geph app or site; copy the account secret it gives and keep it safe, it is your only way in.", action = if (fa) "باز کردن سایت رسمی Geph" else "Open the official Geph site") { platform.openOfficialPage("https://geph.io/en/accounts/signup") },
                        GuideStep(if (fa) "کلید را اینجا بچسبانید" else "Paste the secret here", if (fa) "کلید محرمانه را در کادر پایین بچسبانید و «فعال کن» را بزنید؛ سرورهای گف خودکار اضافه و فعال می‌شوند." else "Paste the secret below and tap Activate; the Geph servers are added and activated automatically."),
                        GuideStep(if (fa) "وصل شوید" else "Connect", if (fa) "در خانه «اتصال» را بزنید. اگر گیر کردید: کلید را دوباره بررسی کنید؛ اکانت قدیمی با نام کاربری و رمز هم پایین همین صفحه کار می‌کند." else "Tap Connect on Home. If stuck: re-check the secret; an old username/password account also works below."),
            ),
            onDismiss = { showGeph = false },
        ) {
                    if (platform.supportsGephRegistration) {
                        Spacer(Modifier.height(12.dp))
                        if (gephCreating) {
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(progress = { gephProgress.toFloat().coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                            TextButton(onClick = { gephJob?.cancel(); gephCreating = false }) {
                                Text(if (fa) "لغو ساخت اکانت" else "Cancel account creation")
                            }
                        }
                        gephError?.let { Spacer(Modifier.height(8.dp)); Text(it, color = MaterialTheme.colorScheme.error) }
                        Text(
                            if (fa) "کلید ساخته‌شده در کادر پایین می‌آید و جای کلید قبلی را می‌گیرد."
                            else "The new secret appears below and replaces any stored one.",
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(if (fa) "کلید محرمانه اکانت Geph" else "Geph account secret", fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = gephSecret, onValueChange = { gephSecret = it }, singleLine = true,
                        placeholder = { Text(if (fa) "کلید را اینجا بچسبانید" else "Paste the secret here") },
                        trailingIcon = {
                            TextButton(
                                onClick = { platform.readClipboard()?.takeIf { it.isNotBlank() }?.let { gephSecret = it.trim() } },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) { Text(if (fa) "چسباندن" else "Paste") }
                        },
                        modifier = Modifier.fillMaxWidth().seated(), shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp), colors = com.carbonvpn.app.ui.components.seatedTextFieldColors())
                    Spacer(Modifier.height(12.dp))
                    // Old username/password account: collapsed by default on
                    // every entry (expandable-card rule), animated chevron.
                    var gephOldOpen by remember { mutableStateOf(false) }
                    val gephChevron by androidx.compose.animation.core.animateFloatAsState(
                        if (gephOldOpen) 180f else 0f,
                        com.carbonvpn.app.ui.components.ExpandableCardMotion.chevronSpec(),
                        label = "geph-old-account",
                    )
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            .clickable(role = androidx.compose.ui.semantics.Role.Button) { gephOldOpen = !gephOldOpen }
                            .padding(horizontal = 4.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            if (fa) "اکانت قدیمی (نام کاربری و رمز)" else "Old account (username and password)",
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        Text("⌄", modifier = Modifier.graphicsLayer { rotationZ = gephChevron })
                    }
                    com.carbonvpn.app.ui.components.ExpandableCardContent(visible = gephOldOpen) {
                    Column {
                    Spacer(Modifier.height(4.dp))
                    OutlinedTextField(value = gephUser, onValueChange = { gephUser = it }, singleLine = true,
                        placeholder = { Text(if (fa) "نام کاربری Geph" else "Geph username") }, modifier = Modifier.fillMaxWidth().seated(), shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp), colors = com.carbonvpn.app.ui.components.seatedTextFieldColors())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = gephPass, onValueChange = { gephPass = it }, singleLine = true,
                        placeholder = { Text(if (fa) "رمز Geph" else "Geph password") },
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth().seated(), shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp), colors = com.carbonvpn.app.ui.components.seatedTextFieldColors())
                    }
                    }
                    val gephProfiles = profiles.filter { it.carbonSettings()?.protocol == "geph" }
                    EngineServerListSection(
                        title = if (fa) "سرورهای گف (Geph)" else "Geph servers",
                        rows = gephProfiles.map(::profileRow),
                        emptyText = if (fa) "هنوز اکانت گف فعال نشده؛ خروجی‌ها را خود موتور Geph انتخاب می‌کند و لیست کشور جداگانه‌ای ندارد."
                        else "No Geph account is active yet; the Geph engine picks its exits itself and has no separate country list.",
                        onPick = { row ->
                            gephProfiles.firstOrNull { it.id == row.id }
                                ?.let { pickEngineProfile(it) { showGeph = false } }
                        },
                        onPingRow = { row ->
                            gephProfiles.firstOrNull { it.id == row.id }?.let { pingEngineProfile(it) }
                        },
                    )
                    AiButton(
                        if (fa) "فعال‌سازی گف (Geph)" else "Activate Geph",
                        primary = true, enabled = true, modifier = Modifier.fillMaxWidth(),
                    ) { activateGeph() }
        }
    }

    // Account/config engines: no fake servers. Each page imports the user's own account
    // config/key through the real engines already in the app (WireGuard/OpenVPN/Shadowsocks/
    // Xray/Tor), or honestly says why a proprietary engine cannot be bundled lawfully.
    accountEngine?.let { engine ->
        var configText by remember(engine) { mutableStateOf("") }
        val fa = androidx.compose.ui.text.intl.Locale.current.language == "fa"
        val title = when (engine) {
            "webtunnel" -> "WebTunnel"; else -> "Outline"
        }
        val body = when (engine) {
            "webtunnel" -> if (fa) "WebTunnel پل واقعی تور است و داخل برنامه هست؛ رایگان و بدون حساب. با دکمه فعال کن، تور با پل‌های آماده WebTunnel فعال می‌شود. اگر پل WebTunnel خودتان را دارید، خط پل را اینجا بچسبانید و بعد فعال کنید." else "WebTunnel is a real Tor bridge already inside the app; free, no account. Activate uses the built-in WebTunnel bridges. If you have your own WebTunnel bridge, paste its line here first, then activate."
            "outline" -> if (fa) "کلید دسترسی ss:// سرور Outline خودتان را بچسبانید تا با موتور واقعی Shadowsocks اضافه و فعال شود. کلید پویای ssconf:// پشتیبانی نمی‌شود؛ از مدیر سرور کلید ss:// بگیرید." else "Paste the ss:// access key of your own Outline server to add and activate it on the real Shadowsocks engine. Dynamic ssconf:// keys are not supported; ask the server manager for an ss:// key."
            else -> if (fa) "کلید دسترسی سرور خودتان را بچسبانید." else "Paste your own server access key."
        }
        val fieldLabel = when (engine) {
            "webtunnel" -> if (fa) "خط پل WebTunnel خودتان (اختیاری)" else "Your own WebTunnel bridge line (optional)"
            "outline" -> if (fa) "کلید ss:// اوتلاین" else "Outline ss:// key"
            else -> if (fa) "متن کانفیگ $title" else "$title config text"
        }
        fun activateTorWebTunnel(pickedLine: String? = null) {
            val line = (pickedLine ?: configText).trim().takeIf { it.isNotEmpty() }
            onUseWebTunnel(line?.let { if (it.startsWith("webtunnel ")) it else "webtunnel $it" })
            val existing = repository.profiles.value.firstOrNull { it.isTor }
            repository.setActive((existing ?: repository.addTor("Tor")).id)
            accountEngine = null
            platform.toast(if (fa) "WebTunnel فعال شد؛ در خانه وصل کنید" else "WebTunnel is active; connect from Home")
            freeSavedToServers()
        }
        fun importAccountConfig() {
            val text = configText.trim()
            if (engine == "outline" && !text.startsWith("ss://")) {
                platform.toast(if (fa) "کلید Outline باید با ss:// شروع شود" else "An Outline key must start with ss://")
                return
            }
            // OpenVPN configs that need a username/password go through the real credentials prompt.
            val ovpn = runCatching {
                com.carbonvpn.app.domain.config.OvpnConfig
                    .takeIf { it.looksLikeOvpn(text) }?.inspect(text)
            }.getOrNull()
            if (ovpn != null && ovpn.needsCredentials && !ovpn.hasInlineCredentials) {
                accountEngine = null
                ovpnPrompt = OvpnPrompt(text = text, name = title)
                return
            }
            val before = repository.profiles.value.map { it.id }.toSet()
            repository.importText(text)
                .onSuccess {
                    repository.profiles.value.firstOrNull { it.id !in before }
                        ?.let { repository.setActive(it.id) }
                    accountEngine = null
                    platform.toast(if (fa) "$title اضافه و فعال شد؛ در خانه وصل کنید" else "$title added and active; connect from Home")
                    freeSavedToServers()
                }
                .onFailure { toastImportFailure(it) }
        }

        val subtitle = when (engine) {
            "webtunnel" -> if (fa) "پل واقعی تور، بدون ساخت اکانت" else "Real Tor bridge, no account needed"
            "outline" -> if (fa) "کلید دسترسی سرور خودتان" else "Your own server access key"
            else -> if (fa) "کلید دسترسی سرور خودتان را بچسبانید." else "Paste your own server access key."
        }
        val account = when (engine) {
            "webtunnel" -> null
            "outline" -> EngineAccountSection(
                title = if (fa) "دریافت کلید دسترسی Outline" else "Get an Outline access key",
                body = if (fa) "کلید ss:// سرور خودتان را در فرم پایین بچسبانید." else "Paste your own server ss:// key in the form below.",
                action = if (fa) "ساخت سرور در سایت رسمی Outline" else "Set up a server on the official Outline site",
                onAction = { platform.openOfficialPage("https://getoutline.org/get-started/") },
            )
            else -> EngineAccountSection(
                title = if (fa) "کلید دسترسی سرور خودتان" else "Your own server access key",
                body = if (fa) "کلید دسترسی را در فرم پایین بچسبانید." else "Paste the access key below.",
            )
        }
        EngineGuidePage(
            title = title,
            subtitle = subtitle,
            whyBody = body,
            account = account,
            steps = when (engine) {
                        "webtunnel" -> listOf(
                            GuideStep(if (fa) "بدون حساب فعال کنید" else "Activate with no account", if (fa) "WebTunnel پل واقعی تور داخل برنامه است؛ «فعال کن» را بزنید تا با پل‌های آماده فعال شود." else "WebTunnel is a real Tor bridge inside the app; tap Activate to use the built-in bridges."),
                            GuideStep(if (fa) "پل تازه بگیرید (اختیاری)" else "Get a fresh bridge (optional)", if (fa) "در سایت رسمی پل‌های تور، گزینه webtunnel را انتخاب کنید، کپچا را حل کنید و خط پل را کپی کنید." else "On the official Tor bridges site pick webtunnel, solve the captcha and copy the bridge line.", action = if (fa) "دریافت پل از سایت رسمی تور" else "Get a bridge from the official Tor site") { platform.openOfficialPage("https://bridges.torproject.org/bridges/en?transport=webtunnel") },
                            GuideStep(if (fa) "پل خودتان (اختیاری)" else "Your own bridge (optional)", if (fa) "اگر خط پل WebTunnel خودتان را دارید، در کادر پایین بچسبانید و بعد فعال کنید." else "If you have your own WebTunnel bridge line, paste it below, then activate."),
                        )
                        "outline" -> listOf(
                            GuideStep(if (fa) "سرور بسازید یا کلید بگیرید" else "Set up a server or get a key", if (fa) "با Outline Manager روی سرور خودتان Outline بسازید و کلید ss:// بگیرید، یا کلید را از مدیر سرور بگیرید؛ کلید پویای ssconf:// پشتیبانی نمی‌شود." else "Set up Outline on your own server with Outline Manager and take an ss:// key, or get the key from the server manager; dynamic ssconf:// keys are not supported.", action = if (fa) "سایت رسمی Outline" else "Official Outline site") { platform.openOfficialPage("https://getoutline.org/get-started/") },
                            GuideStep(if (fa) "کلید را بچسبانید و فعال کنید" else "Paste and activate", if (fa) "کلید را در کادر پایین بچسبانید و «افزودن و فعال‌کردن» را بزنید." else "Paste the key below and tap Add and activate."),
                        )
                        else -> listOf(
                            GuideStep(if (fa) "سرور ندارید؟ VPN Gate رایگان" else "No server? Free VPN Gate", if (fa) "سرورهای داوطلبانه VPN Gate بدون اکانت وصل می‌شوند؛ از دکمه کارت بالا یا قدم‌های بعدی سرور خودتان را اضافه کنید." else "Volunteer VPN Gate servers connect with no account; use the card button above, or add your own server with the next steps."),
                            GuideStep(if (fa) "فایل را اینجا اضافه کنید" else "Add the file here", if (fa) "متن فایل را بچسبانید یا انتخابش کنید؛ یا با دکمه IKEv2 فرم IKEv2 را پر کنید." else "Paste or pick the file; or fill the IKEv2 form with the IKEv2 button."),
                        )
            },
            onDismiss = { accountEngine = null },
        ) {
                    if (engine == "webtunnel") {
                        var wtBridges by remember { mutableStateOf<List<com.carbonvpn.app.core.tor.TorBridges.Bridge>>(emptyList()) }
                        LaunchedEffect(Unit) { wtBridges = com.carbonvpn.app.core.tor.TorBridges.load("webtunnel") }
                        EngineServerListSection(
                            title = if (fa) "پل‌های WebTunnel (داخل برنامه)" else "WebTunnel bridges (built in)",
                            rows = listOf(
                                EngineServerRow(
                                    id = "",
                                    title = if (fa) "پل‌های آمادهٔ داخل برنامه" else "Built-in bridges",
                                    subtitle = if (fa) "تور خودش از پل‌های آماده انتخاب می‌کند" else "Tor picks from the built-in bridges itself",
                                ),
                            ) + wtBridges.map { b ->
                                EngineServerRow(id = b.line, title = "WebTunnel", subtitle = b.address)
                            },
                            emptyText = if (fa) "در حال خواندن پل‌های داخل برنامه…" else "Reading the built-in bridges…",
                            onPick = { row -> activateTorWebTunnel(row.id) },
                            onPingRow = { row ->
                                wtBridges.firstOrNull { it.line == row.id }
                                    ?.let { com.carbonvpn.app.core.tor.TorBridges.ping(it).toInt() }
                            },
                        )
                    } else if (engine == "outline") {
                        val engineProfiles = profiles.filter { profile ->
                            profile.name.contains("outline", ignoreCase = true)
                        }
                        if (engineProfiles.isNotEmpty()) EngineServerListSection(
                            title = if (fa) "سرورهای $title شما" else "Your $title servers",
                            rows = engineProfiles.map(::profileRow),
                            emptyText = if (fa) "هنوز سروری برای $title اضافه نشده؛ با فرم پایین اضافه کنید تا اینجا بیاید."
                            else "No $title server added yet; add one with the form below and it will appear here.",
                            onPick = { row ->
                                engineProfiles.firstOrNull { it.id == row.id }
                                    ?.let { pickEngineProfile(it) { accountEngine = null } }
                            },
                            onPingRow = { row ->
                                engineProfiles.firstOrNull { it.id == row.id }?.let { pingEngineProfile(it) }
                            },
                        )
                    }



                    if (true) {
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(value = configText, onValueChange = { configText = it }, minLines = 2, maxLines = 6,
                            label = { Text(fieldLabel) }, modifier = Modifier.fillMaxWidth().seated(), shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp), colors = com.carbonvpn.app.ui.components.seatedTextFieldColors())
                        Row {
                            TextButton(
                                onClick = { platform.readClipboard()?.takeIf { it.isNotBlank() }?.let { configText = it } },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text(if (fa) "چسباندن" else "Paste")
                            }
                            if (engine != "webtunnel" && engine != "outline") {
                                TextButton(onClick = { accountEngine = null; importFromFile() }) {
                                    Text(if (fa) "انتخاب فایل" else "Pick file")
                                }
                            }
                        }
                        AiButton(
                            if (engine == "webtunnel") (if (fa) "فعال‌سازی WebTunnel" else "Activate WebTunnel")
                            else (if (fa) "افزودن و فعال‌کردن Outline" else "Add and activate Outline"),
                            primary = true,
                            enabled = engine == "webtunnel" || configText.trim().startsWith("ss://"),
                            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                        ) {
                            when {
                                engine == "webtunnel" -> activateTorWebTunnel()
                                configText.isBlank() -> platform.toast(
                                    if (fa) "اول کانفیگ را در کادر بالا بچسبانید یا فایل را انتخاب کنید"
                                    else "Paste the config above or pick the file first",
                                )
                                else -> importAccountConfig()
                            }
                        }
                    }
        }
    }

    if (showManual) {
        ManualConfigSheet(
            initialProtocolKey = manualProtocolKey,
            onDismiss = { showManual = false; manualProtocolKey = null },
            onSave = { link ->
                showManual = false
                repository.importText(link)
                    .onSuccess { toastRes(Res.string.servers_imported, it) }
                    .onFailure { toastImportFailure(it) }
            },
        )
    }

    if (showDnsTunnel) {
        DnsTunnelSheet(
            repository = repository,
            onDismiss = { showDnsTunnel = false },
            onSave = { name, settings ->
                showDnsTunnel = false
                repository.addDnsTunnel(settings, name)
                savedToServers()
            },
        )
    }

    if (showMasterDns) {
        MasterDnsSheet(
            repository = repository,
            onDismiss = { showMasterDns = false },
            onSave = { name, settings ->
                showMasterDns = false
                repository.addMasterDns(settings, name)
                savedToServers()
            },
        )
    }

    if (showOpenConnect) {
        OpenConnectSheet(
            onDismiss = { showOpenConnect = false },
            onSave = { name, settings ->
                showOpenConnect = false
                repository.addOpenConnect(settings, name)
                savedToServers()
            },
        )
    }

    if (showIkev2) {
        Ikev2Sheet(
            onDismiss = { showIkev2 = false },
            onSave = { name, settings ->
                showIkev2 = false
                repository.addIkev2(settings, name)
                savedToServers()
            },
        )
    }

    if (showSsh) {
        SshSheet(
            onDismiss = { showSsh = false },
            onSave = { name, settings ->
                showSsh = false
                repository.addSsh(settings, name)
                savedToServers()
            },
        )
    }


    if (showProxyChain) {
        ProxyChainSheet(
            candidates = chainCandidates,
            onDismiss = { showProxyChain = false },
            onSave = { name, memberIds ->
                showProxyChain = false
                repository.addProxyChain(memberIds, name)
                savedToServers()
            },
        )
    }

    if (showCrossChain) {
        CrossChainSheet(
            exits = crossExits,
            carriers = crossCarriers,
            pairError = crossPairError,
            onDismiss = { showCrossChain = false },
            onSave = { name, innerId, outerId ->
                showCrossChain = false
                repository.addCrossChain(innerId = innerId, outerId = outerId, name = name)
                savedToServers()
            },
        )
    }

    if (showPsiphon) {
        PsiphonSheet(
            onDismiss = { showPsiphon = false },
            onSave = { name, settings ->
                showPsiphon = false
                repository.addPsiphon(settings, name)
                savedToServers()
            },
        )
    }

    if (showSubs) {
        SubscriptionsSheet(
            repository = repository,
            onDismiss = { showSubs = false },
            delayTestUrl = delayTestUrl,
            detectServerLocation = detectServerLocation,
        )
    }

    if (showCustomJson) {
        RawJsonSheet(
            title = stringResource(Res.string.servers_add_custom),
            initial = "",
            onDismiss = { showCustomJson = false },
            onSave = { text ->
                repository.importText(text).fold(
                    onSuccess = { count ->
                        if (count > 0) {
                            toastRes(Res.string.servers_imported, count)
                            showCustomJson = false
                            null
                        } else {
                            customJsonInvalid
                        }
                    },
                    onFailure = { it.message?.take(160)?.ifBlank { null } ?: customJsonInvalid },
                )
            },
            allowList = true,
        )
    }

    if (obfuscateCandidates.isNotEmpty()) {
        val pending = obfuscateCandidates
        AlertDialog(
            onDismissRequest = { obfuscateCandidates = emptyList() },
            title = { Text(stringResource(Res.string.wg_obfuscate_title)) },
            text = { Text(stringResource(Res.string.wg_obfuscate_body, pending.size)) },
            confirmButton = {
                TextButton(onClick = {
                    val n = repository.enableWireguardObfuscation(pending)
                    obfuscateCandidates = emptyList()
                    toastRes(Res.string.wg_obfuscate_done, n)
                }) { Text(stringResource(Res.string.wg_obfuscate_enable)) }
            },
            dismissButton = {
                TextButton(onClick = { obfuscateCandidates = emptyList() }) {
                    Text(stringResource(Res.string.wg_obfuscate_keep))
                }
            },
        containerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color(0xFF182131) else androidx.compose.ui.graphics.Color.White, tonalElevation = 7.dp)
    }

    // Add Server page stays composed underneath any option page (scroll
    // preserved); back reveals it instantly, no re-enter jump/blink.
    // Its own open/close animation from Servers is unchanged.
    androidx.compose.animation.AnimatedVisibility(
        visible = showAddSheet,
        modifier = Modifier.zIndex(if (anyAddPageOpen) -1f else 1f),
        // Soft slide-up from the bottom, soft slide-down back (Amir 2026-12-29).
        enter = androidx.compose.animation.slideInHorizontally(
            animationSpec = androidx.compose.animation.core.tween(250),
            initialOffsetX = { it / 4 },
        ) + androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(250)),
        exit = androidx.compose.animation.slideOutHorizontally(
            animationSpec = androidx.compose.animation.core.tween(250),
            targetOffsetX = { -it / 4 },
        ) + androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(250)),
    ) {
        AddServerSheet(
            prefs = addPrefs,
            onPrefsChange = onAddPrefsChange,
            onDismiss = { addExitToLeft = false; showAddSheet = false },
            onPasteLink = {
                openAddOption {
                importFromClipboard()
            } },
            onImportFile = {
                openAddOption {
                importFromFile()
            } },
            onScanQr = {
                openAddOption {
                platform.scanQrCode { text -> if (text != null) importScanned(text) }
            } },
            onScanQrImage = {
                openAddOption {
                platform.scanQrFromImage { text -> if (text != null) importScanned(text) }
            } },
            onManual = {
                openAddOption {
                manualProtocolKey = null; showManual = true
            } },
            onCustom = {
                openAddOption {
                showCustomJson = true
            } },
            onPsiphon = {
                openAddOption {
                showPsiphon = true
            } },
            onAether = { openAddOption { simpleEngine = "aether" } },
            onProtocol = { key -> openAddOption { manualProtocolKey = key; showManual = true } },
            onWireGuard = { openAddOption { simpleEngine = "wireguard" } },
            onTor = { openAddOption { simpleEngine = "tor" } },
            onDnsTunnel = {
                openAddOption {
                showDnsTunnel = true
            } },
            onMasterDns = {
                openAddOption {
                showMasterDns = true
            } },
            onOpenConnect = {
                openAddOption {
                showOpenConnect = true
            } },
            onIkev2 = {
                openAddOption {
                showIkev2 = true
            } },
            onSsh = {
                openAddOption {
                showSsh = true
            } },
            onProxyChain = {
                openAddOption {
                showProxyChain = true
            } },
            onCrossChain = {
                openAddOption {
                showCrossChain = true
            } },
            onSubscription = {
                openAddOption {
                showSubs = true
            } },
            onWebTunnel = { openAddOption { accountEngine = "webtunnel" } },
            onOutline = { openAddOption { accountEngine = "outline" } },
            onTelegramProxy = { openAddOption { showTelegramProxy = true } },
            onProxySystem = { openAddOption { showProxySystem = true } },
            onProton = { openAddOption { showProton = true } },
            onRoyaFree = { openAddOption { showRoyaFree = true } },
            onUrnetwork = { openAddOption { showUrnetwork = true } },
            onLantern = { openAddOption { simpleEngine = "lantern" } },
            onGeph = {
                openAddOption {
                showGeph = true
            } },
        )
    }



    royaLinkTarget?.let { target ->
        var expiryDays by remember(target.id) { mutableStateOf(7) }
        var autoConnect by remember(target.id) { mutableStateOf(false) }
        var linkPassword by remember(target.id) { mutableStateOf("") }
        var linkError by remember(target.id) { mutableStateOf<String?>(null) }
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { royaLinkTarget = null },
            title = { androidx.compose.material3.Text("لینک roya — ${target.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    androidx.compose.material3.Text(
                        "انقضا، اتصال خودکار و رمز را انتخاب کن؛ لینک و QR ساخته می‌شود.",
                        style = MaterialTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1 to "۱ روز", 7 to "۷ روز", 30 to "۳۰ روز", 0 to "بدون انقضا").forEach { (days, label) ->
                            androidx.compose.material3.FilterChip(
                                selected = expiryDays == days,
                                onClick = { expiryDays = days },
                                label = { androidx.compose.material3.Text(label) },
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.material3.Text("اتصال خودکار بعد از وارد کردن",
                            modifier = Modifier.weight(1f))
                        androidx.compose.material3.Switch(autoConnect, { autoConnect = it })
                    }
                    androidx.compose.material3.OutlinedTextField(
                        value = linkPassword, onValueChange = { linkPassword = it },
                        singleLine = true,
                        label = { androidx.compose.material3.Text("رمز لینک (خالی = عمومی)") },
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth().seated(),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
                        colors = com.carbonvpn.app.ui.components.seatedTextFieldColors(),
                    )
                    linkError?.let {
                        androidx.compose.material3.Text(it, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    val exp = if (expiryDays == 0) 0L
                        else System.currentTimeMillis() + expiryDays * 24L * 3600 * 1000
                    runCatching {
                        com.carbonvpn.app.domain.config.RoyaLink.build(
                            target, exp, autoConnect, linkPassword)
                    }.onSuccess { link ->
                        royaLinkTarget = null
                        qrTarget = target.name to link
                    }.onFailure { linkError = it.message }
                }) { androidx.compose.material3.Text("ساخت لینک و QR") }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { royaLinkTarget = null }) {
                    androidx.compose.material3.Text("لغو")
                }
            },
            containerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color(0xFF182131) else androidx.compose.ui.graphics.Color.White,
            tonalElevation = 7.dp,
        )
    }

    qrTarget?.let { (qrTitle, qrText) ->
        com.carbonvpn.app.ui.components.QrDialog(
            title = qrTitle,
            text = qrText,
            copyLabel = stringResource(Res.string.action_copy),
            shareLabel = stringResource(Res.string.action_share),
            closeLabel = stringResource(Res.string.action_close),
            unsupportedLabel = stringResource(Res.string.qr_too_large),
            onCopy = { platform.copyToClipboard(qrText); toastRes(Res.string.copied) },
            onShare = { platform.shareText(qrText) },
            onDismiss = { qrTarget = null },
        )
    }

    editTarget?.let { target ->
        ProfileEditorPage(
            repository = repository,
            profile = target,
            onDismiss = { editTarget = null },
            onSaved = {
                editTarget = null
                toastRes(Res.string.saved)
            },
            onDuplicated = {
                editTarget = null
                toastRes(Res.string.saved)
            },
            onDeleted = { editTarget = null },
        )
    }

    renameTarget?.let { target ->
        var name by remember(target.id) { mutableStateOf(target.name) }
        val save = {
            repository.rename(target.id, name.trim().ifBlank { target.name })
            renameTarget = null
        }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text(stringResource(Res.string.servers_rename)) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { save() }),
                    modifier = Modifier.fillMaxWidth().seated(),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp), colors = com.carbonvpn.app.ui.components.seatedTextFieldColors())
            },
            confirmButton = {
                TextButton(onClick = save) { Text(stringResource(Res.string.action_save)) }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) {
                    Text(stringResource(Res.string.action_cancel))
                }
            },
        containerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color(0xFF182131) else androidx.compose.ui.graphics.Color.White, tonalElevation = 7.dp)
    }

    confirmDeleteInvalid?.let { count ->
        AlertDialog(
            onDismissRequest = { confirmDeleteInvalid = null },
            icon = { Icon(painterResource(Res.drawable.ic_delete), null) },
            title = { Text(stringResource(Res.string.del_invalid)) },
            text = { Text(stringResource(Res.string.del_invalid_confirm, count)) },
            confirmButton = {
                TextButton(
                    enabled = count > 0,
                    onClick = {
                        confirmDeleteInvalid = null
                        scope.launch {
                            val removed = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                                repository.removeInvalid()
                            }
                            toastRes(Res.string.removed_count, removed)
                        }
                    },
                ) { Text(stringResource(Res.string.action_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteInvalid = null }) {
                    Text(stringResource(Res.string.action_cancel))
                }
            },
        containerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color(0xFF182131) else androidx.compose.ui.graphics.Color.White, tonalElevation = 7.dp)
    }

    if (confirmDeleteAll) {
        AlertDialog(
            onDismissRequest = { confirmDeleteAll = false },
            icon = { Icon(painterResource(Res.drawable.ic_delete), null) },
            title = { Text(stringResource(Res.string.del_all)) },
            text = { Text(stringResource(Res.string.del_all_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDeleteAll = false

                    val removed = servers.count(repository::isUsersOwn)
                    repository.removeAll(repository::isUsersOwn)
                    toastRes(Res.string.removed_count, removed)
                }) { Text(stringResource(Res.string.action_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteAll = false }) {
                    Text(stringResource(Res.string.action_cancel))
                }
            },
        containerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color(0xFF182131) else androidx.compose.ui.graphics.Color.White, tonalElevation = 7.dp)
    }

    if (moveSelectionTo) {
        AlertDialog(
            onDismissRequest = { moveSelectionTo = false },
            title = { Text(stringResource(Res.string.groups_move)) },
            text = {
                Column {
                    listOf("" to stringResource(Res.string.groups_manual)).plus(
                        subscriptions.map { it.id to it.name },
                    ).forEach { (id, label) ->
                        TextButton(
                            onClick = {
                                val moved = selected.size
                                repository.moveToGroup(selected, id)
                                moveSelectionTo = false
                                selecting = false
                                selected = emptySet()
                                toastRes(Res.string.select_moved, moved)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(label, modifier = Modifier.weight(1f))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { moveSelectionTo = false }) {
                    Text(stringResource(Res.string.action_cancel))
                }
            },
        containerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color(0xFF182131) else androidx.compose.ui.graphics.Color.White, tonalElevation = 7.dp)
    }

    if (confirmDeleteSelection) {
        AlertDialog(
            onDismissRequest = { confirmDeleteSelection = false },
            title = { Text(stringResource(Res.string.action_delete)) },
            text = { Text(stringResource(Res.string.select_delete_confirm, selected.size)) },
            confirmButton = {
                TextButton(onClick = {
                    val n = selected.size
                    repository.removeAll(selected)
                    confirmDeleteSelection = false
                    selecting = false
                    selected = emptySet()
                    toastRes(Res.string.removed_count, n)
                }) { Text(stringResource(Res.string.action_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteSelection = false }) {
                    Text(stringResource(Res.string.action_cancel))
                }
            },
        containerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color(0xFF182131) else androidx.compose.ui.graphics.Color.White, tonalElevation = 7.dp)
    }

    moveTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { moveTarget = null },
            title = { Text(stringResource(Res.string.groups_move)) },
            text = {
                Column {
                    listOf("" to stringResource(Res.string.groups_manual)).plus(
                        subscriptions.map { it.id to it.name },
                    ).forEach { (id, label) ->
                        TextButton(
                            onClick = {
                                repository.moveToGroup(target.id, id)
                                moveTarget = null
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                label,
                                modifier = Modifier.weight(1f),
                                fontWeight = if (target.subscriptionId == id) FontWeight.Bold else FontWeight.Normal,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { moveTarget = null }) { Text(stringResource(Res.string.action_cancel)) }
            },
        containerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color(0xFF182131) else androidx.compose.ui.graphics.Color.White, tonalElevation = 7.dp)
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            icon = { Icon(painterResource(Res.drawable.ic_delete), null) },
            title = { Text(stringResource(Res.string.servers_delete_confirm_title)) },
            text = { Text(stringResource(Res.string.servers_delete_confirm_body, target.name)) },
            confirmButton = {
                TextButton(onClick = {
                    repository.remove(target.id)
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

/** Ends the row of groups: where links and groups are added and changed. It is no group itself, so it has no name there. */
@Composable
private fun ManageGroups(modifier: Modifier, label: String = "", count: Int = 0, onClick: () -> Unit) {
    // vc168 exact preview: paddingVertical 8dp, title 17sp, radius 15dp,
    // cloud 22dp; small سابلینک label above title removed.
    Row(
        modifier.background(androidx.compose.ui.graphics.Color(0xFF0A84FF), RoundedCornerShape(15.dp))
            .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(com.carbonvpn.app.ui.glass.GlassIcons.Cloud, null, tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(22.dp))
        Text(if (label.isBlank() || label.startsWith("http")) stringResource(Res.string.subs_title) else label, color = androidx.compose.ui.graphics.Color.White,
            fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false,
            overflow = androidx.compose.ui.text.style.TextOverflow.Visible, modifier = Modifier.weight(1f))
        if (count > 0) com.carbonvpn.app.ui.components.ServerCountBadge(count, true)
        Icon(com.carbonvpn.app.ui.glass.GlassIcons.Pencil, null, tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun ServerCard(
    profile: VpnProfile,
    active: Boolean,
    subscriptionName: String?,
    onClick: () -> Unit,
    onShare: () -> Unit,
    onShareQr: () -> Unit,

    shareLink: String?,
    onRename: () -> Unit,
    onEdit: () -> Unit,

    onMoveGroup: (() -> Unit)? = null,

    selecting: Boolean = false,
    isSelected: Boolean = false,
    onPingTcp: () -> Unit,
    onPingReal: () -> Unit,
    onDelete: () -> Unit,
    personalization: Personalization = Personalization.Default,
    modifier: Modifier = Modifier,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val container = if (active) {
        personalization.serverActiveColor ?: MaterialTheme.colorScheme.primaryContainer
    } else {
        personalization.serverCardColor ?: MaterialTheme.colorScheme.surfaceContainerHigh
    }

    val onContainer = when {
        active && personalization.serverActiveColor != null -> personalization.serverActiveColor.readableOn()
        !active && personalization.serverCardColor != null -> personalization.serverCardColor.readableOn()
        else -> MaterialTheme.colorScheme.onSurface
    }
    val vPad = personalization.density.cardVerticalDp.dp
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(28.dp),
        color = if (selecting && isSelected) MaterialTheme.colorScheme.secondaryContainer else if (MaterialTheme.colorScheme.background.luminance() < 0.5f) Color(0xFF182131) else Color.White,
        contentColor = if (selecting && isSelected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
        shadowElevation = 7.dp,

        border = if (selecting && isSelected) {
            androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        } else {
            androidx.compose.foundation.BorderStroke(1.4.dp, Color(0xFF0A84FF).copy(alpha = 0.40f))
        },

        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 14.dp, end = 4.dp, top = vPad, bottom = vPad),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = profile.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Visible,
                )
                val subtle = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)

                val typeLabel = if (profile.isCustom) {
                    stringResource(Res.string.servers_custom_config)
                } else {
                    profile.transportLabel
                }

                Text(
                    text = buildString {
                        append(typeLabel)
                        // Carbon's own servers keep an engine's name there, not an address.
                        if (profile.address.isNotBlank() && profile.address != "-" && !com.carbonvpn.app.domain.config.CarbonBuiltIns.isBuiltIn(profile)) {
                            append("  •  ")
                            append(profile.address)
                            if (profile.port > 0) append(":${profile.port}")
                        }
                        if (subscriptionName != null) append("  •  $subscriptionName")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = if (personalization.monospaceAddress) com.carbonvpn.app.ui.theme.misansFamily() else null,
                    color = subtle,
                    maxLines = 2,
                    overflow = TextOverflow.Visible,
                )
                if (personalization.showServerUsage && (profile.bytesDown > 0 || profile.bytesUp > 0)) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stringResource(
                            Res.string.servers_usage,
                            formatBytes(profile.bytesDown),
                            formatBytes(profile.bytesUp),
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = subtle.copy(alpha = 0.6f),
                        maxLines = 2,
                        overflow = TextOverflow.Visible,
                    )
                }
            }
            profile.lastPingMs?.takeIf { personalization.showServerPing }?.let { ping ->

                Text(
                    text = if (ping < 0) "$ping" else "$ping ms",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,

                    color = pingColor(ping, container),
                )
                Spacer(Modifier.width(4.dp))
            }
            if (active) {
                Icon(
                    painterResource(Res.drawable.ic_check_circle),
                    contentDescription = stringResource(Res.string.config_active),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
            Box {
                SeatedIconButton(
                    painter = painterResource(Res.drawable.ic_more_vert),
                    label = stringResource(Res.string.servers_actions),
                    onClick = { menuOpen = true },
                )
                com.carbonvpn.app.ui.glass.CarbonDropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false },
                ) {
                    ServerMenuItems(
                        profile = profile,
                        shareLink = shareLink,
                        onShare = onShare,
                        onShareQr = onShareQr,
                        onEdit = onEdit,
                        onRename = onRename,
                        onMoveGroup = onMoveGroup,
                        onPingTcp = onPingTcp,
                        onPingReal = onPingReal,
                        onDelete = onDelete,
                        close = { menuOpen = false },
                    )
                }
            }
        }
    }
}

@Composable
private fun SpeedDialAction(
    visible: Boolean,
    delayMs: Int,
    icon: DrawableResource,
    label: String,
    onClick: () -> Unit,
) {
    androidx.compose.animation.AnimatedVisibility(
        visible = visible,
        enter = androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(200, delayMs)) +
            androidx.compose.animation.scaleIn(
                androidx.compose.animation.core.tween(200, delayMs),
                initialScale = 0.6f,
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(1f, 0.5f),
            ),
        exit = androidx.compose.animation.fadeOut() +
            androidx.compose.animation.scaleOut(targetScale = 0.6f),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = if (MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color(0xFF182131) else androidx.compose.ui.graphics.Color.White,
                shadowElevation = 2.dp,
            border = androidx.compose.foundation.BorderStroke(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f))) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
            Surface(
                shape = CircleShape,
                color = if (MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color(0xFF182131) else androidx.compose.ui.graphics.Color.White,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                shadowElevation = 4.dp,
                modifier = Modifier.size(48.dp).clickable(onClick = onClick),
            border = androidx.compose.foundation.BorderStroke(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f))) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(painterResource(icon), contentDescription = label, modifier = Modifier.size(22.dp))
                }
            }
        }
    }
}

@Composable
private fun EmptyState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        MorphingBlob(progress = 0.35f, brush = CarbonGradients.idle, modifier = Modifier.size(136.dp)) {
            Icon(
                painterResource(Res.drawable.ic_dns),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(50.dp),
            )
        }
        Spacer(Modifier.height(22.dp))
        Text(
            stringResource(Res.string.servers_empty_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(Res.string.servers_empty_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun RawJsonSheet(
    title: String,
    initial: String,
    onDismiss: () -> Unit,

    onSave: (String) -> String?,

    flavour: JsonFlavour = JsonFlavour.Xray,

    allowList: Boolean = false,
) {
    val platform = LocalPlatform.current
    var text by remember { mutableStateOf(initial) }

    val parsed = remember(text) {
        runCatching { JsonEditor.json.parseToJsonElement(com.carbonvpn.app.domain.config.Jsonc.strip(text)) }
    }
    val lines = remember(text) { text.count { it == '\n' } + 1 }

    var saveError by remember { mutableStateOf<String?>(null) }
    androidx.compose.runtime.LaunchedEffect(text) { saveError = null }

    val usable = remember(text, flavour) {
        parsed.isSuccess && when (flavour) {
            // The add-server JSON sheet takes Xray and sing-box alike: a sing-box
            // endpoint list (e.g. a WARP WireGuard endpoint array) is not Xray JSON
            // (no "outbounds"/"protocol") and was wrongly shown as unreadable.
            JsonFlavour.Xray -> (com.carbonvpn.app.domain.config.CustomConfig.looksLikeCustomJson(text) &&
                (allowList || parsed.getOrNull() is kotlinx.serialization.json.JsonObject)) ||
                (allowList && com.carbonvpn.app.domain.config.SingBoxJson.shapeOf(text) !=
                    com.carbonvpn.app.domain.config.SingBoxJson.Shape.None)
            JsonFlavour.SingBox ->
                com.carbonvpn.app.domain.config.SingBoxJson.shapeOf(text) !=
                    com.carbonvpn.app.domain.config.SingBoxJson.Shape.None
        }
    }

    val fa = androidx.compose.ui.text.intl.Locale.current.language == "fa"
    // Roya/Vc43: with the keyboard open the weighted JSON box was squeezed
    // to a thin line (imePadding + dock padding). Hide the account card and
    // chips while typing so the box keeps a real height and Save stays put.
    // Read only the open/closed boolean through derivedStateOf: reading
    // the raw IME inset in composition recomposed on every keyboard
    // animation frame (and the old log line spammed hundreds of times).
    val density = androidx.compose.ui.platform.LocalDensity.current
    val imeInsets = WindowInsets.ime
    val keyboardOpen by remember(density, imeInsets) {
        androidx.compose.runtime.derivedStateOf { imeInsets.getBottom(density) > 0 }
    }
    EnginePageShell(
        title = if (fa) "کانفیگ JSON" else "JSON config",
        subtitle = if (fa) "کانفیگ کامل Xray یا sing-box" else "A full Xray or sing-box config",
        onDismiss = onDismiss,
        scrollContent = false,
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (!keyboardOpen) Text(
                if (fa) "کانفیگ JSON سرور خودتان را اینجا بچسبانید." else "Paste your own server JSON config here.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            )

            if (!keyboardOpen) Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                JsonCapsule(stringResource(Res.string.json_format), { parsed.getOrNull()?.let { text = JsonEditor.pretty.encodeToString(it) } }, Modifier.weight(1f))
                JsonCapsule(stringResource(Res.string.json_minify), { parsed.getOrNull()?.let { text = JsonEditor.json.encodeToString(it) } }, Modifier.weight(1f))
                JsonCapsule(stringResource(Res.string.action_copy), { platform.copyToClipboard(text) }, Modifier.weight(1f))
                JsonCapsule(stringResource(Res.string.json_paste), { platform.readClipboard()?.takeIf { it.isNotBlank() }?.let { text = it } }, Modifier.weight(1f))
            }

            // Amir 2026-12-29: hint stays inside the box, the error
            // sits below it, and the box flexes with the keyboard
            // instead of collapsing or pushing Save off screen.
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text(stringResource(Res.string.custom_json_hint)) },
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = com.carbonvpn.app.ui.theme.misansFamily()),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                ),
                isError = text.isNotBlank() && !usable,
                supportingText = if (text.isNotBlank() || saveError != null) {
                    {
                        Text(
                            text = saveError ?: parsed.fold(
                                onSuccess = {
                                    if (usable) {
                                        stringResource(Res.string.json_valid, lines)
                                    } else when (flavour) {
                                        JsonFlavour.Xray -> stringResource(Res.string.custom_json_invalid)
                                        JsonFlavour.SingBox -> stringResource(Res.string.singbox_json_invalid)
                                    }
                                },
                                onFailure = {
                                    stringResource(Res.string.json_broken, it.message?.take(120).orEmpty())
                                },
                            ),
                        )
                    }
                } else null,
                modifier = Modifier.fillMaxWidth().weight(1f).heightIn(min = 180.dp).seated(),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp), colors = com.carbonvpn.app.ui.components.seatedTextFieldColors())

            Button(
                onClick = { saveError = onSave(text.trim()) },
                enabled = usable,
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp).height(54.dp),
            elevation = androidx.compose.material3.ButtonDefaults.buttonElevation(defaultElevation = 7.dp), border = androidx.compose.foundation.BorderStroke(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f)), colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = androidx.compose.ui.graphics.Color(0xFF0A84FF), contentColor = androidx.compose.ui.graphics.Color.White, disabledContainerColor = androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.45f), disabledContentColor = androidx.compose.ui.graphics.Color.White)) {
                Text(stringResource(Res.string.action_save), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

private enum class JsonFlavour { Xray, SingBox }

private object JsonEditor {
    val json = kotlinx.serialization.json.Json { prettyPrint = false }
    val pretty = kotlinx.serialization.json.Json { prettyPrint = true }
}

private data class OvpnPrompt(val text: String, val name: String)

@Composable
private fun Modifier.cardEntrance(
    index: Int, startedAt: Long, enabled: Boolean,
    style: com.carbonvpn.app.domain.model.ScreenTransition,
): Modifier {
    if (!enabled || index > 11 || System.currentTimeMillis() - startedAt > ENTRANCE_WINDOW_MS) return this
    val reveal = remember(style) { androidx.compose.animation.core.Animatable(0f) }
    val sign = com.carbonvpn.app.ui.motion.layoutSign().toFloat()
    LaunchedEffect(style) {
        kotlinx.coroutines.delay(index.coerceAtMost(8) * 18L)
        val spec: androidx.compose.animation.core.AnimationSpec<Float> = when (style) {
            com.carbonvpn.app.domain.model.ScreenTransition.Elastic ->
                androidx.compose.animation.core.spring(
                    dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
                    stiffness = androidx.compose.animation.core.Spring.StiffnessLow,
                )
            com.carbonvpn.app.domain.model.ScreenTransition.Flip -> androidx.compose.animation.core.tween(360)
            else -> androidx.compose.animation.core.tween(220)
        }
        reveal.animateTo(1f, spec)
    }
    return graphicsLayer {
        val v = reveal.value.coerceIn(0f, 1f); val rest = 1f - v
        when (style) {
            com.carbonvpn.app.domain.model.ScreenTransition.Fade -> alpha = v
            com.carbonvpn.app.domain.model.ScreenTransition.Slide -> translationX = sign * rest * size.width / 6f
            com.carbonvpn.app.domain.model.ScreenTransition.Push -> translationX = sign * rest * size.width / 3f
            com.carbonvpn.app.domain.model.ScreenTransition.Depth -> { val sc = 0.88f + 0.12f * v; scaleX = sc; scaleY = sc }
            com.carbonvpn.app.domain.model.ScreenTransition.Elastic -> {
                translationY = rest * size.height / 8f
                val sc = 0.9f + 0.1f * reveal.value; scaleX = sc; scaleY = sc
            }
            com.carbonvpn.app.domain.model.ScreenTransition.Curtain -> translationY = rest * size.height / 4f
            com.carbonvpn.app.domain.model.ScreenTransition.Flip -> {
                rotationY = 78f * sign * rest
                cameraDistance = 14f * density
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(if (sign > 0) 0.15f else 0.85f, 0.5f)
            }
        }
    }
}

private const val ENTRANCE_WINDOW_MS = 900L

private fun singBoxFormLinkOf(profile: VpnProfile): String? {
    val source = profile.source as? com.carbonvpn.app.domain.config.ProfileSource.SingBox ?: return null
    source.link?.let { link -> return link.takeIf { com.carbonvpn.app.domain.config.SingBoxLinks.handles(it) } }
    val root = runCatching {
        kotlinx.serialization.json.Json.parseToJsonElement(com.carbonvpn.app.domain.config.Jsonc.strip(source.json))
    }.getOrNull() as? kotlinx.serialization.json.JsonObject ?: return null
    if (root.containsKey("endpoints")) return null
    val outbound = (root["outbounds"] as? kotlinx.serialization.json.JsonArray)?.singleOrNull()
        as? kotlinx.serialization.json.JsonObject ?: return null
    if (!com.carbonvpn.app.domain.config.SingBoxLinks.formEditable(outbound)) return null
    val tag = (outbound["tag"] as? kotlinx.serialization.json.JsonPrimitive)?.content ?: profile.name
    return com.carbonvpn.app.domain.config.SingBoxLinks.build(outbound, tag)
}

@Composable
private fun androidx.compose.foundation.layout.ColumnScope.ServerMenuItems(
    profile: VpnProfile,
    shareLink: String?,
    onShare: () -> Unit,
    onShareQr: () -> Unit,
    onEdit: () -> Unit,
    onRename: () -> Unit,
    onMoveGroup: (() -> Unit)?,
    onPingTcp: () -> Unit,
    onPingReal: () -> Unit,
    onDelete: () -> Unit,
    close: () -> Unit,
    onTogglePin: (() -> Unit)? = null,
    onToggleCdnDecoy: (() -> Unit)? = null,
) {
    // Carbon: send a CDN-hosted server through Cloudflare with the SNI decoy.
    if (onToggleCdnDecoy != null && !profile.isCarbon && profile.source is com.carbonvpn.app.domain.config.ProfileSource.Link) {
        val fa = androidx.compose.ui.text.intl.Locale.current.language == "fa"
        com.carbonvpn.app.ui.glass.CarbonMenuItem(
            text = (if (profile.cdnDecoy) "✓ " else "") + (if (fa) "عبور از کلادفلر (ضد فیلتر)" else "Through Cloudflare (past the filter)"),
            icon = Res.drawable.ic_speed,
            glassIcon = com.carbonvpn.app.ui.glass.GlassIcons.Globe,
            onClick = { close(); onToggleCdnDecoy() },
        )
    }
    onTogglePin?.let { toggle ->
        com.carbonvpn.app.ui.glass.CarbonMenuItem(
            text = stringResource(if (profile.pinned) Res.string.carbon_unpin else Res.string.carbon_pin),
            icon = Res.drawable.ic_push_pin,
            glassIcon = com.carbonvpn.app.ui.glass.GlassIcons.Pin,
            onClick = { close(); toggle() },
        )
    }
    com.carbonvpn.app.ui.glass.CarbonMenuItem(
        text = stringResource(Res.string.action_share),
        icon = Res.drawable.ic_ios_share,
        glassIcon = com.carbonvpn.app.ui.glass.GlassIcons.Share,

        enabled = shareLink != null,
        onClick = { close(); onShare() },
    )
    com.carbonvpn.app.ui.glass.CarbonMenuItem(
        text = stringResource(Res.string.action_share_qr),
        icon = Res.drawable.ic_qr_code_2,
        glassIcon = com.carbonvpn.app.ui.glass.GlassIcons.Qr,
        enabled = shareLink != null,
        onClick = { close(); onShareQr() },
    )
    com.carbonvpn.app.ui.glass.CarbonMenuItem(
        text = stringResource(Res.string.action_edit),
        icon = Res.drawable.ic_edit,
        glassIcon = com.carbonvpn.app.ui.glass.GlassIcons.Pencil,
        enabled = profile.isEditable,
        onClick = { close(); onEdit() },
    )
    com.carbonvpn.app.ui.glass.CarbonMenuItem(
        text = stringResource(Res.string.servers_rename),
        icon = Res.drawable.ic_description,
        glassIcon = com.carbonvpn.app.ui.glass.GlassIcons.Doc,
        onClick = { close(); onRename() },
    )
    // Carbon: no group move here.

    // vc161: per-server delay tests are real menu entries again (the old
    // disabled duplicate is deleted); same onPingTcp/onPingReal wiring as
    // the expanded-card buttons and the Subscription page.
    if ((!profile.isManagedTunnel || profile.isSingBoxConfig) && !profile.isDnsBasedTunnel) {
        com.carbonvpn.app.ui.glass.CarbonMenuItem(
            text = stringResource(Res.string.ping_tcp),
            icon = Res.drawable.ic_speed,
            glassIcon = com.carbonvpn.app.ui.glass.GlassIcons.Speed,
            onClick = { close(); onPingTcp() },
        )
        com.carbonvpn.app.ui.glass.CarbonMenuItem(
            text = stringResource(Res.string.ping_real),
            icon = Res.drawable.ic_bolt,
            glassIcon = com.carbonvpn.app.ui.glass.GlassIcons.Bolt,
            onClick = { close(); onPingReal() },
        )
    }
    com.carbonvpn.app.ui.glass.CarbonMenuDivider()
    com.carbonvpn.app.ui.glass.CarbonMenuItem(
        divider = false,
        text = stringResource(Res.string.action_delete),
        icon = Res.drawable.ic_delete,
        glassIcon = com.carbonvpn.app.ui.glass.GlassIcons.Trash,
        destructive = true,
        onClick = { close(); onDelete() },
    )
}



/** vc161 sublink capsule: equal width, >=52dp, full wrapping centered label,
 * count badge only when there really are servers (never an empty/zero badge). */
@Composable
private fun SublinkCapsule(label: String, count: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val dark = com.carbonvpn.app.ui.theme.LocalAppDarkTheme.current
    Row(
        modifier.heightIn(min = 52.dp)
            .seated(shape = RoundedCornerShape(28.dp), fill = if (dark) Color(0xFF182131) else Color.White)
            .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.5.sp),
            fontWeight = FontWeight.SemiBold,
            color = if (dark) Color(0xFFF2F5FA) else Color(0xFF16181D),
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (count > 0) com.carbonvpn.app.ui.components.ServerCountBadge(count, false)
    }
}

/** vc161 JSON action capsule: equal width/height, centered full label. */
@Composable
private fun JsonCapsule(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val dark = com.carbonvpn.app.ui.theme.LocalAppDarkTheme.current
    Box(
        modifier.heightIn(min = 52.dp)
            .seated(shape = RoundedCornerShape(28.dp), fill = if (dark) Color(0xFF1D3A5F) else Color(0xFFE8F3FF))
            .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            fontWeight = FontWeight.SemiBold,
            color = if (dark) Color(0xFF6FB6FF) else Color(0xFF0A5FCC),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

