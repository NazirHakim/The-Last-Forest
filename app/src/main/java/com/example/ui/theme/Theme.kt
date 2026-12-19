package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LastForestColorScheme = darkColorScheme(
    primary = EmeraldGlow,
    onPrimary = ForestVoid,
    primaryContainer = ForestCanopy,
    onPrimaryContainer = MoonlightSilver,
    secondary = AmberLantern,
    onSecondary = ForestVoid,
    secondaryContainer = ForestSurfaceHigh,
    onSecondaryContainer = MoonlightSilver,
    tertiary = MossAccent,
    onTertiary = ForestVoid,
    background = ForestVoid,
    onBackground = MoonlightSilver,
    surface = ForestNight,
    onSurface = MoonlightSilver,
    surfaceVariant = ForestSurface,
    onSurfaceVariant = MistSage,
    outline = ForestOutline,
    error = CrimsonImpact,
    onError = ForestVoid
)

private val LastForestShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

@Composable
fun LastForestTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LastForestColorScheme,
        typography = Typography,
        shapes = LastForestShapes,
        content = content
    )
}
