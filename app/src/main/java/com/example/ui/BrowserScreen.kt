package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.DeveloperMode
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.engine.ActiveOverlay
import com.example.engine.BrowserTab
import com.example.engine.DevToolsDockState
import com.example.engine.HOME_URL
import com.example.ui.components.DevToolsPanel
import com.example.ui.components.ExtensionsSheet
import com.example.ui.components.LibrarySheet
import com.example.ui.components.NetworkDetailSheet
import com.example.ui.components.SettingsSheet
import com.example.ui.components.StartPage
import com.example.ui.components.TabsSwitcherSheet
import com.example.ui.components.WebViewContainer
import com.example.ui.theme.DevCyan
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.PrivateViolet
import com.example.ui.theme.Status2xx
import com.example.ui.theme.Status4xx
import com.example.viewmodel.BrowserViewModel
import androidx.compose.ui.graphics.Brush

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
    val settings by viewModel.settings.collectAsStateWithLifecycle()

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
    val storageByTab by viewModel.storageByTab.collectAsStateWithLifecycle()
    val perfByTab by viewModel.performanceByTab.collectAsStateWithLifecycle()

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

    // Predictive & intuitive back navigation across overlays, DevTools, and WebView history
    BackHandler(
        enabled = activeOverlay != ActiveOverlay.NONE ||
            selectedRequestId != null ||
            dockState != DevToolsDockState.CLOSED ||
            !activeTab.isHome
    ) {
        when {
            selectedRequestId != null -> viewModel.selectNetworkRequest(null)
            activeOverlay != ActiveOverlay.NONE -> viewModel.setOverlay(ActiveOverlay.NONE)
            dockState != DevToolsDockState.CLOSED -> viewModel.closeDevTools()
            else -> viewModel.goBack()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            BrowserTopAddressBar(
                activeTab = activeTab,
                isBookmarked = isBookmarked,
                onNavigate = viewModel::navigateActiveTab,
                onReloadOrStop = viewModel::reloadOrStop,
                onToggleBookmark = viewModel::toggleCurrentPageBookmark,
                onToggleDesktop = viewModel::toggleDesktopModeForActiveTab,
                onHome = { viewModel.navigateActiveTab(HOME_URL) }
            )
        },
        bottomBar = {
            BrowserBottomActionBar(
                activeTab = activeTab,
                tabCount = tabs.size,
                devToolsOpen = dockState != DevToolsDockState.CLOSED,
                capturedRequestsCount = visibleNetworkLogs.size,
                activeExtensionsCount = activeExtensionsCount,
                onBack = viewModel::goBack,
                onForward = viewModel::goForward,
                onToggleDevTools = viewModel::toggleDevTools,
                onOpenExtensions = { viewModel.setOverlay(ActiveOverlay.EXTENSIONS) },
                onOpenTabs = { viewModel.setOverlay(ActiveOverlay.TABS) },
                onOpenLibrary = { viewModel.setOverlay(ActiveOverlay.LIBRARY) },
                onOpenSettings = { viewModel.setOverlay(ActiveOverlay.SETTINGS) }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val webWeight = when (dockState) {
                DevToolsDockState.CLOSED -> 1f
                DevToolsDockState.HALF -> 0.48f
                DevToolsDockState.EXPANDED -> 0.16f
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(webWeight)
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
                        activeExtensionsCount = activeExtensionsCount,
                        totalCapturedRequests = allNetworkLogs.size,
                        bookmarks = bookmarks,
                        onNavigate = viewModel::navigateActiveTab,
                        onOpenDevTools = viewModel::toggleDevTools,
                        onOpenExtensions = { viewModel.setOverlay(ActiveOverlay.EXTENSIONS) },
                        onOpenNetworkLogsScreen = { viewModel.setOverlay(ActiveOverlay.NETWORK_LOGS_SCREEN) },
                        modifier = Modifier.fillMaxSize()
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
                    storageSnapshot = storageByTab[activeTab.id],
                    performanceSnapshot = perfByTab[activeTab.id],
                    extensions = extensions,
                    onSelectTab = viewModel::selectDevToolsTab,
                    onCycleHeight = viewModel::cycleDevToolsHeight,
                    onClose = viewModel::closeDevTools,
                    onToggleRecording = viewModel::toggleNetworkRecording,
                    onToggleShowAllStoredLogs = viewModel::setShowAllStoredNetworkLogs,
                    onCaptureViaOkHttp = viewModel::captureActiveUrlViaOkHttp,
                    onOpenFullLogsScreen = { viewModel.setOverlay(ActiveOverlay.NETWORK_LOGS_SCREEN) },
                    onClearNetwork = viewModel::clearNetworkLogs,
                    onFilterChange = viewModel::setNetworkFilter,
                    onSearchChange = viewModel::setNetworkSearchQuery,
                    onInspectRequest = { id -> viewModel.selectNetworkRequest(id) },
                    onRunConsoleCommand = viewModel::runConsoleCommand,
                    onClearConsole = viewModel::clearConsoleLogs,
                    onRefreshSnapshots = viewModel::refreshDevToolsSnapshotsForActiveTab,
                    onRunCssQuery = viewModel::runCssSelectorQuery,
                    onToggleExtension = viewModel::toggleExtension,
                    onCopyMessage = viewModel::emitSnackbar,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f - webWeight)
                )
            }
        }
    }

    // Overlays
    when (activeOverlay) {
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
            onSelectTab = viewModel::selectTab,
            onCloseTab = viewModel::closeTab,
            onNewTab = { isPriv -> viewModel.createNewTab(isPrivate = isPriv) },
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
            onNavigateBack = { viewModel.setOverlay(ActiveOverlay.NONE) }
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
            onCopyCurl = viewModel::emitSnackbar,
            onDismiss = { viewModel.selectNetworkRequest(null) }
        )
    }
    }
}

@Composable
private fun BrowserTopAddressBar(
    activeTab: BrowserTab,
    isBookmarked: Boolean,
    onNavigate: (String) -> Unit,
    onReloadOrStop: () -> Unit,
    onToggleBookmark: () -> Unit,
    onToggleDesktop: () -> Unit,
    onHome: () -> Unit
) {
    var urlInput by remember(activeTab.id, activeTab.url) {
        mutableStateOf(if (activeTab.isHome) "" else activeTab.url)
    }
    val focusManager = LocalFocusManager.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.background.copy(alpha = 0.88f)
                    )
                )
            )
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            GlassSurface(
                shape = RoundedCornerShape(22.dp),
                accentColor = if (activeTab.isPrivate) PrivateViolet else DevCyan,
                elevated = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = onHome,
                        modifier = Modifier.size(42.dp).testTag("toolbar_home_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Home,
                            contentDescription = stringResource(R.string.action_home),
                            tint = if (activeTab.isHome) EmberOrange else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Frosted Omnibox Pill
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.55f))
                            .border(
                                width = 1.dp,
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.22f),
                                        if (activeTab.isPrivate) PrivateViolet.copy(alpha = 0.5f)
                                        else DevCyan.copy(alpha = 0.28f)
                                    )
                                ),
                                shape = RoundedCornerShape(16.dp)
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
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = if (activeTab.isSecure) Icons.Default.Lock else Icons.Default.LockOpen,
                                    contentDescription = stringResource(R.string.cd_security_status),
                                    tint = if (activeTab.isSecure) Status2xx else Status4xx,
                                    modifier = Modifier.size(17.dp)
                                )
                            }

                            if (activeTab.blockedCount > 0) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Status2xx.copy(alpha = 0.18f),
                                    border = BorderStroke(1.dp, Status2xx.copy(alpha = 0.4f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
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
                                            text = stringResource(R.string.url_bar_hint),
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
                                                focusManager.clearFocus()
                                                onNavigate(urlInput)
                                            }
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("omnibox_url_input")
                                    )
                                }
                            }

                            if (!activeTab.isHome) {
                                IconButton(
                                    onClick = onToggleBookmark,
                                    modifier = Modifier.size(34.dp).testTag("toolbar_bookmark_btn")
                                ) {
                                    Icon(
                                        imageVector = if (isBookmarked) Icons.Default.Star else Icons.Default.StarBorder,
                                        contentDescription = "حفظ في المفضلة",
                                        tint = if (isBookmarked) EmberOrange else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = onReloadOrStop,
                                    modifier = Modifier.size(34.dp).testTag("toolbar_reload_btn")
                                ) {
                                    Icon(
                                        imageVector = if (activeTab.isLoading) Icons.Default.Close else Icons.Default.Refresh,
                                        contentDescription = if (activeTab.isLoading) stringResource(R.string.action_stop) else stringResource(R.string.action_reload),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    IconButton(
                        onClick = onToggleDesktop,
                        modifier = Modifier.size(42.dp).testTag("toolbar_desktop_toggle")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Computer,
                            contentDescription = "تبديل عرض سطح المكتب",
                            tint = if (activeTab.isDesktopMode) DevCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(visible = activeTab.isLoading && activeTab.progress in 1..99) {
                LinearProgressIndicator(
                    progress = { activeTab.progress / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(50)),
                    color = if (activeTab.isPrivate) PrivateViolet else DevCyan,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                )
            }
        }
    }
}

@Composable
private fun BrowserBottomActionBar(
    activeTab: BrowserTab,
    tabCount: Int,
    devToolsOpen: Boolean,
    capturedRequestsCount: Int,
    activeExtensionsCount: Int,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onToggleDevTools: () -> Unit,
    onOpenExtensions: () -> Unit,
    onOpenTabs: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.85f))
            .navigationBarsPadding()
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        GlassSurface(
            shape = RoundedCornerShape(26.dp),
            accentColor = if (devToolsOpen) DevCyan else if (activeTab.isPrivate) PrivateViolet else EmberOrange,
            elevated = true,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                IconButton(
                    onClick = onBack,
                    enabled = activeTab.canGoBack || !activeTab.isHome,
                    modifier = Modifier.testTag("bottom_back_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.action_back)
                    )
                }

                IconButton(
                    onClick = onForward,
                    enabled = activeTab.canGoForward,
                    modifier = Modifier.testTag("bottom_forward_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = stringResource(R.string.action_forward)
                    )
                }

                // DevTools Toggle with luminous glass active pill
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (devToolsOpen) DevCyan.copy(alpha = 0.24f) else Color.Transparent
                        )
                        .border(
                            width = 1.dp,
                            color = if (devToolsOpen) DevCyan.copy(alpha = 0.8f) else Color.Transparent,
                            shape = RoundedCornerShape(16.dp)
                        )
                        .clickable(onClick = onToggleDevTools)
                        .padding(horizontal = 10.dp, vertical = 10.dp)
                        .testTag("bottom_devtools_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeveloperMode,
                            contentDescription = stringResource(R.string.cd_devtools_toggle),
                            tint = if (devToolsOpen) DevCyan else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(21.dp)
                        )
                        if (capturedRequestsCount > 0) {
                            Text(
                                text = capturedRequestsCount.coerceAtMost(99).toString(),
                                style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
                                color = DevCyan
                            )
                        }
                    }
                }

                // Extensions Button with active count indicator
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenExtensions)
                        .padding(horizontal = 10.dp, vertical = 10.dp)
                        .testTag("bottom_extensions_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Extension,
                            contentDescription = stringResource(R.string.cd_extensions_button),
                            tint = EmberOrange,
                            modifier = Modifier.size(21.dp)
                        )
                        if (activeExtensionsCount > 0) {
                            Text(
                                text = activeExtensionsCount.toString(),
                                style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
                                color = EmberOrange
                            )
                        }
                    }
                }

                // Firefox-style Square Tabs Counter
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onOpenTabs)
                        .testTag("bottom_tabs_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(25.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.45f))
                            .border(
                                width = 1.6.dp,
                                color = if (activeTab.isPrivate) PrivateViolet else MaterialTheme.colorScheme.onSurface,
                                shape = RoundedCornerShape(7.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tabCount.toString(),
                            style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
                            color = if (activeTab.isPrivate) PrivateViolet else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                IconButton(
                    onClick = onOpenLibrary,
                    modifier = Modifier.testTag("bottom_library_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Bookmarks,
                        contentDescription = stringResource(R.string.bookmarks_title)
                    )
                }

                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("bottom_settings_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = stringResource(R.string.cd_menu_button)
                    )
                }
            }
        }
    }
}
