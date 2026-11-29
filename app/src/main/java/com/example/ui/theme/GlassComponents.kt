package com.example.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Ambient luminous canvas that sits behind translucent glass surfaces so frosted borders
 * and specular highlights have genuine depth in both Dark and Light Studio themes.
 */
@Composable
fun VulpisAmbientCanvas(
    modifier: Modifier = Modifier,
    isPrivateMode: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val baseBg = MaterialTheme.colorScheme.background

    val primaryGlow = when {
        isPrivateMode -> PrivateViolet.copy(alpha = if (isDark) 0.22f else 0.14f)
        isDark -> EmberOrange.copy(alpha = 0.16f)
        else -> EmberOrange.copy(alpha = 0.10f)
    }
    val secondaryGlow = when {
        isPrivateMode -> Color(0xFF6366F1).copy(alpha = if (isDark) 0.18f else 0.12f)
        isDark -> DevCyan.copy(alpha = 0.15f)
        else -> DevCyan.copy(alpha = 0.12f)
    }

    Box(
        modifier = modifier
            .background(baseBg)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(primaryGlow, Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.12f),
                        radius = size.maxDimension * 0.58f
                    ),
                    radius = size.maxDimension * 0.58f,
                    center = Offset(size.width * 0.85f, size.height * 0.12f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(secondaryGlow, Color.Transparent),
                        center = Offset(size.width * 0.15f, size.height * 0.72f),
                        radius = size.maxDimension * 0.62f
                    ),
                    radius = size.maxDimension * 0.62f,
                    center = Offset(size.width * 0.15f, size.height * 0.72f)
                )
            },
        content = content
    )
}

/**
 * Modern Material 3 Glassmorphic container with translucent multi-stop sheen,
 * specular edge refraction border, and optional subtle accent tint.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
    accentColor: Color? = null,
    borderWidth: Dp = 1.dp,
    elevated: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val topFill = if (isDark) {
        if (elevated) Color(0xCC222842) else Color(0xB8181E33)
    } else {
        if (elevated) Color(0xE6FFFFFF) else Color(0xCCF8FAFF)
    }
    val bottomFill = if (isDark) {
        if (elevated) Color(0xB3151A2C) else Color(0x9E101423)
    } else {
        if (elevated) Color(0xCCF1F5FD) else Color(0xB3E8EEF9)
    }

    val topHighlight = if (isDark) Color.White.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.90f)
    val midStroke = accentColor?.copy(alpha = if (isDark) 0.34f else 0.28f)
        ?: if (isDark) Color.White.copy(alpha = 0.09f) else Color(0xFF94A3B8).copy(alpha = 0.30f)
    val bottomStroke = accentColor?.copy(alpha = if (isDark) 0.18f else 0.14f)
        ?: if (isDark) Color.White.copy(alpha = 0.05f) else Color(0xFF94A3B8).copy(alpha = 0.18f)

    val fillBrush = Brush.verticalGradient(
        colors = listOf(topFill, bottomFill)
    )
    val rimBrush = Brush.linearGradient(
        colors = listOf(topHighlight, midStroke, bottomStroke)
    )

    val baseModifier = modifier
        .clip(shape)
        .background(fillBrush)
        .border(width = borderWidth, brush = rimBrush, shape = shape)
        .let { m -> if (onClick != null) m.clickable(onClick = onClick) else m }

    Box(modifier = baseModifier, content = content)
}
