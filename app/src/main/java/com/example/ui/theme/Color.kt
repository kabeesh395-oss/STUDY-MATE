package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Dark Theme Colors
val BgDark = Color(0xFF000000) // Pure black #000000
val SurfaceDark = Color(0xFF111111) // Dark Surface #111111
val CardDark = Color(0xFF1A1A1A) // Secondary Surface #1A1A1A
val CardBorderDark = Color(0x1AFFFFFF) // White 10% subtle border

val PrimaryText = Color(0xFFFFFFFF) // White text #FFFFFF
val SecondaryText = Color(0xFFA1A1AA) // Grey secondary text #A1A1AA
val MutedText = Color(0x71A1A1AA) // Muted grey

// Light Theme Colors (Clean Daylight & Eye Care)
val BgLight = Color(0xFFF8FAFC) // Soft slate 50 background
val SurfaceLight = Color(0xFFFFFFFF) // Pure white card surface
val CardLight = Color(0xFFFFFFFF) // Card surface
val CardBorderLight = Color(0xFFE2E8F0) // Slate 200 border

val PrimaryTextLight = Color(0xFF0F172A) // Slate 900 primary text
val SecondaryTextLight = Color(0xFF475569) // Slate 600 secondary text
val MutedTextLight = Color(0xFF94A3B8) // Slate 400 muted text

val ElectricBlue = Color(0xFF3B82F6) // Electric Blue #3B82F6
val ElectricBlueLight = Color(0xFF60A5FA)
val ElectricBlueDark = Color(0xFF1D4ED8)
val CyberPurple = Color(0xFF8B5CF6)
val CyberPink = Color(0xFFEC4899)
val FlameOrange = Color(0xFFF97316)

val StatusSuccess = Color(0xFF22C55E) // Success Green #22C55E
val StatusWarning = Color(0xFFF59E0B)
val StatusDanger = Color(0xFFEF4444) // Red Accent #EF4444

val NeonGreen = Color(0xFF22C55E)
val NeonCyan = Color(0xFF06B6D4)
val BenGlow = Color(0x263B82F6)

val GlassBorder = Color(0x1F262626) // Subtle border (#262626)
val GlassBlueBorder = Color(0x4D3B82F6)




// Study Desk dashboard palette (separate from the app's established semantic theme).
internal data class StudyDeskColors(
    val canvas: Color,
    val ink: Color,
    val secondary: Color,
    val accent: Color,
    val onAccent: Color,
    val selected: Color,
    val toolTint: Color,
    val track: Color,
    val divider: Color
)

internal fun studyDeskColors(dark: Boolean): StudyDeskColors =
    if (dark) StudyDeskColors(
        canvas = Color(0xFF10231F),
        ink = Color(0xFFE6F2E9),
        secondary = Color(0xFFB5C7BE),
        accent = Color(0xFFCDF34A),
        onAccent = Color(0xFF12352A),
        selected = Color(0xFF385243),
        toolTint = Color(0xFF46513A),
        track = Color(0xFF35473F),
        divider = Color(0xFF3E544A)
    ) else StudyDeskColors(
        canvas = Color(0xFFF7F8F3),
        ink = Color(0xFF093A2B),
        secondary = Color(0xFF52665C),
        accent = Color(0xFFC5E629),
        onAccent = Color(0xFF12352A),
        selected = Color(0xFFEAF4C1),
        toolTint = Color(0xFFFFEDAE),
        track = Color(0xFFE8E8D9),
        divider = Color(0xFFD9DED1)
    )
