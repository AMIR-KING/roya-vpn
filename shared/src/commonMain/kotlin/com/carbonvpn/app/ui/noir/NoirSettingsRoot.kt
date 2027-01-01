package com.carbonvpn.app.ui.noir

import com.carbonvpn.app.ui.components.seated

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carbonvpn.app.data.update.Distribution
import com.carbonvpn.app.domain.model.AppSettings
import com.carbonvpn.app.domain.model.RoutingMode
import com.carbonvpn.app.domain.model.RunMode
import com.carbonvpn.app.platform.AppInfo
import com.carbonvpn.app.shared.resources.Res
import com.carbonvpn.app.shared.resources.*
import com.carbonvpn.app.ui.glass.GlassZMark
import com.carbonvpn.app.ui.onboarding.TourTargets
import com.carbonvpn.app.ui.onboarding.tourTargetInPage
import com.carbonvpn.app.ui.platform.LocalPlatform
import com.carbonvpn.app.ui.platform.appVerticalScroll
import com.carbonvpn.app.ui.settings.SettingsArt
import com.carbonvpn.app.ui.settings.SettingsArts
import com.carbonvpn.app.ui.settings.SettingsPage
import com.carbonvpn.app.ui.settings.navTabsSummary
import com.carbonvpn.app.ui.update.ManualUpdateCheckHost
import org.jetbrains.compose.resources.stringResource

private class NoirSettingsEntry(
    val title: String,
    val value: String?,
    val art: SettingsArt,
    val words: List<String>,
    val key: String = art.key,
    val busy: Boolean = false,
    val dangerous: Boolean = false,
    val dimReason: String? = null,
    val onClick: () -> Unit,
)

private class NoirSettingsSection(
    val title: String,
    val tour: String,
    val entries: List<NoirSettingsEntry>,
)

@Composable
internal fun NoirSettingsRoot(
    settings: AppSettings,
    contentPadding: PaddingValues,
    modifier: Modifier,
    onOpen: (SettingsPage) -> Unit,
    onAbout: () -> Unit,
    onCustomize: () -> Unit,
    onReplayTour: (() -> Unit)?,
    onReplaySetup: (() -> Unit)?,
    onOpenVault: (() -> Unit)?,
    hasAi: Boolean,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit = {},
) {
    val c = Noir.colors
    val platform = LocalPlatform.current
    val fa = androidx.compose.ui.text.intl.Locale.current.language == "fa"
    // The dressed designs have one choice, their colour.
    val pixel = false || com.carbonvpn.app.ui.theme.LocalAppDesign.current.skin
    val pixelColor = if (pixel) (if (fa) "انتخاب رنگ" else "Choose a colour") else null
    var checkTrigger by remember { mutableIntStateOf(0) }
    var checking by remember { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    val fromPlay = platform.distribution == Distribution.PlayStore
    val on = stringResource(Res.string.noir_settings_on)
    val off = stringResource(Res.string.noir_settings_off)
    val modeName = stringResource(
        when (settings.runMode) {
            RunMode.Vpn -> Res.string.roya_live_mode_vpn
            RunMode.ProxyOnly -> Res.string.roya_live_mode_proxy
            RunMode.SystemProxy -> Res.string.roya_live_mode_system
        },
    )
    val routingName = stringResource(
        when (settings.routingMode) {
            RoutingMode.Global -> Res.string.routing_mode_global
            RoutingMode.BypassLan -> Res.string.routing_mode_bypass_lan
            RoutingMode.BypassIran -> Res.string.routing_mode_bypass_mainland
            RoutingMode.BypassLanAndIran -> Res.string.routing_mode_bypass_lan_mainland
        },
    )
    val perAppValue = if (settings.perAppProxyEnabled) {
        stringResource(Res.string.per_app_selected, settings.perAppPackages.size)
    } else {
        stringResource(Res.string.per_app_mode_off)
    }
    val sections = listOf(
        NoirSettingsSection(
            title = stringResource(Res.string.settings_group_personal),
            tour = TourTargets.SETTINGS_LOOK,
            entries = buildList {
                add(
                    NoirSettingsEntry(
                        stringResource(Res.string.title_ui_settings),
                        if (fa) "تم و زبان" else "Theme & language",
                        SettingsArts.Ui,
                        listOf(stringResource(Res.string.summary_ui_settings), stringResource(Res.string.title_pref_live_notif), stringResource(Res.string.settings_group_notification), stringResource(Res.string.home_design_title)),
                    ) { onOpen(SettingsPage.Ui) },
                )
                add(
                    NoirSettingsEntry(
                        stringResource(Res.string.nav_style_title),
                        navTabsSummary(settings),
                        SettingsArts.Mode,
                        listOf(navTabsSummary(settings)),
                        key = "dock",
                    ) { onOpen(SettingsPage.NavBar) },
                )
                add(
                    NoirSettingsEntry(
                        stringResource(Res.string.title_mode_settings),
                        modeName,
                        SettingsArts.Mode,
                        listOf(stringResource(Res.string.summary_mode_settings)),
                    ) { onOpen(SettingsPage.Mode) },
                )
                add(
                    NoirSettingsEntry(
                        stringResource(Res.string.monitor_title),
                        if (settings.reduceMotion) off else on,
                        SettingsArts.Monitor,
                        listOf(stringResource(Res.string.monitor_subtitle)),
                    ) { onOpen(SettingsPage.Monitor) },
                )
                if (hasAi) {
                    add(
                        NoirSettingsEntry(
                            stringResource(Res.string.ai_title),
                            null,
                            SettingsArts.Ai,
                            listOf(stringResource(Res.string.ai_subtitle), "AI ChatGPT OpenAI Gemini Claude DeepSeek"),
                        ) { onOpen(SettingsPage.Ai) },
                    )
                }
                if (onReplayTour != null) {
                    add(
                        NoirSettingsEntry(
                            stringResource(Res.string.tour_replay_title),
                            null,
                            SettingsArts.Tour,
                            listOf(stringResource(Res.string.tour_replay_subtitle)),
                        ) { onReplayTour() },
                    )
                }
                if (onReplaySetup != null) {
                    add(
                        NoirSettingsEntry(
                            stringResource(Res.string.onb_replay_title),
                            null,
                            SettingsArts.Setup,
                            listOf(stringResource(Res.string.onb_replay_sub)),
                        ) { onReplaySetup() },
                    )
                }
            },
        ),
        NoirSettingsSection(
            title = stringResource(Res.string.routing_title),
            tour = TourTargets.SETTINGS_ROUTING,
            entries = listOf(
                NoirSettingsEntry(
                    stringResource(Res.string.routing_title),
                    routingName,
                    SettingsArts.Routing,
                    listOf(stringResource(Res.string.routing_subtitle)),
                ) { onOpen(SettingsPage.Routing) },
                NoirSettingsEntry(
                    stringResource(Res.string.per_app_title),
                    perAppValue,
                    SettingsArts.PerApp,
                    emptyList(),
                ) { onOpen(SettingsPage.PerApp) },
                NoirSettingsEntry(
                    stringResource(Res.string.assets_title),
                    if (fa) "قوانین و داده" else "Rules & data",
                    SettingsArts.Assets,
                    listOf(stringResource(Res.string.assets_subtitle)),
                ) { onOpen(SettingsPage.Assets) },
            ),
        ),
        NoirSettingsSection(
            title = stringResource(Res.string.title_tunnels_settings),
            tour = TourTargets.SETTINGS_TUNNELS,
            entries = listOf(
                NoirSettingsEntry(
                    stringResource(Res.string.title_dns_protocols),
                    settings.vpnDns,
                    SettingsArts.Dns,
                    listOf(stringResource(Res.string.summary_dns_protocols), "DNS"),
                ) { onOpen(SettingsPage.DnsProtocols) },
                // Carbon: no Tor (ZedSecure's; its cores are not shipped).
                NoirSettingsEntry(
                    stringResource(Res.string.title_ssh_settings),
                    if (fa) "تونل SSH" else "SSH tunnel",
                    SettingsArts.Ssh,
                    listOf(stringResource(Res.string.summary_ssh_settings)),
                ) { onOpen(SettingsPage.Ssh) },
            ),
        ),
        NoirSettingsSection(
            title = stringResource(Res.string.title_core_settings),
            tour = TourTargets.SETTINGS_CORE,
            entries = listOf(
                NoirSettingsEntry(
                    stringResource(Res.string.title_vpn_settings),
                    "MTU ${settings.vpnMtu}",
                    SettingsArts.Vpn,
                    listOf(stringResource(Res.string.summary_vpn_settings), "MTU", "IPv6", "TUN", "DNS", "بایپس", "آدرس رابط"),
                    dangerous = true,
                    dimReason = if (settings.runMode == RunMode.ProxyOnly) (if (fa) "در حالت پروکسی کاربرد ندارد" else "Not used in proxy mode") else null,
                ) { onOpen(SettingsPage.Vpn) },
                NoirSettingsEntry(
                    stringResource(Res.string.title_core_settings),
                    settings.logLevel.name,
                    SettingsArts.Core,
                    listOf(stringResource(Res.string.summary_core_settings), "log", "لاگ", "sniffing", "پورت"),
                    dangerous = true,
                ) { onOpen(SettingsPage.Core) },
                NoirSettingsEntry(
                    stringResource(Res.string.title_mux_settings),
                    if (settings.muxEnabled) on else off,
                    SettingsArts.Mux,
                    listOf(stringResource(Res.string.summary_mux_settings), "mux", "xudp", "همزمانی"),
                    dangerous = true,
                ) { onOpen(SettingsPage.Mux) },
                NoirSettingsEntry(
                    stringResource(Res.string.title_fragment_settings),
                    if (settings.fragmentEnabled) on else off,
                    SettingsArts.Fragment,
                    listOf(stringResource(Res.string.summary_fragment_settings), "fragment", "فرگمنت", "tlshello"),
                    dangerous = true,
                ) { onOpen(SettingsPage.Fragment) },
                NoirSettingsEntry(
                    stringResource(Res.string.title_singbox_settings),
                    if (settings.singBoxMuxEnabled) on else off,
                    SettingsArts.SingBox,
                    listOf(stringResource(Res.string.summary_singbox_settings), "sing-box", "utls", "fingerprint", "brutal"),
                    dangerous = true,
                ) { onOpen(SettingsPage.SingBox) },
                NoirSettingsEntry(
                    com.carbonvpn.app.ui.carbon.CarbonGlobalText.current().title,
                    "Mozilla",
                    SettingsArts.Global,
                    listOf(com.carbonvpn.app.ui.carbon.CarbonGlobalText.current().summary, "Mozilla", "Firefox", "Cloudflare", "Worker"),
                ) { onOpen(SettingsPage.Global) },
                NoirSettingsEntry(
                    stringResource(Res.string.title_observatory_settings),
                    if (fa) "پینگ خودکار" else "Auto ping",
                    SettingsArts.Observatory,
                    listOf(stringResource(Res.string.summary_observatory_settings)),
                ) { onOpen(SettingsPage.Observatory) },
                NoirSettingsEntry(
                    stringResource(Res.string.title_advanced),
                    if (fa) "پیشرفته" else "Advanced",
                    SettingsArts.Advanced,
                    listOf(stringResource(Res.string.summary_advanced), "advanced", "پیشرفته", "json", "کانفیگ"),
                    dangerous = true,
                ) { onOpen(SettingsPage.Advanced) },
            ),
        ),
        NoirSettingsSection(
            title = stringResource(Res.string.settings_group_tools),
            tour = TourTargets.SETTINGS_TOOLS,
            entries = buildList {
                add(
                    NoirSettingsEntry(
                        stringResource(Res.string.title_speedtest),
                        null,
                        SettingsArts.SpeedTest,
                        listOf(stringResource(Res.string.summary_speedtest)),
                    ) { onOpen(SettingsPage.SpeedTest) },
                )
                add(
                    NoirSettingsEntry(
                        stringResource(Res.string.map_title),
                        null,
                        SettingsArts.Map,
                        listOf(stringResource(Res.string.map_settings_sub)),
                    ) { onOpen(SettingsPage.Map) },
                )
                add(
                    NoirSettingsEntry(
                        com.carbonvpn.app.ui.carbon.CarbonShareText.current().title,
                        if (settings.hotspotSharing) on else off,
                        SettingsArts.Share,
                        listOf(com.carbonvpn.app.ui.carbon.CarbonShareText.current().summary, "hotspot", "USB", "root"),
                    ) { onOpen(SettingsPage.Share) },
                )
                if (onOpenVault != null) {
                    add(
                        NoirSettingsEntry(
                            stringResource(Res.string.nav_locked),
                            null,
                            SettingsArts.Vault,
                            emptyList(),
                        ) { onOpenVault() },
                    )
                }
            },
        ),
        NoirSettingsSection(
            title = stringResource(Res.string.settings_about),
            tour = TourTargets.SETTINGS_ABOUT,
            entries = listOf(
                NoirSettingsEntry(
                    stringResource(Res.string.update_check_title),
                    if (checking) stringResource(Res.string.update_checking) else null,
                    SettingsArts.Update,
                    emptyList(),
                    busy = checking,
                ) {
                    if (!checking) {
                        checking = true
                        checkTrigger++
                    }
                },
                NoirSettingsEntry(
                    stringResource(Res.string.privacy_title),
                    if (fa) "حریم خصوصی" else "Privacy",
                    SettingsArts.Privacy,
                    listOf(stringResource(Res.string.privacy_settings_sub)),
                ) { onOpen(SettingsPage.Privacy) },
            ),
        ),
    )
    val extras = listOf(
        NoirSettingsEntry(
            pixelColor ?: stringResource(Res.string.noir_settings_customize_title),
            null,
            SettingsArts.Appearance,
            listOf(stringResource(Res.string.noir_settings_customize_sub)),
        ) { onCustomize() },
        NoirSettingsEntry(
            stringResource(Res.string.support_title),
            null,
            SettingsArts.Support,
            listOf(stringResource(Res.string.support_subtitle)),
        ) { onOpen(SettingsPage.Support) },
    )
    Column(
        modifier
            .fillMaxWidth()
            .appVerticalScroll(rememberScrollState(), contentPadding)
            .padding(contentPadding),
    ) {
        NoirFitTitle(
            stringResource(Res.string.settings_title), NoirType.hero(24.sp), c.text,
            Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 16.dp),
        )
        NoirSearchField(
            value = query,
            onValueChange = { query = it },
            placeholder = stringResource(Res.string.noir_settings_search),
            modifier = Modifier.padding(horizontal = 16.dp),
            clearLabel = stringResource(Res.string.action_clear),
        )
        var dangerTarget by remember { mutableStateOf<NoirSettingsEntry?>(null) }
        var openSection by remember { mutableStateOf<Int?>(null) }
        fun openEntry(entry: NoirSettingsEntry) {
            if (entry.dangerous) dangerTarget = entry else entry.onClick()
        }
        val q = query.trim()
        if (q.isEmpty()) {
            NoirSettingsAppCard(
                onClick = onAbout,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp).noirSettingsRise(0),
            )
            // vc105 quick square cards, Roya/Carbon appearance only:
            // رابط کاربری / حالت / مسیریابی / تست سرعت / هوش مصنوعی / به‌روزرسانی.
            val quick = listOf(
                Triple(stringResource(Res.string.title_ui_settings), if (fa) "تم و زبان" else "Theme & language", SettingsArts.Ui) to { openSection = 0 },
                Triple(stringResource(Res.string.title_mode_settings), modeName, SettingsArts.Mode) to { openSection = 0 },
                Triple(stringResource(Res.string.routing_title), routingName, SettingsArts.Routing) to { openSection = 1 },
                Triple(stringResource(Res.string.title_speedtest), if (fa) "پینگ و سرعت" else "Ping & speed", SettingsArts.SpeedTest) to { openSection = 4 },
                Triple(stringResource(Res.string.ai_title), if (hasAi) (if (fa) "آماده" else "Ready") else (if (fa) "غیرفعال" else "Off"), SettingsArts.Ai) to { openSection = 0 },
                Triple(stringResource(Res.string.update_check_title), if (checking) stringResource(Res.string.update_checking) else AppInfo.versionName, SettingsArts.Update) to { openSection = 5 },
            )
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                quick.chunked(3).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { (item, action) ->
                            Column(
                                Modifier.weight(1f).widthIn(max = 112.dp).height(142.dp)
                                    .seated(shape = RoundedCornerShape(24.dp))
                                    .clickable { action() }.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                NoirSettingsKeyBadge(item.third.key, fallback = item.third.icon)
                                Text(item.first, style = NoirType.body(14.sp).copy(fontWeight = FontWeight.ExtraBold, lineHeight = 17.sp),
                                    color = c.text, maxLines = 2, overflow = TextOverflow.Visible, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                                Text(item.second, style = NoirType.body(11.sp).copy(lineHeight = 14.sp),
                                    color = c.text3, maxLines = 3, overflow = TextOverflow.Visible, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
            }
            sections.forEachIndexed { i, section ->
                val rise = Modifier.tourTargetInPage(section.tour).noirSettingsRise(i + 3)
                val collapsible = true // vc105 every section collapsed by default, open state not persisted
                val open = !collapsible || openSection == i
                val bringIntoView = remember { BringIntoViewRequester() }
                androidx.compose.runtime.LaunchedEffect(open) {
                    if (collapsible && open) {
                        kotlinx.coroutines.delay(80)
                        bringIntoView.bringIntoView()
                    }
                }
                val chevronTurn by androidx.compose.animation.core.animateFloatAsState(
                    if (open) 180f else 0f,
                    com.carbonvpn.app.ui.components.ExpandableCardMotion.chevronSpec(),
                    label = "settings-section-chevron",
                )
                // Vc60: real in-flow height. ExpandableCardContent is a
                // normal Column child, so Tools and lower cards move with
                // the same server-card spring; no overlay/ghost height.
                Column(rise.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp).seated(shape = RoundedCornerShape(24.dp)).padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp).bringIntoViewRequester(bringIntoView)) {
                    Row(
                        Modifier.fillMaxWidth()
                            .then(if (collapsible) Modifier.clickable { openSection = if (open) null else i } else Modifier),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        NoirSettingsKeyBadge(section.entries.firstOrNull()?.key ?: "settings", fallback = section.entries.firstOrNull()?.art?.icon ?: SettingsArts.Ui.icon)
                        Spacer(Modifier.width(10.dp))
                        Box(Modifier.weight(1f)) { NoirSettingsGroupLabel(section.title) }
                        if (collapsible) {
                            Text(
                                "⌄",
                                style = NoirType.body(22.sp), color = c.text2,
                                modifier = Modifier.padding(end = 20.dp).width(18.dp)
                                    .graphicsLayer { rotationZ = chevronTurn },
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                    com.carbonvpn.app.ui.components.ExpandableCardContent(visible = open) {
                        NoirSettingsStack(Modifier.padding(horizontal = 16.dp), 68.dp) {
                            section.entries.forEach { entry -> NoirSettingsEntryRow(entry) { openEntry(entry) } }
                        }
                    }
                }
            }
            dangerTarget?.let { entry ->
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = { dangerTarget = null },
                    title = { Text(entry.title) },
                    text = {
                        Text(
                            if (fa) "این تنظیمات روی اتصال اثر می‌گذارد و مقدار اشتباه می‌تواند اتصال را خراب کند. ادامه می‌دهید؟"
                            else "These settings affect the connection and a wrong value can break it. Continue?",
                        )
                    },
                    confirmButton = {
                        androidx.compose.material3.TextButton(onClick = { dangerTarget = null; entry.onClick() }) {
                            Text(if (fa) "ادامه" else "Continue")
                        }
                    },
                    dismissButton = {
                        androidx.compose.material3.TextButton(onClick = { dangerTarget = null }) {
                            Text(if (fa) "لغو" else "Cancel")
                        }
                    },
                    containerColor = if (c.dark) Color(0xFF182131) else Color.White,
                    tonalElevation = 7.dp,
                )
            }
        } else {
            val matches = (extras.map { "" to it } + sections.flatMap { sec -> sec.entries.map { sec.title to it } })
                .filter { (sectionTitle, entry) ->
                    entry.title.contains(q, ignoreCase = true) ||
                        sectionTitle.contains(q, ignoreCase = true) ||
                        entry.value?.contains(q, ignoreCase = true) == true ||
                        entry.words.any { it.contains(q, ignoreCase = true) }
                }
                .map { it.second }
                .distinctBy { it.key }
            if (matches.isEmpty()) {
                Text(
                    stringResource(Res.string.noir_settings_no_results, q),
                    style = NoirType.body(15.sp),
                    color = c.text2,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 48.dp),
                )
            } else {
                NoirSettingsGroup(title = null, lineStart = 68.dp) {
                    matches.forEach { entry -> NoirSettingsEntryRow(entry) { openEntry(entry) } }
                }
            }
        }
        ManualUpdateCheckHost(
            settings = settings,
            trigger = checkTrigger,
            onFinished = { checking = false },
        )
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun NoirSettingsEntryRow(entry: NoirSettingsEntry, onOpen: () -> Unit = entry.onClick) {
    val c = Noir.colors
    NoirSettingsLine(
        title = entry.title,
        description = entry.dimReason,
        enabled = entry.dimReason == null,
        modifier = Modifier.noirSettingsClick(enabled = !entry.busy, onClick = onOpen),
        leading = { NoirSettingsKeyBadge(entry.key, fallback = entry.art.icon) },
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val value = entry.value
                if (value != null) {
                    Text(
                        value,
                        style = NoirType.body(12.sp).copy(fontFamily = com.carbonvpn.app.ui.theme.misansFamily(), fontWeight = FontWeight.Bold),
                        color = Color(0xFF0A84FF),
                        modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(Color(0xFF0A84FF).copy(alpha = 0.12f)).padding(horizontal = 8.dp, vertical = 3.dp).widthIn(max = 104.dp),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.width(10.dp))
                }
                if (entry.busy) {
                    NoirSpinner(size = 16.dp, color = c.text2)
                } else {
                    NoirSettingsChevron()
                }
            }
        },
        minHeight = 58.dp,
    )
}

@Composable
private fun NoirSettingsAppCard(onClick: () -> Unit, modifier: Modifier) {
    val c = Noir.colors
    val interaction = remember { MutableInteractionSource() }
    val shape = NoirShapes.card()
    Row(
        modifier
            .fillMaxWidth()
            .noirPress(interaction, 0.98f)
            .seated(shape = shape)
            .clickable(interaction, noirHighlight(), onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        com.carbonvpn.app.ui.carbon.CarbonMarkTile(52.dp, shape = NoirShapes.small())
        Column(Modifier.weight(1f)) {
            // Same wordmark as Home: Roya black, VPN blue, Archivo ExtraBold.
            com.carbonvpn.app.ui.theme.RoyaWordmark(
                fontSize = 20f,
                centered = false,
                alignEnd = androidx.compose.ui.text.intl.Locale.current.language == "fa",
            )
            Spacer(Modifier.height(2.dp))
            Text(
                stringResource(Res.string.glass_app_sub, AppInfo.versionName),
                style = NoirType.body(13.sp),
                color = c.text2,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = if (androidx.compose.ui.text.intl.Locale.current.language == "fa") TextAlign.Right else TextAlign.Left,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        NoirSettingsChevron()
    }
}

