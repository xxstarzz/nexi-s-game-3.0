package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp

private val NexiColorScheme = darkColorScheme(
    primary = NexiCyan,
    onPrimary = ObsidianVoid,
    primaryContainer = NexiCyanDark,
    onPrimaryContainer = CreamParchment,
    secondary = AmberGold,
    onSecondary = ObsidianVoid,
    secondaryContainer = AmberGoldDark,
    onSecondaryContainer = CreamParchment,
    tertiary = EpicViolet,
    onTertiary = ObsidianVoid,
    background = NightPlum,
    onBackground = CreamParchment,
    surface = SurfacePlum,
    onSurface = CreamParchment,
    surfaceVariant = SurfacePlumElevated,
    onSurfaceVariant = CreamMuted,
    error = ChiliRed,
    onError = CreamParchment,
    outline = GlassBorderStrong,
)

private val NexiShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun MyApplicationTheme(
    displayFont: FontFamily = FontFamily.SansSerif,
    bodyFont: FontFamily = FontFamily.SansSerif,
    content: @Composable () -> Unit,
) {
    val typography = remember(displayFont, bodyFont) {
        buildTypography(displayFont = displayFont, bodyFont = bodyFont)
    }
    MaterialTheme(
        colorScheme = NexiColorScheme,
        typography = typography,
        shapes = NexiShapes,
        content = content,
    )
}
