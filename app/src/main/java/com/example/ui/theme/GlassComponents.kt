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
 * Multi-layered iOS-inspired silk aurora backdrop that sits behind crystalline frosted panels
 * so light refraction, specular rims, and glass vibrancy feel rich in Dark and Light modes.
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
        isPrivateMode -> PrivateViolet.copy(alpha = if (isDark) 0.28f else 0.16f)
        isDark -> DevCyanDeep.copy(alpha = 0.24f)
        else -> Color(0xFF60A5FA).copy(alpha = 0.18f)
    }
    val orbMidLeft = when {
        isPrivateMode -> Color(0xFF5E5CE6).copy(alpha = if (isDark) 0.22f else 0.13f)
        isDark -> EmberOrange.copy(alpha = 0.15f)
        else -> Color(0xFFFF9F68).copy(alpha = 0.13f)
    }
    val orbBottom = when {
        isPrivateMode -> Color(0xFFBF5AF2).copy(alpha = if (isDark) 0.16f else 0.10f)
        isDark -> DevCyan.copy(alpha = 0.16f)
        else -> Color(0xFFA78BFA).copy(alpha = 0.12f)
    }

    Box(
        modifier = modifier
            .background(
                Brush.verticalGradient(
                    colors = if (isDark) {
                        listOf(Color(0xFF0A0F1E), baseBg, Color(0xFF050810))
                    } else {
                        listOf(Color(0xFFF6F9FF), baseBg, Color(0xFFE6EEF9))
                    }
                )
            )
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(orbTopRight, Color.Transparent),
                        center = Offset(size.width * 0.86f, size.height * 0.10f),
                        radius = size.maxDimension * 0.60f
                    ),
                    radius = size.maxDimension * 0.60f,
                    center = Offset(size.width * 0.86f, size.height * 0.10f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(orbMidLeft, Color.Transparent),
                        center = Offset(size.width * 0.12f, size.height * 0.42f),
                        radius = size.maxDimension * 0.52f
                    ),
                    radius = size.maxDimension * 0.52f,
                    center = Offset(size.width * 0.12f, size.height * 0.42f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(orbBottom, Color.Transparent),
                        center = Offset(size.width * 0.65f, size.height * 0.88f),
                        radius = size.maxDimension * 0.58f
                    ),
                    radius = size.maxDimension * 0.58f,
                    center = Offset(size.width * 0.65f, size.height * 0.88f)
                )
            },
        content = content
    )
}

/**
 * Apple Liquid Glass inspired frosted crystalline surface with layered translucency,
 * inner top specular sheen, hairline refractive gradient rim, and gentle ambient elevation.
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
        if (elevated) Color(0xCC24304D) else Color(0xB3192238)
    } else {
        if (elevated) Color(0xEBFFFFFF) else Color(0xD6F8FBFF)
    }
    val midFill = if (isDark) {
        if (elevated) Color(0xB8182036) else Color(0xA6131A2D)
    } else {
        if (elevated) Color(0xD9F4F8FF) else Color(0xC2EDF3FC)
    }
    val bottomFill = if (isDark) {
        if (elevated) Color(0xC7111728) else Color(0xB30E1322)
    } else {
        if (elevated) Color(0xD1EBF2FC) else Color(0xB8E4ECF8)
    }

    val topSpecular = if (isDark) Color.White.copy(alpha = 0.34f) else Color.White.copy(alpha = 0.96f)
    val midStroke = accentColor?.copy(alpha = if (isDark) 0.38f else 0.28f)
        ?: if (isDark) Color.White.copy(alpha = 0.14f) else Color(0xFF94A3B8).copy(alpha = 0.26f)
    val bottomStroke = accentColor?.copy(alpha = if (isDark) 0.16f else 0.12f)
        ?: if (isDark) Color.White.copy(alpha = 0.06f) else Color(0xFF94A3B8).copy(alpha = 0.16f)

    val fillBrush = Brush.verticalGradient(
        colors = listOf(topFill, midFill, bottomFill)
    )
    val rimBrush = Brush.linearGradient(
        colors = listOf(topSpecular, midStroke, bottomStroke)
    )
    val innerSheenColor = if (isDark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.55f)
    val tintWashColor = accentColor?.copy(alpha = if (isDark) 0.07f else 0.05f) ?: Color.Transparent

    val shadowMod = if (elevated) {
        Modifier.shadow(
            elevation = if (isDark) 10.dp else 8.dp,
            shape = shape,
            ambientColor = (accentColor ?: Color(0xFF0A84FF)).copy(alpha = if (isDark) 0.22f else 0.14f),
            spotColor = (accentColor ?: Color(0xFF0A84FF)).copy(alpha = if (isDark) 0.28f else 0.18f),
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
            // Subtle accent luminescence + crystalline top bevel sheen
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
                    endY = (size.height * 0.42f).coerceAtLeast(1f)
                )
            )
            drawContent()
        }
        .border(width = borderWidth, brush = rimBrush, shape = shape)
        .let { m -> if (onClick != null) m.clickable(onClick = onClick) else m }

    Box(modifier = baseModifier, content = content)
}
