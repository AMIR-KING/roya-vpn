@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.carbonvpn.app.ui.servers

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carbonvpn.app.data.config.ConfigRepository
import com.carbonvpn.app.ui.EngineFlowScaffold
import com.carbonvpn.app.ui.EngineStep
import com.carbonvpn.app.proton.ProtonEngine
import com.carbonvpn.app.platform.tcpConnectMillis
import com.carbonvpn.app.ui.components.seated
import com.carbonvpn.app.ui.components.seatedCard
import com.carbonvpn.app.ui.components.seatedTextFieldColors
import com.carbonvpn.app.ui.platform.LocalPlatform
import com.carbonvpn.app.ui.settings.AiLook
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

/**
 * Proton VPN with the user's own account (vc67): real SRP sign-in
 * (2FA when Proton asks), server list from the account API with
 * flags/search/ping, one tap registers a real WireGuard certificate
 * and activates the config. Stealth (TLS 443) runs on Proton's
 * official ProTUN core with the same account session.
 */
@Composable
internal fun ProtonPage(repository: ConfigRepository, onDismiss: () -> Unit, onSaved: () -> Unit) {
    val fa = Locale.current.language == "fa"
    val platform = LocalPlatform.current
    val look = AiLook.current()
    val scope = rememberCoroutineScope()

    var session by remember { mutableStateOf(ProtonEngine.Session.decode(platform.protonSession())) }
    var username by remember { mutableStateOf(session?.username.orEmpty()) }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var twoFactor by remember { mutableStateOf("") }
    var showTwoFactor by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    var servers by remember { mutableStateOf<List<ProtonEngine.Server>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    var freeOnly by remember { mutableStateOf(true) }
    var stealth by remember { mutableStateOf(true) }
    var pinging by remember { mutableStateOf(false) }
    var connectingName by remember { mutableStateOf<String?>(null) }
    var stepIndex by remember { mutableStateOf(0) }
    var showAuthModal by remember { mutableStateOf(false) }
    // vc172 Proton guest
    var guestServers by remember { mutableStateOf<List<ProtonEngine.Server>>(emptyList()) }
    var guestBusy by remember { mutableStateOf(false) }
    var guestQuery by remember { mutableStateOf("") }
    var guestTransport by remember { mutableStateOf("auto") }
    var guestChain by remember { mutableStateOf(false) }
    var guestSelected by remember { mutableStateOf<String?>(null) }
    var guestConnecting by remember { mutableStateOf<String?>(null) }
    var guestError by remember { mutableStateOf<String?>(null) }
    var browserOpened by remember { mutableStateOf(false) }

    fun saveSession(value: ProtonEngine.Session?) {
        session = value
        platform.setProtonSession(value?.encode())
    }

    fun loadServers(current: ProtonEngine.Session) {
        busy = true; error = null
        scope.launch {
            runCatching {
                if (servers.isEmpty()) servers = ProtonCache.servers
                var last: Throwable? = null
                repeat(3) { attempt ->
                    try {
                        val fetched = ProtonEngine.servers(session ?: current) { saveSession(it) }
                        ProtonCache.servers = fetched
                        return@runCatching fetched
                    } catch (e: ProtonEngine.SessionExpiredException) {
                        throw e
                    } catch (e: Throwable) {
                        last = e
                        if (attempt < 2) kotlinx.coroutines.delay(800L * (attempt + 1))
                    }
                }
                throw last ?: IllegalStateException("Proton server fetch failed")
            }.onSuccess { servers = it }
                .onFailure {
                    error = it.message
                    if (it is ProtonEngine.SessionExpiredException) {
                        // Dead refresh token: clear encrypted session and
                        // return to the sign-in form. The previously
                        // loaded server list stays visible.
                        saveSession(null)
                    }
                }
            busy = false
        }
    }

    LaunchedEffect(Unit) { session?.let { loadServers(it) } }
    // 2FA field appears only when Proton actually asks for it (or the
    // user opens it below); never a permanent third field.
    LaunchedEffect(error) {
        val raw = error.orEmpty()
        if (raw.contains("two-factor", true) || raw.contains("2FA", true)) showTwoFactor = true
    }

    fun signIn() {
        if (username.isBlank() || password.isBlank()) {
            platform.toast(if (fa) "نام کاربری و رمز Proton را وارد کن" else "Enter your Proton username and password")
            return
        }
        busy = true; error = null
        // Clear any stale stored session first so no old token/UID
        // can leak into the fresh SRP sign-in.
        saveSession(null)
        scope.launch {
            runCatching { ProtonEngine.signIn(username.trim(), password, twoFactor) }
                .onSuccess { signed ->
                    password = ""; twoFactor = ""
                    saveSession(signed)
                    loadServers(signed)
                }
                .onFailure { error = it.message }
            busy = false
        }
    }

    fun pingAll() {
        if (servers.isEmpty() || pinging) return
        pinging = true
        val current = servers
        scope.launch {
            val gate = Semaphore(16)
            val done = current.map { server ->
                async {
                    gate.withPermit {
                        val ms = runCatching { tcpConnectMillis(server.endpoint, 443, 3000) }
                            .getOrNull()?.takeIf { it >= 0 }
                        server.copy(pingMs = ms ?: -1L)
                    }
                }
            }.awaitAll()
            servers = done.sortedWith(
                compareBy<ProtonEngine.Server> { it.tier }
                    .thenBy { if (it.pingMs >= 0) 0 else 1 }
                    .thenBy { it.pingMs },
            )
            pinging = false
        }
    }

    fun connect(server: ProtonEngine.Server) {
        val current = session ?: return
        connectingName = server.name; error = null
        scope.launch {
            runCatching {
                if (stealth) {
                    // Register/refresh the persistent certificate now so a
                    // dead session fails here, not after tapping Connect.
                    val key = ProtonEngine.stealthKey(current) { saveSession(it) }
                    saveSession(key.session)
                    val added = repository.addProtonStealth(
                        settings = com.carbonvpn.app.domain.config.ProtonStealthProfile(
                            endpoint = server.endpoint,
                            publicKey = server.publicKey,
                            serverName = server.endpoint,
                            countryCode = server.countryCode,
                        ),
                        name = "Proton Stealth " + server.name,
                    )
                    repository.setActive(added.id)
                } else {
                    val (updated, config) = ProtonEngine.wireguardConfig(current, server) { saveSession(it) }
                    saveSession(updated)
                    val before = repository.profiles.value.map { it.id }.toSet()
                    repository.importText(config, "engine:proton").getOrThrow()
                    val added = repository.profiles.value.firstOrNull { it.id !in before }
                        ?: repository.profiles.value.firstOrNull { it.address == server.endpoint && it.port == 51820 }
                    if (added != null) repository.setActive(added.id)
                }
            }.onSuccess {
                platform.toast(
                    if (fa) "سرور Proton افزوده و فعال شد؛ برای اتصال دکمه اتصال را بزن"
                    else "Proton server added and activated; tap Connect",
                )
                onSaved()
            }.onFailure {
                error = it.message
                if (it is ProtonEngine.SessionExpiredException) {
                    saveSession(null)
                }
            }
            connectingName = null
        }
    }

    fun loadGuest() {
        if (guestBusy) return
        guestBusy = true; guestError = null
        scope.launch {
            runCatching {
                var guest = ProtonEngine.Session.decode(platform.protonGuestSession())
                if (guest == null) {
                    guest = ProtonEngine.guestSession()
                    platform.setProtonGuestSession(guest.encode())
                }
                try {
                    ProtonEngine.guestServers(guest) { platform.setProtonGuestSession(it.encode()) }
                } catch (e: ProtonEngine.SessionExpiredException) {
                    val fresh = ProtonEngine.guestSession()
                    platform.setProtonGuestSession(fresh.encode())
                    ProtonEngine.guestServers(fresh) { platform.setProtonGuestSession(it.encode()) }
                }
            }.onSuccess { list ->
                guestServers = list; ProtonCache.guestServers = list
                if (list.isEmpty()) guestError = "سرور رایگان مهمانی از Proton برنگشت؛ دوباره تلاش کن"
            }.onFailure {
                if (guestServers.isEmpty()) guestServers = ProtonCache.guestServers
                guestError = when {
                    it.message.orEmpty().contains("session expired", true) ->
                        "نشست مهمان Proton منقضی شده؛ دوباره «دریافت سرورهای مهمان» را بزن"
                    else -> it.message
                }
            }
            guestBusy = false
        }
    }

    fun connectGuest(server: ProtonEngine.Server) {
        if (guestConnecting != null) return
        guestConnecting = server.name; guestSelected = server.name; guestError = null
        scope.launch {
            runCatching {
                var guest = ProtonEngine.Session.decode(platform.protonGuestSession())
                    ?: ProtonEngine.guestSession().also { platform.setProtonGuestSession(it.encode()) }
                suspend fun makeProfile(useStealth: Boolean): String {
                    return if (useStealth) {
                        val key = ProtonEngine.stealthKey(guest) { platform.setProtonGuestSession(it.encode()) }
                        platform.setProtonGuestSession(key.session.encode())
                        guest = key.session
                        val added = repository.addProtonStealth(
                            settings = com.carbonvpn.app.domain.config.ProtonStealthProfile(
                                endpoint = server.endpoint,
                                publicKey = server.publicKey,
                                serverName = server.endpoint,
                                countryCode = server.countryCode,
                            ),
                            name = "Proton Guest Stealth " + server.name,
                        )
                        added.id
                    } else {
                        val (updated, config) = ProtonEngine.wireguardConfig(guest, server) {
                            platform.setProtonGuestSession(it.encode())
                        }
                        platform.setProtonGuestSession(updated.encode())
                        guest = updated
                        val before = repository.profiles.value.map { it.id }.toSet()
                        repository.importText(config, "engine:proton-guest").getOrThrow()
                        (repository.profiles.value.firstOrNull { it.id !in before }
                            ?: repository.profiles.value.firstOrNull {
                                it.address == server.endpoint && it.port == 51820
                            } ?: throw IllegalStateException("پروفایل مهمان Proton ساخته نشد")).id
                    }
                }
                // Auto = WireGuard UDP first, Stealth TLS 443 fallback
                // (IPv6 stays in the WireGuard allowed IPs / ProTUN).
                val profileId = when (guestTransport) {
                    "stealth" -> makeProfile(true)
                    "wireguard" -> makeProfile(false)
                    else -> try {
                        makeProfile(false)
                    } catch (e: Exception) {
                        if (e is ProtonEngine.SessionExpiredException) throw e
                        makeProfile(true)
                    }
                }
                if (guestChain) {
                    val outer = repository.profiles.value.firstOrNull { profile ->
                        val scheme = profile.carbonSettings()?.protocol.orEmpty()
                        profile.isAetherCarrier || scheme == "foxy" || scheme.startsWith("foxy")
                    } ?: throw IllegalStateException(
                        "برای زنجیره اول یک سرور Aether یا Firefox (Mozilla) فعال کن، بعد دوباره تلاش کن")
                    val chain = repository.addCrossChain(
                        innerId = profileId, outerId = outer.id,
                        name = "Proton Guest " + server.name + " via " + outer.name,
                    )
                    repository.setActive(chain.id)
                } else {
                    repository.setActive(profileId)
                }
            }.onSuccess {
                platform.toast(
                    if (fa) "سرور مهمان Proton فعال شد؛ برای اتصال دکمه اتصال را بزن"
                    else "Proton guest server activated; tap Connect")
                onSaved()
            }.onFailure {
                guestError = when {
                    it is ProtonEngine.SessionExpiredException ->
                        "نشست مهمان Proton منقضی شده؛ دوباره سرورهای مهمان را دریافت کن"
                    else -> it.message
                }
                if (it is ProtonEngine.SessionExpiredException) platform.setProtonGuestSession(null)
            }
            guestConnecting = null
        }
    }

    val protonSteps = listOf(
        EngineStep(
            if (fa) "با حساب خودت وارد شو" else "Sign in with your own account",
            if (fa) "نام کاربری و رمز Proton را در فرم پایین صفحه وارد کن؛ ورود واقعی با SRP است و رمز ارسال یا ذخیره نمی‌شود." else "Enter your Proton username and password in the form below; sign-in is real SRP and the password is neither sent nor stored.",
        ),
        EngineStep(
            if (fa) "کد تأیید دومرحله‌ای" else "Two-factor code",
            if (fa) "اگر حسابت تأیید دومرحله‌ای دارد، کد را هم در فرم وارد کن؛ اگر ندارد خالی بگذار." else "If your account uses 2FA, enter the code in the form too; otherwise leave it empty.",
        ),
        EngineStep(
            if (fa) "سرور را انتخاب و وصل شو" else "Pick a server and connect",
            if (fa) "سرورها از حساب خودت خوانده می‌شوند؛ یکی را انتخاب کن تا کانفیگ WireGuard واقعی ساخته و فعال شود، بعد دکمه اتصال را بزن." else "Servers come from your own account; pick one to register a real WireGuard config and activate it, then tap Connect.",
        ),
    )
    EngineFlowScaffold(
        title = "Proton VPN",
        subtitle = if (session == null) {
            if (fa) "با حساب خودت وارد شو" else "Sign in with your own account"
        } else if (fa) "حساب متصل است" else "Account connected",
        onBack = onDismiss,
        whyTitle = if (fa) "چرا Proton؟" else "Why Proton?",
        whyText = if (fa) "ورود واقعی با SRP است؛ رمز نه ارسال می‌شود نه ذخیره، فقط توکن نشست به‌صورت رمزنگاری‌شده روی گوشی می‌ماند. اتصال WireGuard واقعی روی UDP است."
            else "Sign-in is real SRP; the password is neither sent nor stored, only the session token is kept encrypted on the phone. The tunnel is real WireGuard over UDP.",
        guideSectionTitle = if (session == null) (if (fa) "فعال‌سازی، قدم به قدم" else "Activate, step by step") else "",
        steps = if (session == null) protonSteps else emptyList(),
        currentStep = stepIndex,
        stepIllustration = { step ->
            when (step) {
                0 -> com.carbonvpn.app.ui.EngineStepPreview("🛡️ Proton") {
                    com.carbonvpn.app.ui.EnginePreviewField("نام کاربری", "username")
                    com.carbonvpn.app.ui.EnginePreviewField("رمز عبور (SRP)", "••••••••")
                    com.carbonvpn.app.ui.EnginePreviewButton("ورود")
                }
                1 -> com.carbonvpn.app.ui.EngineStepPreview("کد دومرحله‌ای") {
                    com.carbonvpn.app.ui.EnginePreviewNote("کد برنامه احراز هویت را وارد کن")
                    com.carbonvpn.app.ui.EnginePreviewCodeBoxes(6)
                    com.carbonvpn.app.ui.EnginePreviewButton("تأیید")
                }
                else -> com.carbonvpn.app.ui.EngineStepPreview("سرور WireGuard") {
                    com.carbonvpn.app.ui.EnginePreviewRow("🖥️", "سرور رایگان", "از لیست واقعی پایین", "پینگ")
                    com.carbonvpn.app.ui.EnginePreviewButton("اتصال")
                }
            }
        },
        primaryButtonText = if (session == null) (if (fa) "ورود یا ساخت حساب" else "Sign in or create account") else "",
        nextButtonText = if (session == null) (if (stepIndex == protonSteps.lastIndex) (if (fa) "از اول" else "Again") else (if (fa) "مرحله بعد" else "Next")) else "",
        onPrimaryClick = { showAuthModal = true },
        showModal = showAuthModal && session == null,
        modalTitle = if (fa) "ورود به حساب Proton" else "Sign in to Proton",
        modalCloseText = if (fa) "بستن" else "Close",
        modalStepLabels = if (fa) listOf("نام کاربری", "رمز", "کد تأیید") else listOf("Username", "Password", "Code"),
        modalCurrentStep = if (twoFactor.isNotBlank()) 2 else if (password.isNotBlank()) 1 else 0,
        modalBannerText = if (fa) "ورود واقعی با SRP است؛ رمز ارسال یا ذخیره نمی‌شود. حساب مشترک یا ورود با Google وجود ندارد." else "Sign-in is real SRP; the password is neither sent nor stored. There is no shared account or Google sign-in.",
        modalBodyTitle = if (fa) "با حساب خودت وارد شو" else "Sign in with your own account",
        modalNumberedSteps = if (fa) listOf("در صفحه رسمی Proton وارد شو یا ثبت‌نام کن", "حساب یا کد تأیید را کامل کن", "وقتی ورود موفق شد با بنر پایین به برنامه برگرد و سرور را انتخاب کن") else listOf("Enter your Proton username and password", "Add the 2FA code if your account uses it", "Pick a WireGuard server and connect"),
        modalNoteText = error.orEmpty(),
        modalPrimaryButtonText = if (busy) "…" else if (error != null) (if (fa) "تلاش دوباره" else "Try again") else (if (fa) "ورود" else "Sign in"),
        modalSecondaryButtonText = if (fa) "ساخت حساب در سایت رسمی Proton" else "Create an account on the official Proton site",
        onModalPrimaryClick = { if (!busy) signIn() },
        modalOfficialButtonText = if (fa) "باز کردن صفحه رسمی Proton در مرورگر" else "Open the official Proton page in the browser",
        onModalOfficialClick = { browserOpened = true; platform.openUri("https://account.protonvpn.com/signup") },
        modalBrowserButtonText = if (fa) "باز کردن مرورگر" else "Open browser",
        onModalBrowserClick = { browserOpened = true; platform.openUri("https://account.protonvpn.com/signup") },
        modalInternalLinkText = if (fa) "ورود با روش داخلی (SRP)" else "Sign in with the internal method (SRP)",
        onModalInternalClick = { showAuthModal = false },
        showReturnBanner = browserOpened,
        returnBannerText = if (fa) "بازگشت به Roya VPN — وقتی ورود در سایت رسمی کامل شد اینجا بزن" else "Back to Roya VPN — tap here when sign-in on the official site is done",
        onReturnBannerClick = { browserOpened = false; session?.let { loadServers(it) } },
        onModalSecondaryClick = { browserOpened = true; platform.openUri("https://account.protonvpn.com/signup") },
        onModalClose = { showAuthModal = false },
        modalContent = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(username, { username = it }, singleLine = true,
                    label = { Text(if (fa) "نام کاربری" else "Username") },
                    modifier = Modifier.fillMaxWidth().seated(), shape = RoundedCornerShape(28.dp), colors = seatedTextFieldColors())
                OutlinedTextField(password, { password = it }, singleLine = true,
                    label = { Text(if (fa) "رمز عبور" else "Password") },
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                    trailingIcon = { TextButton(onClick = { showPassword = !showPassword }, modifier = Modifier.heightIn(min = 48.dp)) { Text(if (showPassword) (if (fa) "مخفی" else "Hide") else (if (fa) "نمایش" else "Show")) } },
                    modifier = Modifier.fillMaxWidth().seated(), shape = RoundedCornerShape(28.dp), colors = seatedTextFieldColors())
                if (showTwoFactor || twoFactor.isNotBlank()) {
                    OutlinedTextField(twoFactor, { twoFactor = it.filter { c -> c.isDigit() } }, singleLine = true,
                        label = { Text(if (fa) "کد تأیید دومرحله‌ای" else "2FA code") },
                        modifier = Modifier.fillMaxWidth().seated(), shape = RoundedCornerShape(28.dp), colors = seatedTextFieldColors())
                } else {
                    TextButton(onClick = { showTwoFactor = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(if (fa) "کد تأیید دومرحله‌ای دارم" else "I have a 2FA code")
                    }
                }
            }
        },
        onNextClick = { stepIndex = if (stepIndex == protonSteps.lastIndex) 0 else stepIndex + 1 },
        noAccountTitle = if (session == null) (if (fa) "بدون حساب می‌شود؟" else "Can it work without an account?") else "",
        noAccountText = if (session == null) (if (fa) "بله؛ پایین صفحه «سرورهای مهمان Proton» بدون حساب سرورهای رایگان واقعی را می‌دهد. برای سرورهای Plus با حساب خودت وارد شو."
            else "Yes; Proton guest servers below give real free servers without an account. Sign in for Plus servers.") else "",
        // No scaffold account card: extraContent below is the single
        // account/server surface (was duplicated).
        accountSectionTitle = "",
        emailLabel = "", emailValue = "", countLabel = "", countValue = "",
        refreshButtonText = "", logoutButtonText = "",
        troubleshootingTitle = if (fa) "اگر کار نکرد" else "If it does not work",
        troubleshootingText = if (fa) "Stealth با هسته رسمی ProTUN پروتون روی TLS 443 کار می‌کند و از همان حساب و گواهی پایدار تو استفاده می‌کند. اگر داده رد نشود، برنامه متصل اعلام نمی‌کند و مرحله خطا را در لاگ Roya/Proton می‌نویسد. این برنامه رسمی Proton نیست و ممکن است بعداً قطع شود یا حسابت محدود شود. اگر نشست منقضی شد، دوباره وارد شو."
            else "Stealth uses Proton's official ProTUN core over TLS 443 with your account and persistent certificate. If no data passes, Roya does not claim connected and logs the failing stage under Roya/ProtonEngine. This is not an official Proton client and may stop working or get the account restricted. If the session expires, sign in again.",
        extraContent = {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.fillMaxWidth().seatedCard().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (session == null) {
                    OutlinedTextField(
                        username, { username = it },
                        label = { Text(if (fa) "نام کاربری یا ایمیل" else "Username or email") }, singleLine = true,
                        modifier = Modifier.fillMaxWidth().seated(), shape = RoundedCornerShape(28.dp),
                        colors = seatedTextFieldColors(),
                    )
                    OutlinedTextField(
                        password, { password = it },
                        label = { Text(if (fa) "رمز عبور" else "Password") }, singleLine = true,
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                    trailingIcon = { TextButton(onClick = { showPassword = !showPassword }, modifier = Modifier.heightIn(min = 48.dp)) { Text(if (showPassword) (if (fa) "مخفی" else "Hide") else (if (fa) "نمایش" else "Show")) } },
                        modifier = Modifier.fillMaxWidth().seated(), shape = RoundedCornerShape(28.dp),
                        colors = seatedTextFieldColors(),
                    )
                    if (showTwoFactor || twoFactor.isNotBlank()) {
                        OutlinedTextField(
                            twoFactor, { twoFactor = it.filter { c -> c.isDigit() } },
                            label = { Text(if (fa) "کد تأیید دومرحله‌ای" else "2FA code") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().seated(), shape = RoundedCornerShape(28.dp),
                            colors = seatedTextFieldColors(),
                        )
                    } else {
                        TextButton(onClick = { showTwoFactor = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text(if (fa) "کد تأیید دومرحله‌ای دارم" else "I have a 2FA code")
                        }
                    }
                    Button(
                        onClick = { signIn() },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0A84FF), contentColor = Color.White),
                    ) { Text(if (busy) "…" else if (fa) "ورود به Proton" else "Sign in to Proton") }
                    OutlinedButton(
                        onClick = { platform.openUri("https://account.protonvpn.com/signup") },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) { Text(if (fa) "حساب نداری؟ ساخت حساب در سایت رسمی Proton" else "No account? Create one on the official Proton site") }
                } else {
                    Text(
                        (session?.username?.takeIf { it.isNotBlank() } ?: "Proton") +
                            if (servers.isNotEmpty()) " · ${servers.size} " + (if (fa) "سرور" else "servers") else "",
                        style = look.body.copy(fontWeight = FontWeight.SemiBold), color = look.text,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { session?.let { loadServers(it) } }, enabled = !busy,
                            modifier = Modifier.weight(1f).height(52.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0A84FF), contentColor = Color.White),
                        ) { Text(if (busy) "…" else if (fa) "به‌روزرسانی سرورها" else "Refresh servers") }
                        OutlinedButton(
                            onClick = {
                                val current = session
                                saveSession(null); servers = emptyList(); password = ""
                                if (current != null) scope.launch { ProtonEngine.signOut(current) }
                            },
                            modifier = Modifier.weight(1f).height(52.dp),
                        ) { Text(if (fa) "خروج از حساب" else "Sign out") }
                    }
                }
                if (error != null) {
                    val raw = error.orEmpty()
                    val shown = if (fa && raw.contains("session expired", true))
                        "نشست Proton منقضی شده؛ دوباره وارد شو."
                    else if (fa && (raw.contains("two-factor", true) || raw.contains("2FA", true)))
                        "Proton کد تأیید دومرحله‌ای می‌خواهد؛ کد را وارد کن و دوباره ورود را بزن."
                    else if (fa && (raw.contains("Can't reach", true) || raw.contains("non-JSON", true) ||
                            raw.contains("timeout", true) || raw.contains("Unable to resolve", true))
                    ) "به سرور Proton وصل نشد (خطای شبکه/TLS). اول با سایفون وصل شو، بعد دوباره تلاش کن."
                    else raw
                    Text(shown, color = MaterialTheme.colorScheme.error, style = look.body)
                    OutlinedButton(
                        onClick = {
                            val current = session
                            if (current != null) loadServers(current) else signIn()
                        },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) { Text(if (fa) "تلاش دوباره" else "Retry") }
                }
            }

            // vc172 Proton guest: no login, real free logicals.
            Column(Modifier.fillMaxWidth().seatedCard().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    if (fa) "سرورهای مهمان Proton" else "Proton guest servers",
                    style = look.body.copy(fontWeight = FontWeight.Bold), color = look.text,
                )
                Text(
                    when {
                        guestBusy -> if (fa) "در حال گرفتن سرورهای رایگان مهمان…" else "Fetching guest free servers…"
                        guestServers.isNotEmpty() -> if (fa) "${guestServers.size} سرور رایگان مهمان، بدون ورود به حساب"
                            else "${guestServers.size} guest free servers, no sign-in"
                        else -> if (fa) "بدون حساب، سرورهای رایگان واقعی Proton را بگیر"
                            else "Get real Proton free servers without an account"
                    },
                    style = look.body.copy(fontSize = 12.5.sp), color = look.soft,
                )
                Button(
                    onClick = { loadGuest() }, enabled = !guestBusy,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0A84FF), contentColor = Color.White),
                ) { Text(if (guestBusy) "…" else if (fa) "دریافت سرورهای مهمان" else "Fetch guest servers") }
                if (guestError != null) Text(guestError ?: "", color = MaterialTheme.colorScheme.error, style = look.body)
                if (guestServers.isNotEmpty()) {
                    OutlinedTextField(
                        guestQuery, { guestQuery = it }, singleLine = true,
                        placeholder = { Text(if (fa) "جستجوی کشور، شهر یا سرور" else "Search country, city or server") },
                        modifier = Modifier.fillMaxWidth().seated(), shape = RoundedCornerShape(28.dp),
                        colors = seatedTextFieldColors(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "auto" to (if (fa) "خودکار" else "Auto"),
                            "stealth" to (if (fa) "فقط Stealth TLS 443" else "Stealth TLS 443 only"),
                            "wireguard" to (if (fa) "فقط WireGuard UDP" else "WireGuard UDP only"),
                        ).forEach { (key, label) ->
                            FilterChip(
                                selected = guestTransport == key,
                                onClick = { guestTransport = key },
                                label = { Text(label, fontSize = 12.sp) },
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(if (fa) "زنجیره Aether/Firefox" else "Aether/Firefox chain",
                                style = look.body.copy(fontWeight = FontWeight.SemiBold), color = look.text)
                            Text(if (fa) "اول از Aether یا Firefox رد شو، بعد Proton" else "Go through Aether or Firefox first, then Proton",
                                style = look.body.copy(fontSize = 12.5.sp), color = look.soft)
                        }
                        Switch(checked = guestChain, onCheckedChange = { guestChain = it })
                    }
                }
            }
            if (guestServers.isNotEmpty()) {
                guestServers.filter { server ->
                    guestQuery.isBlank() || server.name.contains(guestQuery, true) ||
                        server.city.contains(guestQuery, true) ||
                        server.countryCode.equals(guestQuery.trim(), true)
                }.forEach { server ->
                    val isSelected = guestSelected == server.name
                    Row(
                        Modifier.fillMaxWidth().seatedCard()
                            .then(if (isSelected) Modifier.background(Color(0xFF0A84FF).copy(alpha = 0.14f), RoundedCornerShape(22.dp)) else Modifier)
                            .clickable(enabled = guestConnecting == null, role = androidx.compose.ui.semantics.Role.Button) {
                                connectGuest(server)
                            }
                            .heightIn(min = 64.dp).padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(protonFlag(server.countryCode), fontSize = 24.sp)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(server.name + if (isSelected) " ✓" else "",
                                style = look.body.copy(fontWeight = FontWeight.Bold),
                                color = if (isSelected) Color(0xFF0A84FF) else look.text)
                            Text(
                                "WireGuard · Stealth" +
                                    (if (server.city.isNotBlank()) " · ${server.city}" else "") +
                                    " · ${server.load}%" +
                                    when {
                                        server.pingMs >= 0 -> " · ${server.pingMs} ms"
                                        server.pingMs == -1L -> if (fa) " · جواب نداد" else " · no answer"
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
                                if (guestConnecting == server.name) "…" else if (fa) "فعال‌سازی" else "Activate",
                                color = Color.White,
                                style = look.body.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                            )
                        }
                    }
                }
            }

            if (session != null) {
                Column(Modifier.fillMaxWidth().seatedCard().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        query, { query = it },
                        placeholder = { Text(if (fa) "جستجوی کشور، شهر یا سرور" else "Search country, city or server") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().seated(), shape = RoundedCornerShape(28.dp),
                        colors = seatedTextFieldColors(),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                if (fa) "Stealth (TLS 443)" else "Stealth (TLS 443)",
                                style = look.body.copy(fontWeight = FontWeight.SemiBold), color = look.text,
                            )
                            Text(
                                if (fa) "هسته رسمی ProTUN پروتون" else "Official Proton ProTUN core",
                                style = look.body.copy(fontSize = 12.5.sp), color = look.soft,
                            )
                        }
                        Switch(checked = stealth, onCheckedChange = { stealth = it })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (fa) "فقط سرورهای رایگان" else "Free servers only",
                            style = look.body.copy(fontWeight = FontWeight.SemiBold), color = look.text,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(checked = freeOnly, onCheckedChange = { freeOnly = it })
                    }
                    Button(
                        onClick = { pingAll() }, enabled = !pinging && servers.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0A84FF), contentColor = Color.White),
                    ) { Text(if (pinging) "…" else if (fa) "پینگ همه و مرتب‌سازی سریع‌ترین" else "Ping all and sort by fastest") }
                }
                val shown = servers.filter { server ->
                    (!freeOnly || server.tier == 0) &&
                        (query.isBlank() || server.name.contains(query, true) ||
                            server.city.contains(query, true) ||
                            server.countryCode.equals(query.trim(), true))
                }
                shown.forEach { server ->
                    val canConnect = connectingName == null && server.pingMs != -1L
                    Row(
                        Modifier.fillMaxWidth().seatedCard()
                            .clickable(enabled = canConnect, role = Role.Button) { connect(server) }
                            .heightIn(min = 64.dp).padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(protonFlag(server.countryCode), fontSize = 24.sp)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(server.name, style = look.body.copy(fontWeight = FontWeight.Bold), color = look.text)
                            Text(
                                "Proton" +
                                    (if (server.city.isNotBlank()) " · ${server.city}" else "") +
                                    (if (server.tier == 0) " · " + (if (fa) "رایگان" else "Free") else " · Plus") +
                                    " · ${server.load}% · " + if (stealth) "Stealth" else "WireGuard",
                                style = look.body.copy(fontSize = 12.5.sp, lineHeight = 17.sp), color = look.soft,
                            )
                            if (server.pingMs != -2L) Text(
                                when {
                                    server.pingMs >= 0 -> "${server.pingMs} ms"
                                    server.pingMs == -1L -> if (fa) "جواب نداد" else "no answer"
                                    else -> ""
                                },
                                style = look.body.copy(fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
                                color = when {
                                    server.pingMs in 0..199 -> Color(0xFF34C759)
                                    server.pingMs in 200..499 -> Color(0xFFFF9F0A)
                                    server.pingMs >= 500 -> Color(0xFFFF3B30)
                                    else -> look.soft
                                },
                            )
                        }
                        Box(
                            Modifier.clip(RoundedCornerShape(999.dp))
                                .background(if (canConnect) Color(0xFF0A84FF) else look.soft.copy(alpha = 0.35f))
                                .heightIn(min = 48.dp).padding(horizontal = 14.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                if (connectingName == server.name) "…" else if (fa) "فعال‌سازی" else "Activate",
                                color = Color.White,
                                style = look.body.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
        },
    )
}

internal fun protonFlag(code: String): String {
    val c = code.uppercase().let { if (it == "UK") "GB" else it }
    if (c.length != 2 || c.any { it !in 'A'..'Z' }) return "🌐"
    return c.map { ch -> buildString { append(0xD83C.toChar()); append((0xDDE6 + (ch - 'A')).toChar()) } }
        .joinToString("")
}

private object ProtonCache { var servers: List<ProtonEngine.Server> = emptyList(); var guestServers: List<ProtonEngine.Server> = emptyList() }
