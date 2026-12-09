package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val FlightShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun Flight56Theme(
    darkTheme: Boolean = true,
    highContrast: Boolean = false,
    accentHex: Long = 0xFF00E5FF,
    secondaryHex: Long = 0xFFFF3D57,
    fontPreset: String = "Space Grotesk",
    fontScale: Float = 1.0f,
    content: @Composable () -> Unit,
) {
    val primary = if (highContrast) HighContrastYellow else Color(accentHex)
    val secondary = if (highContrast) Color(0xFF00FFFF) else Color(secondaryHex)

    val colorScheme = when {
        highContrast -> darkColorScheme(
            primary = primary,
            onPrimary = HighContrastBlack,
            secondary = secondary,
            onSecondary = HighContrastBlack,
            tertiary = EmeraldBoost,
            background = HighContrastBlack,
            onBackground = Color.White,
            surface = Color(0xFF0A0A0A),
            onSurface = Color.White,
            surfaceVariant = Color(0xFF141414),
            onSurfaceVariant = Color.White,
            outline = Color.White,
        )
        darkTheme -> darkColorScheme(
            primary = primary,
            onPrimary = VoidObsidian,
            primaryContainer = primary.copy(alpha = 0.16f),
            onPrimaryContainer = primary,
            secondary = secondary,
            onSecondary = InkWhite,
            secondaryContainer = secondary.copy(alpha = 0.18f),
            onSecondaryContainer = secondary,
            tertiary = SolarAmber,
            onTertiary = VoidObsidian,
            background = VoidObsidian,
            onBackground = InkWhite,
            surface = DeepSlate,
            onSurface = InkWhite,
            surfaceVariant = ElevatedGlass,
            onSurfaceVariant = InkMuted,
            outline = GlassBorder,
            outlineVariant = SubtleDivider,
        )
        else -> lightColorScheme(
            primary = Color(0xFF007799),
            onPrimary = Color.White,
            secondary = secondary,
            onSecondary = Color.White,
            tertiary = Color(0xFFB37400),
            background = LightCloud,
            onBackground = LightInk,
            surface = LightSurface,
            onSurface = LightInk,
            surfaceVariant = Color(0xFFE7ECF4),
            onSurfaceVariant = Color(0xFF475569),
            outline = Color(0xFFCBD5E1),
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = buildFlightTypography(fontPreset = fontPreset, scale = fontScale),
        shapes = FlightShapes,
        content = content,
    )
}
