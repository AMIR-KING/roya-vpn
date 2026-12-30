package com.carbonvpn.app.ui.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import com.carbonvpn.app.ui.theme.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carbonvpn.app.data.update.GitHubReleases
import com.carbonvpn.app.shared.resources.Res
import com.carbonvpn.app.shared.resources.ic_github
import com.carbonvpn.app.shared.resources.ic_ios_share
import com.carbonvpn.app.shared.resources.ic_telegram
import com.carbonvpn.app.shared.resources.rate_action_later
import com.carbonvpn.app.shared.resources.star_ask_body
import com.carbonvpn.app.shared.resources.star_ask_title
import com.carbonvpn.app.shared.resources.support_intro
import com.carbonvpn.app.shared.resources.support_issue
import com.carbonvpn.app.shared.resources.support_issue_sub
import com.carbonvpn.app.shared.resources.support_promise
import com.carbonvpn.app.shared.resources.support_qr
import com.carbonvpn.app.shared.resources.support_qr_sub
import com.carbonvpn.app.shared.resources.support_share
import com.carbonvpn.app.shared.resources.support_share_sub
import com.carbonvpn.app.shared.resources.support_share_text
import com.carbonvpn.app.shared.resources.support_star
import com.carbonvpn.app.shared.resources.support_subtitle
import com.carbonvpn.app.shared.resources.support_telegram
import com.carbonvpn.app.shared.resources.support_telegram_sub
import com.carbonvpn.app.shared.resources.support_title
import com.carbonvpn.app.shared.resources.support_ways
import com.carbonvpn.app.domain.model.AppDesign
import com.carbonvpn.app.ui.roya.RoyaShapes
import com.carbonvpn.app.ui.components.QrCode
import com.carbonvpn.app.ui.platform.LocalPlatform
import com.carbonvpn.app.ui.theme.LocalAppDesign
import org.jetbrains.compose.resources.stringResource


/** Carbon takes no money: what helps is a star, a friend, and a word about what broke. */
@Composable
fun SupportPage(contentPadding: PaddingValues, modifier: Modifier, reduceMotion: Boolean = false) {
    val platform = LocalPlatform.current
    val look = AiLook.current()
    val shareText = stringResource(Res.string.support_share_text)

    SettingsPageScaffold(
        title = stringResource(Res.string.support_title),
        contentPadding = contentPadding,
        modifier = modifier,
        art = SettingsArts.Support,
    ) {
        val roya = false
        val card = RoundedCornerShape(28.dp)
        // First original heart card only (Amir 2026-12-28): dotted pink
        // heart on the gray dot grid, Developed text below the card.
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).clip(card).background(look.fill).border(1.4.dp, androidx.compose.ui.graphics.Color(0xFF0A84FF).copy(alpha = 0.40f), card).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val pulse by if (reduceMotion) androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(0.5f) }
                else rememberInfiniteTransition(label = "heartPulse").animateFloat(0f, 1f, infiniteRepeatable(tween(1600, easing = LinearEasing)), label = "pulse")
            // One heartbeat (lub-dub) drives heart scale, dot glow and text together.
            val beat = run {
                val ph = pulse % 1f
                fun bump(center: Float, width: Float, amp: Float): Float {
                    val d = kotlin.math.abs(ph - center)
                    return amp * kotlin.math.exp(-(d * d) / (2f * width * width))
                }
                (bump(0.08f, 0.045f, 1f) + bump(0.24f, 0.055f, 0.65f)).coerceIn(0f, 1f)
            }
            // Carbon's heart card exactly: dotted pink heart on a gray dot
            // grid (Carbon SupportHero DotHeart), no glow disc.
            Canvas(Modifier.fillMaxWidth().height(180.dp)) {
                val heartRows = listOf("..###...###..",".#####.#####.","#############","#############","#############",".###########.","..#########..","...#######...","....#####....",".....###.....","......#......")
                val cols = 80; val rows = 24
                val step = minOf(size.width / cols, size.height / rows)
                val left = (size.width - step * cols) / 2f
                val top = (size.height - step * rows) / 2f
                for (row in 0 until rows) for (col in 0 until cols) {
                    val heartCol = (col - 20) / 3
                    val heartRow = row / 2
                    val insideHeart = col in 20 until 59 && heartRows.getOrNull(heartRow)?.getOrNull(heartCol) == '#'
                    val center = Offset(left + (col + 0.5f) * step, top + (row + 0.5f) * step)
                    when {
                        insideHeart -> drawCircle(Color(0xFFE91E63).copy(alpha = 0.88f + 0.12f * beat), step * (0.42f + 0.10f * beat), center)
                        else -> drawCircle(look.text.copy(alpha = 0.28f), step * 0.26f, center)
                    }
                }
            }
        }

        Text(
            "Developed By Amir Alizadeh",
            style = look.body.copy(fontWeight = FontWeight.SemiBold), color = look.soft, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 4.dp),
        )
        Text(
            if (androidx.compose.ui.text.intl.Locale.current.language == "fa") "اینترنت آزاد، حق همه‌ست؛ Roya VPN رو به کسی برسون که بهش نیاز داره ❤️" else "Free internet is everyone's right; pass Roya VPN to someone who needs it ❤️",
            style = look.body.copy(fontWeight = FontWeight.Bold), color = look.text, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp),
        )
        SettingsGroup {
            SettingsMenuRow(stringResource(Res.string.support_share), "", leadingIcon = Res.drawable.ic_ios_share) { platform.shareText(shareText) }
        }

    }
}

/** The one request for a star, after a few connections that worked. */
@Composable
internal fun StarRequest(onDismiss: () -> Unit) { onDismiss() }


