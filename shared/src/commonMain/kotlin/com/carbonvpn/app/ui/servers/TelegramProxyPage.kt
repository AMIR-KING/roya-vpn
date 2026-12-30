@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.carbonvpn.app.ui.servers

import com.carbonvpn.app.ui.components.seatedCard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.carbonvpn.app.data.config.ConfigRepository
import com.carbonvpn.app.data.net.TelegramProxy
import com.carbonvpn.app.ui.platform.LocalPlatform
import com.carbonvpn.app.ui.settings.AiLook
import com.carbonvpn.app.ui.carbon.GuideStep
import com.carbonvpn.app.ui.carbon.GuideSteps
import com.carbonvpn.app.ui.theme.RoundedCornerShape
import kotlinx.coroutines.launch

private const val KEY_CHANNEL = "tgproxy.channel"

/** Full-screen Telegram proxies page: ready MTProto list. */
@Composable
internal fun TelegramProxyPage(repository: ConfigRepository, onDismiss: () -> Unit) {
    val fa = Locale.current.language == "fa"
    val platform = LocalPlatform.current
    val look = AiLook.current()
    val scope = rememberCoroutineScope()
    var tab by remember { mutableIntStateOf(0) }

    // Same Mozilla scaffold as every engine page (in-activity, dock visible,
    // status bar matches the page); the two tabs keep their own scroll.
    EnginePageShell(
        title = if (fa) "پروکسی‌های تلگرام" else "Telegram Proxies",
        onDismiss = onDismiss,
        scrollContent = true, // Roya vc49: full-page scroll so proxy cards below search are reachable
    ) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ReadyProxiesTab(repository, fa)
        }
    }
}

@Composable
private fun ProxyCard(look: AiLook, content: @Composable () -> Unit) {
    // Roya/Vc43: same card as the rest of the app (opaque surface,
    // thin border, 22dp corner, 16dp padding).
    Column(
        Modifier.fillMaxWidth().padding(vertical = 10.dp)
            .seatedCard().padding(16.dp),
    ) { content() }
}

@Composable
private fun ReadyProxiesTab(repository: ConfigRepository, fa: Boolean) {
    val platform = LocalPlatform.current
    val look = AiLook.current()
    val scope = rememberCoroutineScope()
    var channel by remember { mutableStateOf(repository.getExtra(KEY_CHANNEL) ?: "ProxyMTProto") }
    var proxies by remember { mutableStateOf<List<TelegramProxy.MtProxy>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var testing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var fetched by remember { mutableStateOf(false) }
    var sourceLabel by remember { mutableStateOf<String?>(null) }

    fun testAll(list: List<TelegramProxy.MtProxy>) {
        if (list.isEmpty()) return
        testing = true
        scope.launch {
            runCatching { TelegramProxy.pingAll(list) }
                .onSuccess { proxies = it }
                .onFailure { error = it.message }
            testing = false
        }
    }

    fun fetch() {
        if (loading) return
        loading = true; error = null; fetched = false
        repository.putExtra(KEY_CHANNEL, TelegramProxy.cleanChannelId(channel))
        scope.launch {
            runCatching { TelegramProxy.fetchFromChannel(channel) }
                .onSuccess { list ->
                    proxies = list; fetched = true
                    sourceLabel = if (fa) "زنده از کانال @${TelegramProxy.cleanChannelId(channel)}" else "Live from @${TelegramProxy.cleanChannelId(channel)}"
                    repository.putExtra("tgproxy.cache", TelegramProxy.serializeProxies(list))
                    testAll(list)
                }
                .onFailure {
                    // Never an empty list: last-good cache, then the bundled
                    // dated snapshot, both labeled with their source.
                    val cached = TelegramProxy.deserializeProxies(repository.getExtra("tgproxy.cache"))
                    if (cached.isNotEmpty()) {
                        proxies = cached; fetched = true
                        sourceLabel = if (fa) "لیست حافظه گوشی است (آخرین دریافت موفق)" else "This is the saved list from your phone (last successful fetch)"
                    } else {
                        proxies = TelegramProxy.snapshotProxies; fetched = true
                        sourceLabel = if (fa) "این لیست همراه برنامه است، گرفته‌شده در ${TelegramProxy.SNAPSHOT_DATE} از @ProxyMTProto" else "This is the bundled list taken ${TelegramProxy.SNAPSHOT_DATE} from @ProxyMTProto"
                    }
                    // Roya/Vc43: proxies are shown, so no red error —
                    // sourceLabel above clearly says which list this is.
                    error = null
                    testAll(proxies)
                }
            loading = false
        }
    }

    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(
            if (fa) "پروکسی‌ها عمومی‌اند و صاحبشان آی‌پی شما را می‌بیند؛ برای کار حساس استفاده نکنید."
            else "They are public and their owner sees your IP; do not use them for sensitive work.",
            style = look.body, color = look.soft,
        )
        Spacer(Modifier.height(12.dp))
        Spacer(Modifier.height(16.dp))
        ProxyCard(look) {
            Text(
                if (fa) "کانال تلگرام مبدأ پروکسی‌ها" else "Source Telegram channel",
                style = look.body.copy(fontWeight = FontWeight.SemiBold), color = look.text,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                if (fa) "کانال عمومی (Public)" else "Public channel",
                style = look.body.copy(fontSize = 12.5.sp), color = look.accent,
            )
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = channel, onValueChange = { channel = it },
                    placeholder = { Text(if (fa) "آیدی کانال تلگرام" else "Telegram channel id") },
                    singleLine = true, modifier = Modifier.weight(1f),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp), colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(focusedContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, unfocusedContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, disabledContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, focusedBorderColor = androidx.compose.ui.graphics.Color(0xFF0A84FF), unfocusedBorderColor = androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f)))
                Spacer(Modifier.width(10.dp))
                Button(onClick = { fetch() }, enabled = !loading, modifier = Modifier.heightIn(min = 52.dp), elevation = androidx.compose.material3.ButtonDefaults.buttonElevation(defaultElevation = 7.dp), border = androidx.compose.foundation.BorderStroke(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f)), colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = androidx.compose.ui.graphics.Color(0xFF0A84FF), contentColor = androidx.compose.ui.graphics.Color.White)) {
                    Text(if (loading) "…" else if (fa) "دریافت" else "Fetch")
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(if (fa) "کانال‌های پیشنهادی:" else "Suggested channels:", style = look.body.copy(fontSize = 12.5.sp), color = look.soft)
            Spacer(Modifier.height(6.dp))
            // Roya/Vc44: one even row — equal-width chips, no lone second
            // row and no empty space beside TelMTProto.
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TelegramProxy.suggestedChannels.forEach { suggested ->
                    val selected = TelegramProxy.cleanChannelId(channel) == suggested
                    Box(
                        Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(999.dp))
                            .background(if (selected) look.accent else look.fill)
                            .border(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f), RoundedCornerShape(999.dp))
                            .clickable { channel = suggested }
                            .padding(horizontal = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "@$suggested",
                            style = look.body.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                            color = if (selected) look.onAccent else look.text,
                            maxLines = 1, softWrap = false,
                        )
                    }
                }
            }
        }

        when {
            loading -> ProxyCard(look) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator()
                    Spacer(Modifier.width(12.dp))
                    Text(if (fa) "در حال گرفتن پروکسی‌ها از کانال…" else "Fetching proxies from the channel…", color = look.text, style = look.body)
                }
            }
            error != null && proxies.isEmpty() -> ProxyCard(look) {
                Text(
                    error ?: "",
                    color = MaterialTheme.colorScheme.error, style = look.body,
                )
                Spacer(Modifier.height(8.dp))
                Button(onClick = { fetch() }, elevation = androidx.compose.material3.ButtonDefaults.buttonElevation(defaultElevation = 7.dp), border = androidx.compose.foundation.BorderStroke(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f)), colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = androidx.compose.ui.graphics.Color(0xFF0A84FF), contentColor = androidx.compose.ui.graphics.Color.White)) { Text(if (fa) "تلاش دوباره" else "Retry") }
            }
            fetched && proxies.isEmpty() -> ProxyCard(look) {
                Text(
                    if (fa) "در این کانال پروکسی آماده‌ای پیدا نشد. یک کانال پیشنهادی دیگر را امتحان کنید."
                    else "No ready proxies found in this channel. Try another suggested channel.",
                    color = look.text, style = look.body,
                )
            }
            proxies.isNotEmpty() -> {
                val alive = proxies.count { it.pingMs >= 0 }
                if (error != null) ProxyCard(look) {
                    Text(error ?: "", color = MaterialTheme.colorScheme.error, style = look.body)
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { fetch() }, elevation = androidx.compose.material3.ButtonDefaults.buttonElevation(defaultElevation = 7.dp), border = androidx.compose.foundation.BorderStroke(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f)), colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = androidx.compose.ui.graphics.Color(0xFF0A84FF), contentColor = androidx.compose.ui.graphics.Color.White)) { Text(if (fa) "تلاش دوباره" else "Retry") }
                }
                ProxyCard(look) {
                    sourceLabel?.let { label ->
                        Text(label, style = look.body.copy(fontSize = 12.5.sp), color = look.accent)
                        Spacer(Modifier.height(6.dp))
                    }
                    Text(
                        if (fa) "${proxies.size} پروکسی آماده اتصال" + if (testing) "؛ در حال تست پینگ…" else "؛ $alive تا جواب دادند"
                        else "${proxies.size} proxies ready" + if (testing) "; testing ping…" else "; $alive answered",
                        style = look.body.copy(fontWeight = FontWeight.SemiBold), color = look.text,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (fa) "پروکسی‌ها مستقیماً با پروتکل MTProto و استتار TLS باز می‌شوند. با زدن «اتصال در تلگرام» اپلیکیشن تلگرام باز شده و پروکسی بلافاصله اضافه می‌شود."
                        else "Proxies open directly over MTProto with TLS camouflage. Connect in Telegram opens Telegram and adds the proxy at once.",
                        style = look.body.copy(fontSize = 13.sp, lineHeight = 20.sp), color = look.soft,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { testAll(proxies) }, enabled = !testing,
                            modifier = Modifier.weight(1f).height(52.dp), contentPadding = PaddingValues(horizontal = 4.dp),
                        elevation = androidx.compose.material3.ButtonDefaults.buttonElevation(defaultElevation = 7.dp), border = androidx.compose.foundation.BorderStroke(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f)), colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = androidx.compose.ui.graphics.Color(0xFF0A84FF), contentColor = androidx.compose.ui.graphics.Color.White)) { Text(if (fa) "تست همه" else "Test all", maxLines = 1, softWrap = false) }
                        OutlinedButton(
                            onClick = {
                                proxies = proxies.sortedWith(
                                    compareBy<TelegramProxy.MtProxy> { if (it.pingMs >= 0) 0 else 1 }
                                        .thenBy { it.pingMs },
                                )
                                platform.toast(if (fa) "سریع‌ترین‌ها اول آمدند" else "Fastest first")
                            },
                            modifier = Modifier.weight(1f).height(52.dp), contentPadding = PaddingValues(horizontal = 4.dp),
                        elevation = androidx.compose.material3.ButtonDefaults.buttonElevation(defaultElevation = 7.dp), border = androidx.compose.foundation.BorderStroke(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f)), colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(containerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White)) { Text(if (fa) "مرتب‌سازی" else "Sort", maxLines = 1, softWrap = false) }
                        OutlinedButton(
                            onClick = {
                                platform.copyToClipboard(proxies.joinToString("\n") { it.httpsLink })
                                platform.toast(if (fa) "همه لینک‌ها کپی شدند" else "All links copied")
                            },
                            modifier = Modifier.weight(1f).height(52.dp), contentPadding = PaddingValues(horizontal = 4.dp),
                        elevation = androidx.compose.material3.ButtonDefaults.buttonElevation(defaultElevation = 7.dp), border = androidx.compose.foundation.BorderStroke(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f)), colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(containerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White)) { Text(if (fa) "کپی همه" else "Copy all", maxLines = 1, softWrap = false) }
                    }
                }
                var proxyQuery by remember { mutableStateOf("") }
                OutlinedTextField(
                    value = proxyQuery,
                    onValueChange = { proxyQuery = it },
                    singleLine = true,
                    placeholder = { Text(if (fa) "جستجو در پروکسی‌ها…" else "Search proxies…") },
                    modifier = Modifier.fillMaxWidth(),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp), colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(focusedContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, unfocusedContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, disabledContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, focusedBorderColor = androidx.compose.ui.graphics.Color(0xFF0A84FF), unfocusedBorderColor = androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f)))
                Spacer(Modifier.height(10.dp))
                proxies.filter {
                    proxyQuery.isBlank() || it.server.contains(proxyQuery.trim(), ignoreCase = true)
                }.forEach { proxy ->
                    ProxyCard(look) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    proxy.server,
                                    style = look.body.copy(fontWeight = FontWeight.SemiBold),
                                    color = look.text, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    "${proxy.server}:${proxy.port}",
                                    style = look.body.copy(fontSize = 12.5.sp), color = look.soft,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                when {
                                    proxy.pingMs >= 0 -> "${proxy.pingMs} ms"
                                    proxy.pingMs == -1L -> if (fa) "جواب نداد" else "no answer"
                                    else -> "…"
                                },
                                style = look.body.copy(fontWeight = FontWeight.SemiBold),
                                color = if (proxy.pingMs >= 0) look.accent else look.soft,
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { platform.openUri(proxy.link) },
                                modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                            elevation = androidx.compose.material3.ButtonDefaults.buttonElevation(defaultElevation = 7.dp), border = androidx.compose.foundation.BorderStroke(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f)), colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = androidx.compose.ui.graphics.Color(0xFF0A84FF), contentColor = androidx.compose.ui.graphics.Color.White)) { Text(if (fa) "اتصال در تلگرام" else "Connect in Telegram") }
                            OutlinedButton(
                                onClick = {
                                    platform.copyToClipboard(proxy.httpsLink)
                                    platform.toast(if (fa) "لینک پروکسی کپی شد" else "Proxy link copied")
                                },
                                modifier = Modifier.heightIn(min = 52.dp),
                            elevation = androidx.compose.material3.ButtonDefaults.buttonElevation(defaultElevation = 7.dp), border = androidx.compose.foundation.BorderStroke(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f)), colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(containerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White)) { Text(if (fa) "کپی" else "Copy") }
                        }
                    }
                }
            }
            else -> ProxyCard(look) {
                Text(
                    if (fa) "کانال را انتخاب کنید و «دریافت» را بزنید تا پروکسی‌های آماده با پینگ واقعی بیایند."
                    else "Pick a channel and tap Fetch to get ready proxies with real ping.",
                    color = look.text, style = look.body,
                )
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
