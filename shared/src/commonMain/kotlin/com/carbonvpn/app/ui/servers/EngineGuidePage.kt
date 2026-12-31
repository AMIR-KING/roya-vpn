package com.carbonvpn.app.ui.servers

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carbonvpn.app.ui.roya.Roya
import com.carbonvpn.app.ui.carbon.GuideStep
import com.carbonvpn.app.ui.carbon.GuideSteps
import com.carbonvpn.app.ui.components.PageHeader
import com.carbonvpn.app.ui.components.ProvidePageBack
import com.carbonvpn.app.ui.glass.Glass
import com.carbonvpn.app.ui.noir.Noir
import com.carbonvpn.app.ui.platform.BackHandler
import com.carbonvpn.app.ui.settings.AiButton
import com.carbonvpn.app.ui.settings.AiLook
import com.carbonvpn.app.ui.settings.AboutFootnote
import com.carbonvpn.app.ui.settings.SettingsActionRow
import com.carbonvpn.app.ui.settings.SettingsGroup
import com.carbonvpn.app.ui.settings.SettingsGroupLabel
import com.carbonvpn.app.ui.settings.SettingsInfoRow
import com.carbonvpn.app.ui.settings.SettingsPageScaffold
import com.carbonvpn.app.ui.settings.SettingsSegment

/**
 * The account section every engine page carries, in the same place and style:
 * «ساخت اکانت» for account engines, «بدون ساخت اکانت» for accountless ones,
 * and an honest own-server explanation for config engines. [action] is the
 * one clear button (create / activate / official page); null when the form
 * right below is itself the action.
 */
internal class EngineAccountSection(
    val title: String,
    val body: String,
    val action: String? = null,
    val onAction: () -> Unit = {},
)

/** The uniform account card, built from the Mozilla page's own components. */
@Composable
internal fun EngineAccountCard(section: EngineAccountSection, modifier: Modifier = Modifier, inset: androidx.compose.ui.unit.Dp = 16.dp) {
    val look = AiLook.current()
    SettingsGroup(modifier = modifier, inset = inset) {
        SettingsSegment {
        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp)) {
            Text(
                section.title,
                style = look.body.copy(fontSize = 17.sp, fontWeight = FontWeight.Bold),
                color = look.text,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                section.body,
                style = look.body.copy(fontSize = 13.5.sp, lineHeight = 21.sp),
                color = look.soft,
            )
            section.action?.let { action ->
                AiButton(action, primary = true, enabled = true, modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
                    section.onAction()
                }
            }
        }
        }
    }
}

/** Page background of the current design, so the page and the status bar match. */
@Composable
internal fun enginePageBackground() = when {
    Noir.active -> Noir.colors.ground
    Glass.active -> Glass.colors.page
    Roya.active -> Roya.colors.ground
    else -> MaterialTheme.colorScheme.background
}

/**
 * The one uniform engine page: the Mozilla page's exact scaffold
 * (SettingsPageScaffold), rendered inside the activity — never a Dialog —
 * so the status bar keeps the page background, the bottom dock stays
 * visible above it, and the circular back chevron, big title and gray
 * subtitle are the Mozilla page's own in every theme.
 */
@Composable
internal fun EnginePageShell(
    title: String,
    subtitle: String? = null,
    onDismiss: () -> Unit,
    scrollContent: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    // Smooth unified page motion (Amir 2026-12-29): fade + gentle slide/scale
    // in, same softness back out; no jump, no overlap. Function untouched.
    var shown by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var leaving by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(Unit) { shown = true }
    androidx.compose.runtime.LaunchedEffect(leaving) {
        if (leaving) {
            kotlinx.coroutines.delay(220)
            onDismiss()
        }
    }
    val progress by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (shown && !leaving) 1f else 0f,
        animationSpec = androidx.compose.animation.core.tween(
            durationMillis = if (leaving) 220 else 320,
            easing = androidx.compose.animation.core.FastOutSlowInEasing,
        ),
        label = "enginePageMotion",
    )
    val requestDismiss = { if (!leaving) leaving = true }
    BackHandler { requestDismiss() }
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Box(
        Modifier.fillMaxSize().background(enginePageBackground()).imePadding()
            .alpha(progress)
            .graphicsLayer {
                translationX = (1f - progress) * 56f
                scaleX = 0.985f + 0.015f * progress
                scaleY = 0.985f + 0.015f * progress
            },
    ) {
        ProvidePageBack(requestDismiss) {
            if (scrollContent) {
                SettingsPageScaffold(
                    title = title,
                    subtitle = subtitle,
                    // Top: clear of the status bar. Bottom: clear of the dock,
                    // which the main scaffold draws above this page.
                    contentPadding = PaddingValues(top = statusTop, bottom = 104.dp),
                    modifier = Modifier.fillMaxSize(),
                    content = content,
                )
            } else {
                Column(Modifier.fillMaxSize().padding(top = statusTop, bottom = 104.dp)) {
                    Spacer(Modifier.height(8.dp))
                    PageHeader(title = title, subtitle = subtitle)
                    content()
                }
            }
        }
    }
}

/** Real, already-known engine state shown in Mozilla's ready section. */
internal class EnginePageStatus(
    val title: String,
    val body: String,
    val action: String? = null,
    val onAction: () -> Unit = {},
)

/**
 * The one shared engine-page scaffold, in the Mozilla page's exact
 * section order: ready/status (only when real state is known), why,
 * account, activate form/content, numbered guide steps, help, footnote.
 * Sections with no real state/action are omitted, never faked. The
 * underlying EnginePageShell keeps Carbon's page motion, status-bar
 * background, dock clearance and back behaviour unchanged.
 */
@Composable
internal fun EnginePageScaffold(
    title: String,
    subtitle: String? = null,
    whyBody: String? = null,
    account: EngineAccountSection? = null,
    status: EnginePageStatus? = null,
    activateTitle: String? = null,
    wrapContentInActivateCard: Boolean = true,
    steps: List<GuideStep> = emptyList(),
    helpTitle: String? = null,
    helpBody: String? = null,
    footnote: String? = null,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    val fa = Locale.current.language == "fa"
    EnginePageShell(title = title, subtitle = subtitle, onDismiss = onDismiss) {
        // vc105 shared EngineSetupScreen order for every engine page:
        // compact status/action, account/quota, real form/servers/settings,
        // then explanations collapsed. Mozilla/Roya components only.
        if (status != null) {
            SettingsGroup(if (fa) "آماده" else "Ready") {
                SettingsInfoRow(title = status.title, body = status.body)
                status.action?.let { action -> SettingsActionRow(title = action) { status.onAction() } }
            }
        }
        if (account != null) EngineAccountCard(account)
        val activate = activateTitle ?: if (fa) "فعال‌سازی" else "Activate"
        if (wrapContentInActivateCard) {
            SettingsGroup(activate) {
                SettingsSegment {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp), content = content)
                }
            }
        } else {
            SettingsGroupLabel(activate)
            content()
        }
        if (!whyBody.isNullOrBlank()) EngineCollapsed(if (fa) "چرا $title؟" else "Why $title?") {
            SettingsGroup { SettingsInfoRow(title = if (fa) "چرا $title؟" else "Why $title?", body = whyBody) }
        }
        if (steps.isNotEmpty()) EngineCollapsed(if (fa) "فعال‌سازی، قدم به قدم" else "Activate, step by step") {
            SettingsGroup(if (fa) "فعال‌سازی، قدم به قدم" else "Activate, step by step") { GuideSteps(steps) }
        }
        if (!helpBody.isNullOrBlank()) EngineCollapsed(helpTitle ?: if (fa) "کمک" else "Help") {
            SettingsGroup { SettingsInfoRow(title = helpTitle ?: if (fa) "کمک" else "Help", body = helpBody) }
        }
        if (!footnote.isNullOrBlank()) EngineCollapsed(if (fa) "توضیحات" else "Notes") { AboutFootnote(footnote) }
    }
}

@Composable
private fun EngineCollapsed(title: String, content: @Composable ColumnScope.() -> Unit) {
    var open by androidx.compose.runtime.remember(title) { androidx.compose.runtime.mutableStateOf(false) }
    val look = AiLook.current()
    SettingsGroup {
        SettingsSegment {
            Row(Modifier.fillMaxWidth().clickable { open = !open }.padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = look.body.copy(fontSize = 16.sp, fontWeight = FontWeight.ExtraBold), color = look.text, modifier = Modifier.weight(1f))
                Text(if (open) "⌃" else "⌄", style = look.body.copy(fontSize = 20.sp), color = look.soft)
            }
        }
    }
    com.carbonvpn.app.ui.components.ExpandableCardContent(visible = open) { Column(content = content) }
}
/**
 * Mozilla-style engine guide, same order as the Mozilla page:
 * «چرا X؟» info card, the account card, then «فعال‌سازی» with the
 * engine's own form card first and the numbered steps below it.
 */
@Composable
internal fun EngineGuidePage(
    title: String,
    subtitle: String? = null,
    whyBody: String,
    account: EngineAccountSection? = null,
    steps: List<GuideStep> = emptyList(),
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    EnginePageScaffold(
        title = title,
        subtitle = subtitle,
        whyBody = whyBody,
        account = account,
        steps = steps,
        onDismiss = onDismiss,
        content = content,
    )
}
