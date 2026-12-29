package com.carbonvpn.app.ui.roya

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carbonvpn.app.ui.components.LocalPageBack
import com.carbonvpn.app.ui.settings.SettingsArt
import com.carbonvpn.app.ui.settings.sharedArt

@Composable
fun RoyaPageHeader(
    title: String,
    subtitle: String?,
    art: SettingsArt?,
    modifier: Modifier = Modifier,
    scroll: ScrollState? = null,
) {
    val c = Roya.colors
    val back = LocalPageBack.current
    Column(
        modifier.fillMaxWidth().padding(horizontal = RoyaMetrics.gutter),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (back != null) RoyaBackButton(back)
        if (art == null) {
            Text(title, style = RoyaType.display(), color = c.ink, modifier = Modifier.padding(horizontal = 4.dp))
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = RoyaType.body(), color = c.muted, modifier = Modifier.padding(horizontal = 4.dp))
            }
            return@Column
        }
        val prominent = RoyaTiles.isProminent(art.key)
        val tone = c.tone(RoyaTiles.toneOf(art.key))
        val accent = if (prominent) c.lime else tone.content
        val accentInk = if (prominent) c.onLime else tone.container
        val spin = (scroll?.value ?: 0) * 0.12f
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 148.dp)
                .clip(RoyaShapes.hero())
                .background(tone.container)
                .royaMotif(art.shape, tone.content, 170.dp, 18f + spin, enabled = Roya.prefs.motifs, alpha = 0.1f, bleedX = 36.dp, bleedY = 44.dp),
        ) {
            CompositionLocalProvider(LocalContentColor provides tone.content) {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                        if (Roya.prefs.indexes) RoyaIndex(RoyaTiles.ordinalOf(art.key), tone.content)
                        Spacer(Modifier.weight(1f))
                        RoyaBadge(
                            shape = art.shape,
                            container = accent,
                            content = accentInk,
                            icon = art.icon,
                            size = 48.dp,
                            rotation = 12f + spin,
                            modifier = Modifier.sharedArt(art),
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            title,
                            style = RoyaType.title(if (title.length > 18) 28.sp else 36.sp),
                            color = tone.content,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                subtitle,
                                style = RoyaType.body(),
                                color = tone.content.copy(alpha = 0.82f),
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RoyaGroupLabel(title: String, modifier: Modifier = Modifier) {
    RoyaCaption(title, modifier.padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 4.dp))
}
