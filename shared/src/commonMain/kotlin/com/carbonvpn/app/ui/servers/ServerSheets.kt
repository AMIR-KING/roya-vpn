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
    onProtocol: (String) -> Unit = {},
) {
    val t = sheetText()
    val fa = Locale.current.language == "fa"
    val look = AiLook.current()
    val platform = LocalPlatform.current
    val mozilla by CarbonGlobal.state.collectAsState()
    // Full page overlay (not a dialog): the shared openAddOption transition
    // slides this page away over the destination, so Servers never flashes.
    Box(Modifier.fillMaxSize().background(com.carbonvpn.app.ui.noir.Noir.colors.ground)) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().appVerticalScroll(androidx.compose.runtime.saveable.rememberSaveable(saver = androidx.compose.foundation.ScrollState.Saver) { androidx.compose.foundation.ScrollState(0) }).padding(bottom = 12.dp)
        ) {
            com.carbonvpn.app.ui.components.ProvidePageBack(onDismiss) {
                com.carbonvpn.app.ui.noir.NoirTopBar(title = stringResource(Res.string.servers_add))
            }
            Heading(look, t.importTitle, top = 2.dp)
            Group(look) {
                Entry(look, color = Color(0xFF0A84FF), GlassIcons.Clipboard, t.paste, t.pasteWhy, onClick = onPasteLink)
                Entry(look, color = Color(0xFFFF9F0A), GlassIcons.Folder, t.file, t.fileWhy, onClick = onImportFile)
                if (platform.supportsQrScan) Entry(look, color = Color(0xFFBF5AF2), GlassIcons.QrFill, t.scan, t.scanWhy, onClick = onScanQr)
                Entry(look, color = Color(0xFFFF375F), GlassIcons.Qr, t.image, t.imageWhy, onClick = onScanQrImage)
                Entry(look, color = Color(0xFF30D158), GlassIcons.Pencil, t.manual, t.manualWhy, onClick = onManual)
                Entry(look, color = Color(0xFF5E5CE6), GlassIcons.Code, t.json, t.jsonWhy, onClick = onCustom)
                Entry(look, color = Color(0xFFFF6B35), GlassIcons.Shield, "OpenVPN", if (fa) "فایل .ovpn و نام/رمز جدا؛ فرم کامل" else ".ovpn file and separate credentials", onClick = onImportFile)
            }

            Heading(look, t.enginesTitle)
            Group(look) {
                if (mozilla.known && !mozilla.signedIn) {
                    Entry(look, color = Color(0xFFE22865), GlassIcons.Globe, t.mozilla, t.mozillaWhy) { onDismiss(); CarbonGlobal.openPage() }
                }
                Entry(look, color = Color(0xFFFFB800), GlassIcons.Bolt, if (fa) "لنترن (Lantern)" else "Lantern",
                    if (fa) "موتور واقعی Lantern؛ رایگان، بدون حساب، کشورها داخل صفحهٔ خودش" else "Real Lantern engine; free, no account, countries inside its own page",
                    onClick = onLantern)
                Entry(look, color = Color(0xFF34C759), GlassIcons.CheckCircle, if (fa) "گف (Geph)" else "Geph",
                    if (fa) "موتور واقعی Geph؛ اکانت رایگان داخل برنامه ساخته می‌شود" else "Real Geph engine; the free account is created in-app",
                    onClick = onGeph)
                Entry(look, color = Color(0xFF32ADE6), GlassIcons.Bolt, if (fa) "اتر (Aether)" else "Aether",
                    if (fa) "موتور MASQUE و WireGuard و Gool؛ رایگان، بدون حساب" else "MASQUE, WireGuard and Gool engine; free, no account",
                    onClick = onAether)
                Entry(look, color = Color(0xFF229ED9), GlassIcons.Share, if (fa) "پروکسی‌های تلگرام" else "Telegram Proxies",
                    if (fa) "پروکسی آماده MTProto از کانال‌ها با پینگ واقعی" else "Ready MTProto proxies from channels with real ping + create a proxy on your own Cloudflare",
                    onClick = onTelegramProxy)
                Entry(look, color = Color(0xFF7D5CFF), GlassIcons.Routing, "WebTunnel",
                    if (fa) "پل واقعی تور؛ رایگان، بدون حساب، پل‌ها داخل صفحهٔ خودش" else "Real Tor bridge; free, no account, bridges inside its own page",
                    onClick = onWebTunnel)
                Entry(look, color = Color(0xFFE63946), GlassIcons.Shield, "WireGuard",
                    if (fa) "موتور WireGuard داخلی؛ سرور آماده و کانفیگ‌های خودتان داخل صفحهٔ خودش" else "Built-in WireGuard engine; the ready server and your own configs inside its own page",
                    onClick = onWireGuard)
                Entry(look, color = Color(0xFF0A84FF), GlassIcons.Server, "Xray",
                    if (fa) "VMess، VLESS، Shadowsocks، SOCKS، HTTP، Trojan، Hysteria2، MASQUE — با فرم دستی" else "VMess, VLESS, Shadowsocks, SOCKS, HTTP, Trojan, Hysteria2, MASQUE — by manual form",
                    onClick = onManual)
                Entry(look, color = Color(0xFFAF52DE), GlassIcons.Box, "sing-box",
                    if (fa) "کانفیگ JSON و گروه سیاست (Policy group)" else "JSON config and policy group",
                    onClick = onCustom)
                Entry(look, color = Color(0xFF1F9D55), GlassIcons.Lock, "Outline",
                    if (fa) "کلید دسترسی ss:// سرور Outline خودتان" else "The ss:// access key of your own Outline server",
                    onClick = onOutline)
            }

            Heading(look, t.tunnelsTitle)
            Group(look) {
                Entry(look, color = Color(0xFF0A84FF), GlassIcons.Bolt, t.psiphon, t.psiphonWhy, onClick = onPsiphon)
                Entry(look, color = Color(0xFF7D4698), GlassIcons.Layers, t.tor, t.torWhy, onClick = onTor)
                Entry(look, color = Color(0xFF3A3A3C), GlassIcons.Code, if (fa) "تونل SSH" else "SSH tunnel", t.ssh, onClick = onSsh)
            }

            Heading(look, t.dnsTitle)
            Group(look) {
                Entry(look, color = Color(0xFF64D2FF), GlassIcons.Antenna, stringResource(Res.string.add_group_dns), t.dns, onClick = onDnsTunnel)
                Entry(look, color = Color(0xFF30B0C7), GlassIcons.Routing, "MasterDNS", t.masterDns, onClick = onMasterDns)
            }

            Heading(look, t.protocolsTitle)
            Group(look) {
                Entry(look, color = Color(0xFF0047BB), GlassIcons.Shield, "OpenConnect", t.openConnect, onClick = onOpenConnect)
                Entry(look, color = Color(0xFF8E6E53), GlassIcons.Lock, "IKEv2/IPsec", t.ikev2, onClick = onIkev2)
            }

            Heading(look, t.chainsTitle)
            Group(look) {
                Entry(look, color = Color(0xFFFF2D78), GlassIcons.Link, stringResource(Res.string.proxychain_add_title), t.chain, onClick = onProxyChain)
                Entry(look, color = Color(0xFFFF9500), GlassIcons.Merge, stringResource(Res.string.crosschain_add_title), t.cross, onClick = onCrossChain)
            }

            Heading(look, t.subscriptionTitle)
            Group(look) {
                Entry(look, color = Color(0xFF32ADE6), GlassIcons.Cloud, stringResource(Res.string.add_group_subscription), t.subWhy, onClick = onSubscription)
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
    // Exact copy of Amir's target screenshot (2026-12-29): white rounded
    // card, icon + text rows, no per-row lines, thick light-gray group
    // bands, red delete rows. Persian texts and actions unchanged.
    val card = if (dark) Color(0xFF1C1C1E) else Color.White
    val ink = if (dark) Color.White else Color(0xFF111111)
    val red = Color(0xFFEE4444)
    val band = if (dark) Color(0xFF2C2C2E) else Color(0xFFEFF1F4)
    Box(modifier) {
        androidx.compose.animation.AnimatedVisibility(
            visible = true,
            enter = androidx.compose.animation.slideInVertically(
                animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.86f, stiffness = 420f),
                initialOffsetY = { it / 5 },
            ) + androidx.compose.animation.expandVertically(
                androidx.compose.animation.core.tween(320, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                clip = false,
            ) + androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(260, easing = androidx.compose.animation.core.FastOutSlowInEasing)),
            exit = androidx.compose.animation.slideOutVertically(
                animationSpec = androidx.compose.animation.core.tween(260, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                targetOffsetY = { it / 5 },
            ) + androidx.compose.animation.shrinkVertically(
                androidx.compose.animation.core.tween(260, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                clip = false,
            ) + androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(200, easing = androidx.compose.animation.core.FastOutSlowInEasing)),
        ) {
            Column(
                Modifier.width(264.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(card)
                    .padding(vertical = 6.dp),
            ) {
                @Composable
                fun item(
                    text: String,
                    icon: ImageVector,
                    danger: Boolean = false,
                    enabled: Boolean = true,
                    action: () -> Unit,
                ) {
                    val tone = if (danger) red else ink
                    Row(
                        Modifier.fillMaxWidth()
                            .clickable(remember { MutableInteractionSource() }, null, enabled = enabled, role = Role.Button, onClick = action)
                            .heightIn(min = 48.dp)
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .alpha(if (enabled) 1f else 0.35f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(icon, contentDescription = null, tint = tone, modifier = Modifier.size(20.dp))
                        Text(
                            text,
                            style = com.carbonvpn.app.ui.noir.NoirType.body(15.5.sp, FontWeight.Medium),
                            color = tone,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                @Composable
                fun band() = Box(Modifier.fillMaxWidth().height(6.dp).background(band))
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
                end()
            }
        },
    )
}

/** True while Add Server or any of its pages is open: the dock hides so it never falls over the page. */
object AddPageUi { var open by androidx.compose.runtime.mutableStateOf(false) }
