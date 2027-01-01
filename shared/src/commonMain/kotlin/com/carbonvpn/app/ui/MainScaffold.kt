package com.carbonvpn.app.ui

import androidx.compose.ui.zIndex
import kotlinx.coroutines.launch

import androidx.compose.foundation.background
import com.carbonvpn.app.ui.platform.BackHandler
import com.carbonvpn.app.ui.home.HomeFabCluster
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.carbonvpn.app.data.config.ConfigRepository
import com.carbonvpn.app.domain.config.effectiveLocalProxyPort
import com.carbonvpn.app.shared.resources.Res
import com.carbonvpn.app.shared.resources.auto_group_all
import com.carbonvpn.app.shared.resources.auto_title_for
import com.carbonvpn.app.shared.resources.tour_done
import com.carbonvpn.app.shared.resources.tour_next
import com.carbonvpn.app.shared.resources.tour_skip
import com.carbonvpn.app.domain.model.AppLanguage
import com.carbonvpn.app.domain.model.AppSettings
import com.carbonvpn.app.ui.servers.ServersScreen
import com.carbonvpn.app.ui.theme.toPersonalization
import com.carbonvpn.app.ui.connection.ConnectionViewModel
import com.carbonvpn.app.ui.easteregg.SpaceScreen
import com.carbonvpn.app.ui.home.HomeScreen
import com.carbonvpn.app.ui.motion.transitionDecoration
import com.carbonvpn.app.ui.navigation.TopDestination
import com.carbonvpn.app.ui.settings.SettingsScreen
import com.carbonvpn.app.ui.update.NudgeHost
import com.carbonvpn.app.ui.vault.VaultImportHost
import com.carbonvpn.app.ui.vault.VaultScreen

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MainScaffold(
    settings: AppSettings,
    configRepository: ConfigRepository,
    onToggleConnection: () -> Unit,

    onActiveServerChanged: () -> Unit = {},
    onImportZsx: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onLanguage: (AppLanguage) -> Unit,

    aiBridge: com.carbonvpn.app.domain.ai.AiAppBridge? = null,
    appVersion: String = "",
) {
    val platform = com.carbonvpn.app.ui.platform.LocalPlatform.current
    // Vc61 migration: colour/glow cards deleted; fixed defaults.
    androidx.compose.runtime.LaunchedEffect(Unit) {
        val n = settings.noir
        if (n.accent != com.carbonvpn.app.domain.model.NoirAccent.Custom ||
            n.customAccent != 0xFF0A84FFL || !n.glow || n.glowStrength != 0f || !n.flagGlow ||
            n.motionSpeed != 1f || !n.blur || n.blurStrength != 1f || !n.dockLabels || !n.rowFlag || !n.rowSignal || !n.rowPing || !n.rowProtocol ||
            n.density != com.carbonvpn.app.domain.model.NoirDensity.Normal || n.haptics || n.dockAutoHide || n.statusPill
        ) {
            onUpdateSettings {
                it.copy(noir = it.noir.copy(
                    accent = com.carbonvpn.app.domain.model.NoirAccent.Custom,
                    customAccent = 0xFF0A84FFL, glow = true, glowStrength = 0f, flagGlow = true,
                    motionSpeed = 1f, blur = true, blurStrength = 1f, dockLabels = true, rowFlag = true, rowSignal = true, rowPing = true,
                    rowProtocol = true, density = com.carbonvpn.app.domain.model.NoirDensity.Normal,
                    haptics = false, dockAutoHide = false, statusPill = false,
                ))
            }
        }
    }
    androidx.compose.runtime.SideEffect {
        com.carbonvpn.app.core.VpnManager.disconnectRequest = {
            if (com.carbonvpn.app.core.VpnManager.status.value.state.isActive) onToggleConnection()
        }
        com.carbonvpn.app.core.VpnManager.connectRequest = {
            if (!com.carbonvpn.app.core.VpnManager.status.value.state.isActive) onToggleConnection()
        }
    }
    var current by rememberSaveable { mutableStateOf(TopDestination.Home) }

    var setupDone by rememberSaveable {
        mutableStateOf(settings.onboardingVersion >= com.carbonvpn.app.ui.onboarding.ONBOARDING_VERSION)
    }
    var tourStep by rememberSaveable { mutableStateOf(-1) }
    val tourSteps = com.carbonvpn.app.ui.onboarding.rememberTourSteps()
    // Roya/Vc44: while the tour introduces Settings, the dock hides; it returns after the tour.
    val hideDockForTour = tourStep in tourSteps.indices &&
        tourSteps[tourStep].destination == com.carbonvpn.app.ui.onboarding.TourDestination.Settings
    var replaySetup by rememberSaveable { mutableStateOf(false) }
    var spaceUnlocked by rememberSaveable { mutableStateOf(false) }

    var deepLinkOrigin by rememberSaveable { mutableStateOf<TopDestination?>(null) }

    var pendingSettingsPage by rememberSaveable {
        mutableStateOf(com.carbonvpn.app.ui.settings.SettingsPage.Root)
    }
    val roya = false
    val glass = false
    val noir = settings.appDesign.noirLayout
    val tabs = androidx.compose.runtime.remember(settings.navTabs, platform.supportsPerAppProxy) {
        val available = com.carbonvpn.app.domain.model.NavTab.entries
            .filter { it != com.carbonvpn.app.domain.model.NavTab.Apps || platform.supportsPerAppProxy }
            // Carbon has no Vault.
            .filter { it != com.carbonvpn.app.domain.model.NavTab.Vault }
            .toSet()
        com.carbonvpn.app.domain.model.NavTabs.parse(settings.navTabs, available).map { TopDestination.of(it) }
    }
    fun orderOf(destination: TopDestination): Int = tabs.indexOf(destination).takeIf { it >= 0 } ?: (tabs.size + destination.ordinal)
    val barStyle = if (roya) settings.roya.navStyle else settings.navBarStyle
    val dock = true // vc136 root fix: approved RoyaDock is the only dock; roya=false had disabled it and old Noir dock rendered instead
    var dockShown by rememberSaveable { mutableStateOf(true) }
    androidx.compose.runtime.LaunchedEffect(current) {
        dockShown = true
    }
    androidx.compose.runtime.LaunchedEffect(platform) {
        platform.droppedFiles.collect { if (it.isNotEmpty()) current = TopDestination.Servers }
    }
    // vc161 dock spec (Amir confirmed): fixed on Home and Subscription,
    // hidden on Settings, and on Servers it hides smoothly while the
    // server cards scroll down and returns scrolling up. Driven by the
    // real nested-scroll deltas of the servers grid, accumulated past a
    // small threshold so it never jitters on tiny movements.
    val dockScroll = androidx.compose.runtime.remember(current) {
        var travelled = 0f
        object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
            override fun onPostScroll(
                consumed: androidx.compose.ui.geometry.Offset,
                available: androidx.compose.ui.geometry.Offset,
                source: androidx.compose.ui.input.nestedscroll.NestedScrollSource,
            ): androidx.compose.ui.geometry.Offset {
                if (current == TopDestination.Servers) {
                    if ((travelled < 0f && consumed.y > 0f) || (travelled > 0f && consumed.y < 0f)) travelled = 0f
                    travelled += consumed.y
                    if (travelled < -48f) { dockShown = false; travelled = 0f }
                    else if (travelled > 48f || available.y > 24f) { dockShown = true; travelled = 0f }
                }
                return androidx.compose.ui.geometry.Offset.Zero
            }
        }
    }
    val noirAutoHide = settings.noir.dockAutoHide
    val noirScroll = androidx.compose.runtime.remember(noirAutoHide) {
        object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
            override fun onPostScroll(
                consumed: androidx.compose.ui.geometry.Offset,
                available: androidx.compose.ui.geometry.Offset,
                source: androidx.compose.ui.input.nestedscroll.NestedScrollSource,
            ): androidx.compose.ui.geometry.Offset {
                if (noirAutoHide) {
                    if (consumed.y < -4f) dockShown = false else if (consumed.y > 4f || available.y > 24f) dockShown = true
                }
                return androidx.compose.ui.geometry.Offset.Zero
            }
        }
    }
    val connectionVm: ConnectionViewModel = viewModel { ConnectionViewModel() }
    val reconnectScope = androidx.compose.runtime.rememberCoroutineScope()
    fun reconnect() {
        val state = com.carbonvpn.app.core.VpnManager.status.value.state
        reconnectScope.launch {
            if (state.isActive) {
                onToggleConnection()
                kotlinx.coroutines.delay(1200)
            }
            onToggleConnection()
        }
    }
    val homeVm: com.carbonvpn.app.ui.home.HomeViewModel = viewModel { com.carbonvpn.app.ui.home.HomeViewModel() }
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()

    val profiles by configRepository.profiles.collectAsStateWithLifecycle()
    val subscriptions by configRepository.subscriptions.collectAsStateWithLifecycle()
    val activeId by configRepository.activeId.collectAsStateWithLifecycle()

    val activeProfile = androidx.compose.runtime.remember(profiles, subscriptions, activeId) {
        activeId?.let { configRepository.profile(it) }
    }
    // After every successful connect, re-verify the flag from the exit trace
    // inside this server's tunnel (Amir 2026-12-29); never a guessed flag.
    val flagStatus by com.carbonvpn.app.core.VpnManager.status.collectAsStateWithLifecycle()
    androidx.compose.runtime.LaunchedEffect(flagStatus.state, activeProfile?.id) {
        val p = activeProfile ?: return@LaunchedEffect
        if (flagStatus.state == com.carbonvpn.app.domain.model.ConnectionState.Connected &&
            flagStatus.serverName == p.name && settings.detectServerLocation
        ) {
            kotlinx.coroutines.delay(1500)
            val cc = com.carbonvpn.app.data.net.PingService.exitCountry(p)
            if (cc != null) configRepository.setPing(p.id, p.lastPingMs, cc)
        }
    }
    val autoSession by com.carbonvpn.app.core.AutoSelect.session.collectAsStateWithLifecycle()
    val exitGeneration = autoSession?.takeIf { it.profileId == activeProfile?.id }?.exitGeneration ?: 0

    val lockedNote = activeProfile?.takeIf { it.isLocked }?.note

    val mtuHint = androidx.compose.runtime.remember(activeProfile) {
        val parsed = activeProfile?.linkServer
        val host = parsed?.address?.takeIf { it.isNotBlank() } ?: activeProfile?.address.orEmpty()
        com.carbonvpn.app.data.net.MtuServerHint(
            host = host,
            overhead = parsed
                ?.let { com.carbonvpn.app.data.net.MtuOverheads.ofServer(it) }
                ?: com.carbonvpn.app.data.net.MtuOverheads.worstCase(),
        )
    }

    VaultImportHost(
        repository = configRepository,
        onImported = { current = TopDestination.Vault },
    )

    com.carbonvpn.app.ui.servers.DeepLinkImportHost(
        repository = configRepository,
        onImported = { current = TopDestination.Servers },
    )

    NudgeHost(settings = settings, onUpdateSettings = onUpdateSettings)

    // An open Add Server page owns back (option -> Add -> Servers);
    // the tab handler must never jump straight Home over it.
    BackHandler(enabled = current != TopDestination.Home &&
        !com.carbonvpn.app.ui.servers.AddPageUi.open) { current = TopDestination.Home }


    BackHandler(enabled = tourStep >= 0) {
        // Roya/Vc44: tour cannot be skipped, back included.
    }

    if (spaceUnlocked) {
        SpaceScreen(onExit = { spaceUnlocked = false })
        return
    }

    if (!setupDone) {
        com.carbonvpn.app.ui.onboarding.OnboardingLook {
            com.carbonvpn.app.ui.onboarding.OnboardingFlow(
            settings = settings,
            onUpdate = onUpdateSettings,
            onLanguage = onLanguage,
            replay = replaySetup || settings.onboardingVersion > 0,
            onWish = { wish ->
                val builtIns = com.carbonvpn.app.domain.config.CarbonBuiltIns
                when (wish) {
                    com.carbonvpn.app.ui.onboarding.Wish.Abroad -> configRepository.setActive(builtIns.freeAbroad())
                    com.carbonvpn.app.ui.onboarding.Wish.Bypass -> configRepository.setActive(builtIns.ID_PREFIX + "masque-h2")
                    com.carbonvpn.app.ui.onboarding.Wish.Mozilla -> {
                        pendingSettingsPage = com.carbonvpn.app.ui.settings.SettingsPage.Global
                        current = TopDestination.Settings
                    }
                }
            },
            onStartTour = {
                onUpdateSettings {
                    it.copy(onboardingVersion = com.carbonvpn.app.ui.onboarding.ONBOARDING_VERSION)
                }
                setupDone = true
                replaySetup = false
                current = TopDestination.Home
                pendingSettingsPage = com.carbonvpn.app.ui.settings.SettingsPage.Root
                tourStep = 0
            },
            onFinish = {
                onUpdateSettings {
                    it.copy(onboardingVersion = com.carbonvpn.app.ui.onboarding.ONBOARDING_VERSION)
                }
                setupDone = true
                replaySetup = false
            },
        )
        }
        return
    }

    val serverTargets = androidx.compose.runtime.remember(profiles) {
        profiles.filter { it.standardLink != null }.map { it.id to it.name }
    }
    val groupTargets = listOf(
        com.carbonvpn.app.domain.config.AutoSelectIds.ALL to
            stringResource(Res.string.auto_title_for, stringResource(Res.string.auto_group_all)),
    ) + subscriptions.map { sub ->
        com.carbonvpn.app.domain.config.AutoSelectIds.of(sub.id) to stringResource(Res.string.auto_title_for, sub.name)
    }

    val noirBackdrop = if (noir && settings.noir.blur && com.kyant.backdrop.isRenderEffectSupported()) {
        com.kyant.backdrop.backdrops.rememberLayerBackdrop()
    } else {
        null
    }
    val baseDensity = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(baseDensity.density, baseDensity.fontScale * settings.uiFontScale.scale),
    ) {
    Box(Modifier.fillMaxSize()) {

    Scaffold(
        containerColor = if (glass) androidx.compose.ui.graphics.Color.Transparent else MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
        bottomBar = {
            // vc136: no CarbonNavBar duplicate; RoyaDock below is the only dock.
        },
    ) { scaffoldPadding ->
      val layoutDirection = androidx.compose.ui.platform.LocalLayoutDirection.current
      val innerPadding = if (dock || glass || noir) {
          PaddingValues(
              start = scaffoldPadding.calculateStartPadding(layoutDirection),
              top = scaffoldPadding.calculateTopPadding(),
              end = scaffoldPadding.calculateEndPadding(layoutDirection),
              bottom = scaffoldPadding.calculateBottomPadding() +
                  WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
                  if (current == TopDestination.Settings) 8.dp
                  else com.carbonvpn.app.ui.roya.RoyaDockHeight + com.carbonvpn.app.ui.roya.RoyaDockMargin + 8.dp,
          )
      } else {
          scaffoldPadding
      }
      androidx.compose.foundation.layout.Box(
          Modifier
              .fillMaxSize()
              .then(
                  when {
                      dock -> Modifier.nestedScroll(dockScroll)
                      noir -> Modifier
                          .nestedScroll(noirScroll)
                          .then(if (noirBackdrop != null) Modifier.layerBackdrop(noirBackdrop) else Modifier)
                      else -> Modifier
                  },
              ),
      ) {
      run {
        val sign = com.carbonvpn.app.ui.motion.layoutSign()
        var prevDest by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(current) }
        val pageForward = orderOf(current) >= orderOf(prevDest)
        androidx.compose.runtime.LaunchedEffect(current) { prevDest = current }
        AnimatedContent(
            targetState = current,
            transitionSpec = {
                com.carbonvpn.app.ui.motion.screenTransition(
                    style = settings.screenTransition,
                    forward = orderOf(targetState) >= orderOf(initialState),
                    direction = sign,
                    reduceMotion = settings.reduceMotion,
                ).using(SizeTransform(clip = true))
            },
            label = "top-destination",
            modifier = Modifier.fillMaxSize(),
        ) { dest ->

            val decoration = transitionDecoration(
                style = settings.screenTransition,
                forward = pageForward,
                direction = sign,
                reduceMotion = settings.reduceMotion,
            )
            // vc63-page-ghost-v2: same opaque full-size entering page.
            Box(
                decoration
                    .then(Modifier.zIndex(if (dest == current) 1f else 0f))
                    .then(Modifier.fillMaxSize())
                    .then(Modifier.background(if (noir) com.carbonvpn.app.ui.noir.Noir.colors.ground else androidx.compose.material3.MaterialTheme.colorScheme.background)),
            ) {
            when (dest) {
                TopDestination.Home -> {
                  // Carbon's own servers read here as they do in the list.
                  val fa = androidx.compose.ui.text.intl.Locale.current.language == "fa"
                  val shownName = { p: com.carbonvpn.app.domain.config.VpnProfile -> com.carbonvpn.app.domain.config.CarbonBuiltIns.displayName(p, fa) }
                  val shownLabel = { p: com.carbonvpn.app.domain.config.VpnProfile -> com.carbonvpn.app.domain.config.CarbonBuiltIns.displayLabel(p, fa).removeSuffix(" · sing-box") }
                  val homeName = activeProfile?.let { p ->
                      if (p.isAutoSelect) {
                          stringResource(
                              Res.string.auto_title_for,
                              com.carbonvpn.app.ui.servers.autoSelectGroupLabel(p),
                          )
                      } else shownName(p)
                  }
                  val homeDetail = activeProfile?.takeIf { it.isAutoSelect }?.let { p ->
                      autoSession?.takeIf { it.profileId == p.id }?.let { session ->
                          com.carbonvpn.app.ui.servers.autoSelectLiveLine(session) { id ->
                              profiles.firstOrNull { it.id == id }?.let(shownName)
                          }
                      }
                  }
                  HomeScreen(
                    connectionVm = connectionVm,
                    homeVm = homeVm,
                    activeConfigName = homeName,
                    exitGeneration = exitGeneration,
                    activeConfigDetail = homeDetail,
                    lockedNote = lockedNote,
                    localProxyAddress = if (settings.runMode == com.carbonvpn.app.domain.model.RunMode.ProxyOnly) {
                        "127.0.0.1:${com.carbonvpn.app.core.VpnManager.activeSocksPort ?: settings.effectiveLocalProxyPort}"
                    } else null,
                    activeLocked = activeProfile?.isLocked == true,
                    reduceMotion = settings.reduceMotion,

                    showConnectionInfo = activeProfile?.isDnsTunnel != true,
                    ipApiUrl = settings.ipApiUrl,
                    delayTestUrl = settings.delayTestUrl,

                    personalization = settings.toPersonalization(),
                    connectStyle = settings.connectButtonStyle,
                    design = settings.appDesign,
                    originCode = settings.verifiedOriginCode,
                    showLocation = settings.detectServerLocation,
                    contentPadding = innerPadding,
                    onToggleConnection = onToggleConnection,

                    onBrowseConfigs = {
                        current = if (activeProfile?.isLocked == true) TopDestination.Vault
                        else TopDestination.Servers
                    },
                    onRefreshSubscription = { id ->
                        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                            configRepository.updateSubscription(id)
                        }
                    },
                    onSecretUnlocked = { spaceUnlocked = true },
                    royaActive = activeProfile?.let { p ->
                        com.carbonvpn.app.ui.roya.RoyaActiveServer(
                            name = homeName ?: shownName(p),
                            detail = homeDetail ?: shownLabel(p),
                            country = if (settings.detectServerLocation) com.carbonvpn.app.domain.config.ProfileCountry.of(p) else null,
                            engine = autoSession
                                ?.takeIf { p.isAutoSelect && it.profileId == p.id }
                                ?.selectedProfileId
                                ?.let { id -> profiles.firstOrNull { it.id == id } }
                                ?.engineLabel
                                // Carbon: its own servers say just "Lantern", not "Lantern · Carbon".
                                ?: if (p.isCarbon) "" else p.engineLabel,
                            locked = p.isLocked,
                            subscription = p.subscriptionId.ifBlank { p.autoSelectSettings()?.subscriptionId.orEmpty() }
                                .takeIf { it.isNotBlank() }
                                ?.let { id -> subscriptions.firstOrNull { it.id == id } },
                        )
                    },
                    royaPicks = androidx.compose.runtime.remember(profiles, activeId, settings.detectServerLocation, fa, flagStatus.state) {
                        // Vc58 Quick Connect: top 3 by real ping +
                        // recent success (7 days first), repeated
                        // failures (streak 3+) auto-excluded. The
                        // currently connected server is first with
                        // its label, never duplicated.
                        val now = com.carbonvpn.app.platform.currentTimeMillis()
                        val connectedNow = flagStatus.state == com.carbonvpn.app.domain.model.ConnectionState.Connected
                        val healthy = profiles
                            .filter { !it.isLocked && (it.lastPingMs ?: 0) > 0 && it.failStreak < 3 }
                            .sortedWith(
                                compareByDescending<com.carbonvpn.app.domain.config.VpnProfile> {
                                    it.lastSuccessAt > 0 && now - it.lastSuccessAt < 7L * 24 * 3600 * 1000
                                }.thenBy { it.lastPingMs ?: Int.MAX_VALUE },
                            )
                        val current = if (connectedNow) profiles.firstOrNull { it.id == activeId && !it.isLocked } else null
                        val ordered = (listOfNotNull(current) + healthy.filter { it.id != current?.id })
                            .distinctBy { it.id }
                            .take(3)
                        ordered.map {
                            com.carbonvpn.app.ui.roya.RoyaServerPick(
                                id = it.id,
                                name = shownName(it),
                                detail = shownLabel(it),
                                country = if (settings.detectServerLocation) com.carbonvpn.app.domain.config.ProfileCountry.of(it) else null,
                                pingMs = it.lastPingMs,
                                connected = connectedNow && it.id == activeId,
                            )
                        }
                    },
                    onPickServer = { id ->
                        // One tap connects: idle -> connect now;
                        // connected to another -> switch; already
                        // connected to this one -> no-op.
                        val st = flagStatus.state
                        if (!(st == com.carbonvpn.app.domain.model.ConnectionState.Connected && id == activeId)) {
                            configRepository.setActive(id)
                            if (st.isActive) onActiveServerChanged() else if (!st.isTransitioning) onToggleConnection()
                        }
                    },
                    onOpenSpeedTest = {
                        if (TopDestination.SpeedTest in tabs) {
                            current = TopDestination.SpeedTest
                        } else {
                            deepLinkOrigin = current
                            pendingSettingsPage = com.carbonvpn.app.ui.settings.SettingsPage.SpeedTest
                            current = TopDestination.Settings
                        }
                    },
                    onOpenMap = {
                        if (TopDestination.Map in tabs) {
                            current = TopDestination.Map
                        } else {
                            deepLinkOrigin = current
                            pendingSettingsPage = com.carbonvpn.app.ui.settings.SettingsPage.Map
                            current = TopDestination.Settings
                        }
                    },
                  )
                }
                TopDestination.Servers -> ServersScreen(
                    repository = configRepository,
                    contentPadding = innerPadding,
                    twoColumns = settings.doubleColumnDisplay,
                    showAllGroup = settings.groupAllDisplay,
                    confirmRemove = settings.confirmRemove,
                    realPingConcurrency = settings.realPingConcurrency,
                    delayTestUrl = settings.delayTestUrl,
                    autoTestAfterUpdate = settings.autoTestAfterUpdate,
                    autoRemoveInvalidAfterTest = settings.autoRemoveInvalidAfterTest,
                    autoSortAfterTest = settings.autoSortAfterTest,
                    personalization = settings.toPersonalization(),
                    reduceMotion = settings.reduceMotion,
                    screenTransition = settings.screenTransition,
                    onServerActivated = {
                        if (settings.homeAfterSelect) current = TopDestination.Home

                        onActiveServerChanged()
                    },
                    addPrefs = settings.noir,
                    onAddPrefsChange = { p -> onUpdateSettings { it.copy(noir = p) } },
                    detectServerLocation = settings.detectServerLocation,
                    onDetectServerLocation = { v -> onUpdateSettings { it.copy(detectServerLocation = v) } },
                )
                TopDestination.Vault -> VaultScreen(
                    repository = configRepository,
                    contentPadding = innerPadding,
                    onImportRequested = onImportZsx,
                    onActiveChanged = onActiveServerChanged,
                )
                TopDestination.Subscriptions -> com.carbonvpn.app.ui.navigation.SubscriptionsTabPage(
                    configRepository, innerPadding,
                    delayTestUrl = settings.delayTestUrl,
                    detectServerLocation = settings.detectServerLocation,
                )
                TopDestination.Logs -> com.carbonvpn.app.ui.navigation.LogsTabPage(innerPadding)
                TopDestination.SpeedTest -> com.carbonvpn.app.ui.components.ProvidePageBack(null) {
                    com.carbonvpn.app.ui.speedtest.SpeedTestScreen(
                        contentPadding = innerPadding,
                        unsupported = activeProfile?.isDnsBasedTunnel == true,
                    )
                }
                TopDestination.Map -> com.carbonvpn.app.ui.components.ProvidePageBack(null) {
                    com.carbonvpn.app.ui.map.MapScreen(
                        contentPadding = innerPadding,
                        reduceMotion = settings.reduceMotion,
                        ipApiUrl = settings.ipApiUrl,
                        personalization = settings.toPersonalization(),
                        savedOriginCode = settings.verifiedOriginCode,
                        savedOriginLabel = settings.verifiedOriginLabel,
                        onRealLocation = { code, label ->
                            if (code != settings.verifiedOriginCode || label != settings.verifiedOriginLabel) {
                                onUpdateSettings { it.copy(verifiedOriginCode = code, verifiedOriginLabel = label) }
                            }
                        },
                    )
                }
                TopDestination.Routing -> com.carbonvpn.app.ui.components.ProvidePageBack(null) {
                    com.carbonvpn.app.ui.settings.RoutingScreen(
                        settings,
                        innerPadding,
                        onUpdateSettings,
                        Modifier,
                        serverTargets,
                        groupTargets,
                    )
                }
                TopDestination.Apps -> com.carbonvpn.app.ui.components.ProvidePageBack(null) {
                    com.carbonvpn.app.ui.settings.PerAppProxyScreen(settings, innerPadding, onUpdateSettings, Modifier, onReconnect = { reconnect() })
                }
                TopDestination.Settings -> SettingsScreen(
                    settings = settings,
                    configRepository = configRepository,
                    contentPadding = innerPadding,
                    onUpdate = onUpdateSettings,
                    onLanguage = onLanguage,
                    onReconnect = { reconnect() },
                    initialPage = pendingSettingsPage,
                    onDeepLinkBack = deepLinkOrigin?.let { origin ->
                        {
                            current = origin
                            deepLinkOrigin = null
                        }
                    },
                    onInitialPageConsumed = {
                        pendingSettingsPage = com.carbonvpn.app.ui.settings.SettingsPage.Root
                    },
                    // A bar hidden by scrolling one page would stay away on a page too short to scroll.
                    onPageShown = { dockShown = true },

                    serverTargets = serverTargets,
                    autoCountries = androidx.compose.runtime.remember(profiles) {
                        profiles.mapNotNull { com.carbonvpn.app.domain.config.ProfileCountry.of(it) }.distinct()
                    },
                    groupTargets = groupTargets,
                    dnsTunnelActive = activeProfile?.isDnsBasedTunnel == true,

                    onReplayTour = {
                        current = TopDestination.Home
                        tourStep = 0
                    },
                    onReplaySetup = {
                        replaySetup = true
                        setupDone = false
                    },
                    onOpenVault = null,

                    mtuHint = mtuHint,
                    ai = aiBridge?.let { bridge ->
                        com.carbonvpn.app.ui.settings.AiSection(
                            settings = settings.ai,
                            onUpdate = { next -> onUpdateSettings { it.copy(ai = next) } },
                            bridge = bridge,
                            onOpenUrl = { url -> platform.openUri(url) },

                            languageName = languageEnglishName(settings.language),
                            languageNative = languageNativeName(settings.language),
                            platform = "Android",
                            appVersion = appVersion,
                        )
                    },
                )
            }
            }
        }

        com.carbonvpn.app.ui.carbon.CarbonMethodUi.openPage = {
            deepLinkOrigin = current
            pendingSettingsPage = com.carbonvpn.app.ui.settings.SettingsPage.Method
            current = TopDestination.Settings
        }
        com.carbonvpn.app.ui.carbon.CarbonMethodUi.onUse = { id ->
            configRepository.setActive(id)
            deepLinkOrigin = null
            current = TopDestination.Home
            onActiveServerChanged()
        }
        com.carbonvpn.app.ui.carbon.CarbonMethodUi.onActiveChanged = onActiveServerChanged
        com.carbonvpn.app.ui.carbon.CarbonGlobal.useFree = {
            configRepository.setActive(com.carbonvpn.app.domain.config.CarbonBuiltIns.freeAbroad())
            deepLinkOrigin = null
            current = TopDestination.Home
            onActiveServerChanged()
        }
        com.carbonvpn.app.ui.carbon.CarbonGlobal.useAuto = {
            configRepository.setActive(com.carbonvpn.app.domain.config.CarbonBuiltIns.ID_PREFIX + "foxy")
            deepLinkOrigin = null
            current = TopDestination.Home
            onActiveServerChanged()
        }
        com.carbonvpn.app.ui.carbon.CarbonGlobal.openPage = {
            deepLinkOrigin = current
            pendingSettingsPage = com.carbonvpn.app.ui.settings.SettingsPage.Global
            current = TopDestination.Settings
        }
        val vpnStatus by com.carbonvpn.app.core.VpnManager.status.collectAsStateWithLifecycle()
        val detailsOpen by homeVm.expanded.collectAsStateWithLifecycle()
        HomeFabCluster(
            // Carbon: no floating Map / Speed test circles on Home.
            visible = false && current == TopDestination.Home && !roya && !glass && !noir &&
                !(detailsOpen && settings.appDesign == com.carbonvpn.app.domain.model.AppDesign.Noir),
            showSpeedTest = vpnStatus.state == com.carbonvpn.app.domain.model.ConnectionState.Connected &&
                activeProfile?.isDnsBasedTunnel != true,
            reduceMotion = settings.reduceMotion,
            atEnd = settings.speedFabAtEnd,
            yFraction = settings.speedFabY,
            onMove = { end, y -> onUpdateSettings { it.copy(speedFabAtEnd = end, speedFabY = y) } },
            onOpenMap = {
                deepLinkOrigin = current
                pendingSettingsPage = com.carbonvpn.app.ui.settings.SettingsPage.Map
                current = TopDestination.Settings
            },
            onOpenSpeedTest = {
                deepLinkOrigin = current
                pendingSettingsPage = com.carbonvpn.app.ui.settings.SettingsPage.SpeedTest
                current = TopDestination.Settings
            },
            modifier = Modifier.padding(innerPadding),
        )
      }
      }
    }

    // vc161: frosted status bar restored. Content keeps its full-page
    // scroll and slides under this band; the band samples the already
    // recorded noirBackdrop layer with a real blur plus a theme-ground
    // tint (readable in light and dark), then fades out below the safe
    // top inset. No backdrop (other design / unsupported renderer)
    // falls back to a matte theme tint. It never consumes touches, and
    // the dock/tour still draw above it.
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    if (statusTop > 0.dp) {
        val ground = if (noir) com.carbonvpn.app.ui.noir.Noir.colors.ground
            else MaterialTheme.colorScheme.background
        val blurPx = with(LocalDensity.current) { 18.dp.toPx() }
        androidx.compose.foundation.layout.Column(
            Modifier.align(Alignment.TopCenter).fillMaxWidth(),
        ) {
            Box(
                Modifier.fillMaxWidth().height(statusTop).then(
                    if (noirBackdrop != null) {
                        Modifier.drawBackdrop(
                            backdrop = noirBackdrop,
                            shape = { androidx.compose.ui.graphics.RectangleShape },
                            effects = { blur(blurPx) },
                            onDrawSurface = { drawRect(ground.copy(alpha = 1f)) },
                        )
                    } else {
                        Modifier.background(ground.copy(alpha = 1f))
                    },
                ),
            )
            Box(
                Modifier.fillMaxWidth().height(14.dp).background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        listOf(ground.copy(alpha = 0.45f), androidx.compose.ui.graphics.Color.Transparent),
                    ),
                ),
            )
        }
    }

    if (dock) {
        com.carbonvpn.app.ui.roya.RoyaDock(
            tabs = tabs,
            current = current,
            onSelect = { current = it },
            visible = current != TopDestination.Settings &&
                (current != TopDestination.Servers || dockShown) &&
                !com.carbonvpn.app.ui.servers.AddPageUi.open && !com.carbonvpn.app.ui.settings.PerAppUi.open && !hideDockForTour,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }



    // vc136: NoirDockChrome duplicate render path deleted; only RoyaDock above.

    if (tourStep in tourSteps.indices) {
        val step = tourSteps[tourStep]

        val finish = {
            tourStep = -1
            current = TopDestination.Home
        }
        val advance = { if (tourStep >= tourSteps.lastIndex) finish() else tourStep += 1 }
        androidx.compose.runtime.LaunchedEffect(tourStep) {
            dockShown = true
            current = when (step.destination) {
                com.carbonvpn.app.ui.onboarding.TourDestination.Home -> TopDestination.Home
                com.carbonvpn.app.ui.onboarding.TourDestination.Servers -> TopDestination.Servers
                com.carbonvpn.app.ui.onboarding.TourDestination.Settings -> TopDestination.Settings
            }
        }
        com.carbonvpn.app.ui.onboarding.TourOverlay(
            step = step,
            index = tourStep,
            total = tourSteps.size,
            nextLabel = if (tourStep == tourSteps.lastIndex) {
                stringResource(Res.string.tour_done)
            } else {
                stringResource(Res.string.tour_next)
            },
            skipLabel = stringResource(Res.string.tour_skip),
            onNext = advance,
            onSkip = finish,

            onTargetMissing = advance,
        )
    }
    }
    }
}

private fun languageEnglishName(language: AppLanguage): String = when (language) {
    AppLanguage.Persian -> "Persian"
    AppLanguage.English -> "English"

    AppLanguage.System -> "the language the user writes in"
}

private fun languageNativeName(language: AppLanguage): String = when (language) {
    AppLanguage.Persian -> "فارسی"
    AppLanguage.English -> "English"
    AppLanguage.System -> ""
}


