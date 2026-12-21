package com.ieltsmastery.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = AcademicPalette.DeepEmerald,
    onPrimary = Color.White,
    secondary = AcademicPalette.OxfordNavy,
    onSecondary = Color.White,
    background = AcademicPalette.PaperLight,
    onBackground = AcademicPalette.InkLight,
    surface = AcademicPalette.PaperElevatedLight,
    onSurface = AcademicPalette.InkLight,
    onSurfaceVariant = AcademicPalette.InkMutedLight,
    error = AcademicPalette.Wrong,
    onError = Color.White,
)

private val DarkColors = darkColorScheme(
    primary = AcademicPalette.DeepEmeraldLight,
    onPrimary = Color.White,
    secondary = AcademicPalette.OxfordNavy,
    onSecondary = Color.White,
    background = AcademicPalette.PaperDark,
    onBackground = AcademicPalette.InkDark,
    surface = AcademicPalette.PaperElevatedDark,
    onSurface = AcademicPalette.InkDark,
    onSurfaceVariant = AcademicPalette.InkMutedDark,
    error = AcademicPalette.Wrong,
    onError = Color.White,
)

@Composable
fun IeltsMasteryTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AcademicTypography,
        content = content,
    )
}
