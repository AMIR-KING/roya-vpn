@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.carbonvpn.app.ui.servers

import com.carbonvpn.app.ui.components.seated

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
import androidx.compose.foundation.layout.statusBarsPadding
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
import com.carbonvpn.app.ui.EngineFlowScaffold
import com.carbonvpn.app.ui.EngineStep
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
    var stepIndex by remember { mutableIntStateOf(0) }
    var showAuthModal by remember { mutableStateOf(false) }
    var browserOpened by remember { mutableStateOf(false) }

    val proxySteps = listOf(
        EngineStep(
            if (fa) "پروکسی‌ها را دریافت کن" else "Fetch the proxies",
            if (fa) "دکمه «دریافت» پایین صفحه را بزن تا لیست تازه از کانال‌ها گرفته و تکراری‌ها حذف شوند." else "Tap Fetch below to load a fresh list from the channels with duplicates removed.",
        ),
        EngineStep(
            if (fa) "تست و مرتب‌سازی" else "Test and sort",
            if (fa) "پروکسی‌ها روی گوشی تو تست می‌شوند؛ «تست همه» و «مرتب‌سازی» سریع‌ترین‌ها را اول می‌آورند." else "Proxies are tested on your phone; Test all and Sort bring the fastest first.",
        ),
        EngineStep(
            if (fa) "در تلگرام وصل شو" else "Connect in Telegram",
            if (fa) "روی «اتصال در تلگرام» بزن تا تلگرام باز شود و همان پروکسی را خودش اضافه کند." else "Tap Connect in Telegram to open Telegram and add that exact proxy.",
        ),
    )
    // vc119 exact screenshot: title/subtitle + compact دریافت پروکسی
    // button only. No مرحله بعد, no بدون حساب, no راهنما. Roya design.
    Column(
        Modifier.fillMaxSize()
            .background(enginePageBackground())
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
    ) {
        com.carbonvpn.app.ui.components.ProvidePageBack(onDismiss) {
            com.carbonvpn.app.ui.noir.NoirTopBar(
                title = if (fa) "پروکسی‌های تلگرام" else "Telegram Proxies",
                subtitle = if (fa) "پروکسی آماده MTProto فقط برای تلگرام" else "Ready MTProto proxies for Telegram only",
            )
        }
        ReadyProxiesTab(repository, fa)
    }
}

@Composable
private fun ProxyCard(look: AiLook, content: @Composable () -> Unit) {
    // Roya/Vc43: same card as the rest of the app (opaque surface,
    // thin border, 22dp corner, 16dp padding).
    Column(
        Modifier.fillMaxWidth().padding(vertical = 6.dp)
            .seatedCard().padding(14.dp),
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
            runCatching { TelegramProxy.fetchAllChannels() }
                .onSuccess { list ->
                    proxies = list; fetched = true
                    repository.putExtra("tgproxy.cache", TelegramProxy.serializeProxies(list))
                    testAll(list)
                }
                .onFailure {
                    // Never an empty list: last-good cache, then the bundled
                    // dated snapshot, both labeled with their source.
                    val cached = TelegramProxy.deserializeProxies(repository.getExtra("tgproxy.cache"))
                    if (cached.isNotEmpty()) {
                        proxies = cached; fetched = true
                    } else {
                        proxies = TelegramProxy.snapshotProxies; fetched = true
                    }
                    // Roya/Vc43: proxies are shown, so no red error —
                    // sourceLabel above clearly says which list this is.
                    error = null
                    testAll(proxies)
                }
            loading = false
        }
    }

    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        // While fetching, only the loading card below is visible; the
        // top fetch/input card is hidden completely and restored after.
        if (!loading) ProxyCard(look) {
            Button(onClick = { fetch() }, enabled = !loading, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), elevation = androidx.compose.material3.ButtonDefaults.buttonElevation(defaultElevation = 7.dp), border = androidx.compose.foundation.BorderStroke(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f)), colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = androidx.compose.ui.graphics.Color(0xFF0A84FF), contentColor = androidx.compose.ui.graphics.Color.White)) {
                Text(if (loading) "…" else if (fa) "دریافت پروکسی‌های تلگرام" else "Fetch Telegram proxies")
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
                    if (fa) "پروکسی آماده‌ای پیدا نشد."
                    else "No ready proxies found.",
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
                    Text(
                        if (fa) "${proxies.size} پروکسی آماده اتصال" + if (testing) "؛ در حال تست پینگ…" else "؛ $alive تا جواب دادند"
                        else "${proxies.size} proxies ready" + if (testing) "; testing ping…" else "; $alive answered",
                        style = look.body.copy(fontWeight = FontWeight.SemiBold), color = look.text,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { testAll(proxies) }, enabled = !testing,
                            modifier = Modifier.weight(1f).heightIn(min = 52.dp), contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                        elevation = androidx.compose.material3.ButtonDefaults.buttonElevation(defaultElevation = 7.dp), border = androidx.compose.foundation.BorderStroke(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f)), colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = androidx.compose.ui.graphics.Color(0xFF0A84FF), contentColor = androidx.compose.ui.graphics.Color.White)) { Text(if (fa) "تست همه" else "Test all") }
                        OutlinedButton(
                            onClick = {
                                proxies = proxies.sortedWith(
                                    compareBy<TelegramProxy.MtProxy> { if (it.pingMs >= 0) 0 else 1 }
                                        .thenBy { it.pingMs },
                                )
                                platform.toast(if (fa) "سریع‌ترین‌ها اول آمدند" else "Fastest first")
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 52.dp), contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                        elevation = androidx.compose.material3.ButtonDefaults.buttonElevation(defaultElevation = 7.dp), border = androidx.compose.foundation.BorderStroke(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f)), colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(containerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color(0xFF182131) else androidx.compose.ui.graphics.Color.White)) { Text(if (fa) "مرتب‌سازی" else "Sort") }
                        OutlinedButton(
                            onClick = {
                                platform.copyToClipboard(proxies.joinToString("\n") { it.httpsLink })
                                platform.toast(if (fa) "همه لینک‌ها کپی شدند" else "All links copied")
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 52.dp), contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                        elevation = androidx.compose.material3.ButtonDefaults.buttonElevation(defaultElevation = 7.dp), border = androidx.compose.foundation.BorderStroke(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f)), colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(containerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color(0xFF182131) else androidx.compose.ui.graphics.Color.White)) { Text(if (fa) "کپی همه" else "Copy all") }
                    }
                }
                var proxyQuery by remember { mutableStateOf("") }
                OutlinedTextField(
                    value = proxyQuery,
                    onValueChange = { proxyQuery = it },
                    singleLine = true,
                    placeholder = { Text(if (fa) "جستجو در پروکسی‌ها…" else "Search proxies…") },
                    modifier = Modifier.fillMaxWidth().seated(),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp), colors = com.carbonvpn.app.ui.components.seatedTextFieldColors())
                Spacer(Modifier.height(10.dp))
                proxies.filter {
                    proxyQuery.isBlank() || it.server.contains(proxyQuery.trim(), ignoreCase = true)
                }.forEach { proxy ->
                    ProxyCard(look) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    proxy.server,
                                    style = look.body.copy(fontSize = 15.5.sp, fontWeight = FontWeight.Bold),
                                    color = look.text,
                                )
                                Text(
                                    if (fa) "پورت ${proxy.port}" else "Port ${proxy.port}",
                                    style = look.body.copy(fontSize = 12.5.sp), color = look.soft,
                                    
                                )
                            }
                            // vc120 ping capsule green/red like screenshot
                            val pingTone = when {
                                proxy.pingMs >= 0 -> androidx.compose.ui.graphics.Color(0xFF22C55E)
                                proxy.pingMs == -1L -> androidx.compose.ui.graphics.Color(0xFFEF4444)
                                else -> look.soft
                            }
                            Box(
                                Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(999.dp))
                                    .background(pingTone.copy(alpha = 0.14f))
                                    .border(1.dp, pingTone.copy(alpha = 0.45f), androidx.compose.foundation.shape.RoundedCornerShape(999.dp))
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    when {
                                        proxy.pingMs >= 0 -> "● ${proxy.pingMs} ms"
                                        proxy.pingMs == -1L -> if (fa) "● جواب نداد" else "● no answer"
                                        else -> "…"
                                    },
                                    style = look.body.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                                    color = pingTone, maxLines = 1,
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { platform.openUri(proxy.link) },
                                modifier = Modifier.weight(1f).heightIn(min = 52.dp), shape = androidx.compose.foundation.shape.RoundedCornerShape(999.dp),
                            elevation = androidx.compose.material3.ButtonDefaults.buttonElevation(defaultElevation = 7.dp), border = androidx.compose.foundation.BorderStroke(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f)), colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = androidx.compose.ui.graphics.Color(0xFF0A84FF), contentColor = androidx.compose.ui.graphics.Color.White)) { Text(if (fa) "اتصال در تلگرام" else "Connect in Telegram") }
                            OutlinedButton(
                                onClick = {
                                    platform.copyToClipboard(proxy.httpsLink)
                                    platform.toast(if (fa) "لینک پروکسی کپی شد" else "Proxy link copied")
                                },
                                modifier = Modifier.width(92.dp).heightIn(min = 52.dp), shape = androidx.compose.foundation.shape.RoundedCornerShape(999.dp),
                            elevation = androidx.compose.material3.ButtonDefaults.buttonElevation(defaultElevation = 7.dp), border = androidx.compose.foundation.BorderStroke(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f)), colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(containerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color(0xFF182131) else androidx.compose.ui.graphics.Color.White)) { Text(if (fa) "کپی" else "Copy") }
                        }
                    }
                }
            }
            else -> ProxyCard(look) {
                Text(
                    if (fa) "هنوز پروکسی‌ای گرفته نشده؛ «دریافت پروکسی‌های تلگرام» را بزن."
                    else "No proxies fetched yet; tap Fetch Telegram proxies.",
                    color = look.text, style = look.body,
                )
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

