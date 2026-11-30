package com.example.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.data.BookmarkEntity
import com.example.data.HistoryEntity
import com.example.ui.i18n.LocalAppStrings
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.engine.ActiveOverlay
import com.example.engine.BrowserTab
import com.example.engine.BrowserWallpaper
import com.example.engine.DevToolsDockState
import com.example.engine.FindInPageState
import com.example.engine.HOME_URL
import com.example.engine.OmniboxSuggestionType
import com.example.engine.PageCaptureHelper
import com.example.engine.SearchEngine
import com.example.engine.UrlUtils
import com.example.engine.VulpisVpnService
import com.example.ui.components.ApiComposerSheet
import com.example.ui.components.BrowserManagerSheet
import com.example.ui.components.DevToolsPanel
import com.example.ui.components.ExtensionsSheet
import com.example.ui.components.FloatingToolsOverlay
import com.example.ui.components.LibrarySheet
import com.example.ui.components.NetworkDetailSheet
import com.example.ui.components.SettingsSheet
import com.example.ui.components.StartPage
import com.example.ui.components.TabsSwitcherSheet
import com.example.ui.components.VpnControlSheet
import com.example.ui.components.WallpaperPickerSheet
import com.example.ui.components.WebViewContainer
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.ui.theme.DevCyan
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.PrivateViolet
import com.example.ui.theme.Status2xx
import com.example.ui.theme.Status4xx
import com.example.ui.theme.VulpisAmbientCanvas
import com.example.viewmodel.BrowserViewModel

@Composable
fun BrowserScreen(
    viewModel: BrowserViewModel
) {
    val tabs by viewModel.tabs.collectAsStateWithLifecycle()
    val activeTabId by viewModel.activeTabId.collectAsStateWithLifecycle()
    val activeTab = tabs.firstOrNull { it.id == activeTabId } ?: tabs.first()

    val extensions by viewModel.extensions.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val sitePermissions by viewModel.sitePermissions.collectAsStateWithLifecycle()
    val savedSessions by viewModel.savedSessions.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val sessionStats by viewModel.sessionStats.collectAsStateWithLifecycle()
    val vpnState by VulpisVpnService.state.collectAsStateWithLifecycle()

    val dockState by viewModel.devToolsDockState.collectAsStateWithLifecycle()
    val selectedDevToolsTab by viewModel.selectedDevToolsTab.collectAsStateWithLifecycle()
    val activeOverlay by viewModel.activeOverlay.collectAsStateWithLifecycle()

    val allNetworkLogs by viewModel.networkLogs.collectAsStateWithLifecycle()
    val queriedRoomLogs by viewModel.queriedRoomNetworkLogs.collectAsStateWithLifecycle()
    val roomLogsSearchQuery by viewModel.roomLogsSearchQuery.collectAsStateWithLifecycle()
    val showAllStoredNetworkLogs by viewModel.showAllStoredNetworkLogs.collectAsStateWithLifecycle()
    val networkFilter by viewModel.networkFilter.collectAsStateWithLifecycle()
    val networkSearchQuery by viewModel.networkSearchQuery.collectAsStateWithLifecycle()
    val isRecording by viewModel.isNetworkRecording.collectAsStateWithLifecycle()
    val selectedRequestId by viewModel.selectedRequestId.collectAsStateWithLifecycle()
    val isProbingRequest by viewModel.isProbingRequest.collectAsStateWithLifecycle()

    val allConsoleLogs by viewModel.consoleLogs.collectAsStateWithLifecycle()
    val domByTab by viewModel.domByTab.collectAsStateWithLifecycle()
    val sourceByTab by viewModel.sourceByTab.collectAsStateWithLifecycle()
    val storageByTab by viewModel.storageByTab.collectAsStateWithLifecycle()
    val perfByTab by viewModel.performanceByTab.collectAsStateWithLifecycle()
    val securityByTab by viewModel.securityByTab.collectAsStateWithLifecycle()
    val isAuditingSecurity by viewModel.isAuditingSecurity.collectAsStateWithLifecycle()
    val findInPageState by viewModel.findInPageState.collectAsStateWithLifecycle()
    val apiComposerDraft by viewModel.apiComposerDraft.collectAsStateWithLifecycle()
    val apiComposerResult by viewModel.apiComposerResult.collectAsStateWithLifecycle()
    val isExecutingApiRequest by viewModel.isExecutingApiRequest.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val view = LocalView.current
    var isFloatingMenuOpen by remember { mutableStateOf(false) }
    var isAddressBarRevealed by remember { mutableStateOf(true) }

    // Ensure the top search/address bar is visible when switching tabs
    LaunchedEffect(activeTab.id) {
        isAddressBarRevealed = true
    }

    val showTopAddressBar = activeTab.isHome || isAddressBarRevealed
    val isImmersiveFullScreen = !activeTab.isHome &&
        !isAddressBarRevealed &&
        dockState == DevToolsDockState.CLOSED &&
        activeOverlay == ActiveOverlay.NONE &&
        selectedRequestId == null

    // Hide Android system status/navigation bars automatically during full-screen web browsing
    DisposableEffect(isImmersiveFullScreen, view) {
        val window = context.findActivity()?.window
        if (window != null && !view.isInEditMode) {
            val controller = WindowCompat.getInsetsController(window, view)
            if (isImmersiveFullScreen) {
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose {
            val disposeWindow = context.findActivity()?.window
            if (disposeWindow != null && !view.isInEditMode) {
                WindowCompat.getInsetsController(disposeWindow, view)
                    .show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    fun shareActiveTabUrl() {
        if (activeTab.isHome) return
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, activeTab.title)
            putExtra(Intent.EXTRA_TEXT, activeTab.url)
        }
        context.startActivity(Intent.createChooser(intent, "مشاركة رابط الصفحة"))
    }

    fun launchQrCodeScanner() {
        PageCaptureHelper.launchQrScanner(
            context = context,
            onResult = { scanned -> viewModel.navigateActiveTab(scanned) },
            onError = { msg -> viewModel.emitSnackbar(msg) }
        )
    }

    val activeSearchEngine = remember(settings.searchEngine) {
        SearchEngine.fromCode(settings.searchEngine)
    }
    val activeWallpaper = remember(settings.wallpaper) {
        BrowserWallpaper.fromCode(settings.wallpaper)
    }

    val visibleNetworkLogs = remember(allNetworkLogs, activeTab.id, showAllStoredNetworkLogs) {
        if (showAllStoredNetworkLogs) allNetworkLogs
        else allNetworkLogs.filter { it.tabId == activeTab.id }
    }
    val tabConsoleLogs = remember(allConsoleLogs, activeTab.id) {
        allConsoleLogs.filter { it.tabId == activeTab.id }
    }
    val isBookmarked = remember(bookmarks, activeTab.url) {
        !activeTab.isHome && bookmarks.any { it.url == activeTab.url }
    }
    val activeExtensionsCount = remember(extensions) { extensions.count { it.isEnabled } }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.snackbarMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Predictive & intuitive back navigation across find bar, floating menu, address bar, overlays, DevTools, and WebView history
    BackHandler(
        enabled = findInPageState.isOpen ||
            isFloatingMenuOpen ||
            !isAddressBarRevealed ||
            activeOverlay != ActiveOverlay.NONE ||
            selectedRequestId != null ||
            dockState != DevToolsDockState.CLOSED ||
            !activeTab.isHome
    ) {
        when {
            selectedRequestId != null -> viewModel.selectNetworkRequest(null)
            activeOverlay != ActiveOverlay.NONE -> viewModel.setOverlay(ActiveOverlay.NONE)
            findInPageState.isOpen -> viewModel.closeFindInPage()
            isFloatingMenuOpen -> isFloatingMenuOpen = false
            !isAddressBarRevealed -> isAddressBarRevealed = true
            dockState != DevToolsDockState.CLOSED -> viewModel.closeDevTools()
            else -> viewModel.goBack()
        }
    }

    VulpisAmbientCanvas(
        isPrivateMode = activeTab.isPrivate,
        modifier = Modifier.fillMaxSize()
    ) {
        val wallpaperDrawable = when (activeWallpaper) {
            BrowserWallpaper.AURORA -> R.drawable.img_bg_obsidian_aurora_1796020268180
            BrowserWallpaper.LIQUID_VIOLET -> R.drawable.img_bg_liquid_violet_1796020292840
            BrowserWallpaper.EMBER_DUNES -> R.drawable.img_bg_ember_dunes_1796020268066
            BrowserWallpaper.OBSIDIAN -> null
        }
        if (wallpaperDrawable != null) {
            Image(
                painter = painterResource(id = wallpaperDrawable),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                alpha = 0.65f
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.35f)),
                            radius = 1400f
                        )
                    )
            )
        }
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        shape = RoundedCornerShape(18.dp),
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                }
            },
            containerColor = Color.Transparent,
            topBar = {
                AnimatedVisibility(
                    visible = showTopAddressBar,
                    enter = slideInVertically { -it } + fadeIn(),
                    exit = slideOutVertically { -it } + fadeOut()
                ) {
                    CrystalTopAddressBar(
                        activeTab = activeTab,
                        tabCount = tabs.size,
                        bookmarks = bookmarks,
                        history = history,
                        searchEngine = activeSearchEngine,
                        onOpenTabs = { viewModel.setOverlay(ActiveOverlay.TABS) },
                        onHome = { viewModel.navigateActiveTab(HOME_URL) },
                        onNavigate = { target ->
                            isAddressBarRevealed = true
                            viewModel.navigateActiveTab(target)
                        },
                        onReloadOrStop = viewModel::reloadOrStop,
                        onScanQr = ::launchQrCodeScanner,
                        onCollapseToFullScreen = { isAddressBarRevealed = false }
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                val isFullScreenCanvas = !activeTab.isHome && !showTopAddressBar && dockState == DevToolsDockState.CLOSED
                // Full-width Browser + Find in Page + DevTools split canvas
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (isFullScreenCanvas) Modifier
                            else Modifier.navigationBarsPadding()
                        )
                ) {
                        AnimatedVisibility(visible = findInPageState.isOpen && !activeTab.isHome) {
                            CrystalFindInPageBar(
                                state = findInPageState,
                                onQueryChange = viewModel::updateFindInPageQuery,
                                onPrev = { viewModel.findNextInPage(forward = false) },
                                onNext = { viewModel.findNextInPage(forward = true) },
                                onClose = viewModel::closeFindInPage,
                                modifier = if (!showTopAddressBar) Modifier.statusBarsPadding() else Modifier
                            )
                        }
                        val webWeight = when (dockState) {
                            DevToolsDockState.CLOSED -> 1f
                            DevToolsDockState.HALF -> 0.46f
                            DevToolsDockState.EXPANDED -> 0.16f
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(webWeight)
                                .then(
                                    if (isFullScreenCanvas) {
                                        Modifier.testTag("webview_fullscreen_container")
                                    } else {
                                        Modifier
                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                            .clip(RoundedCornerShape(24.dp))
                                    }
                                )
                        ) {
                            // Keep WebViewContainer mounted so switching to StartPage or toggling DevTools preserves live tabs
                            WebViewContainer(
                                activeTab = activeTab,
                                settings = settings,
                                extensions = extensions,
                                viewModel = viewModel,
                                modifier = Modifier.fillMaxSize()
                            )

                            if (activeTab.isHome) {
                                StartPage(
                                    isPrivateTab = activeTab.isPrivate,
                                    bookmarks = bookmarks,
                                    recentHistory = history,
                                    sessionStats = sessionStats,
                                    vpnState = vpnState,
                                    trackerShieldEnabled = settings.trackerShieldEnabled,
                                    onNavigateUrl = viewModel::navigateActiveTab,
                                    onOpenDevTools = viewModel::toggleDevTools,
                                    onOpenApiComposer = { viewModel.openApiComposer() },
                                    onOpenVpn = { viewModel.setOverlay(ActiveOverlay.VPN) },
                                    onOpenWallpaper = { viewModel.setOverlay(ActiveOverlay.WALLPAPER_PICKER) },
                                    onOpenBookmarks = { viewModel.setOverlay(ActiveOverlay.LIBRARY) },
                                    onScanQr = ::launchQrCodeScanner,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else if (!showTopAddressBar && activeTab.isLoading && activeTab.progress in 1..99) {
                                LinearProgressIndicator(
                                    progress = { activeTab.progress / 100f },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(2.5.dp)
                                        .align(Alignment.TopCenter),
                                    color = if (activeTab.isPrivate) PrivateViolet else DevCyan,
                                    trackColor = Color.Transparent
                                )
                            }
                        }

                        if (dockState != DevToolsDockState.CLOSED) {
                            DevToolsPanel(
                                activeTab = activeTab,
                                dockState = dockState,
                                selectedTab = selectedDevToolsTab,
                                networkLogs = visibleNetworkLogs,
                                networkFilter = networkFilter,
                                networkSearchQuery = networkSearchQuery,
                                isRecording = isRecording,
                                showAllStoredLogs = showAllStoredNetworkLogs,
                                totalStoredLogsCount = allNetworkLogs.size,
                                consoleLogs = tabConsoleLogs,
                                domSummary = domByTab[activeTab.id],
                                sourceBundle = sourceByTab[activeTab.id],
                                storageSnapshot = storageByTab[activeTab.id],
                                performanceSnapshot = perfByTab[activeTab.id],
                                securityAudit = securityByTab[activeTab.id],
                                isAuditingSecurity = isAuditingSecurity,
                                extensions = extensions,
                                onSelectTab = viewModel::selectDevToolsTab,
                                onCycleHeight = viewModel::cycleDevToolsHeight,
                                onClose = viewModel::closeDevTools,
                                onToggleRecording = viewModel::toggleNetworkRecording,
                                onToggleShowAllStoredLogs = viewModel::setShowAllStoredNetworkLogs,
                                onCaptureViaOkHttp = viewModel::captureActiveUrlViaOkHttp,
                                onOpenApiComposer = { viewModel.openApiComposer() },
                                onOpenFullLogsScreen = { viewModel.setOverlay(ActiveOverlay.NETWORK_LOGS_SCREEN) },
                                onClearNetwork = viewModel::clearNetworkLogs,
                                onFilterChange = viewModel::setNetworkFilter,
                                onSearchChange = viewModel::setNetworkSearchQuery,
                                onInspectRequest = { id -> viewModel.selectNetworkRequest(id) },
                                onRunConsoleCommand = viewModel::runConsoleCommand,
                                onClearConsole = viewModel::clearConsoleLogs,
                                onRefreshSnapshots = viewModel::refreshDevToolsSnapshotsForActiveTab,
                                onRunCssQuery = viewModel::runCssSelectorQuery,
                                onInspectElement = viewModel::inspectDomElement,
                                onEditDomLocally = viewModel::editDomLocally,
                                onDeleteStorageItem = viewModel::deleteStorageItem,
                                onClearWebStorage = viewModel::clearWebStorage,
                                onRunSecurityAudit = viewModel::auditActivePageSecurity,
                                onToggleExtension = viewModel::toggleExtension,
                                onCopyMessage = viewModel::emitSnackbar,
                                onSelectViewportPreset = viewModel::applyViewportPreset,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f - webWeight)
                            )
                        }
                }

                // Fixed Floating Liquid Glass orb + expandable action hub
                FloatingToolsOverlay(
                    isOpen = isFloatingMenuOpen,
                    onToggleOpen = { isFloatingMenuOpen = !isFloatingMenuOpen },
                    onDismiss = { isFloatingMenuOpen = false },
                    activeTab = activeTab,
                    tabCount = tabs.size,
                    isBookmarked = isBookmarked,
                    devToolsOpen = dockState != DevToolsDockState.CLOSED,
                    capturedRequestsCount = visibleNetworkLogs.size,
                    activeExtensionsCount = activeExtensionsCount,
                    downloadsCount = downloads.size,
                    onBack = viewModel::goBack,
                    onForward = viewModel::goForward,
                    onHome = { viewModel.navigateActiveTab(HOME_URL) },
                    onReloadOrStop = viewModel::reloadOrStop,
                    onToggleDevTools = viewModel::toggleDevTools,
                    onOpenNetworkLogs = { viewModel.setOverlay(ActiveOverlay.NETWORK_LOGS_SCREEN) },
                    onOpenApiComposer = { viewModel.openApiComposer() },
                    onOpenExtensions = { viewModel.setOverlay(ActiveOverlay.EXTENSIONS) },
                    onOpenBrowserManager = { viewModel.setOverlay(ActiveOverlay.BROWSER_MANAGER) },
                    onOpenTabs = { viewModel.setOverlay(ActiveOverlay.TABS) },
                    onNewTab = { viewModel.createNewTab(isPrivate = false) },
                    onOpenFindInPage = viewModel::openFindInPage,
                    onShareCurrentUrl = ::shareActiveTabUrl,
                    onAdjustZoom = viewModel::adjustTextZoom,
                    onToggleBookmark = viewModel::toggleCurrentPageBookmark,
                    onToggleDesktop = viewModel::toggleDesktopModeForActiveTab,
                    onToggleTheme = {
                        val nextMode = if (settings.themeMode == "LIGHT") "DARK" else "LIGHT"
                        viewModel.setThemeMode(nextMode)
                    },
                    onOpenLibrary = { viewModel.setOverlay(ActiveOverlay.LIBRARY) },
                    onOpenSettings = { viewModel.setOverlay(ActiveOverlay.SETTINGS) },
                    onScanQr = ::launchQrCodeScanner,
                    onCaptureScreenshot = viewModel::captureActivePageScreenshot,
                    onSavePdf = viewModel::saveActivePageAsPdf,
                    isAddressBarVisible = showTopAddressBar,
                    onToggleAddressBar = { isAddressBarRevealed = !isAddressBarRevealed },
                    onOpenVpn = { viewModel.setOverlay(ActiveOverlay.VPN) },
                    onOpenWallpaper = { viewModel.setOverlay(ActiveOverlay.WALLPAPER_PICKER) }
                )
            }
        }

        // Overlays
        when (activeOverlay) {
            ActiveOverlay.VPN -> VpnControlSheet(
                vpnState = vpnState,
                onSelectDnsProfile = viewModel::setVpnDnsProfile,
                onUpdateProxyConfig = viewModel::setVpnProxyConfig,
                onDismiss = { viewModel.setOverlay(ActiveOverlay.NONE) }
            )

            ActiveOverlay.WALLPAPER_PICKER -> WallpaperPickerSheet(
                currentWallpaper = activeWallpaper,
                onSelectWallpaper = { wp -> viewModel.setWallpaper(wp.code) },
                onDismiss = { viewModel.setOverlay(ActiveOverlay.NONE) }
            )
            ActiveOverlay.EXTENSIONS -> ExtensionsSheet(
                extensions = extensions,
                onToggleExtension = viewModel::toggleExtension,
                onSaveCustomExtension = viewModel::createOrUpdateCustomExtension,
                onDeleteCustomExtension = viewModel::deleteCustomExtension,
                onDismiss = { viewModel.setOverlay(ActiveOverlay.NONE) }
            )

            ActiveOverlay.TABS -> TabsSwitcherSheet(
                tabs = tabs,
                activeTabId = activeTab.id,
                savedSessions = savedSessions,
                onSelectTab = viewModel::selectTab,
                onCloseTab = viewModel::closeTab,
                onNewTab = { isPriv -> viewModel.createNewTab(isPrivate = isPriv) },
                onSaveSession = { viewModel.saveCurrentSession() },
                onRestoreSession = viewModel::restoreSession,
                onDeleteSession = viewModel::deleteSavedSession,
                onDismiss = { viewModel.setOverlay(ActiveOverlay.NONE) }
            )

            ActiveOverlay.LIBRARY -> LibrarySheet(
                bookmarks = bookmarks,
                history = history,
                onOpenUrl = viewModel::navigateActiveTab,
                onDeleteBookmark = viewModel::deleteBookmark,
                onDeleteHistory = viewModel::deleteHistoryItem,
                onClearHistory = viewModel::clearHistory,
                onDismiss = { viewModel.setOverlay(ActiveOverlay.NONE) }
            )

            ActiveOverlay.SETTINGS -> SettingsSheet(
                settings = settings,
                onDarkThemeChange = viewModel::setDarkTheme,
                onThemeModeChange = viewModel::setThemeMode,
                onLanguageChange = viewModel::setLanguageCode,
                onSearchEngineChange = viewModel::setSearchEngine,
                onDesktopDefaultChange = viewModel::setDefaultDesktopMode,
                onAutoRecordNetworkChange = viewModel::setAutoRecordNetwork,
                onJsEnabledChange = viewModel::setJavaScriptEnabled,
                onTrackerShieldChange = viewModel::setTrackerShieldEnabled,
                onUserAgentChange = viewModel::setUserAgentPreset,
                onClearAllData = viewModel::clearAllBrowserData,
                onDismiss = { viewModel.setOverlay(ActiveOverlay.NONE) }
            )

            ActiveOverlay.NETWORK_LOGS_SCREEN -> NetworkLogsScreen(
                logs = queriedRoomLogs,
                searchQuery = roomLogsSearchQuery,
                onSearchQueryChange = viewModel::setRoomLogsSearchQuery,
                onSelectLog = { id -> viewModel.selectNetworkRequest(id) },
                onCaptureSampleOkHttp = viewModel::captureActiveUrlViaOkHttp,
                onClearAllLogs = viewModel::clearAllPersistedNetworkLogs,
                onNavigateBack = { viewModel.setOverlay(ActiveOverlay.NONE) },
                onCopyMessage = viewModel::emitSnackbar
            )

            ActiveOverlay.API_COMPOSER -> ApiComposerSheet(
                draft = apiComposerDraft,
                result = apiComposerResult,
                isExecuting = isExecutingApiRequest,
                isHardwareKeystoreReady = viewModel.isHardwareKeystoreReady,
                onDraftChange = viewModel::updateApiComposerDraft,
                onSaveAuthKeystore = viewModel::saveApiAuthToKeystore,
                onClearAuthKeystore = viewModel::clearApiAuthFromKeystore,
                onSendRequest = viewModel::sendComposedApiRequest,
                onCopyMessage = viewModel::emitSnackbar,
                onDismiss = { viewModel.setOverlay(ActiveOverlay.NONE) }
            )

            ActiveOverlay.BROWSER_MANAGER -> BrowserManagerSheet(
                currentHost = if (activeTab.isHome) "" else UrlUtils.extractHost(activeTab.url),
                downloads = downloads,
                sitePermissions = sitePermissions,
                onDeleteDownload = viewModel::deleteDownload,
                onClearDownloads = viewModel::clearDownloads,
                onUpsertSitePermission = viewModel::upsertSitePermission,
                onDeleteSitePermission = viewModel::deleteSitePermission,
                onCopyMessage = viewModel::emitSnackbar,
                onDismiss = { viewModel.setOverlay(ActiveOverlay.NONE) }
            )

            ActiveOverlay.NONE -> Unit
        }

        // Selected Network Request Detail Inspector (above both Browser and NetworkLogsScreen)
        val inspectedRequest = selectedRequestId?.let { id ->
            allNetworkLogs.firstOrNull { it.id == id } ?: queriedRoomLogs.firstOrNull { it.id == id }
        }
        if (inspectedRequest != null) {
            NetworkDetailSheet(
                request = inspectedRequest,
                isProbing = isProbingRequest,
                onProbeNow = { viewModel.probeNetworkRequest(inspectedRequest.id) },
                onEditAndReplay = { viewModel.openApiComposer(inspectedRequest) },
                onCopyCurl = viewModel::emitSnackbar,
                onDismiss = { viewModel.selectNetworkRequest(null) }
            )
        }
    }
}

@Composable
private fun CrystalFindInPageBar(
    state: FindInPageState,
    onQueryChange: (String) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassSurface(
        shape = RoundedCornerShape(20.dp),
        accentColor = DevCyan,
        elevated = true,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .testTag("find_in_page_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(Icons.Default.Search, contentDescription = null, tint = DevCyan, modifier = Modifier.size(18.dp))
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (state.query.isEmpty()) {
                    Text(
                        text = LocalAppStrings.current.findInPageHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                BasicTextField(
                    value = state.query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = SolidColor(DevCyan),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("find_in_page_input")
                )
            }
            if (state.query.isNotEmpty()) {
                Text(
                    text = "${state.activeMatchOrdinal}/${state.numberOfMatches}",
                    style = MonoSmallStyle,
                    color = if (state.numberOfMatches > 0) DevCyan else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onPrev, modifier = Modifier.size(36.dp).testTag("find_prev_btn")) {
                Icon(Icons.Default.KeyboardArrowUp, contentDescription = "النتيجة السابقة", modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onNext, modifier = Modifier.size(36.dp).testTag("find_next_btn")) {
                Icon(Icons.Default.KeyboardArrowDown, contentDescription = "النتيجة التالية", modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onClose, modifier = Modifier.size(36.dp).testTag("find_close_btn")) {
                Icon(Icons.Default.Close, contentDescription = "إغلاق البحث", modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun CrystalTopAddressBar(
    activeTab: BrowserTab,
    tabCount: Int,
    bookmarks: List<BookmarkEntity>,
    history: List<HistoryEntity>,
    searchEngine: SearchEngine,
    onOpenTabs: () -> Unit,
    onHome: () -> Unit = {},
    onNavigate: (String) -> Unit,
    onReloadOrStop: () -> Unit,
    onScanQr: () -> Unit,
    onCollapseToFullScreen: () -> Unit = {}
) {
    var urlInput by remember(activeTab.id, activeTab.url) {
        mutableStateOf(if (activeTab.isHome) "" else activeTab.url)
    }
    var isFocused by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val strings = LocalAppStrings.current

    val suggestions = remember(urlInput, isFocused, bookmarks, history, searchEngine) {
        if (!isFocused || urlInput.isBlank()) emptyList()
        else UrlUtils.suggestOmniboxEntries(
            query = urlInput,
            bookmarks = bookmarks,
            history = history,
            searchEngine = searchEngine,
            limit = 4
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        GlassSurface(
            shape = RoundedCornerShape(22.dp),
            accentColor = if (activeTab.isPrivate) PrivateViolet else null,
            elevated = true,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 5.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                // Minimalist Liquid Glass omnibox capsule (Dark & Light adaptive)
                val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.background.copy(alpha = if (isDark) 0.52f else 0.78f))
                        .border(
                            width = 1.dp,
                            brush = Brush.linearGradient(
                                colors = if (isDark) {
                                    listOf(
                                        Color.White.copy(alpha = 0.22f),
                                        if (activeTab.isPrivate) PrivateViolet.copy(alpha = 0.42f)
                                        else Color.White.copy(alpha = 0.08f)
                                    )
                                } else {
                                    listOf(
                                        Color.White,
                                        if (activeTab.isPrivate) PrivateViolet.copy(alpha = 0.42f)
                                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                                    )
                                }
                            ),
                            shape = RoundedCornerShape(18.dp)
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (activeTab.isPrivate) {
                            Icon(
                                imageVector = Icons.Default.VisibilityOff,
                                contentDescription = stringResource(R.string.cd_security_status),
                                tint = PrivateViolet,
                                modifier = Modifier.size(17.dp)
                            )
                        } else {
                            Icon(
                                imageVector = if (activeTab.isSecure) Icons.Default.Lock else Icons.Default.LockOpen,
                                contentDescription = stringResource(R.string.cd_security_status),
                                tint = if (activeTab.isSecure) Status2xx else Status4xx,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        if (activeTab.blockedCount > 0) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Status2xx.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, Status2xx.copy(alpha = 0.42f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(Icons.Default.Shield, contentDescription = null, tint = Status2xx, modifier = Modifier.size(12.dp))
                                    Text(text = activeTab.blockedCount.toString(), style = MonoSmallStyle, color = Status2xx)
                                }
                            }
                        }

                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (urlInput.isEmpty()) {
                                    Text(
                                        text = strings.urlBarHint,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BasicTextField(
                                    value = urlInput,
                                    onValueChange = { urlInput = it },
                                    singleLine = true,
                                    textStyle = MonoCodeStyle.copy(color = MaterialTheme.colorScheme.onSurface),
                                    cursorBrush = SolidColor(DevCyan),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                                    keyboardActions = KeyboardActions(
                                        onGo = {
                                            isFocused = false
                                            focusManager.clearFocus()
                                            onNavigate(urlInput)
                                        }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onFocusChanged { isFocused = it.isFocused }
                                        .testTag("omnibox_url_input")
                                )
                            }
                        }

                        if (isFocused && urlInput.isNotEmpty()) {
                            IconButton(
                                onClick = { urlInput = "" },
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("toolbar_clear_url_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = strings.actionClose,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        if (activeTab.isHome || isFocused) {
                            IconButton(
                                onClick = {
                                    isFocused = false
                                    focusManager.clearFocus()
                                    onScanQr()
                                },
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("toolbar_qr_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.QrCodeScanner,
                                    contentDescription = strings.actionScanQr,
                                    tint = DevCyan,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        } else {
                            IconButton(
                                onClick = onReloadOrStop,
                                modifier = Modifier.size(32.dp).testTag("toolbar_reload_btn")
                            ) {
                                Icon(
                                    imageVector = if (activeTab.isLoading) Icons.Default.Close else Icons.Default.Refresh,
                                    contentDescription = if (activeTab.isLoading) stringResource(R.string.action_stop) else stringResource(R.string.action_reload),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    isFocused = false
                                    focusManager.clearFocus()
                                    onHome()
                                },
                                modifier = Modifier.size(32.dp).testTag("toolbar_home_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Home,
                                    contentDescription = strings.actionHome,
                                    tint = EmberOrange,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    isFocused = false
                                    focusManager.clearFocus()
                                    onCollapseToFullScreen()
                                },
                                modifier = Modifier.size(32.dp).testTag("toolbar_fullscreen_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Fullscreen,
                                    contentDescription = strings.actionFullScreen,
                                    tint = DevCyan,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }

                // Top Bar Obsidian Glass Tab Switcher Button
                val tabTint = if (activeTab.isPrivate) PrivateViolet else MaterialTheme.colorScheme.onSurface
                val tabsDesc = stringResource(R.string.cd_tabs_button)
                IconButton(
                    onClick = onOpenTabs,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.background.copy(alpha = 0.45f))
                        .border(
                            width = 1.dp,
                            color = if (activeTab.isPrivate) PrivateViolet.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(16.dp)
                        )
                        .semantics { contentDescription = tabsDesc }
                        .testTag("toolbar_tabs_btn")
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .border(1.7.dp, tabTint, RoundedCornerShape(7.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (tabCount > 99) "∞" else tabCount.toString(),
                            style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
                            color = tabTint,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Smart Glass Omnibox Autocomplete Dropdown (Bookmarks + History + Search Engine)
        AnimatedVisibility(visible = suggestions.isNotEmpty()) {
            GlassSurface(
                shape = RoundedCornerShape(20.dp),
                accentColor = DevCyan,
                elevated = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .testTag("omnibox_suggestions_card")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    suggestions.forEachIndexed { idx, suggestion ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    urlInput = suggestion.targetInput
                                    isFocused = false
                                    focusManager.clearFocus()
                                    onNavigate(suggestion.targetInput)
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                .testTag("omnibox_suggestion_$idx"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val (icon, tint) = when (suggestion.type) {
                                OmniboxSuggestionType.BOOKMARK -> Icons.Default.Bookmark to EmberOrange
                                OmniboxSuggestionType.HISTORY -> Icons.Default.History to PrivateViolet
                                OmniboxSuggestionType.SEARCH -> Icons.Default.Search to DevCyan
                            }
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (suggestion.type == OmniboxSuggestionType.SEARCH) {
                                        "${strings.omniboxSearchWith} ${suggestion.subtitle}: ${suggestion.title}"
                                    } else {
                                        suggestion.title
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (suggestion.type != OmniboxSuggestionType.SEARCH) {
                                    Text(
                                        text = suggestion.subtitle,
                                        style = MonoSmallStyle,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (idx < suggestions.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = activeTab.isLoading && activeTab.progress in 1..99) {
            LinearProgressIndicator(
                progress = { activeTab.progress / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 3.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(50)),
                color = if (activeTab.isPrivate) PrivateViolet else DevCyan,
                trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
            )
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
