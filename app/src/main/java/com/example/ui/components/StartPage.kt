package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.PrivateViolet
import com.example.ui.theme.VulpisAmbientCanvas

/**
 * Ultra-minimal Liquid Glass home canvas adapting seamlessly to Dark & Light themes
 * and multiple languages. All actions remain one tap away via the floating glass orb.
 */
@Composable
fun StartPage(
    isPrivateTab: Boolean,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    VulpisAmbientCanvas(
        isPrivateMode = isPrivateTab,
        modifier = modifier
            .fillMaxSize()
            .testTag("start_page_minimal")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Glossy Liquid Glass Emblem (Obsidian Dark / Frosted Pearl Light)
                Box(
                    modifier = Modifier
                        .size(74.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                colors = if (isDark) {
                                    listOf(
                                        Color.White.copy(alpha = 0.14f),
                                        Color(0xFF0A0A0D)
                                    )
                                } else {
                                    listOf(
                                        Color.White,
                                        Color(0xFFE2E8F0)
                                    )
                                }
                            )
                        )
                        .border(
                            width = 1.2.dp,
                            brush = Brush.linearGradient(
                                colors = if (isDark) {
                                    listOf(
                                        Color.White.copy(alpha = 0.42f),
                                        if (isPrivateTab) PrivateViolet.copy(alpha = 0.55f)
                                        else Color.White.copy(alpha = 0.12f)
                                    )
                                } else {
                                    listOf(
                                        Color.White,
                                        if (isPrivateTab) PrivateViolet.copy(alpha = 0.45f)
                                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
                                    )
                                }
                            ),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPrivateTab) Icons.Default.VisibilityOff else Icons.Default.Terminal,
                        contentDescription = stringResource(R.string.cd_hero_banner),
                        tint = if (isPrivateTab) PrivateViolet else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (isPrivateTab) strings.startPageTitlePrivate else stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = if (isPrivateTab) {
                            strings.startPageSubtitlePrivate
                        } else {
                            strings.startPageSubtitleNormal
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                GlassSurface(
                    shape = RoundedCornerShape(50),
                    elevated = false,
                    modifier = Modifier.padding(top = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Apps,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = strings.startPageFloatingHint,
                            style = MonoSmallStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
