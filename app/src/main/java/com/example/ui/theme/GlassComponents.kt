package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Obsidian Black Liquid Glass backdrop with hardware-accelerated blur on Android 12+
 * and ultra-subtle smoked silver/graphite specular light reflections.
 */
@Composable
fun VulpisAmbientCanvas(
    modifier: Modifier = Modifier,
    isPrivateMode: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val baseBg = MaterialTheme.colorScheme.background

    val orbTopRight = when {
        isPrivateMode -> PrivateViolet.copy(alpha = if (isDark) 0.16f else 0.14f)
        isDark -> Color.White.copy(alpha = 0.08f)
        else -> Color(0xFF94A3B8).copy(alpha = 0.16f)
    }
    val orbMidLeft = when {
        isPrivateMode -> Color(0xFF6D28D9).copy(alpha = if (isDark) 0.14f else 0.12f)
        isDark -> Color(0xFFB4B4C2).copy(alpha = 0.055f)
        else -> Color(0xFFCBD5E1).copy(alpha = 0.22f)
    }
    val orbBottom = when {
        isPrivateMode -> Color(0xFF9333EA).copy(alpha = if (isDark) 0.12f else 0.10f)
        isDark -> Color.White.copy(alpha = 0.05f)
        else -> Color(0xFF94A3B8).copy(alpha = 0.12f)
    }

    val blurBackdropModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.blur(radius = 52.dp, edgeTreatment = BlurredEdgeTreatment.Unbounded)
    } else {
        Modifier
    }

    Box(
        modifier = modifier.background(
            Brush.verticalGradient(
                colors = if (isDark) {
                    listOf(Color(0xFF000000), Color(0xFF050507), Color(0xFF000000))
                } else {
                    listOf(Color(0xFFF5F7FA), baseBg, Color(0xFFE7ECF2))
                }
            )
        )
    ) {
        // Dedicated blurred smoked-glass reflection layer so foreground content stays crisp
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(blurBackdropModifier)
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(orbTopRight, Color.Transparent),
                            center = Offset(size.width * 0.82f, size.height * 0.12f),
                            radius = size.maxDimension * 0.52f
                        ),
                        radius = size.maxDimension * 0.52f,
                        center = Offset(size.width * 0.82f, size.height * 0.12f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(orbMidLeft, Color.Transparent),
                            center = Offset(size.width * 0.14f, size.height * 0.42f),
                            radius = size.maxDimension * 0.48f
                        ),
                        radius = size.maxDimension * 0.48f,
                        center = Offset(size.width * 0.14f, size.height * 0.42f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(orbBottom, Color.Transparent),
                            center = Offset(size.width * 0.65f, size.height * 0.88f),
                            radius = size.maxDimension * 0.50f
                        ),
                        radius = size.maxDimension * 0.50f,
                        center = Offset(size.width * 0.65f, size.height * 0.88f)
                    )
                }
        )
        content()
    }
}

/**
 * Smoked Obsidian Black Liquid Glass surface with glossy top specular reflection,
 * crisp monochrome glass rim bevel, and deep ambient elevation.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    accentColor: Color? = null,
    borderWidth: Dp = 1.dp,
    elevated: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val topFill = if (isDark) {
        if (elevated) Color(0xCC1C1C22) else Color(0xB8141418)
    } else {
        if (elevated) Color(0xF0FFFFFF) else Color(0xD9F8FAFC)
    }
    val midFill = if (isDark) {
        if (elevated) Color(0xC7101014) else Color(0xAD0B0B0E)
    } else {
        if (elevated) Color(0xE0F3F5F9) else Color(0xC7EDF0F5)
    }
    val bottomFill = if (isDark) {
        if (elevated) Color(0xDB060608) else Color(0xC4040406)
    } else {
        if (elevated) Color(0xD9E8EDF4) else Color(0xBFE2E8F0)
    }

    val topSpecular = if (isDark) Color.White.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.96f)
    val midStroke = if (isDark) {
        accentColor?.copy(alpha = 0.22f) ?: Color.White.copy(alpha = 0.11f)
    } else {
        accentColor?.copy(alpha = 0.24f) ?: Color(0xFF94A3B8).copy(alpha = 0.24f)
    }
    val bottomStroke = if (isDark) {
        Color.White.copy(alpha = 0.06f)
    } else {
        Color(0xFF94A3B8).copy(alpha = 0.14f)
    }

    val fillBrush = Brush.verticalGradient(
        colors = listOf(topFill, midFill, bottomFill)
    )
    val rimBrush = Brush.linearGradient(
        colors = listOf(topSpecular, midStroke, bottomStroke)
    )
    val innerSheenColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.58f)
    val tintWashColor = if (isDark) {
        accentColor?.copy(alpha = 0.035f) ?: Color.Transparent
    } else {
        accentColor?.copy(alpha = 0.04f) ?: Color.Transparent
    }

    val shadowMod = if (elevated) {
        Modifier.shadow(
            elevation = if (isDark) 14.dp else 8.dp,
            shape = shape,
            ambientColor = Color.Black.copy(alpha = if (isDark) 0.72f else 0.14f),
            spotColor = Color.Black.copy(alpha = if (isDark) 0.80f else 0.18f),
            clip = false
        )
    } else {
        Modifier
    }

    val baseModifier = modifier
        .then(shadowMod)
        .clip(shape)
        .background(fillBrush)
        .drawWithContent {
            if (tintWashColor != Color.Transparent) {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(tintWashColor, Color.Transparent),
                        center = Offset(size.width * 0.2f, 0f),
                        radius = size.maxDimension * 0.85f
                    )
                )
            }
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(innerSheenColor, Color.Transparent),
                    startY = 0f,
                    endY = (size.height * 0.38f).coerceAtLeast(1f)
                )
            )
            drawContent()
        }
        .border(width = borderWidth, brush = rimBrush, shape = shape)
        .let { m -> if (onClick != null) m.clickable(onClick = onClick) else m }

    Box(modifier = baseModifier, content = content)
}
