@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.carbonvpn.app.ui.servers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            placeholder = { Text(stringResource(Res.string.manual_remark)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp), colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(focusedContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, unfocusedContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, disabledContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, focusedBorderColor = androidx.compose.ui.graphics.Color(0xFF0A84FF), unfocusedBorderColor = androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f)))
        // Display only (Amir 2026-12-28): selection happens in the regions
        // card below; this card just shows the selected country + flag.
        PsiphonCountryField(
            selected = country,
            onSelect = { country = it },
            displayOnly = true,
        )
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
        PickerField(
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
                placeholder = { Text(stringResource(Res.string.psiphon_cdn_ips)) },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp), colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(focusedContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, unfocusedContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, disabledContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, focusedBorderColor = androidx.compose.ui.graphics.Color(0xFF0A84FF), unfocusedBorderColor = androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f)))
            OutlinedTextField(
                value = cdnSni,
                onValueChange = { cdnSni = it },
                placeholder = { Text(stringResource(Res.string.psiphon_cdn_sni)) },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp), colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(focusedContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, unfocusedContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, disabledContainerColor = if (androidx.compose.material3.MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, focusedBorderColor = androidx.compose.ui.graphics.Color(0xFF0A84FF), unfocusedBorderColor = androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f)))
        }
        // Roya/Vc44: add button at the bottom of every engine page.
        com.carbonvpn.app.ui.settings.AiButton(
            if (fa) "افزودن و فعال‌کردن" else "Add and activate",
            primary = true, enabled = true, modifier = Modifier.fillMaxWidth(),
        ) { save() }
        }
    }
}
