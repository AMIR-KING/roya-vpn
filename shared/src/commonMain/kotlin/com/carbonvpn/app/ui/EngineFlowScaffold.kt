package com.carbonvpn.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

data class EngineStep(
    val title: String = "",
    val description: String = ""
)

data class EngineSettingRow(
    val title: String = "",
    val value: String = "",
    val onClick: () -> Unit = {}
)

// Theme-aware palette: follows the app theme (light / dark / automatic and
// Material You via MaterialTheme.colorScheme + LocalAppDarkTheme), never a
// fixed dark page. Dark keeps the exact Carbon look; light uses the app's
// light background, white seated cards, blue borders and dark readable text.
private class FlowPalette(
    val bg: Color, val cardBg: Color, val innerBg: Color, val blue: Color,
    val borderBlue: Color, val textMain: Color, val textSub: Color,
    val green: Color, val dotInactive: Color,
)

@Composable
private fun flowPalette(): FlowPalette {
    val dark = com.carbonvpn.app.ui.theme.LocalAppDarkTheme.current
    val scheme = MaterialTheme.colorScheme
    return if (dark) FlowPalette(
        bg = Color(0xFF0B0F17), cardBg = Color(0xFF182131),
        innerBg = Color(0xFF102544), blue = Color(0xFF0A84FF),
        borderBlue = Color(0xFF3D7BD9), textMain = Color(0xFFF2F5FA),
        textSub = Color(0xFFA3AEC2), green = Color(0xFF35C759),
        dotInactive = Color(0xFF4A556E),
    ) else FlowPalette(
        bg = scheme.background, cardBg = Color.White,
        innerBg = Color(0xFFEAF3FF), blue = Color(0xFF0A84FF),
        borderBlue = Color(0xFF0A84FF).copy(alpha = 0.40f),
        textMain = scheme.onSurface, textSub = scheme.onSurfaceVariant,
        green = Color(0xFF248A3D), dotInactive = Color(0xFFC7D2E0),
    )
}

@Composable
fun EngineFlowScaffold(
    title: String = "",
    subtitle: String = "",
    onBack: () -> Unit = {},

    whyTitle: String = "",
    whyText: String = "",

    guideSectionTitle: String = "",
    steps: List<EngineStep> = emptyList(),
    currentStep: Int = 0,
    stepIllustration: @Composable (Int) -> Unit = {},
    primaryButtonText: String = "",
    nextButtonText: String = "",
    onPrimaryClick: () -> Unit = {},
    onNextClick: () -> Unit = {},

    noAccountTitle: String = "",
    noAccountText: String = "",
    noAccountRowTitle: String = "",
    noAccountRowSubtitle: String = "",
    onNoAccountClick: () -> Unit = {},

    accountSectionTitle: String = "",
    emailLabel: String = "",
    emailValue: String = "",
    volumeLabel: String = "",
    volumeValue: String = "",
    countLabel: String = "",
    countValue: String = "",
    refreshButtonText: String = "",
    logoutButtonText: String = "",
    onRefreshClick: () -> Unit = {},
    onLogoutClick: () -> Unit = {},

    showModal: Boolean = false,
    modalTitle: String = "",
    modalCloseText: String = "",
    modalStepLabels: List<String> = listOf("", "", ""),
    modalCurrentStep: Int = 0,
    modalBannerText: String = "",
    googleButtonText: String = "",
    onGoogleClick: () -> Unit = {},
    modalBodyTitle: String = "",
    modalBodyText: String = "",
    modalNumberedSteps: List<String> = emptyList(),
    modalNoteText: String = "",
    modalPrimaryButtonText: String = "",
    modalSecondaryButtonText: String = "",
    onModalPrimaryClick: () -> Unit = {},
    onModalSecondaryClick: () -> Unit = {},
    onModalClose: () -> Unit = {},
    // فرم واقعی همان موتور داخل مودال (به State واقعی صفحه وصل است)
    modalContent: @Composable () -> Unit = {},
    // دکمه سفید برجسته صفحه رسمی (بدون Google جعلی) + دکمه آبی مرورگر
    modalOfficialButtonText: String = "",
    onModalOfficialClick: () -> Unit = {},
    modalBrowserButtonText: String = "",
    onModalBrowserClick: () -> Unit = {},
    modalInternalLinkText: String = "",
    onModalInternalClick: () -> Unit = {},
    // بنر ثابت بازگشت به برنامه هنگام ورود در مرورگر
    showReturnBanner: Boolean = false,
    returnBannerText: String = "",
    onReturnBannerClick: () -> Unit = {},

    troubleshootingTitle: String = "",
    troubleshootingText: String = "",
    settingsTitle: String = "",
    settings: List<EngineSettingRow> = emptyList(),

    // بخش‌های واقعی صفحه که ردیف ساده نیستند (مثل تنظیمات تونل با ویرایشگر)
    extraContent: @Composable () -> Unit = {}
) {
    val palette = flowPalette()
    val Bg = palette.bg; val CardBg = palette.cardBg; val InnerBg = palette.innerBg
    val Blue = palette.blue; val BorderBlue = palette.borderBlue
    val TextMain = palette.textMain; val TextSub = palette.textSub; val Green = palette.green
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
      Box(Modifier.fillMaxSize().background(Bg)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Bg)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // هدر مثل صفحه سایفون: برگشت دایره‌ای بالا-راست، عنوان وسط
            Box(Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(48.dp)
                        .background(Blue, CircleShape)
                        .clickable { onBack() },
                    contentAlignment = Alignment.Center
                ) {
                    Text("›", color = Color.White, fontSize = 28.sp)
                }
                Text(
                    title, color = TextMain, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.align(Alignment.Center).padding(horizontal = 64.dp),
                )
            }
            if (subtitle.isNotEmpty()) {
                Text(
                    subtitle,
                    color = TextSub,
                    fontSize = 15.5.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // vc105 EngineSetupScreen: compact status/action first.
            if (primaryButtonText.isNotEmpty() || nextButtonText.isNotEmpty()) {
                EngineCard {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (primaryButtonText.isNotEmpty()) Button(onClick = onPrimaryClick, modifier = Modifier.weight(1.25f).height(52.dp), shape = RoundedCornerShape(26.dp), colors = ButtonDefaults.buttonColors(containerColor = Blue)) { Text(primaryButtonText, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
                        if (nextButtonText.isNotEmpty()) OutlinedButton(onClick = onNextClick, modifier = Modifier.weight(1f).height(52.dp), shape = RoundedCornerShape(26.dp), border = BorderStroke(1.dp, BorderBlue)) { Text(nextButtonText, color = TextMain, fontSize = 16.sp) }
                    }
                }
            }
            // کارت وضعیت حساب
            if (accountSectionTitle.isNotEmpty()) SectionTitle(accountSectionTitle)
            if (emailValue.isNotEmpty() || volumeValue.isNotEmpty() || countValue.isNotEmpty() ||
                refreshButtonText.isNotEmpty() || logoutButtonText.isNotEmpty()
            ) {
                EngineCard {
                    InfoRow(emailLabel, emailValue)
                    InfoRow(volumeLabel, volumeValue)
                    InfoRow(countLabel, countValue)
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (refreshButtonText.isNotEmpty()) {
                            Button(
                                onClick = onRefreshClick,
                                modifier = Modifier.weight(1f).height(52.dp),
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = Blue)
                            ) { Text(refreshButtonText, color = Color.White) }
                        }
                        if (logoutButtonText.isNotEmpty()) {
                            OutlinedButton(
                                onClick = onLogoutClick,
                                modifier = Modifier.weight(1f).height(52.dp),
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, BorderBlue)
                            ) { Text(logoutButtonText, color = TextMain) }
                        }
                    }
                }
            }

            extraContent()
            // کارت تنظیمات
            if (settingsTitle.isNotEmpty() || settings.isNotEmpty()) {
                EngineCard {
                    if (settingsTitle.isNotEmpty())
                        Text(settingsTitle, color = TextMain, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                    settings.forEach { row ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { row.onClick() }
                                .padding(vertical = 15.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(row.title, color = TextMain, fontSize = 17.sp)
                            Text(row.value, color = TextSub, fontSize = 15.sp)
                        }
                    }
                }
            }
            // vc105 explanations collapsed by default, never huge first cards.
            EngineExpandable(if (whyTitle.isNotEmpty()) whyTitle else "توضیحات") {
            // کارت چرا این موتور؟
            if (whyTitle.isNotEmpty() || whyText.isNotEmpty()) {
                EngineCard {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier.size(24.dp).background(TextSub, CircleShape),
                            contentAlignment = Alignment.Center
                        ) { Text("i", color = Bg, fontWeight = FontWeight.Bold, fontSize = 14.sp) }
                        Text(whyTitle, color = TextMain, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    if (whyText.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Text(whyText, color = TextSub, fontSize = 14.sp, lineHeight = 22.sp)
                    }
                }
            }

            // عنوان بخش قدم‌به‌قدم
            if (guideSectionTitle.isNotEmpty()) SectionTitle(guideSectionTitle)

            // کارت مراحل شماره‌دار مثل صفحه گف (Geph): هر سه مرحله با
            // دایره شماره و خط جداکننده، بدون باکس پیش‌نمایش بزرگ.
            if (steps.isNotEmpty() || primaryButtonText.isNotEmpty() || nextButtonText.isNotEmpty()) {
                EngineCard {
                    steps.forEachIndexed { index, step ->
                        if (index > 0) {
                            Spacer(Modifier.height(16.dp))
                            HorizontalDivider(color = BorderBlue)
                            Spacer(Modifier.height(16.dp))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(
                                modifier = Modifier.size(46.dp)
                                    .background(CardBg, CircleShape)
                                    .border(1.dp, BorderBlue, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("${index + 1}", color = TextMain, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            }
                            Column(Modifier.weight(1f)) {
                                Text(step.title, color = TextMain, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                                if (step.description.isNotEmpty()) {
                                    Spacer(Modifier.height(8.dp))
                                    Text(step.description, color = TextSub, fontSize = 14.sp, lineHeight = 22.sp)
                                }
                            }
                        }
                    }
                }
            }

            // کارت بدون حساب می‌شود؟
            if (noAccountTitle.isNotEmpty() || noAccountText.isNotEmpty() || noAccountRowTitle.isNotEmpty()) {
                EngineCard {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier.size(24.dp).background(TextSub, CircleShape),
                            contentAlignment = Alignment.Center
                        ) { Text("i", color = Bg, fontWeight = FontWeight.Bold, fontSize = 14.sp) }
                        Text(noAccountTitle, color = TextMain, fontSize = 20.sp)
                    }
                    if (noAccountText.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Text(noAccountText, color = TextSub, fontSize = 14.sp, lineHeight = 22.sp)
                    }
                    if (noAccountRowTitle.isNotEmpty()) {
                        Spacer(Modifier.height(16.dp))
                        HorizontalDivider(color = BorderBlue)
                        Spacer(Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { onNoAccountClick() },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(64.dp).background(Green, RoundedCornerShape(18.dp)),
                                contentAlignment = Alignment.Center
                            ) { Text("▦", color = Color.White, fontSize = 30.sp) }
                            Column {
                                Text(noAccountRowTitle, color = TextMain, fontSize = 20.sp)
                                if (noAccountRowSubtitle.isNotEmpty())
                                    Text(noAccountRowSubtitle, color = TextSub, fontSize = 16.sp)
                            }
                        }
                    }
                }
            }

            }
            EngineExpandable(if (troubleshootingTitle.isNotEmpty()) troubleshootingTitle else "رفع مشکل") {
            // کارت رفع مشکل
            if (troubleshootingTitle.isNotEmpty() || troubleshootingText.isNotEmpty()) {
                EngineCard {
                    Text(troubleshootingTitle, color = TextMain, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                    if (troubleshootingText.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Text(troubleshootingText, color = TextSub, fontSize = 14.sp, lineHeight = 22.sp)
                    }
                }
            }

            }
        }

        // مودال سه‌مرحله‌ای ورود
        if (showModal) {
            Dialog(
                onDismissRequest = onModalClose,
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Bg)
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CardBg, RoundedCornerShape(26.dp))
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(modalTitle, color = TextMain, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                            if (modalCloseText.isNotEmpty()) {
                                Text(
                                    modalCloseText,
                                    color = Blue,
                                    fontSize = 18.sp,
                                    modifier = Modifier.clickable { onModalClose() }
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            repeat(3) { index ->
                                Column(modifier = Modifier.weight(1f)) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .background(
                                                if (index <= modalCurrentStep) Blue else palette.dotInactive,
                                                RoundedCornerShape(50)
                                            )
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        modalStepLabels.getOrElse(index) { "" },
                                        color = if (index == modalCurrentStep) TextMain else TextSub,
                                        fontSize = 16.sp
                                    )
                                }
                            }
                        }

                        if (modalBannerText.isNotEmpty())
                            Text(modalBannerText, color = TextSub, fontSize = 14.sp, lineHeight = 22.sp)

                        if (googleButtonText.isNotEmpty()) {
                            Button(
                                onClick = onGoogleClick,
                                modifier = Modifier.fillMaxWidth().height(60.dp),
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                                border = BorderStroke(1.dp, BorderBlue)
                            ) {
                                Text("G  ", color = Color(0xFF4285F4), fontWeight = FontWeight.Bold, fontSize = 20.sp)
                                Text(googleButtonText, color = Color.Black, fontSize = 18.sp)
                            }
                        }

                        if (modalOfficialButtonText.isNotEmpty()) {
                            Button(
                                onClick = onModalOfficialClick,
                                modifier = Modifier.fillMaxWidth().height(60.dp),
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                                border = BorderStroke(1.dp, BorderBlue)
                            ) { Text(modalOfficialButtonText, color = Color.Black, fontSize = 18.sp) }
                        }

                        if (modalBrowserButtonText.isNotEmpty()) {
                            Button(
                                onClick = onModalBrowserClick,
                                modifier = Modifier.fillMaxWidth().height(60.dp),
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = Blue)
                            ) { Text(modalBrowserButtonText, color = Color.White, fontSize = 18.sp) }
                        }
                    }

                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        if (modalBodyTitle.isNotEmpty())
                            Text(modalBodyTitle, color = TextMain, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                        if (modalBodyText.isNotEmpty())
                            Text(modalBodyText, color = TextSub, fontSize = 14.sp, lineHeight = 22.sp)

                        val persianNumbers = listOf("۱", "۲", "۳", "۴", "۵")
                        modalNumberedSteps.forEachIndexed { index, text ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier.size(46.dp)
                                        .background(CardBg, CircleShape)
                                        .border(1.dp, BorderBlue, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        persianNumbers.getOrElse(index) { "${index + 1}" },
                                        color = Blue,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(text, color = TextMain, fontSize = 18.sp, lineHeight = 30.sp)
                            }
                        }

                        modalContent()

                        if (modalNoteText.isNotEmpty())
                            Text(modalNoteText, color = TextSub, fontSize = 15.sp)

                        if (modalPrimaryButtonText.isNotEmpty()) {
                            Button(
                                onClick = onModalPrimaryClick,
                                modifier = Modifier.fillMaxWidth().height(66.dp),
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = Blue)
                            ) { Text(modalPrimaryButtonText, color = Color.White, fontSize = 20.sp) }
                        }
                        if (modalSecondaryButtonText.isNotEmpty()) {
                            Text(
                                modalSecondaryButtonText,
                                color = Blue,
                                fontSize = 19.sp,
                                modifier = Modifier
                                    .align(Alignment.CenterHorizontally)
                                    .clickable { onModalSecondaryClick() }
                                    .padding(10.dp)
                            )
                        }
                        if (modalInternalLinkText.isNotEmpty()) {
                            Text(
                                modalInternalLinkText,
                                color = Blue,
                                fontSize = 17.sp,
                                modifier = Modifier
                                    .align(Alignment.CenterHorizontally)
                                    .clickable { onModalInternalClick() }
                                    .padding(10.dp)
                            )
                        }
                    }
                }
            }
        }

        // بنر ثابت «بازگشت به Roya VPN» پایین صفحه
        if (showReturnBanner && returnBannerText.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp)
                    .background(Blue, RoundedCornerShape(50))
                    .clickable { onReturnBannerClick() }
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier.size(38.dp).background(Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) { Text("R", color = Blue, fontWeight = FontWeight.Bold, fontSize = 20.sp) }
                Text(returnBannerText, color = Color.White, fontSize = 17.sp, lineHeight = 26.sp)
            }
        }
      }
    }
}


@Composable
private fun EngineExpandable(title: String, content: @Composable ColumnScope.() -> Unit) {
    var open by remember(title) { mutableStateOf(false) }
    val palette = flowPalette()
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 52.dp)
            .background(palette.cardBg, RoundedCornerShape(24.dp))
            .border(1.dp, palette.borderBlue, RoundedCornerShape(24.dp))
            .clickable { open = !open }.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = palette.textMain, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
            Text(if (open) "⌃" else "⌄", color = palette.textSub, fontSize = 20.sp)
        }
        com.carbonvpn.app.ui.components.ExpandableCardContent(visible = open) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    val palette = flowPalette()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(modifier = Modifier.size(12.dp).background(palette.blue, CircleShape))
        Text(text, color = palette.textMain, fontSize = 21.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun EngineCard(content: @Composable ColumnScope.() -> Unit) {
    val palette = flowPalette()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.cardBg, RoundedCornerShape(28.dp))
            .border(1.dp, palette.borderBlue, RoundedCornerShape(28.dp))
            .padding(16.dp),
        content = content
    )
}

@Composable
private fun InfoRow(label: String, value: String) {
    val palette = flowPalette()
    if (label.isEmpty() && value.isEmpty()) return
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = palette.textSub, fontSize = 16.sp)
        Text(value, color = palette.textMain, fontSize = 16.sp)
    }
}


// ---- Per-engine, per-step mini previews (visual guide only) ----
// Non-interactive Compose sketches shown inside the step box. They never
// claim a real connection and never touch the real forms/buttons below.
// Colors follow the app theme (light / dark / automatic + Material You).

@Composable
fun EngineStepPreview(title: String, content: @Composable ColumnScope.() -> Unit) {
    val palette = flowPalette()
    Column(
        modifier = Modifier.fillMaxWidth()
            .background(palette.cardBg, RoundedCornerShape(22.dp))
            .border(1.dp, palette.borderBlue, RoundedCornerShape(22.dp))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(title, color = palette.textMain, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        content()
    }
}

@Composable
fun EnginePreviewField(label: String, value: String) {
    val palette = flowPalette()
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, color = palette.textSub, fontSize = 14.sp)
        Box(
            modifier = Modifier.fillMaxWidth().height(52.dp)
                .background(palette.innerBg, RoundedCornerShape(16.dp))
                .border(1.dp, palette.borderBlue, RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.CenterStart,
        ) { Text(value, color = palette.textMain, fontSize = 16.sp) }
    }
}

@Composable
fun EnginePreviewButton(text: String, filled: Boolean = true) {
    val palette = flowPalette()
    Box(
        modifier = Modifier.fillMaxWidth().height(52.dp)
            .background(if (filled) palette.blue else palette.cardBg, RoundedCornerShape(50))
            .border(1.dp, palette.borderBlue, RoundedCornerShape(50)),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = if (filled) Color.White else palette.textMain, fontSize = 17.sp)
    }
}

@Composable
fun EnginePreviewRow(leading: String, title: String, subtitle: String = "", trailing: String = "") {
    val palette = flowPalette()
    Row(
        modifier = Modifier.fillMaxWidth()
            .background(palette.innerBg, RoundedCornerShape(16.dp))
            .border(1.dp, palette.borderBlue, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(leading, fontSize = 24.sp)
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = palette.textMain, fontSize = 16.sp)
            if (subtitle.isNotEmpty()) Text(subtitle, color = palette.textSub, fontSize = 13.sp)
        }
        if (trailing.isNotEmpty()) Text(trailing, color = palette.blue, fontSize = 14.sp)
    }
}

@Composable
fun EnginePreviewCodeBoxes(count: Int = 6) {
    val palette = flowPalette()
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(count) {
            Box(
                modifier = Modifier.weight(1f).height(56.dp)
                    .background(palette.innerBg, RoundedCornerShape(14.dp))
                    .border(1.dp, palette.borderBlue, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center,
            ) { Text("•", color = palette.textSub, fontSize = 22.sp) }
        }
    }
}

@Composable
fun EnginePreviewSlider() {
    val palette = flowPalette()
    Box(
        modifier = Modifier.fillMaxWidth().height(56.dp)
            .background(palette.innerBg, RoundedCornerShape(50))
            .border(1.dp, palette.borderBlue, RoundedCornerShape(50))
            .padding(6.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier.size(44.dp).background(palette.blue, CircleShape),
            contentAlignment = Alignment.Center,
        ) { Text("›", color = Color.White, fontSize = 26.sp) }
    }
}

@Composable
fun EnginePreviewNote(text: String) {
    val palette = flowPalette()
    Text(text, color = palette.textSub, fontSize = 14.sp, lineHeight = 24.sp)
}
