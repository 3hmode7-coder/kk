package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Api
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeveloperMode
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FindInPage
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Screenshot
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.VpnLock
import androidx.compose.material.icons.filled.Wallpaper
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.engine.BrowserTab
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.DevCyan
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.PrivateViolet
import com.example.ui.theme.Status2xx

/**
 * Compact, sleek Liquid Glass floating orb and action command hub anchored cleanly
 * near the bottom-right corner without overwhelming the screen.
 */
@Composable
fun FloatingToolsOverlay(
    isOpen: Boolean,
    onToggleOpen: () -> Unit,
    onDismiss: () -> Unit,
    activeTab: BrowserTab,
    tabCount: Int,
    isBookmarked: Boolean,
    devToolsOpen: Boolean,
    capturedRequestsCount: Int,
    activeExtensionsCount: Int,
    downloadsCount: Int,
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
    onToggleTheme: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenSettings: () -> Unit,
    onScanQr: () -> Unit = {},
    onCaptureScreenshot: () -> Unit = {},
    onSavePdf: () -> Unit = {},
    isAddressBarVisible: Boolean = true,
    onToggleAddressBar: () -> Unit = {},
    onOpenVpn: () -> Unit = {},
    onOpenWallpaper: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        // Subtle backdrop scrim when expanded
        AnimatedVisibility(
            visible = isOpen,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.32f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
                    .testTag("floating_tools_scrim")
            )
        }

        // Compact Expanded Liquid Glass Menu Panel (Anchored Bottom-End)
        AnimatedVisibility(
            visible = isOpen,
            enter = fadeIn() + scaleIn(
                initialScale = 0.88f,
                transformOrigin = TransformOrigin(0.92f, 1f),
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) + slideInVertically(initialOffsetY = { it / 7 }),
            exit = fadeOut() + scaleOut(
                targetScale = 0.90f,
                transformOrigin = TransformOrigin(0.92f, 1f)
            ) + slideOutVertically(targetOffsetY = { it / 7 }),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(start = 12.dp, end = 12.dp, bottom = 74.dp, top = 12.dp)
        ) {
            FloatingToolsMenuCard(
                activeTab = activeTab,
                tabCount = tabCount,
                isBookmarked = isBookmarked,
                devToolsOpen = devToolsOpen,
                capturedRequestsCount = capturedRequestsCount,
                activeExtensionsCount = activeExtensionsCount,
                downloadsCount = downloadsCount,
                onDismiss = onDismiss,
                onBack = { onBack(); onDismiss() },
                onForward = { onForward(); onDismiss() },
                onHome = { onHome(); onDismiss() },
                onReloadOrStop = { onReloadOrStop(); onDismiss() },
                onToggleDevTools = { onToggleDevTools(); onDismiss() },
                onOpenNetworkLogs = { onOpenNetworkLogs(); onDismiss() },
                onOpenApiComposer = { onOpenApiComposer(); onDismiss() },
                onOpenExtensions = { onOpenExtensions(); onDismiss() },
                onOpenBrowserManager = { onOpenBrowserManager(); onDismiss() },
                onOpenTabs = { onOpenTabs(); onDismiss() },
                onNewTab = { onNewTab(); onDismiss() },
                onOpenFindInPage = { onOpenFindInPage(); onDismiss() },
                onShareCurrentUrl = { onShareCurrentUrl(); onDismiss() },
                onAdjustZoom = onAdjustZoom,
                onToggleBookmark = { onToggleBookmark(); onDismiss() },
                onToggleDesktop = { onToggleDesktop(); onDismiss() },
                onToggleTheme = onToggleTheme,
                onOpenLibrary = { onOpenLibrary(); onDismiss() },
                onOpenSettings = { onOpenSettings(); onDismiss() },
                onScanQr = { onScanQr(); onDismiss() },
                onCaptureScreenshot = { onCaptureScreenshot(); onDismiss() },
                onSavePdf = { onSavePdf(); onDismiss() },
                isAddressBarVisible = isAddressBarVisible,
                onToggleAddressBar = { onToggleAddressBar(); onDismiss() },
                onOpenVpn = { onOpenVpn(); onDismiss() },
                onOpenWallpaper = { onOpenWallpaper(); onDismiss() }
            )
        }

        // Sleek Compact Floating Liquid Glass Orb (50dp)
        FloatingToolsOrb(
            isOpen = isOpen,
            isPrivate = activeTab.isPrivate,
            devToolsOpen = devToolsOpen,
            tabCount = tabCount,
            onClick = onToggleOpen,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 14.dp, bottom = 14.dp)
        )
    }
}

@Composable
private fun FloatingToolsOrb(
    isOpen: Boolean,
    isPrivate: Boolean,
    devToolsOpen: Boolean,
    tabCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val accent = when {
        isPrivate -> PrivateViolet
        isDark -> Color.White
        else -> MaterialTheme.colorScheme.onSurface
    }
    val rotation by animateFloatAsState(
        targetValue = if (isOpen) 90f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "floating_orb_rotation"
    )

    Box(
        modifier = modifier,
        contentAlignment = Alignment.TopEnd
    ) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .shadow(
                    elevation = if (isDark) 14.dp else 8.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = if (isDark) 0.72f else 0.16f),
                    spotColor = Color.Black.copy(alpha = if (isDark) 0.82f else 0.20f)
                )
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        colors = if (isDark) {
                            listOf(
                                Color(0xEB222228),
                                Color(0xE60C0C10),
                                Color(0xF2040406)
                            )
                        } else {
                            listOf(
                                Color(0xF8FFFFFF),
                                Color(0xF0EEF3FA),
                                Color(0xEBE2E8F0)
                            )
                        }
                    )
                )
                .border(
                    width = 1.2.dp,
                    brush = Brush.linearGradient(
                        colors = if (isDark) {
                            listOf(
                                Color.White.copy(alpha = 0.55f),
                                if (isPrivate) PrivateViolet.copy(alpha = 0.55f) else DevCyan.copy(alpha = 0.45f),
                                Color.White.copy(alpha = 0.08f)
                            )
                        } else {
                            listOf(
                                Color.White,
                                if (isPrivate) PrivateViolet.copy(alpha = 0.48f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.65f),
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                            )
                        }
                    ),
                    shape = CircleShape
                )
                .clickable(onClick = onClick)
                .testTag("floating_tools_orb"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (isDark) 0.16f else 0.60f),
                                Color.Transparent,
                                Color.Transparent
                            )
                        )
                    )
            )
            if (isOpen) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.cd_floating_tools_button),
                    tint = accent,
                    modifier = Modifier
                        .size(22.dp)
                        .rotate(rotation)
                )
            } else {
                Image(
                    painter = painterResource(id = R.drawable.obsidian_black_icon_fg_1796023769313),
                    contentDescription = stringResource(R.string.cd_floating_tools_button),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                )
            }
        }

        if (!isOpen && (devToolsOpen || tabCount > 1)) {
            Surface(
                shape = CircleShape,
                color = if (devToolsOpen) DevCyan else PrivateViolet,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .offset(x = 2.dp, y = (-2).dp)
                    .size(18.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = tabCount.coerceAtMost(99).toString(),
                        style = MonoSmallStyle.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                        color = Color(0xFF070A12),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun FloatingToolsMenuCard(
    activeTab: BrowserTab,
    tabCount: Int,
    isBookmarked: Boolean,
    devToolsOpen: Boolean,
    capturedRequestsCount: Int,
    activeExtensionsCount: Int,
    downloadsCount: Int,
    onDismiss: () -> Unit,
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
    onToggleTheme: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenSettings: () -> Unit,
    onScanQr: () -> Unit,
    onCaptureScreenshot: () -> Unit,
    onSavePdf: () -> Unit,
    isAddressBarVisible: Boolean,
    onToggleAddressBar: () -> Unit,
    onOpenVpn: () -> Unit,
    onOpenWallpaper: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val accent = if (activeTab.isPrivate) PrivateViolet else null

    GlassSurface(
        shape = RoundedCornerShape(24.dp),
        accentColor = accent,
        elevated = true,
        modifier = Modifier
            .widthIn(max = 316.dp)
            .fillMaxWidth()
            .heightIn(max = 415.dp)
            .testTag("floating_tools_menu")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 11.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            // Compact Header with Wolf Emblem + Theme Toggle + Close
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .border(1.2.dp, DevCyan, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.obsidian_black_icon_fg_1796023769313),
                            contentDescription = "Aether X Emblem",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (activeTab.isHome) strings.homePageLabel else activeTab.title.ifBlank { activeTab.url },
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 148.dp)
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onToggleTheme,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                            .testTag("floating_theme_toggle_btn")
                    ) {
                        Icon(
                            imageVector = if (isDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = strings.toggleThemeContentDesc,
                            tint = if (isDark) EmberOrange else MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                            .testTag("floating_menu_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = strings.actionClose,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            // Quick Navigation Capsule Row (4 compact chips)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                QuickNavChip(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    label = strings.actionBack,
                    enabled = activeTab.canGoBack || !activeTab.isHome,
                    accentColor = MaterialTheme.colorScheme.onSurface,
                    onClick = onBack,
                    testTag = "sidebar_back_btn",
                    modifier = Modifier.weight(1f)
                )
                QuickNavChip(
                    icon = Icons.AutoMirrored.Filled.ArrowForward,
                    label = strings.actionForward,
                    enabled = activeTab.canGoForward,
                    accentColor = MaterialTheme.colorScheme.onSurface,
                    onClick = onForward,
                    testTag = "sidebar_forward_btn",
                    modifier = Modifier.weight(1f)
                )
                QuickNavChip(
                    icon = if (activeTab.isLoading) Icons.Default.Close else Icons.Default.Refresh,
                    label = if (activeTab.isLoading) strings.actionStop else strings.actionReload,
                    enabled = !activeTab.isHome,
                    accentColor = DevCyan,
                    onClick = onReloadOrStop,
                    testTag = "sidebar_reload_btn",
                    modifier = Modifier.weight(1f)
                )
                QuickNavChip(
                    icon = Icons.Default.Home,
                    label = strings.actionHome,
                    enabled = true,
                    active = activeTab.isHome,
                    accentColor = EmberOrange,
                    onClick = onHome,
                    testTag = "sidebar_home_btn",
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))

            // Section 1: Developer Tools (4-in-a-row compact grid)
            FloatingSectionHeader(strings.sectionDevTools)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FloatingActionTile(
                    icon = Icons.Default.DeveloperMode,
                    label = strings.devToolsTitle,
                    accentColor = DevCyan,
                    active = devToolsOpen,
                    badgeText = if (capturedRequestsCount > 0) capturedRequestsCount.coerceAtMost(99).toString() else null,
                    onClick = onToggleDevTools,
                    testTag = "sidebar_devtools_btn",
                    modifier = Modifier.weight(1f)
                )
                FloatingActionTile(
                    icon = Icons.Default.Storage,
                    label = strings.actionNetworkDb,
                    accentColor = Status2xx,
                    onClick = onOpenNetworkLogs,
                    testTag = "sidebar_network_db_btn",
                    modifier = Modifier.weight(1f)
                )
                FloatingActionTile(
                    icon = Icons.Default.Api,
                    label = strings.actionApiComposer,
                    accentColor = PrivateViolet,
                    onClick = onOpenApiComposer,
                    testTag = "sidebar_api_composer_btn",
                    modifier = Modifier.weight(1f)
                )
                FloatingActionTile(
                    icon = Icons.Default.Extension,
                    label = strings.extensionsTitle,
                    accentColor = EmberOrange,
                    badgeText = if (activeExtensionsCount > 0) activeExtensionsCount.toString() else null,
                    onClick = onOpenExtensions,
                    testTag = "sidebar_extensions_btn",
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))

            // Section 2: Browser & Page Controls (3-column compact grid)
            FloatingSectionHeader(strings.sectionBrowserPage)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FloatingActionTile(
                    icon = Icons.Default.Apps,
                    label = strings.tabsTitle,
                    accentColor = if (activeTab.isPrivate) PrivateViolet else DevCyan,
                    badgeText = tabCount.toString(),
                    onClick = onOpenTabs,
                    testTag = "sidebar_tabs_btn",
                    modifier = Modifier.weight(1f)
                )
                FloatingActionTile(
                    icon = Icons.Default.Add,
                    label = strings.actionNewTab,
                    accentColor = DevCyan,
                    onClick = onNewTab,
                    testTag = "sidebar_new_tab_btn",
                    modifier = Modifier.weight(1f)
                )
                FloatingActionTile(
                    icon = Icons.Default.Bookmarks,
                    label = strings.bookmarksTitle,
                    accentColor = EmberOrange,
                    onClick = onOpenLibrary,
                    testTag = "sidebar_library_btn",
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FloatingActionTile(
                    icon = Icons.Default.VpnLock,
                    label = "VPN",
                    accentColor = DevCyan,
                    onClick = onOpenVpn,
                    testTag = "sidebar_vpn_btn",
                    modifier = Modifier.weight(1f)
                )
                FloatingActionTile(
                    icon = Icons.Default.Wallpaper,
                    label = strings.wallpaperTitle,
                    accentColor = EmberOrange,
                    onClick = onOpenWallpaper,
                    testTag = "sidebar_wallpaper_btn",
                    modifier = Modifier.weight(1f)
                )
                FloatingActionTile(
                    icon = Icons.Default.Computer,
                    label = strings.actionDesktopMode,
                    accentColor = DevCyan,
                    active = activeTab.isDesktopMode,
                    onClick = onToggleDesktop,
                    testTag = "sidebar_desktop_btn",
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FloatingActionTile(
                    icon = Icons.Default.Download,
                    label = strings.downloadsTabLabel,
                    accentColor = Color(0xFF60A5FA),
                    badgeText = if (downloadsCount > 0) downloadsCount.coerceAtMost(99).toString() else null,
                    onClick = onOpenBrowserManager,
                    testTag = "sidebar_manager_btn",
                    modifier = Modifier.weight(1f)
                )
                FloatingActionTile(
                    icon = Icons.Default.QrCodeScanner,
                    label = strings.actionScanQr,
                    accentColor = Status2xx,
                    onClick = onScanQr,
                    testTag = "sidebar_qr_scan_btn",
                    modifier = Modifier.weight(1f)
                )
                FloatingActionTile(
                    icon = Icons.Default.Settings,
                    label = strings.settingsTitle,
                    accentColor = MaterialTheme.colorScheme.onSurface,
                    onClick = onOpenSettings,
                    testTag = "sidebar_settings_btn",
                    modifier = Modifier.weight(1f)
                )
            }

            if (!activeTab.isHome) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))

                // Active Page Actions (3-column compact grid)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FloatingActionTile(
                        icon = if (isAddressBarVisible) Icons.Default.Fullscreen else Icons.Default.FullscreenExit,
                        label = if (isAddressBarVisible) strings.actionFullScreen else strings.actionShowAddressBar,
                        accentColor = DevCyan,
                        active = !isAddressBarVisible,
                        onClick = onToggleAddressBar,
                        testTag = "sidebar_toggle_address_bar_btn",
                        modifier = Modifier.weight(1f)
                    )
                    FloatingActionTile(
                        icon = Icons.Default.FindInPage,
                        label = strings.actionFindInPage,
                        accentColor = DevCyan,
                        onClick = onOpenFindInPage,
                        testTag = "sidebar_find_btn",
                        modifier = Modifier.weight(1f)
                    )
                    FloatingActionTile(
                        icon = if (isBookmarked) Icons.Default.Star else Icons.Default.StarBorder,
                        label = strings.actionBookmarkPage,
                        accentColor = EmberOrange,
                        active = isBookmarked,
                        onClick = onToggleBookmark,
                        testTag = "sidebar_bookmark_btn",
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FloatingActionTile(
                        icon = Icons.Default.Share,
                        label = strings.actionShareUrl,
                        accentColor = MaterialTheme.colorScheme.onSurface,
                        onClick = onShareCurrentUrl,
                        testTag = "sidebar_share_btn",
                        modifier = Modifier.weight(1f)
                    )
                    FloatingActionTile(
                        icon = Icons.Default.Screenshot,
                        label = strings.actionScreenshot,
                        accentColor = DevCyan,
                        onClick = onCaptureScreenshot,
                        testTag = "sidebar_screenshot_btn",
                        modifier = Modifier.weight(1f)
                    )
                    FloatingActionTile(
                        icon = Icons.Default.PictureAsPdf,
                        label = strings.actionSavePdf,
                        accentColor = EmberOrange,
                        onClick = onSavePdf,
                        testTag = "sidebar_save_pdf_btn",
                        modifier = Modifier.weight(1f)
                    )
                }

                // Compact Text Zoom control bar (38dp height)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(MaterialTheme.colorScheme.background.copy(alpha = 0.42f))
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), RoundedCornerShape(13.dp))
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = { onAdjustZoom(-10) },
                        modifier = Modifier.size(34.dp).testTag("sidebar_zoom_out_btn")
                    ) {
                        Icon(
                            Icons.Default.ZoomOut,
                            contentDescription = stringResource(R.string.action_zoom_out),
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Text(
                        text = "${strings.textZoomLabel}: ${activeTab.textZoom}%",
                        style = MonoSmallStyle.copy(fontSize = 10.5.sp, fontWeight = FontWeight.Bold),
                        color = DevCyan
                    )
                    IconButton(
                        onClick = { onAdjustZoom(10) },
                        modifier = Modifier.size(34.dp).testTag("sidebar_zoom_in_btn")
                    ) {
                        Icon(
                            Icons.Default.ZoomIn,
                            contentDescription = stringResource(R.string.action_zoom_in),
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 2.dp)
    )
}

@Composable
private fun QuickNavChip(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    active: Boolean = false
) {
    val shape = RoundedCornerShape(13.dp)
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val bg = if (active) accentColor.copy(alpha = 0.20f) else MaterialTheme.colorScheme.background.copy(alpha = if (isDark) 0.36f else 0.72f)
    val border = if (active) accentColor.copy(alpha = 0.55f) else if (isDark) Color.White.copy(alpha = 0.14f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)

    Column(
        modifier = modifier
            .height(44.dp)
            .clip(shape)
            .background(bg)
            .border(1.dp, border, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .alpha(if (enabled) 1f else 0.40f)
            .padding(horizontal = 3.dp, vertical = 4.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) accentColor else accentColor.copy(alpha = 0.90f),
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.height(1.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
            color = if (active) accentColor else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun FloatingActionTile(
    icon: ImageVector,
    label: String,
    accentColor: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    badgeText: String? = null
) {
    val shape = RoundedCornerShape(14.dp)
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val bg = if (active) accentColor.copy(alpha = 0.22f) else MaterialTheme.colorScheme.background.copy(alpha = if (isDark) 0.38f else 0.72f)
    val border = if (active) accentColor.copy(alpha = 0.58f) else if (isDark) Color.White.copy(alpha = 0.14f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)

    Box(
        modifier = modifier
            .height(52.dp)
            .clip(shape)
            .background(bg)
            .border(1.dp, border, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 4.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(accentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accentColor,
                    modifier = Modifier.size(14.dp)
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = if (active) accentColor else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }

        if (badgeText != null) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = accentColor.copy(alpha = 0.25f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(1.dp)
            ) {
                Text(
                    text = badgeText,
                    style = MonoSmallStyle.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                    color = accentColor,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                )
            }
        }
    }
}
