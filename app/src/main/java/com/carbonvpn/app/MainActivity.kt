package com.carbonvpn.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.core.content.IntentCompat
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.carbonvpn.app.core.AndroidVpn
import com.carbonvpn.app.core.LogBus
import com.carbonvpn.app.domain.config.VpnProfile
import com.carbonvpn.app.domain.model.ConnectionState
import com.carbonvpn.app.core.StartPlanner
import com.carbonvpn.app.core.VaultImportBus
import com.carbonvpn.app.core.VpnManager
import com.carbonvpn.app.core.platform.LocaleManager
import com.carbonvpn.app.data.config.ConfigRepository
import com.carbonvpn.app.data.settings.SettingsRepository
import com.carbonvpn.app.domain.model.ThemeMode
import com.carbonvpn.app.platform.AndroidPlatform
import com.carbonvpn.app.ui.MainScaffold
import com.carbonvpn.app.ui.platform.FilePick
import com.carbonvpn.app.ui.platform.LocalPlatform
import com.carbonvpn.app.ui.theme.CarbonTheme
import kotlinx.coroutines.CompletableDeferred

class MainActivity : ComponentActivity() {
    private val configRepository: ConfigRepository
        get() = (application as CarbonApp).container.configRepository

    private val settingsRepository: SettingsRepository
        get() = (application as CarbonApp).container.settingsRepository

    private var pendingStart: StartPlanner.Plan.Start? = null

    private val planner by lazy { StartPlanner(this) }

    private var planning = false

    private val vpnPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val start = pendingStart
            pendingStart = null
            if (result.resultCode == RESULT_OK && start != null) {
                AndroidVpn.start(this, start.configJson, start.remark, start.socksPort, start.kind, start.engine)
            } else if (result.resultCode != RESULT_OK) {
                toast(getString(R.string.vpn_permission_denied))
            }
        }

    private var pendingIkev2Remark: String? = null
    private val ikev2ConsentLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val remark = pendingIkev2Remark
            pendingIkev2Remark = null
            if (result.resultCode == RESULT_OK && remark != null) {
                lifecycleScope.launch(Dispatchers.IO) {
                    com.carbonvpn.app.core.Ikev2Controller.startProvisioned(this@MainActivity, remark)
                }
            } else {
                com.carbonvpn.app.core.Ikev2Controller.forgetProvisionedProfile(this)
                VpnManager.onDisconnected()
                if (result.resultCode != RESULT_OK) toast(getString(R.string.vpn_permission_denied))
            }
        }

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted -> android.util.Log.d("Roya/Notif", "vc51 notification permission result granted=$granted") }

    private val openZsxLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri == null) return@registerForActivityResult
            lifecycleScope.launch { offerLockedConfig(uri) }
        }

    private fun importZsx() {
        openZsxLauncher.launch(arrayOf("*/*"))
    }

    private var filePickPending: CompletableDeferred<FilePick?>? = null
    private val filePickLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            val pending = filePickPending
            filePickPending = null
            if (uri == null) { pending?.complete(null); return@registerForActivityResult }
            lifecycleScope.launch {
                val bytes = readFile(uri, MAX_PICKED_BYTES)
                val name = displayNameOf(uri) ?: uri.lastPathSegment?.substringAfterLast('/') ?: "file"
                pending?.complete(if (bytes != null) FilePick(name, bytes) else null)
            }
        }

    private suspend fun readFile(uri: Uri, limit: Int): ByteArray? {
        val read = withContext(Dispatchers.IO) {
            runCatching {
                contentResolver.openInputStream(uri)?.use { input ->
                    val out = java.io.ByteArrayOutputStream()
                    val buffer = ByteArray(64 * 1024)
                    while (out.size() <= limit) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        out.write(buffer, 0, count)
                    }
                    out
                }
            }.getOrNull()
        } ?: return null
        if (read.size() <= limit) return read.toByteArray()
        toast(getString(R.string.file_too_large, limit / (1024 * 1024)))
        return null
    }

    private fun displayNameOf(uri: Uri): String? = runCatching {
        contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0)?.takeIf { it.isNotBlank() } else null
        }
    }.getOrNull()

    private var qrScanPending: ((String?) -> Unit)? = null
    private val qrScanLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val pending = qrScanPending
            qrScanPending = null
            pending?.invoke(
                result.data?.getStringExtra(com.carbonvpn.app.qr.QrScanActivity.EXTRA_RESULT)
                    ?.takeIf { result.resultCode == RESULT_OK },
            )
        }

    private var imagePickPending: CompletableDeferred<ByteArray?>? = null
    private val imagePickLauncher =
        registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            val pending = imagePickPending
            imagePickPending = null
            lifecycleScope.launch { pending?.complete(uri?.let { readFile(it, MAX_PICKED_BYTES) }) }
        }

    private suspend fun pickImage(): ByteArray? {
        imagePickPending?.complete(null)
        val deferred = CompletableDeferred<ByteArray?>()
        imagePickPending = deferred
        imagePickLauncher.launch(
            androidx.activity.result.PickVisualMediaRequest(
                ActivityResultContracts.PickVisualMedia.ImageOnly,
            ),
        )
        return deferred.await()
    }

    private fun scanQr(onResult: (String?) -> Unit) {
        qrScanPending?.invoke(null)
        qrScanPending = onResult
        qrScanLauncher.launch(Intent(this, com.carbonvpn.app.qr.QrScanActivity::class.java))
    }

    private suspend fun pickFile(): FilePick? {
        filePickPending?.complete(null)
        val deferred = CompletableDeferred<FilePick?>()
        filePickPending = deferred
        filePickLauncher.launch(arrayOf("*/*"))
        return deferred.await()
    }

    private var certInstallPending: CompletableDeferred<com.carbonvpn.app.ui.servers.CertInstallResult>? = null
    private val certInstallLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val pending = certInstallPending
            certInstallPending = null
            pending?.complete(
                if (result.resultCode == RESULT_OK) {
                    com.carbonvpn.app.ui.servers.CertInstallResult.Installed
                } else {
                    com.carbonvpn.app.ui.servers.CertInstallResult.Cancelled
                }
            )
        }

    private suspend fun installCredential(
        bytes: ByteArray,
        suggestedName: String,
    ): com.carbonvpn.app.ui.servers.CertInstallResult {
        certInstallPending?.complete(com.carbonvpn.app.ui.servers.CertInstallResult.Cancelled)
        val deferred = CompletableDeferred<com.carbonvpn.app.ui.servers.CertInstallResult>()
        certInstallPending = deferred
        val intent = android.security.KeyChain.createInstallIntent().apply {
            putExtra(android.security.KeyChain.EXTRA_PKCS12, bytes)
            if (suggestedName.isNotBlank()) {
                putExtra(android.security.KeyChain.EXTRA_NAME, suggestedName)
            }
        }
        return runCatching { certInstallLauncher.launch(intent); deferred.await() }
            .getOrElse {
                certInstallPending = null
                com.carbonvpn.app.ui.servers.CertInstallResult.Unsupported
            }
    }

    private val androidPlatform by lazy { AndroidPlatform(this, ::pickFile, ::scanQr, ::pickImage) }

    override fun attachBaseContext(newBase: Context) {
        val tag = SettingsRepository.readLanguageTag(newBase)
        super.attachBaseContext(LocaleManager.wrap(newBase, tag))
    }

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        LocaleManager.reassert(SettingsRepository.readLanguageTag(this))
    }

    override fun onResume() {
        super.onResume()
        maybeRequestNotificationPermission()
        runCatching { com.carbonvpn.app.core.Ikev2Controller.resync(this) }
        kotlin.concurrent.thread(name = "icon") {
            runCatching { com.carbonvpn.app.core.AppIcons.heal(applicationContext) }
        }
    }

    override fun onStop() {
        super.onStop()
        kotlin.concurrent.thread(name = "icon") {
            runCatching { com.carbonvpn.app.core.AppIcons.heal(applicationContext) }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (!handleDeepLink(intent)) handleIncomingZsx(intent)
        handleConnectRequest(intent)
    }

    private fun handleDeepLink(intent: Intent?): Boolean {
        if (intent?.action != Intent.ACTION_VIEW) return false
        val data = intent.data ?: return false
        val scheme = data.scheme?.lowercase() ?: return false
        if (scheme !in com.carbonvpn.app.domain.config.DeepLinkParser.SCHEMES) return false
        val request = com.carbonvpn.app.domain.config.DeepLinkParser.parse(intent.dataString.orEmpty())
        if (request == null) {
            toast(getString(R.string.config_invalid))
        } else {
            com.carbonvpn.app.core.DeepLinkBus.request(request)
        }
        return true
    }

    private fun handleConnectRequest(intent: Intent?) {
        if (intent?.action != com.carbonvpn.app.core.VpnNotifications.ACTION_CONNECT) return
        val trusted = com.carbonvpn.app.core.LocalSecrets.isConnectRequest(this, intent)
        intent.action = null
        com.carbonvpn.app.core.LocalSecrets.forget(intent)
        if (!trusted || VpnManager.status.value.state.isActive) return
        toggleConnection()
    }

    private fun handleIncomingZsx(intent: Intent?) {
        val uri = when (intent?.action) {
            Intent.ACTION_VIEW -> intent.data
            Intent.ACTION_SEND -> IntentCompat.getParcelableExtra(
                intent, Intent.EXTRA_STREAM, Uri::class.java,
            )
            else -> null
        } ?: return

        lifecycleScope.launch { offerLockedConfig(uri) }
    }

    private suspend fun offerLockedConfig(uri: Uri) {
        val bytes = readFile(uri, MAX_LOCKED_BYTES)
        if (bytes == null) {
            toast(getString(R.string.zsx_invalid))
            return
        }
        val peeked = runCatching { configRepository.peekLocked(bytes) }
        val meta = peeked.getOrNull()
        if (meta == null) {
            // vc69 decryptor: other apps' locked config files, on-device.
            val extracted = com.carbonvpn.app.domain.config.ConfigDecryptor.extract(bytes)
            if (extracted != null) {
                val added = runCatching { configRepository.importText(extracted).getOrThrow() }.getOrDefault(0)
                if (added > 0) { toast("سرور استخراج و اضافه شد"); return }
            }
            val legacy = peeked.exceptionOrNull() is com.carbonvpn.app.crypto.ZsxLegacyException
            toast(getString(if (legacy) R.string.zsx_legacy else R.string.zsx_invalid))
            return
        }
        if (meta.isExpired) {
            toast(getString(R.string.zsx_expired))
            return
        }
        VaultImportBus.request(bytes, meta)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            splashScreen.setOnExitAnimationListener { it.remove() }
        }
        android.util.Log.d("Roya/Typography", "vc48 exact MiSans typography applied through Noir/Glass/Roya render paths")
        android.util.Log.d("Roya/Vc45", "2.5.13.15 URnetwork and Proton engines removed")
        android.util.Log.d("Roya/Vc42", "2.5.13.12 multi-select buttons even gaps inside card; Persian settings Roya VPN right-aligned above version; server exit-country flags always shown; Developed block exact picked values; sublink real server counts; engine sublink names English; text-field hints inside box, errors below, keyboard-safe; Mozilla multi-account stored separately and switchable; Telegram proxy live fetch via channel mirrors")
        android.util.Log.d("Roya/Splash", "2.5.13.9 single splash: RoyaSplash first, system splash icon transparent")
        val coldStart = savedInstanceState == null
        if (coldStart) {
            window.decorView.post {
                android.view.Choreographer.getInstance().postFrameCallback {
                    val start = CarbonApp.coldStartStartMs
                    val ms = if (start > 0) android.os.SystemClock.elapsedRealtime() - start else -1
                    android.util.Log.d("Roya/ColdStart", "vc60 first frame cold start ms=$ms splash visible briefly not skipped")
                }
            }
        }
        android.util.Log.d("Roya/AddZedNoir", "add-server Zed Noir sheet, dock spacing, no ripple, deleted engines absent")
        android.util.Log.d("Roya/NoirHome", "2.5.13.7 Noir home restored, other-theme home removed from Noir path")
        android.util.Log.d("Roya/NoirFix", "2.5.13.6 Noir original black/blue, deleted themes removed")
        android.util.Log.d("Roya/Icon", "2.5.13.4 exact R icon everywhere, smart network tools removed")
        com.carbonvpn.app.core.Ikev2CertBridgeAndroid.install(this)
        com.carbonvpn.app.core.CertImportAndroid.installer = ::installCredential
        com.carbonvpn.app.core.CertImportAndroid.install()

        if (savedInstanceState == null) {
            if (!handleDeepLink(intent)) handleIncomingZsx(intent)
            handleConnectRequest(intent)
        }
        val repo = (application as CarbonApp).container.settingsRepository
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) window.isNavigationBarContrastEnforced = false
        setContent {
            val settings by repo.settings.collectAsStateWithLifecycle()
            val dark = when (settings.themeMode) {
                ThemeMode.System -> isSystemInDarkTheme()
                ThemeMode.Light -> false
                ThemeMode.Dark -> true
            }
            val langTag = settings.language.tag ?: resources.configuration.locales[0].language
            // Whether the page behind the bars is black though the phone may be in its light theme.
            val noirBars = settings.appDesign.noirLayout
            val blackPage = settings.appDesign.alwaysDark || (dark && !settings.appDesign.alwaysLight)
            // Bars always follow the APP theme (not the phone theme): dark
            // icons on a light page, light icons on a dark page, on every
            // page and design. Edge-to-edge keeps the bars transparent so
            // the page background shows through with no gray band.
            androidx.compose.runtime.LaunchedEffect(noirBars, blackPage, dark) {
                val bars = androidx.core.view.WindowCompat.getInsetsController(window, window.decorView)
                // vc162: icons follow the actual page ground in every
                // design: white icons on dark, dark icons on light.
                val lightBars = !blackPage
                bars.isAppearanceLightStatusBars = lightBars
                bars.isAppearanceLightNavigationBars = lightBars
            }
            CarbonTheme(
                darkTheme = dark,
                dynamicColor = settings.dynamicColor,
                accentColor = settings.accentColor,
                amoledBlack = settings.amoledBlack,
                colorStyle = settings.colorStyle,
                colorContrast = settings.colorContrast,
                design = settings.appDesign,
                roya = settings.roya,
                glass = settings.glass,
                noir = settings.noir,
                reduceMotion = settings.reduceMotion,
                animateColors = !settings.reduceMotion,
                languageTag = langTag,
                fontScale = settings.uiFontScale.scale,
                font = settings.uiFont,
                uiScale = settings.uiScale,
            ) {
                CompositionLocalProvider(
                    LocalPlatform provides androidPlatform,
                    com.carbonvpn.app.ui.theme.LocalMotionBudget provides rememberMotionBudget(),
                ) {
                    val aiBridge = androidx.compose.runtime.remember {
                        com.carbonvpn.app.ai.AndroidAiBridge.create(
                            repository = configRepository,
                            settings = repo,
                            toggleConnection = ::toggleConnection,
                            mtuHint = {
                                val active = configRepository.activeProfile()
                                val parsed = active?.linkServer
                                val host = parsed?.address?.takeIf { it.isNotBlank() }
                                    ?: active?.address.orEmpty()
                                if (host.isBlank()) {
                                    null
                                } else {
                                    com.carbonvpn.app.data.net.MtuServerHint(
                                        host = host,
                                        overhead = parsed
                                            ?.let { com.carbonvpn.app.data.net.MtuOverheads.ofServer(it) }
                                            ?: com.carbonvpn.app.data.net.MtuOverheads.worstCase(),
                                    )
                                }
                            },
                        )
                    }
                    MainScaffold(
                        settings = settings,
                        configRepository = configRepository,
                        onToggleConnection = ::toggleConnection,
                        onActiveServerChanged = ::switchActiveServer,
                        onImportZsx = ::importZsx,
                        onUpdateSettings = repo::update,
                        onLanguage = { lang ->
                            repo.update { it.copy(language = lang) }
                            recreate()
                        },
                        aiBridge = aiBridge, // Amir 2026-12-29: AI assistant with the user own key (Gemini etc.)
                        appVersion = com.carbonvpn.app.BuildConfig.VERSION_NAME,
                    )

                    if (coldStart) RoyaSplash(dark)
                    com.carbonvpn.app.ui.OpenConnectAuthDialog()
                    com.carbonvpn.app.ui.OpenConnectCertTrustDialog(
                        onRemember = { hash ->
                            configRepository.activeProfile()?.let {
                                configRepository.rememberOpenConnectCert(it.id, hash)
                            }
                        },
                    )
                    com.carbonvpn.app.ui.OpenConnectSsoDialog()
                }
            }
        }
    }

    private val switchStopTimeoutMs = 8_000L

    private val switchSettleMs = 350L

    private fun switchActiveServer() {
        if (!VpnManager.status.value.state.isActive) return
        lifecycleScope.launch {
            toggleConnection()
            val stopped = withTimeoutOrNull(switchStopTimeoutMs) {
                VpnManager.status.first { !it.state.isActive && !it.state.isTransitioning }
                true
            } != null
            if (!stopped) {
                toast(getString(R.string.switch_server_timeout))
                return@launch
            }

            delay(switchSettleMs)
            toggleConnection()
        }
    }

    private fun toggleConnection() {
        val state = VpnManager.status.value.state
        if (state.isActive || state.isTransitioning) {
            if (com.carbonvpn.app.core.Ikev2Controller.isActive) {
                com.carbonvpn.app.core.Ikev2Controller.stop(this)
                return
            }
            AndroidVpn.stop(this)
            return
        }
        if (planning) return
        val profile = configRepository.activeProfile()
        if (profile == null) {
            toast(getString(R.string.select_config_first))
            return
        }
        planning = true
        lifecycleScope.launch {
            val plan = try {
                withContext(Dispatchers.IO) { planner.plan(profile) }
            } finally {
                planning = false
            }
            when (plan) {
                is StartPlanner.Plan.Ikev2 -> startIkev2(plan.remark, plan.profile)
                is StartPlanner.Plan.Failure -> toast(plan.message)
                is StartPlanner.Plan.Start -> {
                    if (plan.proxyOnly) {
                        AndroidVpn.start(this@MainActivity, plan.configJson, plan.remark, plan.socksPort, plan.kind, plan.engine, proxyOnly = true)
                        return@launch
                    }
                    val consent = VpnService.prepare(this@MainActivity)
                    if (consent != null) {
                        pendingStart = plan
                        vpnPermissionLauncher.launch(consent)
                    } else {
                        AndroidVpn.start(this@MainActivity, plan.configJson, plan.remark, plan.socksPort, plan.kind, plan.engine)
                        watchRotating(profile, setOf(profile.id))
                    }
                }
            }
        }
    }

    /** Rotating configs: on failure/timeout, move to the next saved Xray/sing-box config. */
    private fun watchRotating(profile: VpnProfile, tried: Set<String>) {
        if (!settingsRepository.settings.value.rotatingConfigs) return
        if (profile.engineLabel !in setOf(VpnProfile.ENGINE_XRAY, VpnProfile.ENGINE_SINGBOX)) return
        lifecycleScope.launch {
            val outcome = withTimeoutOrNull(30_000) {
                VpnManager.status.first {
                    it.state == ConnectionState.Connected || it.state == ConnectionState.Error ||
                        it.state == ConnectionState.Idle
                }.state
            }
            if (outcome == ConnectionState.Connected || outcome == ConnectionState.Idle) return@launch
            if (!settingsRepository.settings.value.rotatingConfigs) return@launch
            val next = configRepository.profiles.value.firstOrNull {
                it.id !in tried &&
                    it.engineLabel in setOf(VpnProfile.ENGINE_XRAY, VpnProfile.ENGINE_SINGBOX)
            }
            if (next == null) {
                LogBus.append("W/Roya rotating: no more configs to try (${tried.size} tried)")
                return@launch
            }
            LogBus.append("I/Roya rotating: ${profile.name} failed, trying ${next.name}")
            android.util.Log.d("Roya/Rotating", "rotate ${profile.name} -> ${next.name}")
            if (VpnManager.status.value.state.isActive) {
                AndroidVpn.stop(this@MainActivity)
                withTimeoutOrNull(10_000) {
                    VpnManager.status.first { !it.state.isActive && !it.state.isTransitioning }
                }
                delay(switchSettleMs)
            }
            configRepository.setActive(next.id)
            val plan = withContext(Dispatchers.IO) { planner.plan(next) }
            if (plan is StartPlanner.Plan.Start && !plan.proxyOnly) {
                AndroidVpn.start(this@MainActivity, plan.configJson, plan.remark, plan.socksPort, plan.kind, plan.engine)
                watchRotating(next, tried + next.id)
            } else {
                LogBus.append("W/Roya rotating: ${next.name} could not start, rotating stopped")
            }
        }
    }

    private fun startIkev2(remark: String, ikev2: com.carbonvpn.app.domain.config.Ikev2Profile) {
        val controller = com.carbonvpn.app.core.Ikev2Controller
        if (!controller.isSupportedSdk) {
            toast(getString(R.string.ikev2_requires_android11))
            return
        }
        if (!controller.isSupported(this)) {
            toast(getString(R.string.ikev2_requires_ipsec))
            return
        }

        if (VpnManager.status.value.state.isActive) AndroidVpn.stop(this)
        VpnManager.onStarting(remark)

        controller.note("connect requested for $remark (server=${ikev2.server}, auth=${ikev2.effectiveAuth})")
        lifecycleScope.launch(Dispatchers.IO) {
            val consent = try {
                controller.provision(this@MainActivity, ikev2)
            } catch (e: com.carbonvpn.app.core.Ikev2Exception) {
                controller.note("provision refused", e.cause ?: e)
                withContext(Dispatchers.Main) { VpnManager.onError(getString(e.messageRes)) }
                return@launch
            } catch (e: Exception) {
                controller.note("provision threw", e)
                withContext(Dispatchers.Main) {
                    VpnManager.onError(e.message ?: getString(R.string.ikev2_failed_generic))
                }
                return@launch
            }
            if (consent != null) {
                withContext(Dispatchers.Main) {
                    pendingIkev2Remark = remark
                    ikev2ConsentLauncher.launch(consent)
                }
            } else {
                controller.startProvisioned(this@MainActivity, remark)
            }
        }
    }

    private var notificationAsked = false

    // Roya vc51: ask only after the first frame is on screen (never in
    // onCreate, where the system sheet could stick over the tour and
    // Allow did nothing). Once per process; the sheet then closes and
    // the tour continues underneath.
    private fun maybeRequestNotificationPermission() {
        if (notificationAsked) return
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
            == android.content.pm.PackageManager.PERMISSION_GRANTED
        ) return
        notificationAsked = true
        window.decorView.postDelayed({
            if (!isFinishing && !isDestroyed) {
                runCatching {
                    notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                }
                android.util.Log.d("Roya/Notif", "vc51 notification permission requested after first frame")
            }
        }, 900)
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private companion object {
        const val MAX_PICKED_BYTES = 64 * 1024 * 1024
        const val MAX_LOCKED_BYTES = 8 * 1024 * 1024
    }
}

@androidx.compose.runtime.Composable
private fun rememberMotionBudget(): com.carbonvpn.app.ui.theme.MotionBudget {
    val context = androidx.compose.ui.platform.LocalContext.current
    val power = remember(context) { context.getSystemService(android.os.PowerManager::class.java) }
    var saver by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(power?.isPowerSaveMode == true) }
    androidx.compose.runtime.DisposableEffect(context, power) {
        val receiver = object : android.content.BroadcastReceiver() {
            override fun onReceive(c: android.content.Context, intent: android.content.Intent) {
                saver = power?.isPowerSaveMode == true
            }
        }
        val registered = runCatching {
            androidx.core.content.ContextCompat.registerReceiver(
                context,
                receiver,
                android.content.IntentFilter(android.os.PowerManager.ACTION_POWER_SAVE_MODE_CHANGED),
                androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED,
            )
        }.isSuccess
        saver = power?.isPowerSaveMode == true
        onDispose { if (registered) runCatching { context.unregisterReceiver(receiver) } }
    }
    return if (saver) com.carbonvpn.app.ui.theme.MotionBudget.Paused else com.carbonvpn.app.ui.theme.MotionBudget.Throttled
}


/**
 * Zoom-from-icon splash continuation (Amir pick, exact preview values):
 * Android SplashScreen shows the picked icon on #F4F8FD, then this page
 * continues the same motion — icon 148dp/36dp corner, scale 0.18→1 and
 * alpha 0→1, tween 700ms CubicBezierEasing(0.22,0.9,0.28,1), name
 * Roya VPN Archivo ExtraBold 34sp #0B1220, 20dp below, total 1400ms —
 * so launcher → app is one movement with no jump. One splash, one icon.
 */
@androidx.compose.runtime.Composable
private fun RoyaSplash(dark: Boolean) {
    var visible by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(true) }
    if (!visible) return
    val progress = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(0f) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        progress.animateTo(
            1f,
            androidx.compose.animation.core.tween(
                durationMillis = 700,
                easing = androidx.compose.animation.core.CubicBezierEasing(0.22f, 0.9f, 0.28f, 1f),
            ),
        )
        kotlinx.coroutines.delay(700)
        visible = false
    }
    val scale = 0.18f + (1f - 0.18f) * progress.value
    val ctx = androidx.compose.ui.platform.LocalContext.current
    androidx.compose.foundation.layout.Box(
        androidx.compose.ui.Modifier.fillMaxSize()
            .background(if (dark) androidx.compose.ui.graphics.Color(0xFF0B0F17) else androidx.compose.ui.graphics.Color.White),
        contentAlignment = androidx.compose.ui.Alignment.Center,
    ) {
        androidx.compose.foundation.layout.Column(
            horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
            modifier = androidx.compose.ui.Modifier.graphicsLayer {
                scaleX = scale; scaleY = scale; alpha = progress.value
            },
        ) {
            androidx.compose.foundation.Image(
                painter = androidx.compose.ui.res.painterResource(
                    com.carbonvpn.app.core.AppIcons.drawable(ctx),
                ),
                contentDescription = null,
                modifier = androidx.compose.ui.Modifier.size(148.dp)
                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(36.dp)),
            )
            androidx.compose.foundation.layout.Spacer(androidx.compose.ui.Modifier.height(20.dp))
            // Exact copy of the Home wordmark design: Archivo ExtraBold,
            // letterSpacing -1.5sp, Roya black, VPN blue, always LTR.
            androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) {
                androidx.compose.foundation.layout.Row {
                    val splashNameStyle = androidx.compose.ui.text.TextStyle(
                        fontFamily = com.carbonvpn.app.ui.theme.archivoFamily(),
                        fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold,
                        fontSize = 34.sp,
                        letterSpacing = (-1.5).sp,
                    )
                    androidx.compose.material3.Text("Roya ", style = splashNameStyle, color = if (dark) androidx.compose.ui.graphics.Color(0xFFF2F5FA) else androidx.compose.ui.graphics.Color(0xFF111827), maxLines = 1)
                    androidx.compose.material3.Text("VPN", style = splashNameStyle, color = androidx.compose.ui.graphics.Color(0xFF0A84FF), maxLines = 1)
                }
            }
        }
    }
}
