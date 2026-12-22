package com.ieltsmastery.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = AcademicPalette.DeepEmerald,
    onPrimary = Color.White,
    primaryContainer = AcademicPalette.EmeraldTintLight,
    onPrimaryContainer = AcademicPalette.DeepEmerald,
    secondary = AcademicPalette.OxfordNavy,
    onSecondary = Color.White,
    background = AcademicPalette.PaperLight,
    onBackground = AcademicPalette.InkLight,
    surface = AcademicPalette.SurfaceLight,
    onSurface = AcademicPalette.InkLight,
    surfaceVariant = AcademicPalette.SurfaceSubtleLight,
    onSurfaceVariant = AcademicPalette.InkMutedLight,
    outline = AcademicPalette.BorderLight,
    error = AcademicPalette.Wrong,
    onError = Color.White,
)

private val DarkColors = darkColorScheme(
    primary = AcademicPalette.DeepEmeraldDark,
    onPrimary = Color(0xFF071A14),
    primaryContainer = AcademicPalette.EmeraldTintDark,
    onPrimaryContainer = AcademicPalette.DeepEmeraldDark,
    secondary = AcademicPalette.OxfordNavy,
    onSecondary = Color.White,
    background = AcademicPalette.PaperDark,
    onBackground = AcademicPalette.InkDark,
    surface = AcademicPalette.SurfaceDark,
    onSurface = AcademicPalette.InkDark,
    surfaceVariant = AcademicPalette.SurfaceSubtleDark,
    onSurfaceVariant = AcademicPalette.InkMutedDark,
    outline = AcademicPalette.BorderDark,
    error = AcademicPalette.Wrong,
    onError = Color.White,
)

@Composable
fun IeltsMasteryTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AcademicTypography,
        content = content,
    )
}
