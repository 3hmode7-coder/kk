package com.example.viewmodel

import android.app.Application
import android.net.http.SslCertificate
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BookmarkEntity
import com.example.data.BrowserExtensionEntity
import com.example.data.BrowserPreferences
import com.example.data.BrowserRepository
import com.example.data.BrowserSettings
import com.example.data.DownloadEntity
import com.example.data.HistoryEntity
import com.example.data.SavedSessionEntity
import com.example.data.SitePermissionEntity
import com.example.data.VulpisDatabase
import com.example.engine.ActiveOverlay
import com.example.engine.ApiAuthType
import com.example.engine.ApiComposerDraft
import com.example.engine.BrowserTab
import com.example.engine.ConsoleLogEntry
import com.example.engine.ConsoleSeverity
import com.example.engine.DevToolsDockState
import com.example.engine.DevToolsTab
import com.example.engine.DomElementInspection
import com.example.engine.DomSummary
import com.example.engine.FindInPageState
import com.example.engine.HOME_URL
import com.example.engine.NetworkFilter
import com.example.engine.NetworkProbeResult
import com.example.engine.NetworkProbeService
import com.example.engine.NetworkRequestLog
import com.example.engine.NetworkTrafficInterceptor
import com.example.engine.PerformanceSnapshot
import com.example.engine.ResourceTimingItem
import com.example.engine.SearchEngine
import com.example.engine.SecurityAuditSnapshot
import com.example.engine.SecurityHeaderCheck
import com.example.engine.SessionStats
import com.example.engine.SourceBundleSnapshot
import com.example.engine.StorageSnapshot
import com.example.engine.UrlUtils
import com.example.engine.ViewportPreset
import com.example.engine.WebViewCommand
import com.example.security.SecureCredentialStore
import com.example.security.StoredApiAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicBoolean

class BrowserViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = BrowserRepository(
        database = VulpisDatabase.getInstance(application),
        preferences = BrowserPreferences(application)
    )
    private val secureCredentialStore = SecureCredentialStore(application)

    private val _isNetworkRecording = MutableStateFlow(true)
    val isNetworkRecording: StateFlow<Boolean> = _isNetworkRecording.asStateFlow()

    val settings: StateFlow<BrowserSettings> = repository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BrowserSettings())

    private val trafficInterceptor = NetworkTrafficInterceptor(
        networkLogDao = repository.networkLogDao,
        shouldRecord = { _isNetworkRecording.value && settings.value.autoRecordNetwork },
        redactSensitiveHeaders = { true },
        persistScope = viewModelScope
    )

    private val probeService = NetworkProbeService(trafficInterceptor = trafficInterceptor)

    val bridgeSessionToken: String = UUID.randomUUID().toString()

    val extensions: StateFlow<List<BrowserExtensionEntity>> = repository.extensions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bookmarks: StateFlow<List<BookmarkEntity>> = repository.bookmarks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val history: StateFlow<List<HistoryEntity>> = repository.history
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloads: StateFlow<List<DownloadEntity>> = repository.downloads
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sitePermissions: StateFlow<List<SitePermissionEntity>> = repository.sitePermissions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedSessions: StateFlow<List<SavedSessionEntity>> = repository.savedSessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val initialTab = BrowserTab()
    private val _tabs = MutableStateFlow(listOf(initialTab))
    val tabs: StateFlow<List<BrowserTab>> = _tabs.asStateFlow()

    private val _activeTabId = MutableStateFlow(initialTab.id)
    val activeTabId: StateFlow<String> = _activeTabId.asStateFlow()

    private val _devToolsDockState = MutableStateFlow(DevToolsDockState.CLOSED)
    val devToolsDockState: StateFlow<DevToolsDockState> = _devToolsDockState.asStateFlow()

    private val _selectedDevToolsTab = MutableStateFlow(DevToolsTab.NETWORK)
    val selectedDevToolsTab: StateFlow<DevToolsTab> = _selectedDevToolsTab.asStateFlow()

    private val _activeOverlay = MutableStateFlow(ActiveOverlay.NONE)
    val activeOverlay: StateFlow<ActiveOverlay> = _activeOverlay.asStateFlow()

    private val _privateNetworkLogs = MutableStateFlow<List<NetworkRequestLog>>(emptyList())

    val networkLogs: StateFlow<List<NetworkRequestLog>> = combine(
        repository.persistedNetworkLogs,
        _privateNetworkLogs
    ) { persisted, privateLogs ->
        if (privateLogs.isEmpty()) persisted
        else if (persisted.isEmpty()) privateLogs
        else (persisted + privateLogs).sortedByDescending { it.timestamp }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sessionStats: StateFlow<SessionStats> = combine(
        _tabs,
        networkLogs,
        history,
        downloads,
        extensions
    ) { currentTabs, logs, hist, dls, exts ->
        SessionStats(
            openTabsCount = currentTabs.size,
            privateTabsCount = currentTabs.count { it.isPrivate },
            totalRequestsCaptured = logs.size,
            totalTrackersBlocked = logs.count { it.isBlocked } + currentTabs.sumOf { it.blockedCount },
            historyCount = hist.size,
            downloadsCount = dls.size,
            activeExtensionsCount = exts.count { it.isEnabled }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SessionStats())

    private val _showAllStoredNetworkLogs = MutableStateFlow(false)
    val showAllStoredNetworkLogs: StateFlow<Boolean> = _showAllStoredNetworkLogs.asStateFlow()

    private val _roomLogsSearchQuery = MutableStateFlow("")
    val roomLogsSearchQuery: StateFlow<String> = _roomLogsSearchQuery.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val queriedRoomNetworkLogs: StateFlow<List<NetworkRequestLog>> = _roomLogsSearchQuery
        .flatMapLatest { query -> repository.observeFilteredNetworkLogs(query) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _networkFilter = MutableStateFlow(NetworkFilter.ALL)
    val networkFilter: StateFlow<NetworkFilter> = _networkFilter.asStateFlow()

    private val _networkSearchQuery = MutableStateFlow("")
    val networkSearchQuery: StateFlow<String> = _networkSearchQuery.asStateFlow()

    private val _selectedRequestId = MutableStateFlow<String?>(null)
    val selectedRequestId: StateFlow<String?> = _selectedRequestId.asStateFlow()

    private val _isProbingRequest = MutableStateFlow(false)
    val isProbingRequest: StateFlow<Boolean> = _isProbingRequest.asStateFlow()

    private val _consoleLogs = MutableStateFlow<List<ConsoleLogEntry>>(emptyList())
    val consoleLogs: StateFlow<List<ConsoleLogEntry>> = _consoleLogs.asStateFlow()

    private val _performanceByTab = MutableStateFlow<Map<String, PerformanceSnapshot>>(emptyMap())
    val performanceByTab: StateFlow<Map<String, PerformanceSnapshot>> = _performanceByTab.asStateFlow()

    private val _storageByTab = MutableStateFlow<Map<String, StorageSnapshot>>(emptyMap())
    val storageByTab: StateFlow<Map<String, StorageSnapshot>> = _storageByTab.asStateFlow()

    private val _domByTab = MutableStateFlow<Map<String, DomSummary>>(emptyMap())
    val domByTab: StateFlow<Map<String, DomSummary>> = _domByTab.asStateFlow()

    private val _sourceByTab = MutableStateFlow<Map<String, SourceBundleSnapshot>>(emptyMap())
    val sourceByTab: StateFlow<Map<String, SourceBundleSnapshot>> = _sourceByTab.asStateFlow()

    private val _securityByTab = MutableStateFlow<Map<String, SecurityAuditSnapshot>>(emptyMap())
    val securityByTab: StateFlow<Map<String, SecurityAuditSnapshot>> = _securityByTab.asStateFlow()

    private val _isAuditingSecurity = MutableStateFlow(false)
    val isAuditingSecurity: StateFlow<Boolean> = _isAuditingSecurity.asStateFlow()

    // Mixed content subresources caught during WebView shouldInterceptRequest per tab
    private val interceptedMixedByTab = mutableMapOf<String, LinkedHashSet<String>>()

    private val _findInPageState = MutableStateFlow(FindInPageState())
    val findInPageState: StateFlow<FindInPageState> = _findInPageState.asStateFlow()

    private val _apiComposerDraft = MutableStateFlow(ApiComposerDraft())
    val apiComposerDraft: StateFlow<ApiComposerDraft> = _apiComposerDraft.asStateFlow()

    private val _apiComposerResult = MutableStateFlow<NetworkProbeResult?>(null)
    val apiComposerResult: StateFlow<NetworkProbeResult?> = _apiComposerResult.asStateFlow()

    private val _isExecutingApiRequest = MutableStateFlow(false)
    val isExecutingApiRequest: StateFlow<Boolean> = _isExecutingApiRequest.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    private val _webCommands = MutableSharedFlow<WebViewCommand>(extraBufferCapacity = 32)
    val webCommands: SharedFlow<WebViewCommand> = _webCommands.asSharedFlow()

    // Precompiled tracker blocklist cache (domain -> extensionName) to avoid per-request regex/split churn
    @Volatile
    private var compiledBlockedRules: List<Pair<String, String>> = emptyList()

    // High-throughput batch queue for WebView intercepted requests so SQLite writes coalesce cleanly
    private val pendingNetworkLogs = ConcurrentLinkedQueue<NetworkRequestLog>()
    private val isFlushScheduled = AtomicBoolean(false)
    private var networkFlushJob: Job? = null

    val isHardwareKeystoreReady: Boolean = secureCredentialStore.isHardwareKeystoreAvailable()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
        viewModelScope.launch(Dispatchers.Default) {
            repository.extensions.collect { extList ->
                val rules = ArrayList<Pair<String, String>>()
                for (ext in extList) {
                    if (!ext.isEnabled || ext.blockedDomainsCsv.isBlank()) continue
                    ext.blockedDomainsCsv.split(',', ';', '\n').forEach { raw ->
                        val domain = raw.trim().lowercase(Locale.US)
                        if (domain.isNotEmpty()) {
                            rules.add(domain to ext.name)
                        }
                    }
                }
                compiledBlockedRules = rules
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            val savedAuth = runCatching { secureCredentialStore.loadApiAuth() }.getOrNull()
            if (savedAuth != null) {
                val parsedType = runCatching { ApiAuthType.valueOf(savedAuth.authType) }
                    .getOrDefault(ApiAuthType.NONE)
                _apiComposerDraft.update {
                    it.copy(
                        authType = parsedType,
                        bearerToken = savedAuth.bearerToken,
                        apiKeyHeader = savedAuth.apiKeyHeader,
                        apiKeyValue = savedAuth.apiKeyValue
                    )
                }
            }
        }
    }

    fun activeTab(): BrowserTab {
        val currentId = _activeTabId.value
        return _tabs.value.firstOrNull { it.id == currentId } ?: _tabs.value.first()
    }

    private fun isTabPrivate(tabId: String): Boolean {
        return _tabs.value.firstOrNull { it.id == tabId }?.isPrivate == true
    }

    fun navigateActiveTab(rawInput: String) {
        val engine = SearchEngine.fromCode(settings.value.searchEngine)
        val safeUrl = UrlUtils.normalizeInputToSafeUrl(rawInput, engine)
        val tab = activeTab()
        _activeOverlay.value = ActiveOverlay.NONE
        interceptedMixedByTab.remove(tab.id)
        if (safeUrl == HOME_URL) {
            updateTab(tab.id) {
                it.copy(
                    url = HOME_URL,
                    title = "صفحة البداية",
                    isLoading = false,
                    progress = 0,
                    isSecure = true,
                    blockedCount = 0
                )
            }
            return
        }

        val effectiveUrl = if (tab.isDesktopMode) UrlUtils.toDesktopUrl(safeUrl) else safeUrl
        updateTab(tab.id) {
            it.copy(
                url = effectiveUrl,
                title = UrlUtils.extractHost(effectiveUrl),
                isLoading = true,
                progress = 10,
                isSecure = effectiveUrl.startsWith("https://"),
                blockedCount = 0
            )
        }
        _webCommands.tryEmit(WebViewCommand.LoadUrl(tab.id, effectiveUrl))
    }

    fun createNewTab(isPrivate: Boolean = false, initialUrl: String = HOME_URL) {
        val newTab = BrowserTab(
            url = initialUrl,
            title = if (initialUrl == HOME_URL) {
                if (isPrivate) "تصفح خاص" else "صفحة البداية"
            } else {
                UrlUtils.extractHost(initialUrl)
            },
            isDesktopMode = settings.value.defaultDesktopMode,
            isPrivate = isPrivate,
            isSecure = initialUrl == HOME_URL || initialUrl.startsWith("https://")
        )
        _tabs.update { it + newTab }
        _activeTabId.value = newTab.id
        _activeOverlay.value = ActiveOverlay.NONE
        if (initialUrl != HOME_URL) {
            _webCommands.tryEmit(WebViewCommand.LoadUrl(newTab.id, initialUrl))
        }
    }

    fun selectTab(tabId: String) {
        if (_tabs.value.any { it.id == tabId }) {
            _activeTabId.value = tabId
            _activeOverlay.value = ActiveOverlay.NONE
        }
    }

    fun closeTab(tabId: String) {
        _webCommands.tryEmit(WebViewCommand.DestroyTab(tabId))
        val current = _tabs.value
        if (current.size <= 1) {
            val fresh = BrowserTab(isDesktopMode = settings.value.defaultDesktopMode)
            _tabs.value = listOf(fresh)
            _activeTabId.value = fresh.id
        } else {
            val remaining = current.filterNot { it.id == tabId }
            _tabs.value = remaining
            if (_activeTabId.value == tabId) {
                _activeTabId.value = remaining.last().id
            }
        }
        interceptedMixedByTab.remove(tabId)
        _privateNetworkLogs.update { list -> list.filterNot { it.tabId == tabId } }
        _consoleLogs.update { list -> list.filterNot { it.tabId == tabId } }
        _sourceByTab.update { it - tabId }
        _securityByTab.update { it - tabId }
        _domByTab.update { it - tabId }
        _storageByTab.update { it - tabId }
        _performanceByTab.update { it - tabId }
    }

    // --- Tab Session Save / Restore ---

    fun saveCurrentSession(customName: String = "") {
        val nonPrivateTabs = _tabs.value.filterNot { it.isPrivate }
        if (nonPrivateTabs.isEmpty()) {
            emitSnackbar("لا توجد تبويبات عادية لحفظها (التبويبات الخاصة لا تُحفظ)")
            return
        }
        val activeIdx = nonPrivateTabs.indexOfFirst { it.id == _activeTabId.value }.coerceAtLeast(0)
        val arr = JSONArray()
        nonPrivateTabs.forEach { t ->
            arr.put(
                JSONObject()
                    .put("title", t.title)
                    .put("url", t.url)
                    .put("desktop", t.isDesktopMode)
            )
        }
        val label = customName.trim().ifBlank {
            val fmt = SimpleDateFormat("dd MMM HH:mm", Locale.US)
            "جلسة ${fmt.format(Date())} (${nonPrivateTabs.size} تبويب)"
        }
        viewModelScope.launch {
            repository.saveSession(
                SavedSessionEntity(
                    name = label,
                    tabCount = nonPrivateTabs.size,
                    tabsJson = arr.toString(),
                    activeIndex = activeIdx
                )
            )
            emitSnackbar("تم حفظ الجلسة: $label")
        }
    }

    fun restoreSession(session: SavedSessionEntity) {
        val restored = runCatching {
            val arr = JSONArray(session.tabsJson)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val url = obj.optString("url", HOME_URL)
                    val safeUrl = if (UrlUtils.isAllowedNavigationUrl(url)) url else HOME_URL
                    add(
                        BrowserTab(
                            title = obj.optString("title", UrlUtils.extractHost(safeUrl)),
                            url = safeUrl,
                            isDesktopMode = obj.optBoolean("desktop", false),
                            isSecure = safeUrl == HOME_URL || safeUrl.startsWith("https://")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())

        if (restored.isEmpty()) {
            emitSnackbar("تعذر استعادة الجلسة")
            return
        }

        _tabs.value.forEach { old -> _webCommands.tryEmit(WebViewCommand.DestroyTab(old.id)) }
        _tabs.value = restored
        val targetIndex = session.activeIndex.coerceIn(0, restored.lastIndex)
        val target = restored[targetIndex]
        _activeTabId.value = target.id
        _activeOverlay.value = ActiveOverlay.NONE
        if (!target.isHome) {
            _webCommands.tryEmit(WebViewCommand.LoadUrl(target.id, target.url))
        }
        emitSnackbar("تمت استعادة الجلسة (${restored.size} تبويب)")
    }

    fun deleteSavedSession(id: Long) {
        viewModelScope.launch {
            repository.deleteSession(id)
            emitSnackbar("تم حذف الجلسة المحفوظة")
        }
    }

    fun goBack() {
        val tab = activeTab()
        if (tab.canGoBack) {
            _webCommands.tryEmit(WebViewCommand.GoBack(tab.id))
        } else if (!tab.isHome) {
            navigateActiveTab(HOME_URL)
        }
    }

    fun goForward() {
        val tab = activeTab()
        if (tab.canGoForward) {
            _webCommands.tryEmit(WebViewCommand.GoForward(tab.id))
        }
    }

    fun reloadOrStop() {
        val tab = activeTab()
        if (tab.isHome) return
        if (tab.isLoading) {
            _webCommands.tryEmit(WebViewCommand.Stop(tab.id))
            updateTab(tab.id) { it.copy(isLoading = false) }
        } else {
            _webCommands.tryEmit(WebViewCommand.Reload(tab.id))
        }
    }

    fun toggleDesktopModeForActiveTab() {
        val tab = activeTab()
        val next = !tab.isDesktopMode
        applyDesktopModeToTab(tab, next)
    }

    private fun applyDesktopModeToTab(tab: BrowserTab, enabled: Boolean) {
        val targetUrl = if (enabled && !tab.isHome) {
            UrlUtils.toDesktopUrl(tab.url)
        } else {
            tab.url
        }
        updateTab(tab.id) {
            it.copy(
                isDesktopMode = enabled,
                url = targetUrl,
                isLoading = !tab.isHome
            )
        }
        if (!tab.isHome) {
            _webCommands.tryEmit(WebViewCommand.ApplyDesktopMode(tab.id, enabled, targetUrl))
        }
        emitSnackbar(if (enabled) "تم تفعيل عرض سطح المكتب (Desktop 1280px)" else "تم العودة لعرض الهاتف")
    }

    fun adjustTextZoom(delta: Int) {
        val tab = activeTab()
        val nextZoom = (tab.textZoom + delta).coerceIn(75, 160)
        updateTab(tab.id) { it.copy(textZoom = nextZoom) }
        _webCommands.tryEmit(WebViewCommand.SetTextZoom(tab.id, nextZoom))
        emitSnackbar("حجم خط الصفحة: $nextZoom%")
    }

    fun applyViewportPreset(preset: ViewportPreset) {
        val tab = activeTab()
        updateTab(tab.id) { it.copy(viewportPreset = preset) }
        if (!tab.isHome) {
            _webCommands.tryEmit(WebViewCommand.ApplyViewportPreset(tab.id, preset.widthPx))
        }
        val label = if (preset == ViewportPreset.AUTO) "Auto" else preset.shortLabel
        emitSnackbar("Viewport: $label")
    }

    fun captureActivePageScreenshot() {
        val tab = activeTab()
        if (tab.isHome) {
            emitSnackbar("افتح صفحة ويب أولاً لالتقاط لقطة شاشة")
            return
        }
        _webCommands.tryEmit(WebViewCommand.CaptureScreenshot(tab.id))
    }

    fun saveActivePageAsPdf() {
        val tab = activeTab()
        if (tab.isHome) {
            emitSnackbar("افتح صفحة ويب أولاً لحفظها كملف PDF")
            return
        }
        _webCommands.tryEmit(WebViewCommand.SavePageAsPdf(tab.id))
    }

    fun openFindInPage() {
        val tab = activeTab()
        if (tab.isHome) {
            emitSnackbar("افتح صفحة ويب أولاً لاستخدام البحث داخل الصفحة")
            return
        }
        _findInPageState.update { it.copy(isOpen = true) }
    }

    fun closeFindInPage() {
        val tab = activeTab()
        _findInPageState.value = FindInPageState()
        _webCommands.tryEmit(WebViewCommand.ClearFind(tab.id))
    }

    fun updateFindInPageQuery(query: String) {
        val tab = activeTab()
        _findInPageState.update { it.copy(query = query, activeMatchOrdinal = 0, numberOfMatches = 0) }
        if (query.isBlank()) {
            _webCommands.tryEmit(WebViewCommand.ClearFind(tab.id))
        } else {
            _webCommands.tryEmit(WebViewCommand.FindInPage(tab.id, query))
        }
    }

    fun findNextInPage(forward: Boolean) {
        val tab = activeTab()
        if (_findInPageState.value.query.isNotBlank()) {
            _webCommands.tryEmit(WebViewCommand.FindNext(tab.id, forward))
        }
    }

    fun onFindMatchesUpdated(activeOrdinal: Int, numberOfMatches: Int) {
        _findInPageState.update {
            it.copy(
                activeMatchOrdinal = if (numberOfMatches > 0) activeOrdinal + 1 else 0,
                numberOfMatches = numberOfMatches
            )
        }
    }

    // --- API Explorer + Android Keystore Encrypted Auth ---

    fun openApiComposer(fromRequest: NetworkRequestLog? = null) {
        _selectedRequestId.value = null
        _apiComposerResult.value = null
        val tab = activeTab()
        if (fromRequest != null) {
            val headersText = fromRequest.requestHeaders.entries
                .filterNot { it.value == "[REDACTED]" }
                .joinToString("\n") { (k, v) -> "$k: $v" }
                .ifBlank { "Accept: application/json" }
            _apiComposerDraft.update { current ->
                current.copy(
                    url = fromRequest.url,
                    method = fromRequest.method.ifBlank { "GET" },
                    queryParamsText = "",
                    headersText = headersText,
                    bodyText = fromRequest.requestBodyPreview
                )
            }
        } else {
            val suggestedUrl = if (!tab.isHome && tab.url.startsWith("http")) {
                tab.url
            } else {
                _apiComposerDraft.value.url.ifBlank { "https://httpbin.org/get" }
            }
            _apiComposerDraft.update { it.copy(url = suggestedUrl) }
        }
        _activeOverlay.value = ActiveOverlay.API_COMPOSER
    }

    fun updateApiComposerDraft(transform: (ApiComposerDraft) -> ApiComposerDraft) {
        _apiComposerDraft.update(transform)
    }

    fun saveApiAuthToKeystore() {
        val draft = _apiComposerDraft.value
        viewModelScope.launch(Dispatchers.IO) {
            secureCredentialStore.saveApiAuth(
                StoredApiAuth(
                    authType = draft.authType.name,
                    bearerToken = draft.bearerToken,
                    apiKeyHeader = draft.apiKeyHeader.ifBlank { "X-API-Key" },
                    apiKeyValue = draft.apiKeyValue
                )
            )
            emitSnackbar("تم حفظ بيانات المصادقة مشفّرة عبر Android Keystore")
        }
    }

    fun clearApiAuthFromKeystore() {
        viewModelScope.launch(Dispatchers.IO) {
            secureCredentialStore.clearApiAuth()
            _apiComposerDraft.update {
                it.copy(
                    authType = ApiAuthType.NONE,
                    bearerToken = "",
                    apiKeyValue = ""
                )
            }
            emitSnackbar("تم مسح المفاتيح المشفرة من Android Keystore")
        }
    }

    fun sendComposedApiRequest() {
        val draft = _apiComposerDraft.value
        val baseUrl = UrlUtils.normalizeInputToSafeUrl(draft.url)
        val finalUrl = UrlUtils.appendQueryParams(baseUrl, draft.queryParamsText)
        val tab = activeTab()
        val headersMap = UrlUtils.parseHeadersText(draft.headersText).toMutableMap()
        when (draft.authType) {
            ApiAuthType.BEARER -> {
                val token = draft.bearerToken.trim()
                if (token.isNotEmpty()) {
                    headersMap["Authorization"] = "Bearer $token"
                }
            }
            ApiAuthType.API_KEY -> {
                val headerName = draft.apiKeyHeader.trim().ifBlank { "X-API-Key" }
                val value = draft.apiKeyValue.trim()
                if (value.isNotEmpty()) {
                    headersMap[headerName] = value
                }
            }
            ApiAuthType.NONE -> Unit
        }

        viewModelScope.launch {
            _isExecutingApiRequest.value = true
            val result = probeService.executeCustomRequest(
                url = finalUrl,
                method = draft.method,
                customHeaders = headersMap,
                requestBody = draft.bodyText,
                tabId = tab.id,
                skipPersist = tab.isPrivate
            )
            _apiComposerResult.value = result
            if (tab.isPrivate) {
                val redactedReqHeaders = headersMap.mapValues { (k, v) ->
                    val lk = k.lowercase(Locale.US)
                    if (lk == "authorization" || lk == "x-api-key" || lk == "api-key" || lk == "cookie") "[REDACTED]" else v
                }
                val privateEntry = NetworkRequestLog(
                    tabId = tab.id,
                    url = finalUrl,
                    host = UrlUtils.extractHost(finalUrl),
                    path = UrlUtils.extractPath(finalUrl),
                    method = draft.method.uppercase(Locale.US),
                    resourceType = UrlUtils.classifyResourceType(finalUrl, result.mimeType, false),
                    statusCode = result.statusCode,
                    statusText = result.statusText,
                    mimeType = result.mimeType,
                    durationMs = result.durationMs,
                    sizeBytes = result.sizeBytes,
                    isHttps = finalUrl.startsWith("https://"),
                    requestHeaders = redactedReqHeaders,
                    responseHeaders = result.responseHeaders,
                    requestBodyPreview = UrlUtils.redactSensitiveBodyText(draft.bodyText.take(2048)),
                    responseBodyPreview = result.bodyPreview,
                    protocol = result.protocol,
                    tlsVersion = result.tlsVersion,
                    cipherSuite = result.cipherSuite,
                    redirectCount = result.redirectCount,
                    captureSource = "OKHTTP_INTERCEPTOR",
                    isPersisted = false,
                    isProbed = true,
                    probeError = result.errorMessage
                )
                prependPrivateNetworkLog(privateEntry)
            }
            _isExecutingApiRequest.value = false
            emitSnackbar(
                if (result.errorMessage != null) "خطأ الطلب: ${result.errorMessage}"
                else "تم الاستلام: ${result.statusCode} (${result.durationMs}ms)"
            )
        }
    }

    // --- DevTools Control ---

    fun toggleDevTools() {
        _devToolsDockState.update { current ->
            when (current) {
                DevToolsDockState.CLOSED -> DevToolsDockState.HALF
                DevToolsDockState.HALF, DevToolsDockState.EXPANDED -> DevToolsDockState.CLOSED
            }
        }
        if (_devToolsDockState.value != DevToolsDockState.CLOSED) {
            refreshDevToolsSnapshotsForActiveTab()
        }
    }

    fun cycleDevToolsHeight() {
        _devToolsDockState.update { current ->
            when (current) {
                DevToolsDockState.HALF -> DevToolsDockState.EXPANDED
                DevToolsDockState.EXPANDED -> DevToolsDockState.HALF
                DevToolsDockState.CLOSED -> DevToolsDockState.HALF
            }
        }
    }

    fun closeDevTools() {
        _devToolsDockState.value = DevToolsDockState.CLOSED
    }

    fun selectDevToolsTab(tab: DevToolsTab) {
        _selectedDevToolsTab.value = tab
        if (_devToolsDockState.value == DevToolsDockState.CLOSED) {
            _devToolsDockState.value = DevToolsDockState.HALF
        }
        refreshDevToolsSnapshotsForActiveTab()
    }

    fun refreshDevToolsSnapshotsForActiveTab() {
        val tab = activeTab()
        if (tab.isHome) return
        when (_selectedDevToolsTab.value) {
            DevToolsTab.ELEMENTS -> _webCommands.tryEmit(WebViewCommand.RequestDomSnapshot(tab.id))
            DevToolsTab.SOURCE -> _webCommands.tryEmit(WebViewCommand.RequestSourceBundle(tab.id))
            DevToolsTab.STORAGE -> _webCommands.tryEmit(WebViewCommand.RequestStorageSnapshot(tab.id))
            DevToolsTab.PERFORMANCE -> _webCommands.tryEmit(WebViewCommand.RequestPerformanceSnapshot(tab.id))
            DevToolsTab.SECURITY -> auditActivePageSecurity()
            else -> Unit
        }
    }

    fun auditActivePageSecurity() {
        val tab = activeTab()
        if (tab.isHome || !tab.url.startsWith("http")) return
        _webCommands.tryEmit(WebViewCommand.RequestSecurityScan(tab.id))
        viewModelScope.launch {
            _isAuditingSecurity.value = true
            val probe = probeService.probeUrl(
                url = tab.url,
                method = "GET",
                tabId = tab.id,
                existingLogId = null,
                skipPersist = true
            )
            val existing = _securityByTab.value[tab.id]
            val merged = buildSecurityAudit(
                tabId = tab.id,
                url = tab.url,
                responseHeaders = probe.responseHeaders,
                domMixedUrls = existing?.mixedContentUrls.orEmpty(),
                insecureForms = existing?.insecureFormCount ?: 0,
                metaCsp = existing?.metaCsp.orEmpty()
            )
            _securityByTab.update { it + (tab.id to merged) }
            _isAuditingSecurity.value = false
        }
    }

    private fun buildSecurityAudit(
        tabId: String,
        url: String,
        responseHeaders: Map<String, String>,
        domMixedUrls: List<String>,
        insecureForms: Int,
        metaCsp: String
    ): SecurityAuditSnapshot {
        val isHttps = url.startsWith("https://", ignoreCase = true)
        val lowerHeaders = responseHeaders.entries.associate { (k, v) -> k.lowercase(Locale.US) to v }

        val cspValue = lowerHeaders["content-security-policy"].orEmpty().ifBlank { metaCsp }
        val hstsValue = lowerHeaders["strict-transport-security"].orEmpty()
        val xfoValue = lowerHeaders["x-frame-options"].orEmpty()
        val xctoValue = lowerHeaders["x-content-type-options"].orEmpty()
        val refValue = lowerHeaders["referrer-policy"].orEmpty()
        val permValue = lowerHeaders["permissions-policy"].orEmpty()

        val checks = listOf(
            SecurityHeaderCheck(
                headerName = "Content-Security-Policy (CSP)",
                present = cspValue.isNotBlank(),
                value = cspValue,
                noteAr = if (cspValue.isNotBlank()) "مفعّل لحماية الصفحة من XSS وحقن الأكواد" else "مفقود — يُنصح بإضافة سياسة CSP لتقليل مخاطر XSS"
            ),
            SecurityHeaderCheck(
                headerName = "Strict-Transport-Security (HSTS)",
                present = hstsValue.isNotBlank(),
                value = hstsValue,
                noteAr = if (hstsValue.isNotBlank()) "يفرض الاتصال الآمن HTTPS تلقائياً" else "مفقود — لا يفرض المتصفح الترقية الدائمة إلى HTTPS"
            ),
            SecurityHeaderCheck(
                headerName = "X-Frame-Options",
                present = xfoValue.isNotBlank(),
                value = xfoValue,
                noteAr = if (xfoValue.isNotBlank()) "يحمي الصفحة من هجمات Clickjacking" else "مفقود — قد يسمح بتضمين الصفحة داخل iframe خارجي"
            ),
            SecurityHeaderCheck(
                headerName = "X-Content-Type-Options",
                present = xctoValue.equals("nosniff", ignoreCase = true),
                value = xctoValue,
                noteAr = if (xctoValue.equals("nosniff", ignoreCase = true)) "يمنع تخمين نوع MIME" else "يُفضّل ضبطه على nosniff"
            ),
            SecurityHeaderCheck(
                headerName = "Referrer-Policy",
                present = refValue.isNotBlank(),
                value = refValue,
                noteAr = if (refValue.isNotBlank()) "يتحكم بمعلومات المُحيل المرسلة" else "مفقود — يُنصح بـ strict-origin-when-cross-origin"
            ),
            SecurityHeaderCheck(
                headerName = "Permissions-Policy",
                present = permValue.isNotBlank(),
                value = permValue,
                noteAr = if (permValue.isNotBlank()) "يقيّد صلاحيات الكاميرا والموقع والميكروفون" else "مفقود — لم تُقيّد واجهات العتاد صراحة"
            )
        )

        val interceptedMixed = interceptedMixedByTab[tabId]?.toList().orEmpty()
        val allMixed = (domMixedUrls + interceptedMixed).distinct()

        val warnings = buildList {
            if (!isHttps) add("الاتصال الحالي غير مشفر (HTTP) — البيانات المنقولة قابلة للتنصت.")
            if (allMixed.isNotEmpty()) add("تم اكتشاف ${allMixed.size} مورد غير مشفر (Mixed Content HTTP) داخل صفحة HTTPS.")
            if (insecureForms > 0) add("يوجد $insecureForms نموذج إدخال يُرسل بياناته عبر HTTP غير مشفر.")
            if (isHttps && cspValue.isBlank()) add("ترويسة Content-Security-Policy (CSP) غير موجودة.")
            if (isHttps && hstsValue.isBlank()) add("ترويسة Strict-Transport-Security (HSTS) غير مفعّلة.")
        }

        var score = if (isHttps) 40 else 10
        score += checks.count { it.present } * 10
        if (allMixed.isNotEmpty()) score -= 18
        if (insecureForms > 0) score -= 12
        score = score.coerceIn(0, 100)

        return SecurityAuditSnapshot(
            url = url,
            isHttps = isHttps,
            score = score,
            headerChecks = checks,
            mixedContentUrls = allMixed,
            insecureFormCount = insecureForms,
            metaCsp = metaCsp,
            warnings = warnings,
            capturedAt = System.currentTimeMillis()
        )
    }

    fun setOverlay(overlay: ActiveOverlay) {
        _activeOverlay.value = overlay
    }

    fun setNetworkFilter(filter: NetworkFilter) {
        _networkFilter.value = filter
    }

    fun setNetworkSearchQuery(query: String) {
        _networkSearchQuery.value = query
    }

    fun toggleNetworkRecording() {
        _isNetworkRecording.update { !it }
    }

    fun setShowAllStoredNetworkLogs(showAll: Boolean) {
        _showAllStoredNetworkLogs.value = showAll
    }

    fun setRoomLogsSearchQuery(query: String) {
        _roomLogsSearchQuery.value = query
    }

    fun clearAllPersistedNetworkLogs() {
        _selectedRequestId.value = null
        pendingNetworkLogs.clear()
        viewModelScope.launch {
            repository.clearAllNetworkLogs()
            emitSnackbar("تم مسح جميع سجلات الشبكة من قاعدة بيانات Room")
        }
    }

    fun clearNetworkLogs() {
        val tabId = _activeTabId.value
        val clearAll = _showAllStoredNetworkLogs.value
        _selectedRequestId.value = null
        if (clearAll) {
            pendingNetworkLogs.clear()
        } else {
            pendingNetworkLogs.removeIf { it.tabId == tabId }
        }
        viewModelScope.launch {
            if (clearAll) {
                repository.clearAllNetworkLogs()
                _privateNetworkLogs.value = emptyList()
                emitSnackbar("تم مسح جميع سجلات الشبكة من قاعدة البيانات")
            } else {
                repository.clearNetworkLogsForTab(tabId)
                _privateNetworkLogs.update { list -> list.filterNot { it.tabId == tabId } }
                emitSnackbar("تم مسح سجل الشبكة لهذا التبويب")
            }
        }
    }

    fun selectNetworkRequest(requestId: String?) {
        _selectedRequestId.value = requestId
    }

    fun captureActiveUrlViaOkHttp() {
        val tab = activeTab()
        val targetUrl = if (tab.isHome) "https://httpbin.org/get" else tab.url
        viewModelScope.launch {
            _isProbingRequest.value = true
            val result = probeService.probeUrl(
                url = targetUrl,
                method = "GET",
                tabId = tab.id,
                existingLogId = null,
                skipPersist = tab.isPrivate
            )
            if (tab.isPrivate) {
                val privateEntry = NetworkRequestLog(
                    tabId = tab.id,
                    url = targetUrl,
                    host = UrlUtils.extractHost(targetUrl),
                    path = UrlUtils.extractPath(targetUrl),
                    method = "GET",
                    resourceType = UrlUtils.classifyResourceType(targetUrl, result.mimeType, false),
                    statusCode = result.statusCode,
                    statusText = result.statusText,
                    mimeType = result.mimeType,
                    durationMs = result.durationMs,
                    sizeBytes = result.sizeBytes,
                    isHttps = targetUrl.startsWith("https://"),
                    responseHeaders = result.responseHeaders,
                    responseBodyPreview = result.bodyPreview,
                    protocol = result.protocol,
                    tlsVersion = result.tlsVersion,
                    cipherSuite = result.cipherSuite,
                    redirectCount = result.redirectCount,
                    captureSource = "OKHTTP_INTERCEPTOR",
                    isPersisted = false,
                    isProbed = true,
                    probeError = result.errorMessage
                )
                prependPrivateNetworkLog(privateEntry)
            }
            _isProbingRequest.value = false
            emitSnackbar(
                if (result.errorMessage != null) "خطأ الفحص: ${result.errorMessage}"
                else "تم التقاط الاستجابة (${result.statusCode}) وحفظها عبر OkHttp Interceptor"
            )
        }
    }

    fun probeNetworkRequest(requestId: String) {
        val log = networkLogs.value.firstOrNull { it.id == requestId } ?: return
        val privateTab = isTabPrivate(log.tabId)
        viewModelScope.launch {
            _isProbingRequest.value = true
            val result = probeService.probeUrl(
                url = log.url,
                method = log.method,
                tabId = log.tabId,
                existingLogId = if (privateTab) null else log.id,
                skipPersist = privateTab
            )
            if (privateTab) {
                _privateNetworkLogs.update { list ->
                    list.map { item ->
                        if (item.id == requestId) {
                            item.copy(
                                statusCode = if (result.statusCode > 0) result.statusCode else item.statusCode,
                                statusText = result.statusText.ifBlank { item.statusText },
                                protocol = result.protocol.ifBlank { item.protocol },
                                tlsVersion = result.tlsVersion.ifBlank { item.tlsVersion },
                                cipherSuite = result.cipherSuite.ifBlank { item.cipherSuite },
                                durationMs = result.durationMs,
                                sizeBytes = if (result.sizeBytes > 0) result.sizeBytes else item.sizeBytes,
                                mimeType = result.mimeType.ifBlank { item.mimeType },
                                redirectCount = result.redirectCount,
                                responseHeaders = if (result.responseHeaders.isNotEmpty()) result.responseHeaders else item.responseHeaders,
                                responseBodyPreview = result.bodyPreview.ifBlank { item.responseBodyPreview },
                                captureSource = "OKHTTP_INTERCEPTOR",
                                isProbed = true,
                                probeError = result.errorMessage
                            )
                        } else item
                    }
                }
            }
            _isProbingRequest.value = false
        }
    }

    fun runConsoleCommand(command: String) {
        val trimmed = command.trim()
        if (trimmed.isEmpty()) return
        val tab = activeTab()
        appendConsoleLog(
            ConsoleLogEntry(
                tabId = tab.id,
                severity = ConsoleSeverity.COMMAND,
                message = trimmed
            )
        )
        if (tab.isHome) {
            appendConsoleLog(
                ConsoleLogEntry(
                    tabId = tab.id,
                    severity = ConsoleSeverity.WARN,
                    message = "افتح موقع ويب أولاً لتنفيذ أوامر JavaScript داخل الصفحة."
                )
            )
            return
        }
        _webCommands.tryEmit(WebViewCommand.EvaluateJs(tab.id, trimmed, echoToConsole = true))
    }

    fun clearConsoleLogs() {
        val tabId = _activeTabId.value
        _consoleLogs.update { list -> list.filterNot { it.tabId == tabId } }
    }

    fun runCssSelectorQuery(selector: String) {
        val tab = activeTab()
        if (tab.isHome || selector.isBlank()) return
        _webCommands.tryEmit(WebViewCommand.RunCssQuery(tab.id, selector.trim()))
    }

    fun inspectDomElement(selector: String) {
        val tab = activeTab()
        if (tab.isHome || selector.isBlank()) return
        _webCommands.tryEmit(WebViewCommand.InspectElement(tab.id, selector.trim()))
    }

    fun editDomLocally(selector: String, action: String, property: String, value: String) {
        val tab = activeTab()
        if (tab.isHome || selector.isBlank()) return
        _webCommands.tryEmit(
            WebViewCommand.EditDomLocally(
                tabId = tab.id,
                selector = selector.trim(),
                action = action,
                property = property.trim(),
                value = value
            )
        )
    }

    fun deleteStorageItem(storageType: String, key: String) {
        val tab = activeTab()
        if (tab.isHome) return
        _webCommands.tryEmit(WebViewCommand.DeleteStorageItem(tab.id, storageType, key))
        emitSnackbar("تم حذف المفتاح $key")
    }

    fun clearWebStorage(storageType: String) {
        val tab = activeTab()
        if (tab.isHome) return
        _webCommands.tryEmit(WebViewCommand.ClearWebStorage(tab.id, storageType))
        val label = when (storageType) {
            "cookies" -> "ملفات تعريف الارتباط"
            "session" -> "SessionStorage"
            else -> "LocalStorage"
        }
        emitSnackbar("تم مسح $label لهذه الجلسة")
    }

    // --- Downloads & Site Permissions ---

    fun recordDownload(
        downloadManagerId: Long,
        fileName: String,
        url: String,
        mimeType: String,
        sizeBytes: Long,
        status: String = "ENQUEUED"
    ) {
        viewModelScope.launch {
            repository.recordDownload(
                DownloadEntity(
                    downloadManagerId = downloadManagerId,
                    fileName = fileName.ifBlank { "download" },
                    url = url,
                    mimeType = mimeType,
                    sizeBytes = sizeBytes,
                    status = status
                )
            )
            emitSnackbar("بدأ تنزيل الملف: $fileName")
        }
    }

    fun deleteDownload(id: Long) {
        viewModelScope.launch { repository.deleteDownload(id) }
    }

    fun clearDownloads() {
        viewModelScope.launch {
            repository.clearDownloads()
            emitSnackbar("تم مسح سجل التنزيلات")
        }
    }

    fun upsertSitePermission(permission: SitePermissionEntity) {
        viewModelScope.launch {
            repository.upsertSitePermission(permission)
            val tab = activeTab()
            if (!tab.isHome && UrlUtils.extractHost(tab.url).equals(permission.host, ignoreCase = true)) {
                _webCommands.tryEmit(WebViewCommand.Reload(tab.id))
            }
            emitSnackbar("تم تحديث أذونات الموقع: ${permission.host}")
        }
    }

    fun deleteSitePermission(host: String) {
        viewModelScope.launch {
            repository.deleteSitePermission(host)
            emitSnackbar("تمت إعادة تعيين أذونات $host للوضع الافتراضي")
        }
    }

    fun isOriginMediaAllowed(originUrl: String): Boolean {
        val host = UrlUtils.extractHost(originUrl).lowercase(Locale.US)
        return sitePermissions.value.firstOrNull { it.host.equals(host, ignoreCase = true) }?.allowMedia == true
    }

    fun isOriginLocationAllowed(originUrl: String): Boolean {
        val host = UrlUtils.extractHost(originUrl).lowercase(Locale.US)
        return sitePermissions.value.firstOrNull { it.host.equals(host, ignoreCase = true) }?.allowLocation == true
    }

    fun permissionForHost(host: String): SitePermissionEntity? {
        return sitePermissions.value.firstOrNull { it.host.equals(host, ignoreCase = true) }
    }

    // --- WebView callbacks ---

    fun onPageStarted(tabId: String, url: String) {
        interceptedMixedByTab.remove(tabId)
        updateTab(tabId) {
            it.copy(
                url = url,
                isLoading = true,
                progress = 15,
                isSecure = url.startsWith("https://"),
                blockedCount = 0
            )
        }
    }

    fun onPageFinished(
        tabId: String,
        url: String,
        title: String?,
        canGoBack: Boolean,
        canGoForward: Boolean,
        certificate: SslCertificate?
    ) {
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val issuedTo = certificate?.issuedTo?.cName.orEmpty()
        val issuedBy = certificate?.issuedBy?.oName.orEmpty().ifBlank { certificate?.issuedBy?.cName.orEmpty() }
        val validUntil = certificate?.validNotAfterDate?.let { dateFmt.format(it) }.orEmpty()

        val resolvedTitle = title?.takeIf { it.isNotBlank() } ?: UrlUtils.extractHost(url)
        updateTab(tabId) {
            it.copy(
                url = url,
                title = resolvedTitle,
                isLoading = false,
                progress = 100,
                canGoBack = canGoBack,
                canGoForward = canGoForward,
                isSecure = url.startsWith("https://"),
                tlsIssuedTo = issuedTo,
                tlsIssuedBy = issuedBy,
                tlsValidUntil = validUntil
            )
        }

        val tab = _tabs.value.firstOrNull { it.id == tabId }
        if (tab != null && !tab.isPrivate) {
            viewModelScope.launch {
                repository.recordVisit(resolvedTitle, url)
            }
        }
    }

    fun onProgressChanged(tabId: String, progress: Int, title: String?) {
        updateTab(tabId) {
            it.copy(
                progress = progress,
                isLoading = progress in 1..99,
                title = title?.takeIf { t -> t.isNotBlank() } ?: it.title
            )
        }
    }

    fun shouldBlockUrl(url: String): String? {
        if (!settings.value.trackerShieldEnabled) return null
        val rules = compiledBlockedRules
        if (rules.isEmpty()) return null
        val host = UrlUtils.extractHost(url).lowercase(Locale.US)
        val lowerUrl = url.lowercase(Locale.US)
        for (i in rules.indices) {
            val (domain, extName) = rules[i]
            if (host == domain || host.endsWith(".$domain") || lowerUrl.contains(domain)) {
                return "$extName ($domain)"
            }
        }
        return null
    }

    fun recordInterceptedRequest(
        tabId: String,
        url: String,
        method: String,
        headers: Map<String, String>,
        isMainFrame: Boolean,
        blockedByRule: String?
    ) {
        if (!isMainFrame && url.startsWith("http://", ignoreCase = true)) {
            val tabUrl = _tabs.value.firstOrNull { it.id == tabId }?.url.orEmpty()
            if (tabUrl.startsWith("https://", ignoreCase = true)) {
                val set = interceptedMixedByTab.getOrPut(tabId) { LinkedHashSet() }
                if (set.size < 30) set.add(url)
            }
        }
        if (blockedByRule != null) {
            updateTab(tabId) { it.copy(blockedCount = it.blockedCount + 1) }
        }
        if (!_isNetworkRecording.value || !settings.value.autoRecordNetwork) return

        val entry = NetworkRequestLog(
            tabId = tabId,
            url = url,
            host = UrlUtils.extractHost(url),
            path = UrlUtils.extractPath(url),
            method = method.uppercase(Locale.US),
            resourceType = UrlUtils.classifyResourceType(url, headers["Accept"] ?: headers["accept"], isMainFrame),
            statusCode = if (blockedByRule != null) 0 else null,
            statusText = if (blockedByRule != null) "BLOCKED" else "Captured",
            isHttps = url.startsWith("https://"),
            isBlocked = blockedByRule != null,
            blockedByRule = blockedByRule.orEmpty(),
            requestHeaders = headers,
            captureSource = "WEBVIEW_INTERCEPT",
            isPersisted = !isTabPrivate(tabId)
        )
        storeNetworkLog(entry)
    }

    fun recordConsoleFromWebView(
        tabId: String,
        severity: ConsoleSeverity,
        message: String,
        source: String,
        line: Int,
        stackTrace: String = ""
    ) {
        appendConsoleLog(
            ConsoleLogEntry(
                tabId = tabId,
                severity = severity,
                message = message,
                source = source,
                lineNumber = line,
                stackTrace = stackTrace
            )
        )
    }

    fun handleTelemetryFromBridge(tabId: String, token: String, type: String, payloadJson: String) {
        if (token != bridgeSessionToken) return
        runCatching {
            val obj = JSONObject(payloadJson)
            when (type) {
                "xhr_fetch" -> {
                    if (!_isNetworkRecording.value || !settings.value.autoRecordNetwork) return
                    val url = obj.optString("url")
                    if (url.isBlank()) return
                    val reqHeaders = jsonObjectToMap(obj.optJSONObject("requestHeaders"))
                    val respHeaders = jsonObjectToMap(obj.optJSONObject("responseHeaders"))
                    val log = NetworkRequestLog(
                        tabId = tabId,
                        url = url,
                        host = UrlUtils.extractHost(url),
                        path = UrlUtils.extractPath(url),
                        method = obj.optString("method", "GET"),
                        resourceType = "XHR/Fetch",
                        statusCode = obj.optInt("status", 0),
                        statusText = obj.optString("statusText"),
                        mimeType = obj.optString("mimeType"),
                        durationMs = obj.optLong("durationMs", 0L),
                        sizeBytes = obj.optLong("sizeBytes", 0L),
                        isHttps = url.startsWith("https://"),
                        requestHeaders = reqHeaders,
                        responseHeaders = respHeaders,
                        requestBodyPreview = UrlUtils.redactSensitiveBodyText(obj.optString("requestBody")),
                        responseBodyPreview = obj.optString("responseBody"),
                        captureSource = "JS_FETCH_XHR",
                        isPersisted = !isTabPrivate(tabId)
                    )
                    storeNetworkLog(log)
                }

                "resource_timing" -> {
                    if (!_isNetworkRecording.value || !settings.value.autoRecordNetwork) return
                    val url = obj.optString("url")
                    val bytes = obj.optLong("sizeBytes", 0L)
                    if (url.isBlank() || bytes <= 0L) return
                    val initiator = obj.optString("initiatorType", "other").lowercase(Locale.ROOT)
                    val resourceType = when (initiator) {
                        "script" -> "Script"
                        "link", "css" -> "Style"
                        "img", "image" -> "Image"
                        "font" -> "Font"
                        "video", "audio" -> "Media"
                        else -> UrlUtils.classifyResourceType(url, null, false)
                    }
                    val log = NetworkRequestLog(
                        tabId = tabId,
                        url = url,
                        host = UrlUtils.extractHost(url),
                        path = UrlUtils.extractPath(url),
                        method = "GET",
                        resourceType = resourceType,
                        statusCode = 200,
                        statusText = "Loaded",
                        durationMs = obj.optLong("durationMs", 0L),
                        sizeBytes = bytes,
                        isHttps = url.startsWith("https://"),
                        captureSource = "RESOURCE_TIMING",
                        isPersisted = !isTabPrivate(tabId)
                    )
                    storeNetworkLog(log)
                }

                "console_stack" -> {
                    val severity = runCatching {
                        ConsoleSeverity.valueOf(obj.optString("severity", "ERROR"))
                    }.getOrDefault(ConsoleSeverity.ERROR)
                    appendConsoleLog(
                        ConsoleLogEntry(
                            tabId = tabId,
                            severity = severity,
                            message = obj.optString("message").ifBlank { "JavaScript Error" },
                            source = UrlUtils.extractHost(obj.optString("source")),
                            lineNumber = obj.optInt("lineNumber", 0),
                            stackTrace = obj.optString("stackTrace")
                        )
                    )
                }

                "perf" -> {
                    val stackArray = obj.optJSONArray("stack")
                    val stackList = buildList {
                        if (stackArray != null) {
                            for (i in 0 until stackArray.length()) {
                                add(stackArray.optString(i))
                            }
                        }
                    }
                    val resArr = obj.optJSONArray("resources")
                    val resourcesList = buildList {
                        if (resArr != null) {
                            for (i in 0 until resArr.length()) {
                                val r = resArr.optJSONObject(i) ?: continue
                                add(
                                    ResourceTimingItem(
                                        name = r.optString("name"),
                                        initiatorType = r.optString("initiatorType", "other"),
                                        durationMs = r.optLong("durationMs", 0L),
                                        transferSize = r.optLong("transferSize", 0L)
                                    )
                                )
                            }
                        }
                    }
                    val snap = PerformanceSnapshot(
                        dnsMs = obj.optLong("dnsMs"),
                        tcpMs = obj.optLong("tcpMs"),
                        ttfbMs = obj.optLong("ttfbMs"),
                        domReadyMs = obj.optLong("domReadyMs"),
                        loadMs = obj.optLong("loadMs"),
                        resourceCount = obj.optInt("resourceCount"),
                        domNodes = obj.optInt("domNodes"),
                        detectedStack = stackList,
                        resources = resourcesList,
                        capturedAt = System.currentTimeMillis()
                    )
                    _performanceByTab.update { it + (tabId to snap) }
                }

                "dom" -> {
                    val existing = _domByTab.value[tabId] ?: DomSummary()
                    val summary = existing.copy(
                        title = obj.optString("title"),
                        metaCount = obj.optInt("metaCount"),
                        linkCount = obj.optInt("linkCount"),
                        scriptCount = obj.optInt("scriptCount"),
                        imageCount = obj.optInt("imageCount"),
                        formCount = obj.optInt("formCount"),
                        htmlPreview = obj.optString("htmlPreview")
                    )
                    _domByTab.update { it + (tabId to summary) }
                }

                "css_query" -> {
                    val itemsArr = obj.optJSONArray("items")
                    val items = buildList {
                        if (itemsArr != null) {
                            for (i in 0 until itemsArr.length()) {
                                add(itemsArr.optString(i))
                            }
                        }
                    }
                    val existing = _domByTab.value[tabId] ?: DomSummary()
                    _domByTab.update {
                        it + (tabId to existing.copy(
                            lastSelector = "${obj.optString("selector")} (${obj.optInt("total")})",
                            queryResults = items
                        ))
                    }
                }

                "dom_inspect" -> {
                    val attrs = parsePairList(obj.optJSONArray("attributes"))
                    val styles = parsePairList(obj.optJSONArray("computedStyles"))
                    val inspection = DomElementInspection(
                        selector = obj.optString("selector"),
                        tagName = obj.optString("tagName"),
                        textPreview = obj.optString("textPreview"),
                        attributes = attrs,
                        computedStyles = styles,
                        statusMessage = obj.optString("statusMessage")
                    )
                    val existing = _domByTab.value[tabId] ?: DomSummary()
                    _domByTab.update { it + (tabId to existing.copy(inspectedElement = inspection)) }
                }

                "sources" -> {
                    val bundle = SourceBundleSnapshot(
                        url = obj.optString("url"),
                        html = obj.optString("html"),
                        css = obj.optString("css"),
                        javascript = obj.optString("javascript"),
                        json = obj.optString("json"),
                        capturedAt = System.currentTimeMillis()
                    )
                    _sourceByTab.update { it + (tabId to bundle) }
                }

                "security_scan" -> {
                    val mixedArr = obj.optJSONArray("mixedContentUrls")
                    val domMixed = buildList {
                        if (mixedArr != null) {
                            for (i in 0 until mixedArr.length()) {
                                val u = mixedArr.optString(i)
                                if (u.isNotBlank()) add(u)
                            }
                        }
                    }
                    val existing = _securityByTab.value[tabId]
                    val existingHeaders = existing?.headerChecks
                        ?.filter { it.present }
                        ?.associate { check ->
                            val cleanKey = check.headerName.substringBefore(" (")
                            cleanKey to check.value
                        }.orEmpty()
                    val merged = buildSecurityAudit(
                        tabId = tabId,
                        url = obj.optString("url"),
                        responseHeaders = existingHeaders,
                        domMixedUrls = domMixed,
                        insecureForms = obj.optInt("insecureFormCount", 0),
                        metaCsp = obj.optString("metaCsp")
                    )
                    _securityByTab.update { it + (tabId to merged) }
                }

                "storage" -> {
                    val ls = parsePairList(obj.optJSONArray("localStorage"))
                    val ss = parsePairList(obj.optJSONArray("sessionStorage"))
                    val existing = _storageByTab.value[tabId] ?: StorageSnapshot()
                    _storageByTab.update {
                        it + (tabId to existing.copy(
                            localStorage = ls,
                            sessionStorage = ss,
                            capturedAt = System.currentTimeMillis()
                        ))
                    }
                }
            }
        }
    }

    fun updateCookiesForTab(tabId: String, rawCookieHeader: String?) {
        val parsed = rawCookieHeader.orEmpty()
            .split(";")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { pair ->
                val idx = pair.indexOf('=')
                if (idx > 0) pair.substring(0, idx).trim() to pair.substring(idx + 1).trim()
                else pair to ""
            }
        val existing = _storageByTab.value[tabId] ?: StorageSnapshot()
        _storageByTab.update {
            it + (tabId to existing.copy(cookies = parsed, capturedAt = System.currentTimeMillis()))
        }
    }

    // --- Extensions & Library CRUD ---

    fun toggleExtension(id: String, enabled: Boolean) {
        viewModelScope.launch {
            repository.toggleExtension(id, enabled)
            val tab = activeTab()
            if (!tab.isHome) {
                _webCommands.tryEmit(WebViewCommand.ReapplyExtensions(tab.id))
            }
        }
    }

    fun createOrUpdateCustomExtension(
        existingId: String?,
        name: String,
        description: String,
        urlPattern: String,
        jsCode: String,
        cssCode: String,
        blockedDomainsCsv: String
    ) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        viewModelScope.launch {
            val entity = BrowserExtensionEntity(
                id = existingId ?: "ext_custom_${UUID.randomUUID().toString().take(8)}",
                name = cleanName,
                description = description.trim().ifBlank { "إضافة مخصصة (UserScript)" },
                version = "1.0.0",
                author = "مخصص",
                category = "إضافة مخصصة",
                iconKey = "extension",
                urlPattern = urlPattern.trim().ifBlank { "*" },
                jsCode = jsCode.trim(),
                cssCode = cssCode.trim(),
                blockedDomainsCsv = blockedDomainsCsv.trim(),
                isEnabled = true,
                isBuiltIn = false
            )
            repository.saveExtension(entity)
            emitSnackbar("تم حفظ وتفعيل الإضافة: $cleanName")
            val tab = activeTab()
            if (!tab.isHome) {
                _webCommands.tryEmit(WebViewCommand.ReapplyExtensions(tab.id))
            }
        }
    }

    fun deleteCustomExtension(id: String) {
        viewModelScope.launch {
            repository.deleteCustomExtension(id)
            emitSnackbar("تم حذف الإضافة المخصصة")
        }
    }

    fun toggleCurrentPageBookmark() {
        val tab = activeTab()
        if (tab.isHome) return
        viewModelScope.launch {
            val added = repository.toggleBookmark(tab.title, tab.url)
            emitSnackbar(if (added) "تمت الإضافة إلى المفضلة" else "تمت الإزالة من المفضلة")
        }
    }

    fun deleteBookmark(id: Long) {
        viewModelScope.launch { repository.deleteBookmark(id) }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch { repository.deleteHistoryItem(id) }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
            emitSnackbar("تم مسح سجل التصفح")
        }
    }

    // --- Settings ---

    fun setDarkTheme(enabled: Boolean) = viewModelScope.launch { repository.setDarkTheme(enabled) }
    fun setThemeMode(mode: String) = viewModelScope.launch { repository.setThemeMode(mode) }
    fun setLanguageCode(code: String) = viewModelScope.launch { repository.setLanguageCode(code) }
    fun setSearchEngine(engineCode: String) = viewModelScope.launch {
        repository.setSearchEngine(engineCode)
        val engine = SearchEngine.fromCode(engineCode)
        emitSnackbar("Search: ${engine.displayName}")
    }
    fun setDefaultDesktopMode(enabled: Boolean) {
        viewModelScope.launch { repository.setDefaultDesktopMode(enabled) }
        val tab = activeTab()
        if (tab.isDesktopMode != enabled) {
            applyDesktopModeToTab(tab, enabled)
        }
    }
    fun setAutoRecordNetwork(enabled: Boolean) = viewModelScope.launch { repository.setAutoRecordNetwork(enabled) }
    fun setJavaScriptEnabled(enabled: Boolean) = viewModelScope.launch {
        repository.setJavaScriptEnabled(enabled)
        val tab = activeTab()
        if (!tab.isHome) _webCommands.tryEmit(WebViewCommand.Reload(tab.id))
    }

    fun setWallpaper(wallpaperCode: String) = viewModelScope.launch {
        repository.setWallpaper(wallpaperCode)
        emitSnackbar("تم تغيير خلفية المتصفح")
    }

    fun setVpnDnsProfile(profileCode: String) = viewModelScope.launch {
        repository.setVpnDnsProfile(profileCode)
        emitSnackbar("تم تحديث مزود DNS للـ VPN")
    }

    fun setVpnProxyConfig(host: String, port: String) = viewModelScope.launch {
        repository.setVpnProxyConfig(host, port)
        emitSnackbar("تم حفظ إعدادات بروكسي HTTP للـ VPN")
    }

    fun setTrackerShieldEnabled(enabled: Boolean) = viewModelScope.launch {
        repository.setTrackerShieldEnabled(enabled)
        emitSnackbar(if (enabled) "تم تفعيل درع المتتبعات العام" else "تم إيقاف درع المتتبعات العام")
    }

    fun setUserAgentPreset(preset: String) = viewModelScope.launch {
        repository.setUserAgentPreset(preset)
        val tab = activeTab()
        if (!tab.isHome) _webCommands.tryEmit(WebViewCommand.Reload(tab.id))
    }

    fun clearAllBrowserData() {
        _webCommands.tryEmit(WebViewCommand.ClearAllWebData)
        viewModelScope.launch {
            repository.clearHistory()
            repository.clearAllNetworkLogs()
            _privateNetworkLogs.value = emptyList()
            emitSnackbar("تم مسح الكاش وملفات تعريف الارتباط وسجلات التصفح والشبكة")
        }
    }

    fun emitSnackbar(message: String) {
        _snackbarMessage.tryEmit(message)
    }

    private fun updateTab(tabId: String, transform: (BrowserTab) -> BrowserTab) {
        _tabs.update { list -> list.map { if (it.id == tabId) transform(it) else it } }
    }

    private fun storeNetworkLog(entry: NetworkRequestLog) {
        if (isTabPrivate(entry.tabId)) {
            prependPrivateNetworkLog(entry.copy(isPersisted = false))
            return
        }
        pendingNetworkLogs.offer(entry)
        if (isFlushScheduled.compareAndSet(false, true)) {
            networkFlushJob = viewModelScope.launch(Dispatchers.IO) {
                delay(220L)
                isFlushScheduled.set(false)
                flushPendingNetworkLogs()
            }
        }
    }

    private suspend fun flushPendingNetworkLogs() {
        val batch = ArrayList<NetworkRequestLog>(32)
        while (batch.size < 120) {
            val next = pendingNetworkLogs.poll() ?: break
            batch.add(next)
        }
        if (batch.isNotEmpty()) {
            runCatching { repository.saveNetworkLogsBatch(batch) }
        }
        if (pendingNetworkLogs.isNotEmpty() && isFlushScheduled.compareAndSet(false, true)) {
            networkFlushJob = viewModelScope.launch(Dispatchers.IO) {
                delay(180L)
                isFlushScheduled.set(false)
                flushPendingNetworkLogs()
            }
        }
    }

    private fun prependPrivateNetworkLog(entry: NetworkRequestLog) {
        _privateNetworkLogs.update { current ->
            val updated = ArrayList<NetworkRequestLog>(minOf(current.size + 1, 200))
            updated.add(entry)
            val limit = minOf(current.size, 199)
            for (i in 0 until limit) {
                updated.add(current[i])
            }
            updated
        }
    }

    private fun appendConsoleLog(entry: ConsoleLogEntry) {
        _consoleLogs.update { current ->
            val last = current.lastOrNull()
            val isDuplicate = last != null &&
                last.tabId == entry.tabId &&
                last.severity == entry.severity &&
                (entry.timestamp - last.timestamp) in 0L..220L &&
                (last.message == entry.message ||
                    (entry.message.contains("[object Object]") && last.message.startsWith("{")))
            if (isDuplicate && last != null) {
                // Keep whichever entry carries richer details (e.g., serialized JSON or stack trace)
                val merged = if (entry.stackTrace.length > last.stackTrace.length ||
                    (entry.lineNumber > 0 && last.lineNumber == 0)
                ) {
                    last.copy(
                        lineNumber = if (last.lineNumber > 0) last.lineNumber else entry.lineNumber,
                        stackTrace = if (entry.stackTrace.length > last.stackTrace.length) entry.stackTrace else last.stackTrace
                    )
                } else {
                    last
                }
                current.dropLast(1) + merged
            } else {
                val trimmed = if (current.size >= 400) current.takeLast(399) else current
                trimmed + entry
            }
        }
    }

    private fun jsonObjectToMap(obj: JSONObject?): Map<String, String> {
        if (obj == null) return emptyMap()
        val map = linkedMapOf<String, String>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            map[k] = obj.optString(k)
        }
        return map
    }

    private fun parsePairList(array: JSONArray?): List<Pair<String, String>> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val inner = array.optJSONArray(i)
                if (inner != null && inner.length() >= 2) {
                    add(inner.optString(0) to inner.optString(1))
                }
            }
        }
    }
}
