package com.carbonvpn.app.ui.noir

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.carbonvpn.app.ui.theme.RoundedCornerShape
import org.jetbrains.compose.resources.painterResource
import com.carbonvpn.app.shared.resources.Res
import com.carbonvpn.app.shared.resources.ic_origami

/** Roya VPN brand icon (Amir 2026-12-28): exact user artwork, blue origami R + orange facet. */
@Composable
fun OrigamiMark(modifier: Modifier = Modifier) {
    Image(painterResource(Res.drawable.ic_origami), contentDescription = "Roya VPN", modifier = modifier.clip(RoundedCornerShape(28.dp)), contentScale = ContentScale.Fit)
}
