@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.carbonvpn.app.ui.servers

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carbonvpn.app.data.config.ConfigRepository
import com.carbonvpn.app.ui.EngineFlowScaffold
import com.carbonvpn.app.ui.EngineStep
import com.carbonvpn.app.ui.components.seated
import com.carbonvpn.app.ui.components.seatedCard
import com.carbonvpn.app.ui.components.seatedTextFieldColors
import com.carbonvpn.app.ui.platform.LocalPlatform
import com.carbonvpn.app.ui.settings.AiLook
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

private data class UrLoc(val id: String, val name: String, val city: String, val country: String, val cc: String, val providers: Long)

/** URnetwork official SDK page (vc68): instant guest account, real quota,
 *  real locations, core settings that the SDK actually exposes. */
@Composable
internal fun UrnetworkPage(repository: ConfigRepository, onDismiss: () -> Unit, onSaved: () -> Unit) {
    val fa = Locale.current.language == "fa"
    val platform = LocalPlatform.current
    val look = AiLook.current()
    val scope = rememberCoroutineScope()
    var account by remember { mutableStateOf("") }
    var hasAccount by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var quota by remember { mutableStateOf<Pair<Long, Long>?>(null) }
    var locations by remember { mutableStateOf<List<UrLoc>>(emptyList()) }
    var apiMs by remember { mutableStateOf<Long?>(null) }
    var query by remember { mutableStateOf("") }
    var seedShown by remember { mutableStateOf<String?>(null) }
    var recoverText by remember { mutableStateOf("") }
    var showRecover by remember { mutableStateOf(false) }
    var showPersonal by remember { mutableStateOf(false) } // vc122 collapsed default
    var showCore by remember { mutableStateOf(false) }
    var personal by remember { mutableStateOf(false) }
    var loginUser by remember { mutableStateOf("") }
    var loginPass by remember { mutableStateOf("") }
    var loginOtp by remember { mutableStateOf("") }
    var settings by remember { mutableStateOf(mapOf<String, Boolean>()) }
    var stepIndex by remember { mutableStateOf(0) }
    var showAuthModal by remember { mutableStateOf(false) }

    fun parseLocations(raw: String) {
        val root = Json.parseToJsonElement(raw).jsonObject
        apiMs = root["apiMs"]?.jsonPrimitive?.content?.toLongOrNull()
        locations = root["locations"]?.jsonArray?.map { el ->
            val o = el.jsonObject
            UrLoc(
                o["id"]?.jsonPrimitive?.content ?: "", o["name"]?.jsonPrimitive?.content ?: "",
                o["city"]?.jsonPrimitive?.content ?: "", o["country"]?.jsonPrimitive?.content ?: "",
                o["countryCode"]?.jsonPrimitive?.content ?: "",
                o["providers"]?.jsonPrimitive?.content?.toLongOrNull() ?: 0,
            )
        }?.filter { it.id.isNotBlank() } ?: emptyList()
    }

    // vc72: refresh is single-flight and each section fails on its own, so
    // a quota error cannot hide locations/settings and overlapping refreshes
    // (page open + 60s timer + retry tap) cannot pile onto the SDK process.
    // Failures land in the existing error area below; the UI is unchanged.
    var refreshing by remember { mutableStateOf(false) }
    fun refresh() {
        if (refreshing) return
        refreshing = true; busy = true; error = null
        scope.launch {
            try {
                val state = Json.parseToJsonElement(platform.urnetwork("state")).jsonObject
                account = state["account"]?.jsonPrimitive?.content ?: ""
                hasAccount = state["hasAccount"]?.jsonPrimitive?.content == "true"
                personal = state["personal"]?.jsonPrimitive?.content == "true"
                if (hasAccount) {
                    runCatching {
                        val q = Json.parseToJsonElement(platform.urnetwork("quota")).jsonObject
                        quota = (q["startBytes"]?.jsonPrimitive?.content?.toLongOrNull() ?: 0) to
                            (q["balanceBytes"]?.jsonPrimitive?.content?.toLongOrNull() ?: 0)
                    }.onFailure { if (error == null) error = it.message }
                    runCatching {
                        parseLocations(platform.urnetwork("locations", query))
                    }.onFailure { if (error == null) error = it.message }
                    runCatching {
                        val st = Json.parseToJsonElement(platform.urnetwork("settings")).jsonObject
                        settings = st.mapValues { it.value.jsonPrimitive.content == "true" }
                    }.onFailure { if (error == null) error = it.message }
                }
            } catch (t: Throwable) {
                if (t is kotlin.coroutines.cancellation.CancellationException) throw t
                error = t.message ?: if (fa) "خطای URnetwork" else "URnetwork error"
            } finally {
                refreshing = false; busy = false
            }
        }
    }
    LaunchedEffect(Unit) { refresh() }
    LaunchedEffect(hasAccount) {
        while (hasAccount) { delay(60_000); if (!busy) refresh() }
    }
    DisposableEffect(Unit) { onDispose { platform.urnetworkSecure(false) } }

    fun act(block: suspend () -> Unit) {
        busy = true; error = null
        scope.launch {
            runCatching { block() }.onFailure { error = it.message }
            busy = false
        }
    }

    val urSteps = listOf(
        EngineStep(
            if (fa) "حساب مهمان بساز" else "Create a guest account",
            if (fa) "با یک ضربه حساب مهمان با نام تصادفی ساخته می‌شود؛ ایمیل و رمز لازم نیست." else "One tap creates a guest account with a random name; no email or password needed.",
        ),
        EngineStep(
            if (fa) "عبارت بازیابی را نگه دار" else "Keep the recovery phrase",
            if (fa) "عبارت بازیابی فقط روی گوشی و رمزنگاری‌شده می‌ماند؛ با آن می‌توانی بعداً وارد همین حساب شوی." else "The recovery phrase stays encrypted on this phone; it signs you back into this account later.",
        ),
        EngineStep(
            if (fa) "سرور را انتخاب و وصل شو" else "Pick a server and connect",
            if (fa) "کشور یا شهر را از لیست واقعی سرورها انتخاب کن، بعد دکمه اتصال را بزن." else "Pick a country or city from the real server list, then tap Connect.",
        ),
    )
    EngineFlowScaffold(
        title = "URnetwork",
        subtitle = if (fa) "30 گیگ روزانه رایگان، شبکه توزیع‌شده" else "30 GB free daily, distributed network",
        onBack = onDismiss,
        whyTitle = if (fa) "چرا URnetwork؟" else "Why URnetwork?",
        whyText = if (fa) "URnetwork شبکه توزیع‌شده است؛ حساب مهمان با یک ضربه ساخته می‌شود و سهمیه و سرورها از API واقعی خوانده می‌شوند. عبارت بازیابی فقط روی گوشی و رمزنگاری‌شده می‌ماند."
            else "URnetwork is a distributed network; one tap creates a guest account and quota and servers come from the real API. The recovery phrase stays encrypted on this phone.",
        guideSectionTitle = if (hasAccount) "" else if (fa) "فعال‌سازی، قدم به قدم" else "Activate, step by step",
        steps = if (hasAccount) emptyList() else urSteps,
        currentStep = stepIndex,
        stepIllustration = { step ->
            when (step) {
                0 -> com.carbonvpn.app.ui.EngineStepPreview("🌐 URnetwork") {
                    com.carbonvpn.app.ui.EnginePreviewButton("ساخت حساب مهمان")
                    com.carbonvpn.app.ui.EnginePreviewRow("🗝️", "عبارت بازیابی", "حتماً نگهش دار", "کپی")
                }
                1 -> com.carbonvpn.app.ui.EngineStepPreview("لوکیشن و ارائه‌دهنده") {
                    com.carbonvpn.app.ui.EnginePreviewRow("📍", "کشور / شهر", "از لیست واقعی پایین", "انتخاب")
                    com.carbonvpn.app.ui.EnginePreviewRow("👥", "ارائه‌دهنده", "بهترین گزینه موجود", "خودکار")
                }
                else -> com.carbonvpn.app.ui.EngineStepPreview("وضعیت و سهمیه") {
                    com.carbonvpn.app.ui.EnginePreviewRow("📊", "سهمیه روزانه", "مقدار واقعی در کارت حساب", "")
                    com.carbonvpn.app.ui.EnginePreviewButton("اتصال")
                }
            }
        },
        primaryButtonText = if (hasAccount) "" else if (fa) "ورود یا ساخت حساب" else "Sign in or create account",
        nextButtonText = if (hasAccount) "" else if (stepIndex == urSteps.lastIndex) (if (fa) "از اول" else "Again") else (if (fa) "مرحله بعد" else "Next"),
        onPrimaryClick = { showAuthModal = true },
        showModal = showAuthModal && !hasAccount,
        modalTitle = if (fa) "ورود به حساب URnetwork" else "URnetwork account",
        modalCloseText = if (fa) "بستن" else "Close",
        modalStepLabels = if (fa) listOf("حساب مهمان", "انتخاب سرور", "اتصال") else listOf("Guest account", "Pick server", "Connect"),
        modalCurrentStep = 0,
        modalBannerText = if (fa) "حساب مهمان بدون ایمیل و رمز ساخته می‌شود؛ عبارت بازیابی را نگه دار تا بعداً با همان وارد شوی." else "A guest account needs no email or password; keep the recovery phrase to sign in later.",
        modalBodyTitle = if (fa) "ساخت حساب یا ورود" else "Create or sign in",
        modalNumberedSteps = if (fa) listOf("حساب مهمان بساز یا عبارت بازیابی را وارد کن", "لوکیشن را از لیست سرورها انتخاب کن", "دکمه اتصال را بزن") else listOf("Create a guest account or enter your recovery phrase", "Pick a location from the server list", "Tap Connect"),
        modalNoteText = error.orEmpty(),
        modalPrimaryButtonText = if (busy) "…" else if (fa) "ساخت حساب مهمان" else "Create guest account",
        modalSecondaryButtonText = if (fa) "ورود با عبارت بازیابی" else "Sign in with recovery phrase",
        onModalPrimaryClick = { if (!busy) act { platform.urnetwork("create"); refresh(); showAuthModal = false } },
        onModalSecondaryClick = { if (!busy && recoverText.isNotBlank()) act { platform.urnetwork("recover", recoverText); recoverText = ""; refresh(); showAuthModal = false } },
        modalInternalLinkText = if (fa) "ورود با روش داخلی (حساب مهمان / عبارت بازیابی)" else "Internal method (guest account / recovery phrase)",
        onModalInternalClick = { showAuthModal = false },
        onModalClose = { showAuthModal = false },
        modalContent = {
            OutlinedTextField(
                recoverText, { recoverText = it }, singleLine = false,
                label = { Text(if (fa) "عبارت بازیابی (اگر حساب داری)" else "Recovery phrase (if you have an account)") },
                modifier = Modifier.fillMaxWidth().seated(), shape = RoundedCornerShape(28.dp),
                colors = seatedTextFieldColors(),
            )
        },
        onNextClick = { stepIndex = if (stepIndex == urSteps.lastIndex) 0 else stepIndex + 1 },
        noAccountTitle = if (hasAccount) "" else if (fa) "بدون حساب می‌شود؟" else "Can it work without an account?",
        noAccountText = if (hasAccount) "" else if (fa) "بله؛ حساب مهمان بدون ایمیل و رمز ساخته می‌شود و سهمیه روزانه دارد. اگر از قبل حساب داری، پایین صفحه با عبارت بازیابی وارد شو."
            else "Yes; a guest account needs no email or password and has a daily allowance. If you already have an account, sign in with its recovery phrase below.",
        accountSectionTitle = if (hasAccount) (if (fa) "حساب و سرورها" else "Account and servers") else "",
        emailLabel = if (fa) "حساب" else "Account",
        emailValue = if (hasAccount) account.ifBlank { "URnetwork" } else "",
        volumeLabel = if (fa) "سهمیه" else "Allowance",
        volumeValue = if (hasAccount) quota?.let { (start, balance) ->
            val used = (start - balance).coerceAtLeast(0)
            "${fmtBytes(used)} ${if (fa) "از" else "of"} ${fmtBytes(start)}"
        }.orEmpty() else "",
        countLabel = if (fa) "سرورها" else "Servers",
        countValue = if (hasAccount) locations.size.toString() else "",
        refreshButtonText = if (hasAccount) (if (fa) "به‌روزرسانی" else "Refresh") else "",
        logoutButtonText = if (hasAccount) (if (fa) "تغییر حساب" else "Change account") else "",
        onRefreshClick = { refresh() },
        onLogoutClick = { act { platform.urnetwork("reset"); hasAccount = false; locations = emptyList(); quota = null; seedShown = null; platform.urnetworkSecure(false) } },
        troubleshootingTitle = if (fa) "اگر کار نکرد" else "If it does not work",
        troubleshootingText = if (fa) "عدد ms کنار لیست، تأخیر پاسخ API است نه پینگ سرور؛ SDK آدرس مستقیم سرورها را نمی‌دهد. اگر سهمیه امروز تمام شد تا تازه‌سازی روزانه صبر کن یا موتور دیگری را امتحان کن. اگر خطا دیدی، «تلاش دوباره» پایین صفحه را بزن."
            else "The ms figure by the list is API response time, not server ping; the SDK exposes no direct server address. If today's allowance is used up, wait for the daily refresh or try another engine. On error, tap Retry below.",
        extraContent = {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.fillMaxWidth().seatedCard().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(if (fa) "حساب فعال" else "Active account", style = look.body.copy(fontWeight = FontWeight.Bold), color = look.text)
                if (!hasAccount) {
                    Text(
                        if (fa) "حساب مهمان با یک ضربه ساخته می‌شود؛ نام تصادفی می‌گیرد و عبارت بازیابی فقط یک بار از سرور برمی‌گردد و رمزنگاری‌شده روی گوشی می‌ماند."
                        else "One tap creates a guest account with a random name; the recovery phrase is returned once and kept encrypted on the phone.",
                        style = look.body.copy(fontSize = 12.5.sp), color = look.soft,
                    )
                    Button(
                        onClick = { act { platform.urnetwork("create"); refresh() } },
                        enabled = !busy, modifier = Modifier.fillMaxWidth().height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0A84FF), contentColor = Color.White),
                    ) { Text(if (busy) "…" else if (fa) "ساخت حساب مهمان" else "Create guest account") }
                    OutlinedButton(onClick = { showRecover = !showRecover }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Text(if (fa) "ورود با عبارت بازیابی" else "Sign in with recovery phrase")
                    }
                    if (showRecover) {
                        OutlinedTextField(
                            recoverText, { recoverText = it }, singleLine = false,
                            label = { Text(if (fa) "عبارت بازیابی" else "Recovery phrase") },
                            modifier = Modifier.fillMaxWidth().seated(), shape = RoundedCornerShape(28.dp),
                            colors = seatedTextFieldColors(),
                        )
                        Button(
                            onClick = { act { platform.urnetwork("recover", recoverText); recoverText = ""; refresh() } },
                            enabled = !busy && recoverText.isNotBlank(),
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0A84FF), contentColor = Color.White),
                        ) { Text(if (fa) "ورود" else "Sign in") }
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(account.ifBlank { "URnetwork" }, style = look.body.copy(fontWeight = FontWeight.SemiBold),
                            color = look.text, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(if (fa) "به‌روز" else "Up to date", color = Color(0xFF34C759), style = look.body.copy(fontSize = 12.5.sp), maxLines = 1)
                    }
                    quota?.let { (start, balance) ->
                        val used = (start - balance).coerceAtLeast(0)
                        Text(
                            "${fmtBytes(used)} ${if (fa) "از" else "of"} ${fmtBytes(start)}",
                            style = look.body, color = look.soft,
                        )
                        LinearProgressIndicator(
                            progress = { if (start > 0) (used.toFloat() / start).coerceIn(0f, 1f) else 0f },
                            modifier = Modifier.fillMaxWidth().height(8.dp),
                        )
                        if (balance <= 0) Text(
                            if (fa) "سهمیه امروز تمام شده؛ تا تازه‌سازی روزانه صبر کن یا موتور دیگری را امتحان کن."
                            else "Today's allowance is used up; wait for the daily refresh or try another engine.",
                            color = MaterialTheme.colorScheme.error, style = look.body,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                platform.urnetworkSecure(true)
                                act { seedShown = platform.urnetwork("reveal") }
                            },
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) { Text(if (fa) "عبارت بازیابی" else "Recovery phrase") }
                        OutlinedButton(
                            onClick = { act { platform.urnetwork("reset"); hasAccount = false; locations = emptyList(); quota = null; seedShown = null; platform.urnetworkSecure(false) } },
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) { Text(if (fa) "تغییر حساب" else "Change account") }
                    }
                    seedShown?.let { seed ->
                        Text(
                            if (fa) "هر کسی این عبارت را داشته باشد به حساب تو دسترسی دارد؛ اسکرین‌شات از این صفحه گرفته نمی‌شود."
                            else "Anyone with this phrase can access your account; screenshots of this page are blocked.",
                            color = MaterialTheme.colorScheme.error, style = look.body.copy(fontSize = 12.5.sp),
                        )
                        Text(seed.ifBlank { if (fa) "عبارتی ذخیره نشده است" else "No phrase stored" }, style = look.body, color = look.text)
                        if (seed.isNotBlank()) OutlinedButton(
                            onClick = { platform.copyToClipboard(seed) },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) { Text(if (fa) "کپی" else "Copy") }
                    }
                }
                // vc98: personal URnetwork account beside guest; guest and
                // recovery stay preserved, logout returns to guest.
                if (personal) {
                    OutlinedButton(
                        onClick = { act { platform.urnetwork("logout"); loginPass = ""; refresh() } },
                        enabled = !busy, modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) { Text(if (fa) "خروج از حساب شخصی (بازگشت به مهمان)" else "Sign out personal account (back to guest)") }
                } else {
                    OutlinedButton(onClick = { showPersonal = !showPersonal }, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(999.dp)) {
                        Text((if (fa) "ورود با حساب شخصی URnetwork" else "Sign in with personal URnetwork account") + if (showPersonal) "  ⌃" else "  ⌄")
                    }
                    if (showPersonal) {
                    OutlinedTextField(
                        loginUser, { loginUser = it }, singleLine = true,
                        label = { Text(if (fa) "ایمیل یا نام کاربری" else "Email or username") },
                        modifier = Modifier.fillMaxWidth().seated(), shape = RoundedCornerShape(28.dp),
                        colors = seatedTextFieldColors(),
                    )
                    OutlinedTextField(
                        loginPass, { loginPass = it }, singleLine = true,
                        label = { Text(if (fa) "رمز عبور" else "Password") },
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth().seated(), shape = RoundedCornerShape(28.dp),
                        colors = seatedTextFieldColors(),
                    )
                    OutlinedTextField(
                        loginOtp, { loginOtp = it }, singleLine = true,
                        label = { Text(if (fa) "کد تأیید OTP (اگر لازم شد)" else "OTP code (if required)") },
                        modifier = Modifier.fillMaxWidth().seated(), shape = RoundedCornerShape(28.dp),
                        colors = seatedTextFieldColors(),
                    )
                    Button(
                        onClick = { act {
                            val payload = kotlinx.serialization.json.buildJsonObject {
                                put("userAuth", kotlinx.serialization.json.JsonPrimitive(loginUser.trim()))
                                put("password", kotlinx.serialization.json.JsonPrimitive(loginPass))
                                put("otp", kotlinx.serialization.json.JsonPrimitive(loginOtp.trim()))
                            }.toString()
                            platform.urnetwork("login", payload)
                            loginPass = ""; loginOtp = ""; refresh()
                        } },
                        enabled = !busy && loginUser.isNotBlank() && loginPass.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0A84FF), contentColor = Color.White),
                    ) { Text(if (fa) "ورود حساب شخصی" else "Sign in") }
                }
                }
                if (error != null) {
                    Text(error.orEmpty(), color = MaterialTheme.colorScheme.error, style = look.body)
                    OutlinedButton(onClick = { refresh() }, enabled = !busy, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Text(if (fa) "تلاش دوباره" else "Retry")
                    }
                }
            }

            if (hasAccount) {
                Column(Modifier.fillMaxWidth().seatedCard().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { showCore = !showCore }, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(999.dp)) {
                        Text((if (fa) "تنظیمات هسته" else "Core settings") + if (showCore) "  ⌃" else "  ⌄")
                    }
                    if (showCore) {
                    listOf(
                        "postQuantum" to (if (fa) "رمزنگاری پساکوانتومی" else "Post-quantum encryption"),
                        "allowDirect" to (if (fa) "مسیر مستقیم (IP واقعی دیده می‌شود)" else "Allow direct (real IP visible)"),
                        "residentialOnly" to (if (fa) "فقط ارائه‌دهنده مسکونی" else "Residential providers only"),
                        "uniqueIp" to (if (fa) "IP یکتا" else "Unique IP"),
                        "strictLocation" to (if (fa) "موقعیت دقیق" else "Strict location"),
                    ).forEach { (key, label) ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text(label, style = look.body, color = look.text, modifier = Modifier.weight(1f))
                            Switch(
                                checked = settings[key] ?: false,
                                onCheckedChange = { v ->
                                    settings = settings + (key to v)
                                    act { platform.urnetwork("setSetting", "$key=$v") }
                                },
                            )
                        }
                    }
                }

                }
                Column(Modifier.fillMaxWidth().seatedCard().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            (if (fa) "سرورهای URnetwork" else "URnetwork servers") + " · ${locations.size}",
                            style = look.body.copy(fontWeight = FontWeight.Bold), color = look.text,
                            modifier = Modifier.weight(1f),
                        )
                        apiMs?.let { Text("$it ms", color = look.soft, style = look.body.copy(fontSize = 12.5.sp)) }
                    }
                    Text(
                        if (fa) "این موتور شبکه توزیع‌شده است؛ ترافیک از ارائه‌دهندگان شبکه می‌گذرد و IP تو روی مسیرهای رله‌شده به ارائه‌دهنده نمی‌رسد. عدد ms تأخیر پاسخ API است، نه پینگ سرور؛ SDK آدرس مستقیم سرورها را نمی‌دهد."
                        else "This is a distributed network; traffic passes through network providers and your IP is not given to the provider on relayed paths. The ms figure is API response time, not server ping; the SDK exposes no direct server address.",
                        style = look.body.copy(fontSize = 12.sp), color = look.soft,
                    )
                    OutlinedTextField(
                        query, { query = it }, singleLine = true,
                        placeholder = { Text(if (fa) "جستجوی کشور یا شهر" else "Search country or city") },
                        modifier = Modifier.fillMaxWidth().seated(), shape = RoundedCornerShape(28.dp),
                        colors = seatedTextFieldColors(),
                    )
                    // Full-width stacked buttons: at half width the
                    // Persian «تست و به‌روزرسانی» label was clipped.
                    Button(
                        onClick = { refresh() }, enabled = !busy,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0A84FF), contentColor = Color.White),
                    ) {
                        Text(
                            if (busy) "…" else if (fa) "تست و به‌روزرسانی" else "Test & refresh",
                            maxLines = 1, softWrap = false,
                        )
                    }
                    OutlinedButton(
                        onClick = { locations = emptyList(); refresh() }, enabled = !busy,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    ) { Text(if (fa) "بازنشانی لیست" else "Reset list", maxLines = 1, softWrap = false) }
                }
                // vc122 no empty rows.
                UrRow("🌐", if (fa) "خودکار" else "Automatic", "URnetwork · best available", null, look) {
                    repository.addUrnetwork("best", if (fa) "URnetwork · خودکار" else "URnetwork · Automatic", null)
                    platform.toast(if (fa) "افزوده و فعال شد؛ دکمه اتصال را بزن" else "Added and activated; tap Connect")
                    onSaved()
                }
                locations.filter {
                    query.isBlank() || it.name.contains(query, true) || it.city.contains(query, true) ||
                        it.country.contains(query, true) || it.cc.equals(query.trim(), true)
                }.forEach { loc ->
                    UrRow(
                        urFlag(loc.cc),
                        loc.name.ifBlank { loc.city.ifBlank { loc.country } },
                        listOf(loc.city, loc.country, "${loc.providers} providers").filter { it.isNotBlank() }.joinToString(" · "),
                        null, look,
                    ) {
                        repository.addUrnetwork(loc.id, "URnetwork · ${loc.name.ifBlank { loc.country }}", loc.cc.takeIf { it.length == 2 })
                        platform.toast(if (fa) "افزوده و فعال شد؛ دکمه اتصال را بزن" else "Added and activated; tap Connect")
                        onSaved()
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
        },
    )
}

@Composable
private fun UrRow(flag: String, title: String, subtitle: String, ping: Long?, look: com.carbonvpn.app.ui.settings.AiLook, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().seatedCard().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(flag, fontSize = 26.sp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = look.body.copy(fontWeight = FontWeight.Bold), color = look.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = look.body.copy(fontSize = 12.5.sp), color = look.soft, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (ping != null) Text("$ping ms", style = look.body.copy(fontWeight = FontWeight.Bold), color = look.soft)
        }
        Button(
            onClick = onClick, modifier = Modifier.fillMaxWidth().height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0A84FF), contentColor = Color.White),
        ) { Text("URnetwork") }
    }
}

private fun fmtBytes(bytes: Long): String = when {
    bytes >= 1_000_000_000 -> "${(bytes / 100_000_000) / 10.0} GB"
    bytes >= 1_000_000 -> "${bytes / 1_000_000} MB"
    bytes >= 1_000 -> "${bytes / 1_000} KB"
    else -> "$bytes B"
}

private fun urFlag(code: String): String {
    val c = code.uppercase().let { if (it == "UK") "GB" else it }
    if (c.length != 2 || c.any { it !in 'A'..'Z' }) return "🌐"
    return c.map { ch -> buildString { append(0xD83C.toChar()); append((0xDDE6 + (ch - 'A')).toChar()) } }.joinToString("")
}
