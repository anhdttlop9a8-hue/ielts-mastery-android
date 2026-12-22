package com.ieltsmastery.app.ui.theme

import androidx.compose.ui.graphics.Color

object AcademicPalette {
    // Academic Paper Canvas (Layer 2 — warm editorial paper, never stark harsh white)
    val PaperLight = Color(0xFFF7F6F2)
    val PaperDark = Color(0xFF0F1215)
    val SurfaceLight = Color(0xFFFFFFFF)
    val SurfaceDark = Color(0xFF181C21)
    val SurfaceSubtleLight = Color(0xFFF0EEE8)
    val SurfaceSubtleDark = Color(0xFF21262D)

    // Editorial Ink (>= 4.5:1 guaranteed)
    val InkLight = Color(0xFF14181F)
    val InkMutedLight = Color(0xFF5A6270)
    val InkDark = Color(0xFFF1F3F5)
    val InkMutedDark = Color(0xFF9AA3AE)

    // Academic Monochrome Accent + Warm Milestone Highlight
    val DeepEmerald = Color(0xFF1B5E4B)
    val DeepEmeraldDark = Color(0xFF34A885)
    val EmeraldTintLight = Color(0xFFEBF4F1)
    val EmeraldTintDark = Color(0xFF162D26)
    val OxfordNavy = Color(0xFF1D3557)
    val WarmAmber = Color(0xFFD97706)
    val AmberTintLight = Color(0xFFFEF3C7)
    val AmberTintDark = Color(0xFF2C2212)

    // Semantic Tokens
    val Correct = Color(0xFF15803D)
    val Wrong = Color(0xFFB91C1C)
    val HighlightYellow = Color(0xFFFEF08A)
    val HighlightSky = Color(0xFFBAE6FD)
    val HighlightRose = Color(0xFFFBCFE8)

    // Soft Hairline Borders (never boxy dark wireframes)
    val BorderLight = Color(0xFFE7E4DC)
    val BorderDark = Color(0xFF272D35)

    // Calibrated Liquid Glass Optics (crisp luminous frost, zero sharp text bleed)
    val GlassTintLight = Color(0xD8FFFFFF)
    val GlassTintDark = Color(0xD6181D23)
    val CrispFrostLight = Color(0xF5FFFFFF)
    val CrispFrostDark = Color(0xF2191E24)
    val GlassHairlineLight = Color(0xCCFFFFFF)
    val GlassHairlineDark = Color(0x4DFFFFFF)
    val GlassDividerLight = Color(0xFFE7E4DC)
    val GlassDividerDark = Color(0xFF272D35)

    fun subtleSurface(darkTheme: Boolean): Color = if (darkTheme) SurfaceSubtleDark else SurfaceSubtleLight

    fun border(darkTheme: Boolean): Color = if (darkTheme) BorderDark else BorderLight

    fun emeraldTint(darkTheme: Boolean): Color = if (darkTheme) EmeraldTintDark else EmeraldTintLight

    fun amberTint(darkTheme: Boolean): Color = if (darkTheme) AmberTintDark else AmberTintLight
}
