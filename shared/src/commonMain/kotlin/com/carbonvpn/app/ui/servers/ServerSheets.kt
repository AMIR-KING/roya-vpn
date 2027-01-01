package com.carbonvpn.app.ui.servers

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.widthIn
import com.carbonvpn.app.ui.components.seated
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carbonvpn.app.shared.resources.*
import com.carbonvpn.app.shared.resources.Res
import com.carbonvpn.app.ui.carbon.CarbonGlobal
import com.carbonvpn.app.ui.glass.GlassIcons
import com.carbonvpn.app.ui.platform.LocalPlatform
import com.carbonvpn.app.ui.platform.appVerticalScroll
import com.carbonvpn.app.ui.settings.AiLook
import com.carbonvpn.app.ui.settings.AiSheet
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.CircleShape
import com.carbonvpn.app.ui.noir.Noir
import com.carbonvpn.app.ui.noir.NoirSettingsGroupLabel
import com.carbonvpn.app.ui.noir.NoirSettingsLine
import com.carbonvpn.app.ui.noir.NoirSettingsStack
import com.carbonvpn.app.ui.noir.noirSettingsClick
import com.carbonvpn.app.ui.theme.RoundedCornerShape
import org.jetbrains.compose.resources.stringResource

/** What the two sheets say beyond the app's shared strings, in English or Persian. */
private class SheetText(private val fa: Boolean) {
    val paste = if (fa) "چسباندن لینک" else "Paste a link"
    val pasteWhy = if (fa) "هر لینک، کانفیگ یا سابسکریپشنی که کپی کرده‌اید" else "Any link, config or subscription you copied"
    val scan = if (fa) "اسکن QR" else "Scan QR"
    val image = if (fa) "QR از عکس" else "QR in a photo"
    val file = if (fa) "از فایل" else "From a file"
    val free = if (fa) "رایگان، بدون سرور شخصی" else "Free, no server needed"
    val mozilla = if (fa) "موزیلا" else "Mozilla"
    val mozillaWhy = if (fa) "آی‌پی خارج در ده‌ها شهر؛ یک بار فعال‌سازی با حساب رایگان" else "An IP abroad in dozens of cities; activate once with a free account"
    val psiphon = if (fa) "سایفون" else "Psiphon"
    val psiphonWhy = if (fa) "آی‌پی خارج بدون هیچ حسابی؛ کشور را خودتان انتخاب کنید" else "An IP abroad with no account at all; you pick the country"
    val tor = if (fa) "تور (Tor)" else "Tor"
    val torWhy = if (fa) "رایگان، بدون حساب؛ پل‌های obfs4 و Conjure در تنظیمات تور" else "Free, no account; obfs4 and Conjure bridges in Tor settings"
    val warpWhy = if (fa) "یک کانفیگ رایگان از کلادفلر می‌سازد" else "Makes a free config from Cloudflare"
    val own = if (fa) "سرور خودتان" else "Your own server"
    val subWhy = if (fa) "یک لینک که همهٔ سرورها را می‌آورد و به‌روز نگه می‌دارد" else "One link that brings all the servers and keeps them fresh"
    val manual = if (fa) "پر کردن فرم" else "Fill in a form"
    val manualWhy = if (fa) "نشانی، پورت و شناسه را خودتان بنویسید" else "Type the address, port and ID yourself"
    val json = if (fa) "کانفیگ JSON" else "JSON config"
    val jsonWhy = if (fa) "برای کانفیگ کامل Xray یا sing-box" else "For a full Xray or sing-box config"
    val more = if (fa) "روش‌های بیشتر" else "More ways"
    val moreWhy = if (fa) "تونل SSH و DNS، وی‌پی‌ان سازمانی، زنجیره" else "SSH and DNS tunnels, company VPNs, chains"
    val ssh = if (fa) "از راه یک سرور لینوکسی که به آن دسترسی دارید" else "Through a Linux server you can log in to"
    val dns = if (fa) "وقتی فقط DNS باز است؛ کند ولی سمج" else "When only DNS gets out: slow but stubborn"
    val masterDns = if (fa) "تونل DNS با چند مسیر هم‌زمان" else "A DNS tunnel over several paths at once"
    val openConnect = if (fa) "سرورهای Cisco AnyConnect و ocserv" else "Cisco AnyConnect and ocserv servers"
    val ikev2 = if (fa) "وی‌پی‌ان سازمانی با نام و رمز" else "A company VPN with a name and password"
    val spoof = if (fa) "فقط گوشی روت‌شده" else "Rooted phones only"
    val chain = if (fa) "دو سرور پشت سر هم" else "Two servers, one after the other"
    val cross = if (fa) "یک موتور از داخل موتور دیگر" else "One engine inside another"
    val importTitle = if (fa) "وارد کردن" else "Import"
    val enginesTitle = if (fa) "موتورهای آماده" else "Ready engines"
    val tunnelsTitle = if (fa) "تونل‌ها" else "Tunnels"
    val dnsTitle = if (fa) "تونل‌های DNS" else "DNS tunnels"
    val protocolsTitle = if (fa) "پروتکل‌های VPN" else "VPN protocols"
    val chainsTitle = if (fa) "زنجیره‌ها" else "Chains"
    val subscriptionTitle = if (fa) "سابسکریپشن" else "Subscription"
    val freeAccount = if (fa) "اکانت رایگان" else "FREE ACCOUNT"
    val fileWhy = if (fa) "فایل .ovpn یا .conf یا .json یا .zip" else "An .ovpn, .conf, .json or .zip file"
    val scanWhy = if (fa) "کانفیگ را با دوربین بخوانید" else "Read a config with the camera"
    val imageWhy = if (fa) "QR داخل یک عکس یا اسکرین‌شات" else "A QR inside a photo or screenshot"

    val searchHint = if (fa) "جستجوی روش افزودن…" else "Search add methods…"
    val favoritesTitle = if (fa) "علاقه‌مندی‌ها" else "Favorites"
    val noResults = if (fa) "روشی با این جستجو پیدا نشد." else "No add method matches this search."
    val listTitle = if (fa) "فهرست سرورها" else "Server list"
    val update = if (fa) "به‌روزرسانی" else "Update"
    val select = if (fa) "انتخاب" else "Select"
    val sort = if (fa) "سریع‌ترین بالا" else "Fastest first"
    val noSubs = if (fa) "سابسکریپشن ندارید" else "No subscription"
    val place = if (fa) "نمایش کشور سرورها" else "Show server countries"
    val placeWhy = if (fa) "موقع تست پیدا می‌شود" else "Found while testing"
    val export = if (fa) "خروجی گرفتن از همه" else "Export all servers"
    val exportWhy = if (fa) "همهٔ لینک‌ها را یک‌جا می‌فرستد" else "Shares every link at once"
    val clean = if (fa) "پاک‌سازی" else "Clean up"
    val duplicates = if (fa) "تکراری‌ها" else "Duplicates"
    val dead = if (fa) "ازکارافتاده‌ها" else "Servers that failed"
    val none = if (fa) "چیزی نیست" else "None"
    val counting = if (fa) "در حال شمردن…" else "Counting…"
    fun found(n: Int) = if (fa) "$n سرور" else if (n == 1) "1 server" else "$n servers"
}

@Composable
private fun sheetText() = SheetText(Locale.current.language == "fa")

/**
 * Adding a server, ZedSecure-style sections (Amir 2026-12-28): a FREE banner,
 * then Import, the ready engines, Tunnels, DNS tunnels, VPN protocols,
 * Chains and Subscription. Every row is wired to a real handler in
 * ServersScreen; deleted engines do not appear. Roya-blue FREE pills mark what needs no server of your own.
 */
@Composable
internal fun AddServerSheet(
    prefs: com.carbonvpn.app.domain.model.NoirPrefs = com.carbonvpn.app.domain.model.NoirPrefs(),
    onPrefsChange: (com.carbonvpn.app.domain.model.NoirPrefs) -> Unit = {},
    onDismiss: () -> Unit,
    onPasteLink: () -> Unit,
    onImportFile: () -> Unit,
    onScanQr: () -> Unit,
    onScanQrImage: () -> Unit,
    onManual: () -> Unit,
    onCustom: () -> Unit,
    onPsiphon: () -> Unit,
    onTor: () -> Unit,
    onAether: () -> Unit,
    onWireGuard: () -> Unit,
    onDnsTunnel: () -> Unit,
    onMasterDns: () -> Unit,
    onOpenConnect: () -> Unit,
    onIkev2: () -> Unit,
    onSsh: () -> Unit,
    onProxyChain: () -> Unit,
    onCrossChain: () -> Unit,
    onSubscription: () -> Unit,
    onLantern: () -> Unit = {},
    onGeph: () -> Unit = {},
    onWebTunnel: () -> Unit = {},
    onOutline: () -> Unit = {},
    onTelegramProxy: () -> Unit = {},
    onProxySystem: () -> Unit = {},
    onProton: () -> Unit = {},
    onUrnetwork: () -> Unit = {},
    onProtocol: (String) -> Unit = {},
) {
    val t = sheetText()
    val fa = Locale.current.language == "fa"
    val look = AiLook.current()
    val platform = LocalPlatform.current
    val mozilla by CarbonGlobal.state.collectAsState()
    val corePacks by platform.corePacks.collectAsState()
    androidx.compose.runtime.LaunchedEffect(Unit) { platform.refreshCorePacks() }
    fun packIdFor(optionId: String): String? = when (optionId) {
        "lantern" -> "lantern"; "geph" -> "geph"; "aether", "roya-warp" -> "aether"
        "proton", "mozilla" -> "proton"; "urnetwork" -> "urnetwork"
        "tor", "webtunnel" -> "tor"; "openconnect" -> "openconnect"; else -> null
    }
    // vc60: search + favorites + collapsible categories. Frequent and
    // Recent cards/tracking are deleted completely; categories remain.
    // Only one category card is open at a time.
    var query by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf("") }
    var openCategory by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<String?>(null) } // vc115 categories collapsed on every entry
    data class AddOption(
        val id: String, val category: String, val color: Color, val icon: ImageVector,
        val title: String, val why: String, val action: () -> Unit,
    )
    data class AddCategory(
        val key: String, val title: String, val subtitle: String,
        val color: Color, val icon: ImageVector,
    )
    val categories = listOf(
        AddCategory("import", t.importTitle, if (fa) "لینک، فایل، QR و فرم دستی" else "Link, file, QR and manual form", Color(0xFF0A84FF), GlassIcons.Clipboard),
        AddCategory("engines", t.enginesTitle, if (fa) "موتورهای آماده و رایگان" else "Ready and free engines", Color(0xFFFF9F0A), GlassIcons.Bolt),
        AddCategory("tunnels", t.tunnelsTitle, if (fa) "سایفون، تور، SSH، SOCKS5 و HTTP" else "Psiphon, Tor, SSH, SOCKS5 and HTTP", Color(0xFFBF5AF2), GlassIcons.Routing),
        AddCategory("dns", t.dnsTitle, if (fa) "وقتی فقط DNS باز است" else "When only DNS gets out", Color(0xFF30B0C7), GlassIcons.Antenna),
        AddCategory("protocols", t.protocolsTitle, if (fa) "OpenConnect و IKEv2" else "OpenConnect and IKEv2", Color(0xFF34C759), GlassIcons.Shield),
        AddCategory("chains", t.chainsTitle, if (fa) "دو مسیر پشت سر هم" else "Two paths, one after another", Color(0xFFFF2D78), GlassIcons.Link),
        AddCategory("subscription", t.subscriptionTitle, if (fa) "همه سرورها با یک لینک" else "All servers from one link", Color(0xFF32ADE6), GlassIcons.Cloud),
    )
    val options = buildList {
        add(AddOption("paste", "import", Color(0xFF0A84FF), GlassIcons.Clipboard, t.paste, t.pasteWhy, onPasteLink))
        add(AddOption("file", "import", Color(0xFFFF9F0A), GlassIcons.Folder, t.file, t.fileWhy, onImportFile))
        if (platform.supportsQrScan) add(AddOption("scan", "import", Color(0xFFBF5AF2), GlassIcons.QrFill, t.scan, t.scanWhy, onScanQr))
        add(AddOption("image", "import", Color(0xFFFF375F), GlassIcons.Qr, t.image, t.imageWhy, onScanQrImage))
        add(AddOption("manual", "import", Color(0xFF30D158), GlassIcons.Pencil, t.manual, t.manualWhy, onManual))
        add(AddOption("json", "import", Color(0xFF5E5CE6), GlassIcons.Code, t.json, t.jsonWhy, onCustom))
        add(AddOption("openvpn", "import", Color(0xFFFF6B35), GlassIcons.Shield, "OpenVPN", if (fa) "فایل .ovpn و نام/رمز جدا؛ فرم کامل" else ".ovpn file and separate credentials", onImportFile))
        if (mozilla.known && !mozilla.signedIn) {
            add(AddOption("mozilla", "engines", Color(0xFFE22865), GlassIcons.Globe, t.mozilla, t.mozillaWhy) { onDismiss(); CarbonGlobal.openPage() })
        }
        // vc160 Roya TG: top of ready engines; real MTProto proxies + own Cloudflare Worker, no VPN permission.
        add(AddOption("telegram", "engines", Color(0xFF229ED9), GlassIcons.Share, "Roya TG", if (fa) "پروکسی تلگرام FakeTLS و MTProto امن و SOCKS5؛ با یک ضربه داخل تلگرام باز می‌شود، بدون اجازه VPN" else "Telegram FakeTLS, secure MTProto and SOCKS5 proxy; opens in Telegram, no VPN permission", onTelegramProxy))
        // vc161 architecture honesty: Lantern/Geph/Aether cores ship arm64 only;
        // never show a card whose core cannot run on this device.
        if ("arm64-v8a" in platform.deviceAbis) {
        add(AddOption("lantern", "engines", Color(0xFFFFB800), GlassIcons.Bolt, if (fa) "لنترن (Lantern)" else "Lantern", if (fa) "موتور واقعی Lantern؛ رایگان، بدون حساب، کشورها داخل صفحهٔ خودش" else "Real Lantern engine; free, no account, countries inside its own page", onLantern))
        add(AddOption("geph", "engines", Color(0xFF34C759), GlassIcons.CheckCircle, if (fa) "گف (Geph)" else "Geph", if (fa) "موتور واقعی Geph؛ اکانت رایگان داخل برنامه ساخته می‌شود" else "Real Geph engine; the free account is created in-app", onGeph))
        add(AddOption("aether", "engines", Color(0xFF32ADE6), GlassIcons.Bolt, if (fa) "اتر (Aether)" else "Aether", if (fa) "موتور MASQUE و WireGuard و Gool؛ رایگان، بدون حساب" else "MASQUE, WireGuard and Gool engine; free, no account", onAether))
        // vc160 Roya WARP: same real Aether/WARP core (MASQUE H2/H3, WireGuard, WARP-in-WARP, Psiphon over WARP).
        add(AddOption("roya-warp", "engines", Color(0xFF0A84FF), GlassIcons.Bolt, "Roya WARP", if (fa) "وارپ کلودفلر با MASQUE و WireGuard و وارپ‌در‌وارپ و سایفون روی وارپ؛ بدون حساب" else "Cloudflare WARP with MASQUE, WireGuard, WARP-in-WARP and Psiphon over WARP; no account", onAether))
        }
        add(AddOption("proton", "engines", Color(0xFF6D4AFF), GlassIcons.Shield, "Proton VPN", if (fa) "حساب خودت؛ ورود واقعی SRP با 2FA، سرورهای رایگان و Plus با پرچم و پینگ، اتصال WireGuard و Stealth رسمی ProTUN با TLS 443" else "Your own account; real SRP sign-in with 2FA, free and Plus servers with flags and ping, real WireGuard and official ProTUN Stealth TLS 443", onProton))
        // vc161: URnetwork SDK ships arm64/armeabi/x86_64 only, no x86 core.
        if (platform.deviceAbis.any { it in setOf("arm64-v8a", "armeabi-v7a", "x86_64") }) {
        add(AddOption("urnetwork", "engines", Color(0xFF00B8A9), GlassIcons.Shield, "URnetwork", if (fa) "30 گیگ روزانه رایگان، شبکه توزیع‌شده؛ حساب مهمان داخل برنامه" else "30 GB free daily, distributed network; guest account in-app", onUrnetwork))
        }
        add(AddOption("webtunnel", "engines", Color(0xFF7D5CFF), GlassIcons.Routing, "WebTunnel", if (fa) "پل واقعی تور؛ رایگان، بدون حساب، پل‌ها داخل صفحهٔ خودش" else "Real Tor bridge; free, no account, bridges inside its own page", onWebTunnel))
        add(AddOption("wireguard", "engines", Color(0xFFE63946), GlassIcons.Shield, "WireGuard", if (fa) "موتور WireGuard داخلی؛ سرور آماده و کانفیگ‌های خودتان داخل صفحهٔ خودش" else "Built-in WireGuard engine; the ready server and your own configs inside its own page", onWireGuard))
        add(AddOption("xray", "engines", Color(0xFF0A84FF), GlassIcons.Server, "Xray", if (fa) "VMess، VLESS، Shadowsocks، SOCKS، HTTP، Trojan، Hysteria2، MASQUE — با فرم دستی" else "VMess, VLESS, Shadowsocks, SOCKS, HTTP, Trojan, Hysteria2, MASQUE — by manual form", onManual))
        add(AddOption("singbox", "engines", Color(0xFFAF52DE), GlassIcons.Box, "sing-box", if (fa) "کانفیگ JSON و گروه سیاست (Policy group)" else "JSON config and policy group", onCustom))
        add(AddOption("outline", "engines", Color(0xFF1F9D55), GlassIcons.Lock, "Outline", if (fa) "کلید دسترسی ss:// سرور Outline خودتان" else "The ss:// access key of your own Outline server", onOutline))
        add(AddOption("psiphon", "tunnels", Color(0xFF0A84FF), GlassIcons.Bolt, t.psiphon, t.psiphonWhy, onPsiphon))
        add(AddOption("tor", "tunnels", Color(0xFF7D4698), GlassIcons.Layers, t.tor, t.torWhy, onTor))
        add(AddOption("ssh", "tunnels", Color(0xFF3A3A3C), GlassIcons.Code, if (fa) "تونل SSH" else "SSH tunnel", t.ssh, onSsh))
        add(AddOption("socks5", "tunnels", Color(0xFF30B0C7), GlassIcons.Globe, if (fa) "پروکسی SOCKS5" else "SOCKS5 Proxy", if (fa) "افزودن، واردکردن، دریافت و تست؛ کشور و پینگ؛ اتصال کل گوشی از راه VPN" else "Add, import, fetch and test; country and ping; whole-phone VPN", onProxySystem))
        add(AddOption("http-proxy", "tunnels", Color(0xFF32ADE6), GlassIcons.Routing, if (fa) "پروکسی HTTP" else "HTTP Proxy", if (fa) "افزودن، واردکردن، دریافت و تست؛ کشور و پینگ؛ اتصال کل گوشی از راه VPN" else "Add, import, fetch and test; country and ping; whole-phone VPN", onProxySystem))
        add(AddOption("dns", "dns", Color(0xFF64D2FF), GlassIcons.Antenna, stringResource(Res.string.add_group_dns), t.dns, onDnsTunnel))
        add(AddOption("masterdns", "dns", Color(0xFF30B0C7), GlassIcons.Routing, "MasterDNS", t.masterDns, onMasterDns))
        add(AddOption("openconnect", "protocols", Color(0xFF0047BB), GlassIcons.Shield, "OpenConnect", t.openConnect, onOpenConnect))
        add(AddOption("ikev2", "protocols", Color(0xFF8E6E53), GlassIcons.Lock, "IKEv2/IPsec", t.ikev2, onIkev2))
        add(AddOption("chain", "chains", Color(0xFFFF2D78), GlassIcons.Link, stringResource(Res.string.proxychain_add_title), t.chain, onProxyChain))
        add(AddOption("cross", "chains", Color(0xFFFF9500), GlassIcons.Merge, stringResource(Res.string.crosschain_add_title), t.cross, onCrossChain))
        add(AddOption("subscription", "subscription", Color(0xFF32ADE6), GlassIcons.Cloud, stringResource(Res.string.add_group_subscription), t.subWhy, onSubscription))
    }
    fun record(option: AddOption) {
        val packId = packIdFor(option.id)
        val pack = corePacks.firstOrNull { it.id == packId }
        when (pack?.state) {
            com.carbonvpn.app.ui.platform.CorePackState.NotDownloaded,
            com.carbonvpn.app.ui.platform.CorePackState.Error,
            com.carbonvpn.app.ui.platform.CorePackState.UpdateAvailable -> platform.installCorePack(pack.id)
            com.carbonvpn.app.ui.platform.CorePackState.Downloading -> platform.cancelCorePack(pack.id)
            else -> option.action()
        }
    }
    fun toggleFavorite(option: AddOption) {
        onPrefsChange(
            prefs.copy(
                addOptionFavorites = if (option.id in prefs.addOptionFavorites) prefs.addOptionFavorites - option.id
                else prefs.addOptionFavorites + option.id,
            ),
        )
    }
    // vc105 square import/engine cards with Roya/Carbon appearance:
    // 3 columns, 10dp gaps, 112dp max, radius24, icon box46/r14/icon27,
    // name14sp ExtraBold, status11sp, favorite star. Colors/type/icons
    // are the app's own Noir/seated system in light and dark.
    @Composable
    fun SquareGrid(items: List<AddOption>, inset: androidx.compose.ui.unit.Dp = 16.dp) {
        Column(Modifier.fillMaxWidth().padding(horizontal = inset), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // vc136 balanced rows (7 -> 3/2/2, 11 -> 3/3/3/2): no lone card + empty area.
            val rowCount = (items.size + 2) / 3
            val rows = mutableListOf<List<AddOption>>(); var rest = items
            for (r in 0 until rowCount) { val take = (rest.size + (rowCount - r) - 1) / (rowCount - r); rows += rest.take(take); rest = rest.drop(take) }
            rows.forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { option ->
                        Box(Modifier.weight(1f).aspectRatio(3f / row.size)
                            .seated(shape = RoundedCornerShape(24.dp))
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button) { record(option) }
                            .padding(10.dp)) {
                            Box(Modifier.size(24.dp).align(Alignment.TopEnd).clip(CircleShape)
                                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button) { toggleFavorite(option) },
                                contentAlignment = Alignment.Center) {
                                Icon(GlassIcons.Star, null, tint = if (option.id in prefs.addOptionFavorites) Color(0xFFFFB800) else Noir.colors.text3, modifier = Modifier.size(12.dp))
                            }
                            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp))
                                    .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(option.color.copy(alpha = 0.82f), option.color, option.color.copy(alpha = 0.9f)))),
                                    contentAlignment = Alignment.Center) {
                                    Icon(option.icon, null, tint = Color.White, modifier = Modifier.size(24.dp))
                                }
                                Text(option.title, style = look.body.copy(fontSize = 14.sp, lineHeight = 17.sp, fontWeight = FontWeight.ExtraBold),
                                    color = Noir.colors.text, maxLines = 2, overflow = TextOverflow.Visible, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.fillMaxWidth())
                                // vc163: downloadable-core state on the square card itself.
                                val pack = corePacks.firstOrNull { it.id == packIdFor(option.id) }
                                if (pack != null) {
                                    val mb = if (pack.sizeBytes > 0) " ${pack.sizeBytes / 1048576} MB" else ""
                                    val label = when (pack.state) {
                                        com.carbonvpn.app.ui.platform.CorePackState.Installed -> if (fa) "نصب شده" else "Installed"
                                        com.carbonvpn.app.ui.platform.CorePackState.UpdateAvailable -> if (fa) "به‌روزرسانی$mb" else "Update$mb"
                                        com.carbonvpn.app.ui.platform.CorePackState.Downloading -> "${(pack.progress * 100).toInt()}%"
                                        com.carbonvpn.app.ui.platform.CorePackState.Installing -> if (fa) "در حال نصب…" else "Installing…"
                                        com.carbonvpn.app.ui.platform.CorePackState.Error -> if (fa) "تلاش دوباره$mb" else "Retry$mb"
                                        else -> if (fa) "دانلود$mb" else "Download$mb"
                                    }
                                    Box(Modifier.padding(top = 4.dp).clip(RoundedCornerShape(999.dp))
                                        .background(Color(0xFF0A84FF).copy(alpha = if (pack.state == com.carbonvpn.app.ui.platform.CorePackState.Installed) 0.14f else 1f))
                                        .padding(horizontal = 8.dp, vertical = 2.dp)) {
                                        Text(label, style = look.body.copy(fontSize = 10.5.sp, fontWeight = FontWeight.Bold),
                                            color = if (pack.state == com.carbonvpn.app.ui.platform.CorePackState.Installed) Color(0xFF0A84FF) else Color.White, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    @Composable
    fun Section(title: String, items: List<AddOption>, top: androidx.compose.ui.unit.Dp = 22.dp) {
        if (items.isEmpty()) return
        Heading(look, title, top = top)
        SquareGrid(items)
    }
    val needle = query.trim().lowercase()
    val searching = needle.isNotEmpty()
    // Search opens the first matching category only; tapping another
    // category still closes the previous one.
    androidx.compose.runtime.LaunchedEffect(needle) {
        if (searching) {
            openCategory = categories.firstOrNull { category ->
                options.any {
                    it.category == category.key &&
                        (it.title.lowercase().contains(needle) || it.why.lowercase().contains(needle) || it.id.contains(needle))
                }
            }?.key
        }
    }
    // Full page overlay (not a dialog): the shared openAddOption transition
    // slides this page away over the destination, so Servers never flashes.
    Box(Modifier.fillMaxSize().background(com.carbonvpn.app.ui.noir.Noir.colors.ground)) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().appVerticalScroll(androidx.compose.runtime.saveable.rememberSaveable(saver = androidx.compose.foundation.ScrollState.Saver) { androidx.compose.foundation.ScrollState(0) }).padding(bottom = 112.dp)
        ) {
            com.carbonvpn.app.ui.components.ProvidePageBack(onDismiss) {
                com.carbonvpn.app.ui.noir.NoirTopBar(title = stringResource(Res.string.servers_add))
            }
            Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                com.carbonvpn.app.ui.noir.NoirSearchField(query, { query = it }, t.searchHint)
            }
            if (!searching) {
                Section(t.favoritesTitle, options.filter { it.id in prefs.addOptionFavorites }, top = 10.dp)
            }
            var anyMatch = false
            categories.forEach { category ->
                val key = category.key
                val totalItems = options.filter { it.category == key }
                val items = totalItems
                    .filter { !searching || it.title.lowercase().contains(needle) || it.why.lowercase().contains(needle) || it.id.contains(needle) }
                if (items.isNotEmpty()) {
                    anyMatch = true
                    val open = openCategory == key
                    val turn by androidx.compose.animation.core.animateFloatAsState(
                        if (open) 180f else 0f,
                        com.carbonvpn.app.ui.components.ExpandableCardMotion.chevronSpec(),
                        label = "add-category",
                    )
                    // vc60: each category is its own shorter seated app card
                    // with its own colorful icon, subtitle and option count.
                    // Tapping opens options inside this same card; only one
                    // card stays open. Group padding keeps shadow unclipped.
                    Spacer(Modifier.height(12.dp))
                    Group(look) {
                        Row(
                            Modifier.fillMaxWidth()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Button,
                                ) { openCategory = if (openCategory == key) null else key }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier.size(40.dp).clip(RoundedCornerShape(13.dp))
                                    .background(
                                        androidx.compose.ui.graphics.Brush.verticalGradient(
                                            listOf(category.color.copy(alpha = 0.82f), category.color, category.color.copy(alpha = 0.9f)),
                                        ),
                                    )
                                    .padding(9.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(category.icon, null, tint = Color.White, modifier = Modifier.fillMaxSize())
                            }
                            Spacer(Modifier.width(11.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    category.title,
                                    style = look.body.copy(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
                                    color = Noir.colors.text,
                                    maxLines = 2,
                                    overflow = TextOverflow.Visible,
                                )
                                Text(
                                    category.subtitle,
                                    style = look.body.copy(fontSize = 12.sp),
                                    color = Noir.colors.text3,
                                    maxLines = 2,
                                    overflow = TextOverflow.Visible,
                                )
                            }
                            Box(
                                Modifier.clip(RoundedCornerShape(999.dp))
                                    .background(category.color.copy(alpha = 0.12f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                            ) {
                                Text(
                                    if (fa) "${totalItems.size} گزینه" else "${totalItems.size} options",
                                    style = look.body.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                                    color = category.color,
                                    maxLines = 1,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                GlassIcons.ChevronRight, null, tint = Noir.colors.text3,
                                modifier = Modifier.size(16.dp).graphicsLayer { rotationZ = -90f + turn }, // vc136 mirrored RTL chevron: closed=down, open=up
                            )
                        }
                        com.carbonvpn.app.ui.components.ExpandableCardContent(visible = open) {
                            Box(Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) { SquareGrid(items, inset = 0.dp) }
                        }
                    }
                }
            }
            // vc163 personalized downloadable cores: exact size, real state,
            // progress, cancel, delete, update and storage per pack.
            if (!searching && corePacks.isNotEmpty()) {
                var packsOpen by remember { androidx.compose.runtime.mutableStateOf(false) }
                Spacer(Modifier.height(12.dp))
                Group(look) {
                    Row(
                        Modifier.fillMaxWidth()
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button) { packsOpen = !packsOpen }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(Color(0xFF0A84FF)).padding(9.dp), contentAlignment = Alignment.Center) {
                            Icon(GlassIcons.Down, null, tint = Color.White, modifier = Modifier.fillMaxSize())
                        }
                        Spacer(Modifier.width(11.dp))
                        Column(Modifier.weight(1f)) {
                            Text(if (fa) "هسته‌های دانلودی" else "Downloadable cores",
                                style = look.body.copy(fontSize = 16.sp, fontWeight = FontWeight.SemiBold), color = Noir.colors.text, maxLines = 2)
                            Text(if (fa) "فقط هسته‌ای که استفاده می‌کنی دانلود می‌شود" else "Only the core you use is downloaded",
                                style = look.body.copy(fontSize = 12.sp), color = Noir.colors.text3, maxLines = 2)
                        }
                        Icon(GlassIcons.ChevronRight, null, tint = Noir.colors.text3,
                            modifier = Modifier.size(16.dp).graphicsLayer { rotationZ = if (packsOpen) 90f else -90f })
                    }
                    com.carbonvpn.app.ui.components.ExpandableCardContent(visible = packsOpen) {
                        Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            corePacks.forEach { pack ->
                                val sizeMb = if (pack.sizeBytes > 0) "${pack.sizeBytes / 1048576} MB" else if (fa) "حجم بعد از اتصال" else "Size after connecting"
                                val storageMb = if (pack.storageBytes > 0) " · ${pack.storageBytes / 1048576} MB" else ""
                                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                                    .background(Noir.colors.raised).border(1.2.dp, Color(0xFF0A84FF).copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                                    .padding(12.dp)) {
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text(if (fa) pack.titleFa else pack.titleEn,
                                                style = look.body.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold), color = Noir.colors.text, maxLines = 2)
                                            Text("$sizeMb$storageMb" + if (pack.version.isNotEmpty()) " · ${pack.version}" else "",
                                                style = look.body.copy(fontSize = 11.5.sp), color = Noir.colors.text3, maxLines = 2)
                                        }
                                        val actionLabel = when (pack.state) {
                                            com.carbonvpn.app.ui.platform.CorePackState.Downloading -> if (fa) "لغو" else "Cancel"
                                            com.carbonvpn.app.ui.platform.CorePackState.Installing -> if (fa) "نصب…" else "Installing…"
                                            com.carbonvpn.app.ui.platform.CorePackState.Installed -> if (fa) "حذف" else "Delete"
                                            com.carbonvpn.app.ui.platform.CorePackState.UpdateAvailable -> if (fa) "به‌روزرسانی" else "Update"
                                            com.carbonvpn.app.ui.platform.CorePackState.Error -> if (fa) "تلاش دوباره" else "Retry"
                                            else -> if (fa) "دانلود" else "Download"
                                        }
                                        Box(Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(999.dp)).background(Color(0xFF0A84FF))
                                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button) {
                                                when (pack.state) {
                                                    com.carbonvpn.app.ui.platform.CorePackState.Downloading -> platform.cancelCorePack(pack.id)
                                                    com.carbonvpn.app.ui.platform.CorePackState.Installed -> platform.deleteCorePack(pack.id)
                                                    com.carbonvpn.app.ui.platform.CorePackState.Installing -> Unit
                                                    else -> platform.installCorePack(pack.id)
                                                }
                                            }.padding(horizontal = 16.dp, vertical = 12.dp), contentAlignment = Alignment.Center) {
                                            Text(actionLabel, style = look.body.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold), color = Color.White, maxLines = 1)
                                        }
                                    }
                                    if (pack.state == com.carbonvpn.app.ui.platform.CorePackState.Downloading) {
                                        Spacer(Modifier.height(8.dp))
                                        Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp)).background(Color(0xFF0A84FF).copy(alpha = 0.18f))) {
                                            Box(Modifier.fillMaxWidth(pack.progress.coerceIn(0f, 1f)).height(8.dp).clip(RoundedCornerShape(999.dp)).background(Color(0xFF0A84FF)))
                                        }
                                        Text("${(pack.progress * 100).toInt()}%", style = look.body.copy(fontSize = 11.sp), color = Noir.colors.text3)
                                    }
                                    if (pack.errorFa.isNotEmpty() && pack.state == com.carbonvpn.app.ui.platform.CorePackState.Error) {
                                        Text(pack.errorFa, style = look.body.copy(fontSize = 11.5.sp), color = Color(0xFFFF453A), maxLines = 3)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (searching && !anyMatch) {
                Text(
                    t.noResults,
                    style = look.body,
                    color = look.soft,
                    modifier = Modifier.padding(horizontal = 32.dp, vertical = 24.dp),
                )
            }
        }
    }
}


/** The Roya-blue FREE pill, readable on every theme's surface. */
@Composable
private fun FreePill(look: AiLook, text: String, onBlue: Boolean = false) {
    Box(
        Modifier.clip(RoundedCornerShape(999.dp)).background(if (onBlue) Color.White else Color(0xFF0A84FF))
            .border(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f), RoundedCornerShape(999.dp))
            .padding(horizontal = 8.dp, vertical = 2.dp),
    ) {
        Text(
            text,
            style = look.body.copy(fontSize = 10.5.sp, fontWeight = FontWeight.Bold),
            color = if (onBlue) Color(0xFF0A84FF) else Color.White,
            maxLines = 1,
        )
    }
}

/**
 * The ⋯ menu, rebuilt to the ZedSecure reference (Amir phone-reject
 * 2026-12-28 «شبیه نشده»): a compact dropdown anchored under the ⋯ button
 * (the caller wraps it in a Box at the header's end side), ~232dp wide,
 * 24dp corners, 54dp rows with an icon on every row (right of the text in
 * Persian RTL), 15.5sp regular text, hairline dividers after Subscriptions
 * and after Sort, red text+icon on the delete rows. AiLook colours keep it
 * right in light and dark and in every Carbon theme.
 */
@Composable
internal fun ServerListSheet(
    onDismiss: () -> Unit,
    canUpdate: Boolean,
    canSelect: Boolean,
    canDelete: Boolean,
    showPlace: Boolean?,
    countDuplicates: () -> Int,
    countDead: () -> Int,
    onUpdate: () -> Unit,
    onSelect: () -> Unit,
    onSort: () -> Unit,
    onShowPlace: (Boolean) -> Unit,
    onExport: () -> Unit,
    onDuplicates: () -> Unit,
    onDead: () -> Unit,
    onDeleteAll: () -> Unit,
    onSubscriptions: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val fa = Locale.current.language == "fa"
    val dark = Noir.colors.dark
    // vc57: exact copy of Amir's copied Compose values (professional compact).
    val primary = Color(0xFF0A84FF)
    val surface = if (dark) Color(0xFF182131) else Color(0xFFFFFFFF)
    val border = if (dark) Color(0xFF3D7BD9) else Color(0xFFA9D3FF)
    val textColor = if (dark) Color(0xFFF2F5FA) else Color(0xFF101828)
    val muted = if (dark) Color(0xFFA3AEC2) else Color(0xFF667085)
    val divider = muted.copy(alpha = 0.28f)
    val dangerColor = Color(0xFFEF4337)
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp)
    Box(modifier) {
        androidx.compose.animation.AnimatedVisibility(
            visible = true,
            enter = androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(200)),
            exit = androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(200)),
        ) {
            Box(
                Modifier.width(264.dp)
                    .shadow(10.dp, shape)
                    .background(surface.copy(alpha = 1f), shape)
                    .border(2.dp, border, shape)
                    .padding(6.dp),
            ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                @Composable
                fun item(
                    text: String,
                    icon: ImageVector,
                    danger: Boolean = false,
                    enabled: Boolean = true,
                    action: () -> Unit,
                ) {
                    Row(
                        Modifier.fillMaxWidth().height(44.dp)
                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
                            .clickable(remember { MutableInteractionSource() }, null, enabled = enabled, role = Role.Button, onClick = action)
                            .padding(horizontal = 12.dp)
                            .alpha(if (enabled) 1f else 0.35f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(13.dp),
                    ) {
                        Box(
                            Modifier.size(34.dp).background(
                                if (danger) dangerColor.copy(alpha = 0.12f) else primary.copy(alpha = 0.12f),
                                androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                            ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(icon, null, Modifier.size(19.dp), tint = if (danger) dangerColor else primary)
                        }
                        Text(
                            text,
                            // vc59: menu text uses the Android system font.
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Default,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (danger) dangerColor else textColor,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                @Composable
                fun band() = HorizontalDivider(
                    thickness = 1.dp,
                    color = divider,
                    modifier = Modifier.padding(start = 57.dp, end = 12.dp),
                )
                item(if (fa) "نمایش مکان سرورها" else "Show server locations", GlassIcons.MapFill,
                    enabled = showPlace != null) {
                    onShowPlace(!(showPlace ?: false)); onDismiss()
                }
                item(if (fa) "سابسکریپشن‌ها" else "Subscriptions", GlassIcons.Subscriptions) { onSubscriptions() }
                band()
                item(if (fa) "به‌روزرسانی همه" else "Update all", GlassIcons.Sync, enabled = canUpdate) { onUpdate() }
                item(if (fa) "انتخاب چندتایی" else "Select several", GlassIcons.CheckCircle, enabled = canSelect) { onSelect() }
                item(if (fa) "مرتب‌سازی بر اساس نتیجه تست" else "Sort by test result", GlassIcons.Sort, enabled = canSelect) { onSort() }
                band()
                item(if (fa) "حذف تکراری‌ها" else "Delete duplicates", GlassIcons.Copy, danger = true) { onDuplicates() }
                item(if (fa) "حذف نامعتبرها" else "Delete invalid", GlassIcons.Trash, danger = true) { onDead() }
                item(if (fa) "خروجی گرفتن از همه" else "Export all", GlassIcons.Share) { onExport() }
                item(if (fa) "حذف همه سرورها" else "Delete all servers", GlassIcons.Trash, danger = true, enabled = canDelete) { onDeleteAll() }
            }
            }
        }
    }
}

// ZedSecure Noir UI system copied for Add Server (Amir 2026-12-28):
// NoirSettingsStack raised card + Noir corner + inset dividers, eyebrow
// group labels, NoirSettingsLine rows (62dp, 18/12 padding, 36dp circle
// icon badge). Roya blue banner and FREE pills stay blue.
@Composable
private fun Heading(look: AiLook, text: String, top: androidx.compose.ui.unit.Dp = 22.dp) =
    Column(Modifier.padding(top = top)) { NoirSettingsGroupLabel(text) }

@Composable
private fun Group(look: AiLook, modifier: Modifier = Modifier, content: @Composable () -> Unit) =
    NoirSettingsStack(modifier.padding(horizontal = 16.dp), cornerOverride = 28.dp, borderWidth = 1.4.dp, content = content)

@Composable
private fun Entry(
    look: AiLook,
    color: Color = Color(0xFF0A84FF),
    icon: ImageVector,
    title: String,
    why: String,
    enabled: Boolean = true,
    pill: String? = null,
    favorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
    end: @Composable () -> Unit = { Icon(GlassIcons.ChevronRight, null, tint = Noir.colors.text3, modifier = Modifier.size(14.dp)) },
    onClick: () -> Unit,
) {
    NoirSettingsLine(
        title = title,
        description = why,
        enabled = enabled,
        verticalPadding = 13.dp,
        titleSize = 16.5.sp,
        descriptionSize = 12.5.sp,
        modifier = Modifier.noirSettingsClick(enabled, onClick = onClick),
        leading = {
            Box(
                Modifier.size(46.dp).clip(RoundedCornerShape(14.dp))
                    .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(color.copy(alpha = 0.82f), color, color.copy(alpha = 0.9f))))
                    .padding(10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, null, tint = Color.White, modifier = Modifier.fillMaxSize())
            }
        },
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (pill != null) { FreePill(look, pill); Spacer(Modifier.width(8.dp)) }
                if (onToggleFavorite != null) {
                    Box(
                        Modifier.size(36.dp).clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                                onClick = onToggleFavorite,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            GlassIcons.Star, null,
                            tint = if (favorite) Color(0xFFFFB800) else Noir.colors.text3,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                end()
            }
        },
    )
}

/** True while Add Server or any of its pages is open: the dock hides so it never falls over the page. */
object AddPageUi { var open by androidx.compose.runtime.mutableStateOf(false) }


