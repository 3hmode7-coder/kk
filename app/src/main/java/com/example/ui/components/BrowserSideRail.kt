package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Api
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.DeveloperMode
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FindInPage
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.BrowserTab
import com.example.ui.theme.DevCyan
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.PrivateViolet
import com.example.ui.theme.Status2xx

/**
 * iPhone-inspired crystalline frosted vertical sidebar organizing browser navigation,
 * developer tools, network database, extensions, tabs, and page actions.
 */
@Composable
fun BrowserSideRail(
    activeTab: BrowserTab,
    tabCount: Int,
    isBookmarked: Boolean,
    devToolsOpen: Boolean,
    capturedRequestsCount: Int,
    activeExtensionsCount: Int,
    downloadsCount: Int,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onHome: () -> Unit,
    onReloadOrStop: () -> Unit,
    onToggleDevTools: () -> Unit,
    onOpenNetworkLogs: () -> Unit,
    onOpenApiComposer: () -> Unit,
    onOpenExtensions: () -> Unit,
    onOpenBrowserManager: () -> Unit,
    onOpenTabs: () -> Unit,
    onNewTab: () -> Unit,
    onOpenFindInPage: () -> Unit,
    onShareCurrentUrl: () -> Unit,
    onAdjustZoom: (Int) -> Unit,
    onToggleBookmark: () -> Unit,
    onToggleDesktop: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val railWidth by animateDpAsState(
        targetValue = if (expanded) 208.dp else 58.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "sidebar_width"
    )

    val railAccent = when {
        devToolsOpen -> DevCyan
        activeTab.isPrivate -> PrivateViolet
        else -> DevCyan
    }

    GlassSurface(
        modifier = modifier
            .width(railWidth)
            .fillMaxHeight()
            .navigationBarsPadding()
            .padding(vertical = 8.dp, horizontal = 4.dp)
            .testTag("browser_side_rail"),
        shape = RoundedCornerShape(28.dp),
        accentColor = railAccent,
        elevated = true
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 5.dp, vertical = 8.dp),
            horizontalAlignment = if (expanded) Alignment.Start else Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Expand / Collapse crystal toggle pill
            SideRailToggleHeader(
                expanded = expanded,
                onClick = onToggleExpanded
            )

            SideRailDivider()

            // Group 1: Navigation
            SideRailSectionTitle(title = "التنقل", expanded = expanded)

            SideRailItem(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                label = stringResource(R.string.action_back),
                expanded = expanded,
                enabled = activeTab.canGoBack || !activeTab.isHome,
                accentColor = MaterialTheme.colorScheme.onSurface,
                onClick = onBack,
                testTag = "sidebar_back_btn"
            )

            SideRailItem(
                icon = Icons.AutoMirrored.Filled.ArrowForward,
                label = stringResource(R.string.action_forward),
                expanded = expanded,
                enabled = activeTab.canGoForward,
                accentColor = MaterialTheme.colorScheme.onSurface,
                onClick = onForward,
                testTag = "sidebar_forward_btn"
            )

            SideRailItem(
                icon = Icons.Default.Home,
                label = stringResource(R.string.action_home),
                expanded = expanded,
                active = activeTab.isHome,
                accentColor = EmberOrange,
                onClick = onHome,
                testTag = "sidebar_home_btn"
            )

            if (!activeTab.isHome) {
                SideRailItem(
                    icon = if (activeTab.isLoading) Icons.Default.Close else Icons.Default.Refresh,
                    label = if (activeTab.isLoading) {
                        stringResource(R.string.action_stop)
                    } else {
                        stringResource(R.string.action_reload)
                    },
                    expanded = expanded,
                    accentColor = DevCyan,
                    onClick = onReloadOrStop,
                    testTag = "sidebar_reload_btn"
                )
            }

            SideRailDivider()

            // Group 2: Developer & Extensions
            SideRailSectionTitle(title = "المطور", expanded = expanded)

            SideRailItem(
                icon = Icons.Default.DeveloperMode,
                label = stringResource(R.string.devtools_title),
                expanded = expanded,
                active = devToolsOpen,
                accentColor = DevCyan,
                badgeText = if (capturedRequestsCount > 0) capturedRequestsCount.coerceAtMost(99).toString() else null,
                onClick = onToggleDevTools,
                testTag = "sidebar_devtools_btn"
            )

            SideRailItem(
                icon = Icons.Default.Storage,
                label = stringResource(R.string.action_network_db),
                expanded = expanded,
                accentColor = Status2xx,
                onClick = onOpenNetworkLogs,
                testTag = "sidebar_network_db_btn"
            )

            SideRailItem(
                icon = Icons.Default.Api,
                label = stringResource(R.string.action_api_composer),
                expanded = expanded,
                accentColor = PrivateViolet,
                onClick = onOpenApiComposer,
                testTag = "sidebar_api_composer_btn"
            )

            SideRailItem(
                icon = Icons.Default.Extension,
                label = stringResource(R.string.extensions_title),
                expanded = expanded,
                accentColor = EmberOrange,
                badgeText = if (activeExtensionsCount > 0) activeExtensionsCount.toString() else null,
                onClick = onOpenExtensions,
                testTag = "sidebar_extensions_btn"
            )

            SideRailDivider()

            // Group 3: Tabs, Page & Preferences
            SideRailSectionTitle(title = "المتصفح", expanded = expanded)

            SideRailTabsItem(
                tabCount = tabCount,
                isPrivate = activeTab.isPrivate,
                expanded = expanded,
                onClick = onOpenTabs
            )

            SideRailItem(
                icon = Icons.Default.Add,
                label = stringResource(R.string.action_new_tab),
                expanded = expanded,
                accentColor = DevCyan,
                onClick = onNewTab,
                testTag = "sidebar_new_tab_btn"
            )

            if (!activeTab.isHome) {
                SideRailItem(
                    icon = Icons.Default.FindInPage,
                    label = stringResource(R.string.action_find_in_page),
                    expanded = expanded,
                    accentColor = DevCyan,
                    onClick = onOpenFindInPage,
                    testTag = "sidebar_find_btn"
                )

                SideRailItem(
                    icon = Icons.Default.Share,
                    label = stringResource(R.string.action_share_url),
                    expanded = expanded,
                    accentColor = MaterialTheme.colorScheme.onSurface,
                    onClick = onShareCurrentUrl,
                    testTag = "sidebar_share_btn"
                )

                SideRailItem(
                    icon = if (isBookmarked) Icons.Default.Star else Icons.Default.StarBorder,
                    label = stringResource(R.string.action_bookmark_page),
                    expanded = expanded,
                    active = isBookmarked,
                    accentColor = EmberOrange,
                    onClick = onToggleBookmark,
                    testTag = "sidebar_bookmark_btn"
                )

                if (expanded) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.35f))
                            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = { onAdjustZoom(-10) },
                            modifier = Modifier.size(36.dp).testTag("sidebar_zoom_out_btn")
                        ) {
                            Icon(Icons.Default.ZoomOut, contentDescription = stringResource(R.string.action_zoom_out), modifier = Modifier.size(18.dp))
                        }
                        Text(
                            text = "${activeTab.textZoom}%",
                            style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
                            color = DevCyan
                        )
                        IconButton(
                            onClick = { onAdjustZoom(10) },
                            modifier = Modifier.size(36.dp).testTag("sidebar_zoom_in_btn")
                        ) {
                            Icon(Icons.Default.ZoomIn, contentDescription = stringResource(R.string.action_zoom_in), modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            SideRailItem(
                icon = Icons.Default.Computer,
                label = stringResource(R.string.action_desktop_mode),
                expanded = expanded,
                active = activeTab.isDesktopMode,
                accentColor = DevCyan,
                onClick = onToggleDesktop,
                testTag = "sidebar_desktop_btn"
            )

            SideRailItem(
                icon = Icons.Default.Download,
                label = stringResource(R.string.action_downloads_permissions),
                expanded = expanded,
                accentColor = Color(0xFF60A5FA),
                badgeText = if (downloadsCount > 0) downloadsCount.coerceAtMost(99).toString() else null,
                onClick = onOpenBrowserManager,
                testTag = "sidebar_manager_btn"
            )

            SideRailItem(
                icon = Icons.Default.Bookmarks,
                label = stringResource(R.string.bookmarks_title),
                expanded = expanded,
                accentColor = MaterialTheme.colorScheme.onSurface,
                onClick = onOpenLibrary,
                testTag = "sidebar_library_btn"
            )

            SideRailItem(
                icon = Icons.Default.Settings,
                label = stringResource(R.string.settings_title),
                expanded = expanded,
                accentColor = MaterialTheme.colorScheme.onSurface,
                onClick = onOpenSettings,
                testTag = "sidebar_settings_btn"
            )

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun SideRailToggleHeader(
    expanded: Boolean,
    onClick: () -> Unit
) {
    val pillShape = RoundedCornerShape(18.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(pillShape)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        DevCyan.copy(alpha = 0.20f),
                        EmberOrange.copy(alpha = 0.14f)
                    )
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.24f), pillShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp)
            .testTag("sidebar_expand_toggle_btn"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (expanded) Arrangement.SpaceBetween else Arrangement.Center
    ) {
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn() + expandHorizontally(),
            exit = fadeOut() + shrinkHorizontally()
        ) {
            Text(
                text = "لوحة الأدوات",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 6.dp)
            )
        }

        Icon(
            imageVector = if (expanded) {
                Icons.AutoMirrored.Filled.KeyboardArrowRight
            } else {
                Icons.AutoMirrored.Filled.KeyboardArrowLeft
            },
            contentDescription = stringResource(R.string.cd_sidebar_toggle),
            tint = DevCyan,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun SideRailSectionTitle(
    title: String,
    expanded: Boolean
) {
    AnimatedVisibility(visible = expanded) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 10.dp, top = 2.dp, bottom = 1.dp)
        )
    }
}

@Composable
private fun SideRailDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
    )
}

@Composable
private fun SideRailItem(
    icon: ImageVector,
    label: String,
    expanded: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    testTag: String,
    enabled: Boolean = true,
    active: Boolean = false,
    badgeText: String? = null
) {
    val itemShape = RoundedCornerShape(16.dp)
    val bgColor = if (active) accentColor.copy(alpha = 0.20f) else Color.Transparent
    val borderColor = if (active) accentColor.copy(alpha = 0.55f) else Color.Transparent
    val iconTint = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
        active -> accentColor
        else -> accentColor.copy(alpha = 0.92f)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(itemShape)
            .background(bgColor)
            .border(1.dp, borderColor, itemShape)
            .clickable(enabled = enabled, onClick = onClick)
            .alpha(if (enabled) 1f else 0.5f)
            .padding(horizontal = if (expanded) 10.dp else 0.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (expanded) Arrangement.spacedBy(10.dp) else Arrangement.Center
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(21.dp)
            )
            if (!expanded && badgeText != null) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                        .border(1.dp, MaterialTheme.colorScheme.surface, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = badgeText,
                        style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF070A12),
                        maxLines = 1
                    )
                }
            }
        }

        if (expanded) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (active) accentColor else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (badgeText != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = accentColor.copy(alpha = 0.20f)
                ) {
                    Text(
                        text = badgeText,
                        style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SideRailTabsItem(
    tabCount: Int,
    isPrivate: Boolean,
    expanded: Boolean,
    onClick: () -> Unit
) {
    val tint = if (isPrivate) PrivateViolet else MaterialTheme.colorScheme.onSurface
    val itemShape = RoundedCornerShape(16.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(itemShape)
            .clickable(onClick = onClick)
            .padding(horizontal = if (expanded) 10.dp else 0.dp)
            .testTag("sidebar_tabs_btn"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (expanded) Arrangement.spacedBy(10.dp) else Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.45f))
                .border(1.6.dp, tint, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = tabCount.toString(),
                style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
                color = tint
            )
        }

        if (expanded) {
            Text(
                text = stringResource(R.string.tabs_title),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
