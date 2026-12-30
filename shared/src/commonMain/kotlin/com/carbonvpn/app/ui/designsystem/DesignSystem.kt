package com.carbonvpn.app.ui.designsystem

import androidx.compose.ui.graphics.Color

/**
 * Roya design system — the ONLY place card/button/icon/input/chip
 * colors, borders and shadows are defined. Implementations live in
 * ui/components/SeatedCard.kt (seated, SeatedIconButton, SeatedChip,
 * seatedTextFieldColors) and are re-exported through these tokens.
 * New UI must use these; see RULES.md and SCREENS.md.
 */
object RoyaDesign {
    val Blue = Color(0xFF0A84FF)
    val LightCard = Color.White
    val LightBorder = Color(0xFF0A84FF).copy(alpha = 0.40f)
    val DarkPage = Color(0xFF0B0F17)
    val DarkCard = Color(0xFF182131)
    val DarkBorder = Color(0xFF3D7BD9)
    val DarkText = Color(0xFFF2F5FA)
    val DarkMuted = Color(0xFFA3AEC2)
    val DarkButtonBorder = Color(0xFF6FB6FF)
    val ChipSelected = Color(0xFFE8F3FF)
    val ChipText = Color(0xFF16181D)
    val ChipSelectedText = Color(0xFF0A5FCC)
    val ToolCircle = Color(0xFFEAF4FF)
    val DangerCircle = Color(0xFFFDECEA)
}
