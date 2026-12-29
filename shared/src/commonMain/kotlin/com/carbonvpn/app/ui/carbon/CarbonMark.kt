package com.carbonvpn.app.ui.carbon

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import com.carbonvpn.app.ui.theme.RoundedCornerShape
import com.carbonvpn.app.shared.resources.*

/** Carbon's tile colours: white with a black C on a dark screen, black with a white C on a light one. */
object CarbonMarkColors {
    @Composable
    fun dark(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

    @Composable
    fun tile(): Color = if (dark()) Color.White else Color(0xFF0B0B0C)

    @Composable
    fun mark(): Color = if (dark()) Color(0xFF0B0B0C) else Color.White
}

/** The chosen faceted R icon, wherever the app mark shows inside the app. */
@Composable
fun CarbonMarkTile(size: Dp, modifier: Modifier = Modifier, shape: Shape = RoundedCornerShape(size * 0.24f)) {
    val id = com.carbonvpn.app.ui.platform.LocalPlatform.current.appIcon
    val res = when (id) {
        "green" -> com.carbonvpn.app.shared.resources.Res.drawable.ic_roya_facet_green
        "purple" -> com.carbonvpn.app.shared.resources.Res.drawable.ic_roya_facet_purple
        "red" -> com.carbonvpn.app.shared.resources.Res.drawable.ic_roya_facet_red
        "gold" -> com.carbonvpn.app.shared.resources.Res.drawable.ic_roya_facet_gold
        "pink" -> com.carbonvpn.app.shared.resources.Res.drawable.ic_roya_facet_pink
        "turquoise" -> com.carbonvpn.app.shared.resources.Res.drawable.ic_roya_facet_turquoise
        "orange" -> com.carbonvpn.app.shared.resources.Res.drawable.ic_roya_facet_orange
        "white" -> com.carbonvpn.app.shared.resources.Res.drawable.ic_roya_facet_white
        "mask" -> com.carbonvpn.app.shared.resources.Res.drawable.ic_roya_facet_mask
        "black" -> com.carbonvpn.app.shared.resources.Res.drawable.ic_roya_facet_black
        "bird" -> com.carbonvpn.app.shared.resources.Res.drawable.ic_roya_bird
        else -> com.carbonvpn.app.shared.resources.Res.drawable.ic_roya_facet_blue
    }
    androidx.compose.foundation.Image(
        painter = org.jetbrains.compose.resources.painterResource(res),
        contentDescription = null,
        modifier = modifier.size(size).clip(shape),
        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
    )
}
