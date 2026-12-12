package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val TunoDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = ObsidianVoid,
    primaryContainer = DeepIndigoSurface,
    onPrimaryContainer = CyanGlow,
    secondary = NeonViolet,
    onSecondary = TextPure,
    secondaryContainer = ElevatedGlassSurface,
    onSecondaryContainer = TextPure,
    tertiary = PulseMagenta,
    onTertiary = TextPure,
    tertiaryContainer = DeepIndigoSurface,
    onTertiaryContainer = PulseMagenta,
    background = ObsidianVoid,
    onBackground = TextPure,
    surface = MidnightSlate,
    onSurface = TextPure,
    surfaceVariant = DeepIndigoSurface,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = MidnightSlate,
    surfaceContainer = DeepIndigoSurface,
    surfaceContainerHigh = ElevatedGlassSurface,
    surfaceContainerHighest = ColorTokens.HighestSurface,
    outline = GlassBorder,
    outlineVariant = GlassSubtleBorder,
    error = CoralError,
    onError = ObsidianVoid
)

private object ColorTokens {
    val HighestSurface = androidx.compose.ui.graphics.Color(0xFF233054)
}

val TunoShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun TunoTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = TunoDarkColorScheme,
        typography = TunoTypography,
        shapes = TunoShapes,
        content = content
    )
}
