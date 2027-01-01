@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.carbonvpn.app.ui.servers

import com.carbonvpn.app.ui.components.seated

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Row
import com.carbonvpn.app.ui.theme.RoundedCornerShape
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import com.carbonvpn.app.ui.theme.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.carbonvpn.app.shared.resources.Res
import com.carbonvpn.app.shared.resources.*
import com.carbonvpn.app.domain.config.PsiphonConfigBuilder
import com.carbonvpn.app.domain.config.PsiphonProfile
import com.carbonvpn.app.ui.components.PickerField
import com.carbonvpn.app.ui.carbon.GuideStep
import androidx.compose.ui.text.intl.Locale

@Composable
fun PsiphonSheet(
    initial: PsiphonProfile? = null,
    initialName: String = "",
    onDismiss: () -> Unit,
    onSave: (name: String, PsiphonProfile) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var country by remember { mutableStateOf(initial?.country ?: "") }
    var mode by remember { mutableStateOf(initial?.mode ?: PsiphonConfigBuilder.MODE_AUTO) }
    var cdnIps by remember { mutableStateOf(initial?.cdnIps ?: "") }
    var cdnSni by remember { mutableStateOf(initial?.cdnSni ?: "") }

    val fa = Locale.current.language == "fa"
    fun save() = onSave(
        name.trim(),
        PsiphonProfile(
            country = country.trim(),
            mode = mode,
            cdnIps = cdnIps.trim(),
            cdnSni = cdnSni.trim(),
        ),
    )
    EngineGuidePage(
        title = stringResource(Res.string.psiphon_add_title),
        subtitle = if (fa) "رایگان، بدون ساخت اکانت" else "Free, no account needed",
        whyBody = if (fa)
            "سایفون یک فیلترشکن رایگان و بدون حساب است که از چند مسیر مختلف (مستقیم و CDN) برای رد شدن از فیلترینگ استفاده می‌کند. کشور خروجی و حالت اتصال را می‌توانید انتخاب کنید؛ حالت خودکار برای بیشتر وقت‌ها بهترین است."
        else
            "Psiphon is a free, no-account circumvention tool that uses several routes (direct and CDN) to get past filtering. You can pick the exit country and connection mode; Auto is best most of the time.",
        steps = listOf(
            GuideStep(
                title = if (fa) "کشور و حالت را انتخاب کنید" else "Pick country and mode",
                body = if (fa) "در فرم پایین، کشور خروجی و حالت اتصال را بگذارید روی خودکار، مگر اینکه دلیل خاصی دارید." else "In the form below, leave exit country and mode on Auto unless you have a specific reason.",
            ),
            GuideStep(
                title = if (fa) "ذخیره و فعال کنید" else "Save and activate",
                body = if (fa) "دکمه «ذخیره» پایین صفحه را بزنید تا سایفون به لیست سرورها اضافه و فعال شود." else "Tap Save at the bottom to add and activate Psiphon.",
                action = stringResource(Res.string.action_save),
                primary = true,
                onAction = { save() },
            ),
            GuideStep(
                title = if (fa) "در خانه وصل کنید" else "Connect from Home",
                body = if (fa) "به صفحه خانه برگردید و دکمه اتصال را بزنید." else "Go back Home and tap Connect.",
            ),
        ),
        onDismiss = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text(stringResource(Res.string.manual_remark)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().seated(),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp), colors = com.carbonvpn.app.ui.components.seatedTextFieldColors())
        // vc161: duplicated display-only country card deleted; the regions
        // list below is the one country surface and shows the active pick.
        EngineServerListSection(
            title = if (fa) "منطقه‌های سایفون" else "Psiphon regions",
            rows = listOf(
                EngineServerRow(
                    id = "",
                    title = stringResource(Res.string.psiphon_country_auto),
                    subtitle = if (fa) "سایفون خودش بهترین منطقه را انتخاب می‌کند" else "Psiphon picks the best region itself",
                    active = country.isBlank(),
                ),
            ) + com.carbonvpn.app.domain.config.PsiphonRegions.CODES
                .sortedBy { countryName(it).lowercase() }
                .map { code ->
                    EngineServerRow(
                        id = code,
                        title = countryName(code),
                        subtitle = code,
                        countryCode = code,
                        active = country.equals(code, ignoreCase = true),
                    )
                },
            emptyText = if (fa) "منطقه‌ای نیست." else "No regions.",
            onPick = { row ->
                country = row.id
                com.carbonvpn.app.core.LogBus.append(
                    "I/roya Psiphon exit region selected: ${row.id.ifBlank { "auto" }} (applies on save/connect)",
                )
            },
        )
        CompactChoice(
            label = stringResource(Res.string.psiphon_mode),
            options = PsiphonConfigBuilder.MODES.map {
                it to stringResource(when (it) {
                    PsiphonConfigBuilder.MODE_CDN -> Res.string.psiphon_mode_cdn
                    PsiphonConfigBuilder.MODE_DIRECT -> Res.string.psiphon_mode_direct
                    else -> Res.string.psiphon_mode_auto
                })
            },
            selected = mode,
            onSelect = { mode = it },
        )
        if (mode == PsiphonConfigBuilder.MODE_CDN) {
            OutlinedTextField(
                value = cdnIps,
                onValueChange = { cdnIps = it },
                label = { Text(stringResource(Res.string.psiphon_cdn_ips)) },
                minLines = 1,
                maxLines = 3,
                modifier = Modifier.fillMaxWidth().seated(),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp), colors = com.carbonvpn.app.ui.components.seatedTextFieldColors())
            OutlinedTextField(
                value = cdnSni,
                onValueChange = { cdnSni = it },
                label = { Text(stringResource(Res.string.psiphon_cdn_sni)) },
                minLines = 1,
                maxLines = 3,
                modifier = Modifier.fillMaxWidth().seated(),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp), colors = com.carbonvpn.app.ui.components.seatedTextFieldColors())
        }
        // Roya/Vc44: add button at the bottom of every engine page.
        com.carbonvpn.app.ui.settings.AiButton(
            if (fa) "افزودن و فعال‌کردن" else "Add and activate",
            primary = true, enabled = true, modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
        ) { save() }
        }
    }
}

/** vc161: equal Roya capsules replacing the tall expandable picker for short
 * option sets; full centered labels wrap, never ellipsize, touch >= 52dp. */
@Composable
private fun <T> CompactChoice(
    label: String?,
    options: List<Pair<T, String>>,
    selected: T,
    perRow: Int = options.size,
    onSelect: (T) -> Unit,
) {
    val dark = com.carbonvpn.app.ui.theme.LocalAppDarkTheme.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (label != null) Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        options.chunked(perRow.coerceAtLeast(1)).forEach { rowOptions ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowOptions.forEach { (value, text) ->
                    val on = value == selected
                    androidx.compose.material3.Button(
                        onClick = { onSelect(value) },
                        modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                        shape = RoundedCornerShape(28.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = if (on) androidx.compose.ui.graphics.Color(0xFF0A84FF)
                                else if (dark) androidx.compose.ui.graphics.Color(0xFF182131) else androidx.compose.ui.graphics.Color.White,
                            contentColor = if (on) androidx.compose.ui.graphics.Color.White
                                else if (dark) androidx.compose.ui.graphics.Color(0xFFF2F5FA) else androidx.compose.ui.graphics.Color(0xFF16181D),
                        ),
                        border = androidx.compose.foundation.BorderStroke(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f)),
                    ) {
                        Text(
                            text, fontWeight = FontWeight.SemiBold,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                repeat(perRow.coerceAtLeast(1) - rowOptions.size) {
                    androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}
