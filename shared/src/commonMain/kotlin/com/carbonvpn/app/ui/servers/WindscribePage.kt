@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, kotlin.io.encoding.ExperimentalEncodingApi::class)
package com.carbonvpn.app.ui.servers

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.decodeToImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carbonvpn.app.core.LogBus
import com.carbonvpn.app.data.config.ConfigRepository
import com.carbonvpn.app.ui.EngineFlowScaffold
import com.carbonvpn.app.ui.EngineStep
import com.carbonvpn.app.data.net.Windscribe
import com.carbonvpn.app.platform.tcpConnectMillis
import com.carbonvpn.app.ui.components.seated
import com.carbonvpn.app.ui.components.seatedCard
import com.carbonvpn.app.ui.components.seatedTextFieldColors
import com.carbonvpn.app.ui.platform.LocalPlatform
import com.carbonvpn.app.ui.settings.AiLook
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlin.io.encoding.Base64
import kotlin.math.roundToInt

/**
 * Windscribe with the user's own account (vc61): sign in (2FA + slider
 * captcha when Windscribe asks), server list with flags/search/ping,
 * one tap builds a real WireGuard config (vc64, sing-box wireguard
 * endpoint, UDP passes) and activates it.
 */
@Composable
internal fun WindscribePage(repository: ConfigRepository, onDismiss: () -> Unit, onSaved: () -> Unit) {
    val fa = Locale.current.language == "fa"
    val platform = LocalPlatform.current
    val look = AiLook.current()
    val scope = rememberCoroutineScope()

    var session by remember { mutableStateOf(platform.windscribeSession()) }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var twoFactor by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var captcha by remember { mutableStateOf<Windscribe.Captcha?>(null) }
    var authToken by remember { mutableStateOf<String?>(null) }
    var captchaSolution by remember { mutableStateOf<Int?>(null) }
    var trailX by remember { mutableStateOf<List<Int>>(emptyList()) }
    var trailY by remember { mutableStateOf<List<Int>>(emptyList()) }

    var account by remember { mutableStateOf<Windscribe.Account?>(null) }
    var servers by remember { mutableStateOf<List<Windscribe.Server>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    var pinging by remember { mutableStateOf(false) }
    var connectingName by remember { mutableStateOf<String?>(null) }
    var stepIndex by remember { mutableStateOf(0) }
    var showAuthModal by remember { mutableStateOf(false) }
    var browserOpened by remember { mutableStateOf(false) }

    fun loadServers(hash: String) {
        busy = true; error = null
        scope.launch {
            runCatching {
                // vc63: cached servers first, retry fetch with backoff.
                if (servers.isEmpty()) servers = WindscribeCache.servers
                var last: Throwable? = null
                repeat(3) { attempt ->
                    try {
                        val acc = Windscribe.account(hash)
                        account = acc
                        val fetched = Windscribe.servers(acc).filter { acc.premium || !it.proOnly }
                        WindscribeCache.servers = fetched
                        return@runCatching fetched
                    } catch (e: Throwable) {
                        last = e
                        if (attempt < 2) kotlinx.coroutines.delay(800L * (attempt + 1))
                    }
                }
                throw last ?: IllegalStateException("Windscribe server fetch failed")
            }.onSuccess { servers = it }
                .onFailure {
                    error = it.message
                    // Keep the previously loaded server list and the
                    // session; a network/TLS failure is retryable and
                    // must not wipe what already loaded.
                }
            busy = false
        }
    }

    var signIn: () -> Unit = {}
    LaunchedEffect(Unit) { session?.let { loadServers(it) } }
    LaunchedEffect(captcha) {
        if (captcha != null) {
            kotlinx.coroutines.delay(75_000)
            if (captcha != null && session == null && !busy) {
                captcha = null; authToken = null; captchaSolution = null; trailX = emptyList(); trailY = emptyList()
                signIn()
            }
        }
    }

    fun finishSignIn() {
        if (captcha != null && (captchaSolution == null || captchaSolution == 0 || trailX.isEmpty())) {
            platform.toast(if (fa) "اول تکه کپچا را سر جایش بگذار" else "Solve the captcha first")
            return
        }
        busy = true; error = null
        scope.launch {
            runCatching {
                Windscribe.createSession(
                    username.trim(), password, authToken,
                    captchaSolution, trailX.ifEmpty { null }, trailY.ifEmpty { null },
                    twoFactor.ifBlank { null },
                )
            }.onSuccess { acc ->
                password = ""
                captcha = null; authToken = null; captchaSolution = null
                session = acc.sessionHash
                platform.setWindscribeSession(acc.sessionHash)
                account = acc
                loadServers(acc.sessionHash)
            }.onFailure {
                LogBus.append("ROYA-LOG Windscribe: sign-in failed: " + it.message)
                error = it.message
                if (captcha != null) {
                    captcha = null; authToken = null; captchaSolution = null; trailX = emptyList(); trailY = emptyList()
                    busy = false; signIn(); return@launch
                }
            }
            busy = false
        }
    }

    signIn = {
        if (username.isBlank() || password.isBlank()) {
            platform.toast(if (fa) "نام کاربری و رمز Windscribe را وارد کن" else "Enter your Windscribe username and password")
        } else {
            busy = true; error = null
            scope.launch {
                runCatching { Windscribe.requestAuth(username.trim(), password) }
                    .onSuccess { step ->
                        authToken = step.token
                        if (step.captcha == null) finishSignIn()
                        else { LogBus.append("ROYA-LOG Windscribe: captcha shown"); captcha = step.captcha; busy = false }
                    }
                    .onFailure { LogBus.append("ROYA-LOG Windscribe: requestAuth failed: " + it.message); error = it.message; busy = false }
            }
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
                        val ms = server.hosts.take(2).mapNotNull { host ->
                            runCatching { tcpConnectMillis(host, 443, 3000) }.getOrNull()?.takeIf { it >= 0 }
                        }.minOrNull()
                        server.copy(pingMs = ms ?: -1L)
                    }
                }
            }.awaitAll()
            servers = done.sortedWith(
                compareBy<Windscribe.Server> { if (it.pingMs >= 0) 0 else 1 }.thenBy { it.pingMs },
            )
            pinging = false
        }
    }

    fun connect(server: Windscribe.Server) {
        val hash = session ?: return
        connectingName = server.name; error = null
        scope.launch {
            runCatching {
                val host = server.hosts.first()
                val config = Windscribe.wireguardConfig(hash, server)
                val before = repository.profiles.value.map { it.id }.toSet()
                repository.importText(config, "engine:windscribe").getOrThrow()
                val added = repository.profiles.value.firstOrNull { it.id !in before }
                    ?: repository.profiles.value.firstOrNull { it.name.startsWith("Windscribe") }
                if (added != null) repository.setActive(added.id)
            }.onSuccess {
                platform.toast(
                    if (fa) "سرور Windscribe افزوده و فعال شد؛ برای اتصال دکمه اتصال را بزن"
                    else "Windscribe server added and activated; tap Connect",
                )
                onSaved()
            }.onFailure { error = it.message }
            connectingName = null
        }
    }

    val windscribeSteps = listOf(
        EngineStep(
            if (fa) "با حساب خودت وارد شو" else "Sign in with your own account",
            if (fa) "نام کاربری و رمز Windscribe را در فرم پایین صفحه وارد کن؛ رمز ذخیره نمی‌شود." else "Enter your Windscribe username and password in the form below; the password is never stored.",
        ),
        EngineStep(
            if (fa) "کپچا و کد دومرحله‌ای" else "Captcha and 2FA",
            if (fa) "اگر Windscribe کپچای لغزنده یا کد دومرحله‌ای خواست، همان‌جا در فرم انجامش بده و دوباره ورود را بزن." else "If Windscribe asks for the slider captcha or a 2FA code, do it right in the form and sign in again.",
        ),
        EngineStep(
            if (fa) "سرور را انتخاب و وصل شو" else "Pick a server and connect",
            if (fa) "سرورها از حساب خودت خوانده می‌شوند؛ یکی را انتخاب کن تا کانفیگ WireGuard واقعی ساخته و فعال شود، بعد دکمه اتصال را بزن." else "Servers come from your own account; pick one to build a real WireGuard config and activate it, then tap Connect.",
        ),
    )
    EngineFlowScaffold(
        title = "Windscribe",
        subtitle = if (session == null) {
            if (fa) "با حساب خودت وارد شو" else "Sign in with your own account"
        } else if (fa) "حساب متصل است" else "Account connected",
        onBack = onDismiss,
        whyTitle = if (fa) "چرا Windscribe؟" else "Why Windscribe?",
        whyText = if (fa) "با حساب خودت وارد می‌شوی؛ رمز ذخیره نمی‌شود و فقط نشست به‌صورت رمزنگاری‌شده روی گوشی می‌ماند. اتصال WireGuard واقعی روی sing-box است و UDP هم رد می‌شود."
            else "Sign in with your own account; the password is never stored and only the session is kept encrypted on the phone. The tunnel is real WireGuard on sing-box and UDP passes.",
        guideSectionTitle = if (session == null) (if (fa) "فعال‌سازی، قدم به قدم" else "Activate, step by step") else "",
        steps = if (session == null) windscribeSteps else emptyList(),
        currentStep = stepIndex,
        stepIllustration = { step ->
            when (step) {
                0 -> com.carbonvpn.app.ui.EngineStepPreview("🌬️ Windscribe") {
                    com.carbonvpn.app.ui.EnginePreviewField("نام کاربری", "username")
                    com.carbonvpn.app.ui.EnginePreviewField("رمز عبور", "••••••••")
                    com.carbonvpn.app.ui.EnginePreviewNote("کپچای لغزنده را کامل کن")
                    com.carbonvpn.app.ui.EnginePreviewSlider()
                }
                1 -> com.carbonvpn.app.ui.EngineStepPreview("کد 2FA و نوع حساب") {
                    com.carbonvpn.app.ui.EnginePreviewCodeBoxes(6)
                    com.carbonvpn.app.ui.EnginePreviewRow("👤", "نوع حساب", "رایگان یا Pro، از خود حساب", "")
                }
                else -> com.carbonvpn.app.ui.EngineStepPreview("سرور WireGuard") {
                    com.carbonvpn.app.ui.EnginePreviewRow("🖥️", "سرور", "از لیست واقعی پایین", "پینگ")
                    com.carbonvpn.app.ui.EnginePreviewButton("اتصال")
                }
            }
        },
        primaryButtonText = if (session == null) (if (fa) "ورود یا ساخت حساب" else "Sign in or create account") else "",
        nextButtonText = if (session == null) (if (stepIndex == windscribeSteps.lastIndex) (if (fa) "از اول" else "Again") else (if (fa) "مرحله بعد" else "Next")) else "",
        onPrimaryClick = { showAuthModal = true },
        showModal = showAuthModal && session == null,
        modalTitle = if (fa) "ورود به حساب Windscribe" else "Sign in to Windscribe",
        modalCloseText = if (fa) "بستن" else "Close",
        modalStepLabels = if (fa) listOf("نام کاربری", "رمز/کپچا", "کد تأیید") else listOf("Username", "Password/CAPTCHA", "Code"),
        modalCurrentStep = if (twoFactor.isNotBlank()) 2 else if (password.isNotBlank() || captcha != null) 1 else 0,
        modalBannerText = if (fa) "اگر حساب نداری، در سایت رسمی Windscribe بساز و برگرد به برنامه؛ اینجا وارد شو. ورود با Google وجود ندارد." else "If you have no account, create one on the official Windscribe site and come back to the app to sign in here. There is no Google sign-in.",
        modalBodyTitle = if (fa) "با حساب خودت وارد شو" else "Sign in with your own account",
        modalNumberedSteps = if (fa) listOf("در صفحه رسمی Windscribe وارد شو یا ثبت‌نام کن", "حساب یا کد تأیید را کامل کن", "وقتی ورود موفق شد با بنر پایین به برنامه برگرد و سرور را انتخاب کن") else listOf("Enter your username and password", "Solve the slider CAPTCHA", "Add your 2FA code if you use it, then pick a server"),
        modalNoteText = error.orEmpty(),
        modalPrimaryButtonText = if (busy) "…" else if (error != null) (if (fa) "تلاش دوباره" else "Try again") else (if (fa) "ورود" else "Sign in"),
        modalSecondaryButtonText = if (fa) "ساخت حساب در سایت رسمی Windscribe" else "Create an account on the official Windscribe site",
        onModalPrimaryClick = { if (!busy) { if (captcha != null) finishSignIn() else signIn() } },
        modalOfficialButtonText = if (fa) "باز کردن صفحه رسمی Windscribe در مرورگر" else "Open the official Windscribe page in the browser",
        onModalOfficialClick = { browserOpened = true; platform.openUri("https://windscribe.com/signup") },
        modalBrowserButtonText = if (fa) "باز کردن مرورگر" else "Open browser",
        onModalBrowserClick = { browserOpened = true; platform.openUri("https://windscribe.com/signup") },
        modalInternalLinkText = if (fa) "ورود با روش داخلی (کپچا)" else "Sign in with the internal method (CAPTCHA)",
        onModalInternalClick = { showAuthModal = false },
        showReturnBanner = browserOpened,
        returnBannerText = if (fa) "بازگشت به Roya VPN — وقتی ورود در سایت رسمی کامل شد اینجا بزن" else "Back to Roya VPN — tap here when sign-in on the official site is done",
        onReturnBannerClick = { browserOpened = false; session?.let { loadServers(it) } },
        onModalSecondaryClick = { browserOpened = true; platform.openUri("https://windscribe.com/signup") },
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
                    trailingIcon = { TextButton(onClick = { showPassword = !showPassword }) { Text(if (showPassword) (if (fa) "مخفی" else "Hide") else (if (fa) "نمایش" else "Show")) } },
                    modifier = Modifier.fillMaxWidth().seated(), shape = RoundedCornerShape(28.dp), colors = seatedTextFieldColors())
                OutlinedTextField(twoFactor, { twoFactor = it.filter { c -> c.isDigit() } }, singleLine = true,
                    label = { Text(if (fa) "کد تأیید دومرحله‌ای (اگر داری)" else "2FA code (if you use it)") },
                    modifier = Modifier.fillMaxWidth().seated(), shape = RoundedCornerShape(28.dp), colors = seatedTextFieldColors())
                captcha?.let { cap ->
                    WindscribeCaptcha(cap, captchaSolution) { solution, xs, ys ->
                        captchaSolution = solution; trailX = xs; trailY = ys
                    }
                }
            }
        },
        onNextClick = { stepIndex = if (stepIndex == windscribeSteps.lastIndex) 0 else stepIndex + 1 },
        noAccountTitle = if (session == null) (if (fa) "بدون حساب می‌شود؟" else "Can it work without an account?") else "",
        noAccountText = if (session == null) (if (fa) "نه؛ سرورهای Windscribe فقط با حساب خودت کار می‌کنند و حساب مشترک یا کلید آماده‌ای در برنامه نیست. اگر حساب نداری، از دکمه ساخت حساب در فرم پایین، در سایت رسمی Windscribe بساز."
            else "No; Windscribe servers work only with your own account and there is no shared account or ready key in the app. If you have no account, create one on the official Windscribe site from the button in the form below.") else "",
        accountSectionTitle = if (session != null) (if (fa) "حساب و سرورها" else "Account and servers") else "",
        emailLabel = if (fa) "حساب" else "Account",
        emailValue = if (session != null) {
            if (account?.premium == true) (if (fa) "حساب Pro" else "Pro account")
            else if (account != null) (if (fa) "حساب رایگان" else "Free account")
            else (if (fa) "حساب متصل است" else "Account connected")
        } else "",
        countLabel = if (fa) "سرورها" else "Servers",
        countValue = if (session != null && servers.isNotEmpty()) servers.size.toString() else "",
        refreshButtonText = if (session != null) (if (fa) "به‌روزرسانی سرورها" else "Refresh servers") else "",
        logoutButtonText = if (session != null) (if (fa) "خروج از حساب" else "Sign out") else "",
        onRefreshClick = { session?.let { loadServers(it) } },
        onLogoutClick = {
            val hash = session
            session = null; account = null; servers = emptyList()
            platform.setWindscribeSession(null)
            if (hash != null) scope.launch { Windscribe.signOut(hash) }
        },
        troubleshootingTitle = if (fa) "اگر کار نکرد" else "If it does not work",
        troubleshootingText = if (fa) "این اتصال رسمی Windscribe نیست و ممکن است بعداً قطع شود یا حسابت محدود شود. اگر کپچا خطا داد، کپچای تازه خودکار گرفته می‌شود و فرم پاک نمی‌شود. اگر به سرور Windscribe وصل نشد، یک بار با VPN دیگر و یک بار بدون آن تلاش کن."
            else "This is not an official Windscribe client and may stop working or get the account restricted. If the captcha fails, a fresh one is fetched automatically and the form is kept. If Windscribe cannot be reached, try once with another VPN and once without.",
        extraContent = {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.fillMaxWidth().seatedCard().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (session == null) {
                    OutlinedTextField(
                        username, { username = it },
                        label = { Text(if (fa) "نام کاربری" else "Username") }, singleLine = true,
                        modifier = Modifier.fillMaxWidth().seated(), shape = RoundedCornerShape(28.dp),
                        colors = seatedTextFieldColors(),
                    )
                    OutlinedTextField(
                        password, { password = it },
                        label = { Text(if (fa) "رمز عبور" else "Password") }, singleLine = true,
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                    trailingIcon = { TextButton(onClick = { showPassword = !showPassword }) { Text(if (showPassword) (if (fa) "مخفی" else "Hide") else (if (fa) "نمایش" else "Show")) } },
                        modifier = Modifier.fillMaxWidth().seated(), shape = RoundedCornerShape(28.dp),
                        colors = seatedTextFieldColors(),
                    )
                    OutlinedTextField(
                        twoFactor, { twoFactor = it.filter { c -> c.isDigit() } },
                        label = { Text(if (fa) "کد تأیید دومرحله‌ای (اگر داری)" else "2FA code (if you use it)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().seated(), shape = RoundedCornerShape(28.dp),
                        colors = seatedTextFieldColors(),
                    )
                    captcha?.let { cap ->
                        Text(
                            if (fa) "تکه را بکش و سر جایش بگذار، بعد ورود را بزن" else "Drag the piece into place, then sign in",
                            style = look.body.copy(fontSize = 12.5.sp), color = look.soft,
                        )
                        WindscribeCaptcha(cap, captchaSolution) { solution, xs, ys ->
                            captchaSolution = solution; trailX = xs; trailY = ys
                        }
                    }
                    Button(
                        onClick = { if (captcha != null) finishSignIn() else signIn() },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0A84FF), contentColor = Color.White),
                    ) { Text(if (busy) "…" else if (fa) "ورود" else "Sign in") }
                    // vc62-windscribe-signup-v1: official signup in the
                    // browser; returning to the app keeps this login page.
                    OutlinedButton(
                        onClick = { platform.openUri("https://windscribe.com/signup") },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                    ) { Text(if (fa) "ساخت حساب در سایت رسمی Windscribe" else "Create account on the official Windscribe site") }
                    Text(
                        if (fa) "حساب نداری؟ در سایت رسمی بساز، بعد برگرد همین‌جا وارد شو." else "No account yet? Create one on the official site, then come back here to sign in.",
                        style = look.body.copy(fontSize = 12.5.sp), color = look.soft,
                    )
                } else {
                    Text(
                        (if (account?.premium == true) if (fa) "حساب Pro" else "Pro account"
                        else if (fa) "حساب رایگان" else "Free account") +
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
                                val hash = session
                                session = null; account = null; servers = emptyList()
                                platform.setWindscribeSession(null)
                                if (hash != null) scope.launch { Windscribe.signOut(hash) }
                            },
                            modifier = Modifier.weight(1f).height(52.dp),
                        ) { Text(if (fa) "خروج از حساب" else "Sign out") }
                    }
                }
                if (error != null) {
                    // vc62-windscribe-error-fa-v1: Persian, honest, retryable.
                    val raw = error.orEmpty()
                    val shown = if (fa && raw.contains("مرحله")) raw
                    else if (fa && (raw.contains("TLS", true) || raw.contains("SSL", true) ||
                            raw.contains("Can't reach", true) || raw.contains("non-JSON", true) ||
                            raw.contains("HTTP ", true) || raw.contains("parse", true) ||
                            raw.contains("timeout", true) || raw.contains("Unable to resolve", true))
                    ) "به سرور Windscribe وصل نشد (خطای شبکه/TLS). اول با سایفون وصل شو، بعد دوباره تلاش کن."
                    else raw
                    Text(shown, color = MaterialTheme.colorScheme.error, style = look.body)
                    OutlinedButton(
                        onClick = {
                            val hash = session
                            if (hash != null) loadServers(hash)
                            else if (captcha != null) finishSignIn() else signIn()
                        },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) { Text(if (fa) "تلاش دوباره" else "Retry") }
                }
            }

            if (session != null) {
                Column(Modifier.fillMaxWidth().seatedCard().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        query, { query = it },
                        placeholder = { Text(if (fa) "جستجوی کشور یا شهر" else "Search country or city") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().seated(), shape = RoundedCornerShape(28.dp),
                        colors = seatedTextFieldColors(),
                    )
                    Button(
                        onClick = { pingAll() }, enabled = !pinging && servers.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0A84FF), contentColor = Color.White),
                    ) { Text(if (pinging) "…" else if (fa) "پینگ همه و مرتب‌سازی سریع‌ترین" else "Ping all and sort by fastest") }
                }
                val shown = servers.filter {
                    query.isBlank() || it.name.contains(query, true) || it.countryCode.equals(query.trim(), true)
                }
                shown.forEach { server ->
                    Column(Modifier.fillMaxWidth().seatedCard().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(windscribeFlag(server.countryCode), fontSize = 26.sp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    server.name, style = look.body.copy(fontWeight = FontWeight.Bold),
                                    color = look.text, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    "Windscribe" + if (server.proOnly) " · Pro" else "",
                                    style = look.body.copy(fontSize = 12.5.sp), color = look.soft,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                when {
                                    server.pingMs >= 0 -> "${server.pingMs} ms"
                                    server.pingMs == -1L -> if (fa) "جواب نداد" else "no answer"
                                    else -> ""
                                },
                                style = look.body.copy(fontWeight = FontWeight.Bold),
                                color = when {
                                    server.pingMs in 0..199 -> Color(0xFF34C759)
                                    server.pingMs in 200..499 -> Color(0xFFFF9F0A)
                                    server.pingMs >= 500 -> Color(0xFFFF3B30)
                                    else -> look.soft
                                },
                            )
                        }
                        Button(
                            onClick = { connect(server) },
                            enabled = connectingName == null && server.pingMs != -1L,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0A84FF), contentColor = Color.White),
                        ) {
                            Text(
                                if (connectingName == server.name) "…"
                                else if (fa) "افزودن و فعال‌کردن" else "Add & activate",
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

private fun windscribeFlag(code: String): String {
    val c = code.uppercase().let { if (it == "UK") "GB" else it }
    if (c.length != 2 || c.any { it !in 'A'..'Z' }) return "🌐"
    return c.map { ch -> buildString { append(0xD83C.toChar()); append((0xDDE6 + (ch - 'A')).toChar()) } }
        .joinToString("")
}

/** Slider captcha: coordinates are reported in Windscribe's 221-unit space. */
@Composable
private fun WindscribeCaptcha(
    captcha: Windscribe.Captcha,
    sharedSolution: Int?,
    onSolved: (solution: Int, trailX: List<Int>, trailY: List<Int>) -> Unit,
) {
    val bg = remember(captcha.backgroundB64) {
        runCatching { Base64.decode(captcha.backgroundB64).decodeToImageBitmap() }.getOrNull()
    }
    val piece = remember(captcha.sliderB64) {
        runCatching { Base64.decode(captcha.sliderB64).decodeToImageBitmap() }.getOrNull()
    }
    if (bg == null || piece == null) return
    val density = LocalDensity.current
    var boxWidthPx by remember { mutableStateOf(0) }
    var pieceX by remember(captcha) { mutableStateOf(0f) } // in 221 units
    // Modal and form render the same challenge: keep both pieces in sync
    // with the one shared solution instead of two independent positions.
    LaunchedEffect(sharedSolution) {
        // sharedSolution is in original image pixels; pieceX is in
        // 221 units. Convert back or the piece jumps off-screen.
        val target = (sharedSolution?.toFloat() ?: 0f) * (221f / bg.width)
        if (kotlin.math.abs(target - pieceX) > 0.5f) pieceX = target
    }
    val trailX = remember(captcha) { mutableStateListOf<Int>() }
    val trailY = remember(captcha) { mutableStateListOf<Int>() }
    val scale = 221f / bg.width
    val bgHeightUnits = bg.height * scale
    val pieceWidthUnits = piece.width * scale
    val pieceHeightUnits = piece.height * scale
    val unitPx = if (boxWidthPx > 0) boxWidthPx / 221f else 1f
    val totalHeightDp = with(density) { ((bgHeightUnits + 52f) * unitPx).toDp() }

    // Captcha coordinates are LTR: in the app's RTL layout the piece
    // started at the right edge and dragging left kept solution=0,
    // so Windscribe always answered Invalid CAPTCHA. Force LTR here.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
    Box(
        Modifier.fillMaxWidth().height(totalHeightDp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (com.carbonvpn.app.ui.theme.LocalAppDarkTheme.current) Color(0xFF101828) else Color(0xFFEAF3FF))
            .onSizeChanged { boxWidthPx = it.width }
            .pointerInput(captcha, boxWidthPx) {
                if (boxWidthPx <= 0) return@pointerInput
                val unit = boxWidthPx / 221f
                detectHorizontalDragGestures(
                    onDragStart = { trailX.clear(); trailY.clear() },
                    onDragEnd = {
                        // Server expects solution in ORIGINAL image pixels
                        // (221-unit x / scale), trail stays in 221 units.
                        // Sending 221 units made every answer ~half.
                        val sol = (pieceX / scale).roundToInt()
                        if (trailX.lastOrNull() != pieceX.roundToInt()) {
                            trailX.add(pieceX.roundToInt())
                            trailY.add((captcha.top * scale).roundToInt())
                        }
                        LogBus.append("ROYA-LOG Windscribe: captcha drag end pieceX=" + pieceX + " solPx=" + sol + " scale=" + scale + " bgW=" + bg.width + " trail=" + trailX.size + " top=" + captcha.top)
                        onSolved(sol, trailX.toList(), trailY.toList())
                    },
                ) { change, dragX ->
                    change.consume()
                    pieceX = (pieceX + dragX / unit).coerceIn(0f, 221f - pieceWidthUnits)
                    val xUnits = pieceX.roundToInt()
                    if (trailX.lastOrNull() != xUnits) {
                        trailX.add(xUnits)
                        // Real pointer Y in captcha units (constant Y
                        // looks like a bot trail to the server).
                        trailY.add((change.position.y / unit).roundToInt().coerceIn(0, bgHeightUnits.roundToInt()))
                    }
                    if (trailX.size > 50) { trailX.removeAt(0); trailY.removeAt(0) }
                }
            },
    ) {
        Image(
            bg, contentDescription = null, contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxWidth()
                .height(with(density) { (bgHeightUnits * unitPx).toDp() }),
        )
        Image(
            piece, contentDescription = null, contentScale = ContentScale.FillBounds,
            modifier = Modifier
                .offset { IntOffset((pieceX * unitPx).roundToInt(), (captcha.top * scale * unitPx).roundToInt()) }
                .size(
                    with(density) { (pieceWidthUnits * unitPx).toDp() },
                    with(density) { (pieceHeightUnits * unitPx).toDp() },
                ),
        )
        Box(
            Modifier
                .offset {
                    IntOffset(
                        ((pieceX + pieceWidthUnits / 2f - 16f) * unitPx).roundToInt(),
                        ((bgHeightUnits + 10f) * unitPx).roundToInt(),
                    )
                }
                .size(with(density) { (32f * unitPx).toDp() })
                .clip(CircleShape)
                .background(Color(0xFF0A84FF)),
        )
    }
    }
}


private object WindscribeCache { var servers: List<Windscribe.Server> = emptyList() }
