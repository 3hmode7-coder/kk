package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape

private val VulpisDarkColorScheme = darkColorScheme(
    primary = EmberOrange,
    onPrimary = Color.White,
    primaryContainer = EmberOrangeContainer,
    onPrimaryContainer = Color(0xFFFFD8C9),
    secondary = DevCyan,
    onSecondary = SlateAbyss,
    secondaryContainer = DevCyanContainer,
    onSecondaryContainer = Color(0xFFBDF2FF),
    tertiary = PrivateViolet,
    onTertiary = Color.White,
    tertiaryContainer = PrivateVioletContainer,
    onTertiaryContainer = Color(0xFFEBD4FF),
    background = SlateAbyss,
    onBackground = TextPrimaryDark,
    surface = SlateSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = SlateSurfaceVariant,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerHighest = SlateElevated,
    outline = SlateOutline,
    error = Status5xx,
    onError = Color.White
)

private val VulpisLightColorScheme = lightColorScheme(
    primary = EmberOrangeDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE5DA),
    onPrimaryContainer = Color(0xFF4A1605),
    secondary = Color(0xFF007EA7),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD6F4FF),
    onSecondaryContainer = Color(0xFF002B3A),
    tertiary = Color(0xFF7E22CE),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF3E8FF),
    onTertiaryContainer = Color(0xFF3B0764),
    background = LightCanvas,
    onBackground = TextPrimaryLight,
    surface = LightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = TextSecondaryLight,
    outline = LightOutline,
    error = Color(0xFFDC2626),
    onError = Color.White
)

private val VulpisShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun VulpisDevTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) VulpisDarkColorScheme else VulpisLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = VulpisTypography,
        shapes = VulpisShapes,
        content = content
    )
}
