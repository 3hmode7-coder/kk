package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val VulpisDarkColorScheme = darkColorScheme(
    primary = EmberOrange,
    onPrimary = Color.White,
    primaryContainer = EmberOrangeContainer,
    onPrimaryContainer = Color(0xFFFFDDD2),
    secondary = DevCyan,
    onSecondary = SlateAbyss,
    secondaryContainer = DevCyanContainer,
    onSecondaryContainer = Color(0xFFC8EEFF),
    tertiary = PrivateViolet,
    onTertiary = Color.White,
    tertiaryContainer = PrivateVioletContainer,
    onTertiaryContainer = Color(0xFFF1DAFF),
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
    primaryContainer = Color(0xFFFFE6DC),
    onPrimaryContainer = Color(0xFF4D1705),
    secondary = DevCyanDeep,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD9EEFF),
    onSecondaryContainer = Color(0xFF002747),
    tertiary = Color(0xFF8B3DFF),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF3E8FF),
    onTertiaryContainer = Color(0xFF3A0764),
    background = LightCanvas,
    onBackground = TextPrimaryLight,
    surface = LightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = TextSecondaryLight,
    outline = LightOutline,
    error = Color(0xFFD92D20),
    onError = Color.White
)

// Generous iPhone-inspired continuous squircle curves
private val VulpisShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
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
