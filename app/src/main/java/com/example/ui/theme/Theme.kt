package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

private val BloxSeasColorScheme = darkColorScheme(
    primary = PirateGold,
    onPrimary = OceanAbyss,
    primaryContainer = PirateAmber,
    onPrimaryContainer = OceanAbyss,
    secondary = TropicalCyan,
    onSecondary = OceanAbyss,
    secondaryContainer = OceanElevated,
    onSecondaryContainer = TropicalCyan,
    tertiary = XpViolet,
    onTertiary = OceanAbyss,
    background = OceanAbyss,
    onBackground = ParchmentCream,
    surface = OceanSurface,
    onSurface = ParchmentCream,
    surfaceVariant = OceanElevated,
    onSurfaceVariant = InkSlate,
    error = CoralCrimson,
    onError = ParchmentCream,
    outline = GlassBorder
)

val BloxSeasShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp)
)

@Composable
fun BloxSeasTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = BloxSeasColorScheme,
        typography = Typography,
        shapes = BloxSeasShapes,
        content = content
    )
}
