@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.carbonvpn.app.ui.servers

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carbonvpn.app.data.config.ConfigRepository
import com.carbonvpn.app.data.net.RoyaFree
import com.carbonvpn.app.ui.components.seated
import com.carbonvpn.app.ui.components.seatedCard
import com.carbonvpn.app.ui.components.seatedTextFieldColors
import com.carbonvpn.app.ui.platform.LocalPlatform
import com.carbonvpn.app.ui.settings.AiLook
import kotlinx.coroutines.launch

/** Roya Free (vc172): real guest HTTPS-proxy locations, no account. */
@Composable
internal fun RoyaFreePage(repository: ConfigRepository, onDismiss: () -> Unit, onSaved: () -> Unit) {
    val fa = Locale.current.language == "fa"
    val platform = LocalPlatform.current
    val look = AiLook.current()
    val scope = rememberCoroutineScope()
    var locations by remember { mutableStateOf<List<RoyaFree.Location>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var pinging by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var connecting by remember { mutableStateOf<String?>(null) }
    var selected by remember { mutableStateOf<String?>(null) }

    fun load() {
        if (busy) return
        busy = true; error = null
        scope.launch {
            runCatching {
                val guest = RoyaFree.guest(RoyaFree.Guest.decode(platform.royaFreeStore()))
                platform.setRoyaFreeStore(guest.encode())
                val locs = RoyaFree.locations(guest)
                if (locs.isEmpty()) throw IllegalStateException("لوکیشن رایگانی از Roya Free برنگشت؛ دوباره تلاش کن")
                guest to locs
            }.onSuccess { (guest, locs) ->
                locations = locs
                pinging = true
                runCatching { RoyaFree.pingLocations(guest, locs) }
                    .onSuccess { locations = it }
                pinging = false
            }.onFailure { error = it.message }
            busy = false
        }
    }
    LaunchedEffect(Unit) { load() }

    fun connect(loc: RoyaFree.Location) {
        if (connecting != null) return
        connecting = loc.region; error = null; selected = loc.region
        scope.launch {
            runCatching {
                val guest = RoyaFree.guest(RoyaFree.Guest.decode(platform.royaFreeStore()))
                platform.setRoyaFreeStore(guest.encode())
                val servers = RoyaFree.servers(guest, loc)
                // Fastest real TCP answer wins; dead hosts are dropped.
                var best: Pair<RoyaFree.ProxyServer, Long>? = null
                for (server in servers) {
                    val ms = runCatching {
                        com.carbonvpn.app.platform.tcpConnectMillis(server.host, server.port, 4_000)
                    }.getOrDefault(-1L)
                    if (ms >= 0 && (best == null || ms < best.second)) best = server to ms
                }
                val chosen = best?.first
                    ?: throw IllegalStateException("سرورهای ${loc.name} جواب ندادند؛ یک لوکیشن دیگر را امتحان کن")
                val name = "Roya Free ${loc.name}"
                val before = repository.profiles.value.map { it.id }.toSet()
                repository.importText(chosen.link(name), "engine:roya-free").getOrThrow()
                val added = repository.profiles.value.firstOrNull { it.id !in before }
                    ?: repository.profiles.value.firstOrNull { it.address == chosen.host && it.port == chosen.port }
                    ?: throw IllegalStateException("پروفایل Roya Free ساخته نشد")
                repository.setActive(added.id)
            }.onSuccess {
                platform.toast(if (fa) "سرور Roya Free فعال شد؛ برای اتصال دکمه اتصال را بزن" else "Roya Free server activated; tap Connect")
                onSaved()
            }.onFailure { error = it.message }
            connecting = null
        }
    }

    Column(
        Modifier.fillMaxSize().background(enginePageBackground())
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        com.carbonvpn.app.ui.components.ProvidePageBack(onDismiss) {
            com.carbonvpn.app.ui.noir.NoirTopBar(
                title = "Roya Free",
                subtitle = if (fa) "سرور رایگان بدون حساب؛ پروکسی HTTPS واقعی" else "Free servers, no account; real HTTPS proxy",
            )
        }
        Column(Modifier.fillMaxWidth().seatedCard().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                when {
                    busy -> if (fa) "در حال گرفتن لوکیشن‌های رایگان…" else "Fetching free locations…"
                    locations.isNotEmpty() -> if (fa) "${locations.size} لوکیشن رایگان" + (if (pinging) "؛ در حال تست پینگ واقعی…" else "") else "${locations.size} free locations"
                    else -> if (fa) "هنوز لوکیشنی گرفته نشده" else "No locations yet"
                },
                style = look.body.copy(fontWeight = FontWeight.SemiBold), color = look.text,
            )
            OutlinedTextField(
                query, { query = it }, singleLine = true,
                placeholder = { Text(if (fa) "جستجوی کشور یا شهر" else "Search country or city") },
                modifier = Modifier.fillMaxWidth().seated(), shape = RoundedCornerShape(28.dp),
                colors = seatedTextFieldColors(),
            )
            Button(
                onClick = { load() }, enabled = !busy,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0A84FF), contentColor = Color.White),
            ) { Text(if (busy) "…" else if (fa) "دریافت دوباره و تست پینگ" else "Fetch again and ping") }
            if (error != null) Text(error ?: "", color = MaterialTheme.colorScheme.error, style = look.body)
        }
        locations.filter {
            query.isBlank() || it.name.contains(query, true) || it.countryCode.equals(query.trim(), true)
        }.forEach { loc ->
            val isSelected = selected == loc.region
            Row(
                Modifier.fillMaxWidth().seatedCard()
                    .then(if (isSelected) Modifier.background(Color(0xFF0A84FF).copy(alpha = 0.14f), RoundedCornerShape(22.dp)) else Modifier)
                    .clickable(enabled = connecting == null, role = Role.Button) { connect(loc) }
                    .heightIn(min = 64.dp).padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(protonFlag(loc.countryCode), fontSize = 24.sp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(loc.name + if (isSelected) " ✓" else "",
                        style = look.body.copy(fontWeight = FontWeight.Bold),
                        color = if (isSelected) Color(0xFF0A84FF) else look.text)
                    Text(
                        "Roya Free · HTTPS" + when {
                            loc.pingMs >= 0 -> " · ${loc.pingMs} ms"
                            loc.pingMs == -1L -> if (fa) " · جواب نداد" else " · no answer"
                            else -> ""
                        },
                        style = look.body.copy(fontSize = 12.5.sp), color = look.soft,
                    )
                }
                Box(
                    Modifier.clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFF0A84FF))
                        .heightIn(min = 48.dp).padding(horizontal = 14.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        if (connecting == loc.region) "…" else if (fa) "فعال‌سازی" else "Activate",
                        color = Color.White,
                        style = look.body.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                    )
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
