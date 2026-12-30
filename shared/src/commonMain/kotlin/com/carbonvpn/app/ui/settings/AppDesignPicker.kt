@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.carbonvpn.app.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import com.carbonvpn.app.ui.theme.CircleShape
import com.carbonvpn.app.ui.theme.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carbonvpn.app.domain.model.AppDesign
import com.carbonvpn.app.shared.resources.Res
import com.carbonvpn.app.shared.resources.*
import com.carbonvpn.app.ui.noir.Noir
import com.carbonvpn.app.ui.noir.NoirSettingsDesignPreview
import com.carbonvpn.app.ui.noir.NoirType
import com.carbonvpn.app.ui.noir.noirPress
import com.carbonvpn.app.ui.noir.rememberNoirHaptics
import com.carbonvpn.app.ui.theme.CarbonGradients
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun AppDesignPicker(selected: AppDesign, onSelect: (AppDesign) -> Unit) {
    if (Noir.active) {
        NoirDesignPicker(selected, onSelect)
        return
    }

    SettingsSegment {
        Column(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 16.dp)) {
            Column(Modifier.padding(horizontal = 16.dp)) {
                Text(
                    stringResource(Res.string.home_design_title),
                    style = MaterialTheme.typography.bodyLargeEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    stringResource(Res.string.home_design_sub),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(14.dp))
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val cardWidth = maxOf(86.dp, (maxWidth - 56.dp) / 8f) // The last one in sight is cut, so it shows there are more.
                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .selectableGroup()
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {

                    DesignCard(
                        name = stringResource(Res.string.noir_settings_design_name),
                        selected = selected == AppDesign.Noir,
                        modifier = Modifier.width(cardWidth),
                        onClick = { onSelect(AppDesign.Noir) },
                    ) { NoirSettingsDesignPreview() }
                }
            }
        }
    }
}

/** The dressed Noir designs and their names, in the order they are shown. */
internal val SkinNames = emptyList<Pair<AppDesign, org.jetbrains.compose.resources.StringResource>>()

@Composable
private fun PixelPreview() {
    val cs = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxSize().padding(7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(Modifier.fillMaxWidth().height(10.dp).padding(horizontal = 6.dp)) {
            Box(Modifier.size(width = 26.dp, height = 8.dp).clip(CircleShape).background(cs.surfaceContainerHigh))
        }
        Column(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(cs.surfaceContainer),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                Modifier.size(42.dp).clip(MaterialShapes.Cookie12Sided.toShape()).background(cs.primary),
            )
            Spacer(Modifier.height(6.dp))
            Box(Modifier.size(width = 40.dp, height = 5.dp).clip(CircleShape).background(cs.onSurface.copy(alpha = 0.7f)))
        }
        Box(Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(7.dp)).background(cs.surfaceContainerHigh))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            Box(Modifier.weight(1f).height(12.dp).clip(RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 2.dp, bottomEnd = 2.dp)).background(cs.surfaceContainerHigh))
            Box(Modifier.weight(1f).height(12.dp).clip(RoundedCornerShape(topStart = 2.dp, bottomStart = 2.dp, topEnd = 6.dp, bottomEnd = 6.dp)).background(cs.surfaceContainerHigh))
        }
    }
}

@Composable
private fun DesignCard(
    name: String,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
    preview: @Composable () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val corner by animateDpAsState(if (selected) 32.dp else 20.dp, MaterialTheme.motionScheme.fastSpatialSpec(), label = "design-corner")
    val shape = RoundedCornerShape(corner)
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(150.dp)
                .clip(shape)
                .background(cs.surface)
                .border(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f), shape)
                .selectable(
                    selected = selected,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.RadioButton,
                    onClick = onClick,
                ),
        ) {
            preview()
            androidx.compose.animation.AnimatedVisibility(
                visible = selected,
                enter = scaleIn(MaterialTheme.motionScheme.fastSpatialSpec()),
                exit = scaleOut(MaterialTheme.motionScheme.fastSpatialSpec()),
                modifier = Modifier.align(Alignment.TopEnd).offset(x = (-10).dp, y = 10.dp),
            ) {
                Box(
                    Modifier.size(26.dp).clip(CircleShape).background(cs.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(Res.drawable.ic_check),
                        contentDescription = null,
                        tint = cs.onPrimary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            name,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) cs.primary else cs.onSurfaceVariant,
        )
    }
}

@Composable
private fun RoyaPreviewCard() {
    Box(Modifier.fillMaxSize().background(com.carbonvpn.app.ui.roya.Roya.colors.ground)) {
        com.carbonvpn.app.ui.roya.RoyaDesignPreview()
    }
}

@Composable
private fun OldPreview() {
    val cs = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxSize().padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Spacer(Modifier.height(4.dp))
        Box(
            Modifier
                .size(62.dp)
                .clip(MaterialShapes.Cookie9Sided.toShape())
                .background(CarbonGradients.idle),
            contentAlignment = Alignment.Center,
        ) {
            Text("C", color = Color.White, style = MaterialTheme.typography.titleLargeEmphasized)
        }
        Spacer(Modifier.height(2.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Box(Modifier.weight(1f).height(26.dp).clip(RoundedCornerShape(7.dp)).background(cs.surfaceContainerHighest))
            Box(Modifier.weight(1f).height(26.dp).clip(RoundedCornerShape(7.dp)).background(cs.surfaceContainerHighest))
        }
        Box(Modifier.fillMaxWidth().height(18.dp).clip(RoundedCornerShape(7.dp)).background(cs.primaryContainer))
        Box(Modifier.fillMaxWidth().height(18.dp).clip(RoundedCornerShape(9.dp)).background(cs.primary))
    }
}



@Composable
private fun NoirDesignPicker(selected: AppDesign, onSelect: (AppDesign) -> Unit) {
    val items = listOf(
        AppDesign.Noir to Res.string.noir_settings_design_name,
    )
    SettingsSegment {
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .selectableGroup()
                .padding(horizontal = 14.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items.forEach { (design, label) ->
                NoirDesignCard(stringResource(label), selected == design, { onSelect(design) }) {
                    when (design) {
                        else -> NoirSettingsDesignPreview()
                    }
                }
            }
        }
    }
}

@Composable
private fun NoirDesignCard(name: String, selected: Boolean, onClick: () -> Unit, preview: @Composable () -> Unit) {
    val c = Noir.colors
    val haptics = rememberNoirHaptics()
    val interaction = remember { MutableInteractionSource() }
    val ring by animateFloatAsState(if (selected) 1f else 0f, Noir.motion.bouncy(), label = "noir-design-ring")
    val r = ring.coerceIn(0f, 1f)
    val outer = Noir.corner * 0.62f
    val gap = (r * 4f).dp
    Column(
        Modifier
            .width(92.dp)
            .noirPress(interaction)
            .selectable(selected, interaction, null, true, Role.RadioButton) {
                if (!selected) haptics.tick()
                onClick()
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(164.dp)
                .graphicsLayer {
                    val scale = 0.97f + 0.03f * ring
                    scaleX = scale
                    scaleY = scale
                }
                .border(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f), RoundedCornerShape(outer))
                .padding(gap)
                .clip(RoundedCornerShape((outer - gap).coerceAtLeast(0.dp)))
                .background(c.ground),
        ) {
            preview()
        }
        Text(
            name,
            style = NoirType.label(13.sp, if (selected) FontWeight.Bold else FontWeight.Medium),
            color = lerp(c.text2, c.text, r),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
