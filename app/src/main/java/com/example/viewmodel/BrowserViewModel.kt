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
import com.example.data.HistoryEntity
import com.example.data.VulpisDatabase
import com.example.engine.ActiveOverlay
import com.example.engine.ApiComposerDraft
import com.example.engine.BrowserTab
import com.example.engine.ConsoleLogEntry
import com.example.engine.ConsoleSeverity
import com.example.engine.DevToolsDockState
import com.example.engine.DevToolsTab
import com.example.engine.DomSummary
import com.example.engine.FindInPageState
import com.example.engine.HOME_URL
import com.example.engine.NetworkFilter
import com.example.engine.NetworkProbeResult
import com.example.engine.NetworkProbeService
import com.example.engine.NetworkRequestLog
import com.example.engine.NetworkTrafficInterceptor
import com.example.engine.PerformanceSnapshot
import com.example.engine.StorageSnapshot
import com.example.engine.UrlUtils
import com.example.engine.WebViewCommand
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.UUID

class BrowserViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = BrowserRepository(
        database = VulpisDatabase.getInstance(application),
        preferences = BrowserPreferences(application)
    )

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

    // In-memory store strictly for Private/Incognito tabs so private traffic never hits SQLite disk
    private val _privateNetworkLogs = MutableStateFlow<List<NetworkRequestLog>>(emptyList())

    // Unified live stream: Room persisted HTTP logs + in-memory private-tab logs
    val networkLogs: StateFlow<List<NetworkRequestLog>> = combine(
        repository.persistedNetworkLogs,
        _privateNetworkLogs
    ) { persisted, privateLogs ->
        (persisted + privateLogs).sortedByDescending { it.timestamp }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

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

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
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
        val safeUrl = UrlUtils.normalizeInputToSafeUrl(rawInput)
        val tab = activeTab()
        _activeOverlay.value = ActiveOverlay.NONE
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

        updateTab(tab.id) {
            it.copy(
                url = safeUrl,
                title = UrlUtils.extractHost(safeUrl),
                isLoading = true,
                progress = 10,
                isSecure = safeUrl.startsWith("https://"),
                blockedCount = 0
            )
        }
        _webCommands.tryEmit(WebViewCommand.LoadUrl(tab.id, safeUrl))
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
        _privateNetworkLogs.update { list -> list.filterNot { it.tabId == tabId } }
        _consoleLogs.update { list -> list.filterNot { it.tabId == tabId } }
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
        updateTab(tab.id) { it.copy(isDesktopMode = next) }
        if (!tab.isHome) {
            _webCommands.tryEmit(WebViewCommand.Reload(tab.id))
        }
        emitSnackbar(if (next) "تم تفعيل عرض سطح المكتب (Firefox Desktop)" else "تم العودة لعرض الهاتف")
    }

    fun adjustTextZoom(delta: Int) {
        val tab = activeTab()
        val nextZoom = (tab.textZoom + delta).coerceIn(75, 160)
        updateTab(tab.id) { it.copy(textZoom = nextZoom) }
        _webCommands.tryEmit(WebViewCommand.SetTextZoom(tab.id, nextZoom))
        emitSnackbar("حجم خط الصفحة: $nextZoom%")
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

    fun openApiComposer(fromRequest: NetworkRequestLog? = null) {
        _selectedRequestId.value = null
        _apiComposerResult.value = null
        val tab = activeTab()
        if (fromRequest != null) {
            val headersText = fromRequest.requestHeaders.entries
                .joinToString("\n") { (k, v) -> "$k: $v" }
                .ifBlank { "Accept: application/json" }
            _apiComposerDraft.value = ApiComposerDraft(
                url = fromRequest.url,
                method = fromRequest.method.ifBlank { "GET" },
                headersText = headersText,
                bodyText = fromRequest.requestBodyPreview
            )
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

    fun sendComposedApiRequest() {
        val draft = _apiComposerDraft.value
        val normalizedUrl = UrlUtils.normalizeInputToSafeUrl(draft.url)
        val tab = activeTab()
        val headersMap = UrlUtils.parseHeadersText(draft.headersText)
        viewModelScope.launch {
            _isExecutingApiRequest.value = true
            val result = probeService.executeCustomRequest(
                url = normalizedUrl,
                method = draft.method,
                customHeaders = headersMap,
                requestBody = draft.bodyText,
                tabId = tab.id,
                skipPersist = tab.isPrivate
            )
            _apiComposerResult.value = result
            if (tab.isPrivate) {
                val privateEntry = NetworkRequestLog(
                    tabId = tab.id,
                    url = normalizedUrl,
                    host = UrlUtils.extractHost(normalizedUrl),
                    path = UrlUtils.extractPath(normalizedUrl),
                    method = draft.method.uppercase(Locale.US),
                    resourceType = UrlUtils.classifyResourceType(normalizedUrl, result.mimeType, false),
                    statusCode = result.statusCode,
                    statusText = result.statusText,
                    mimeType = result.mimeType,
                    durationMs = result.durationMs,
                    sizeBytes = result.sizeBytes,
                    isHttps = normalizedUrl.startsWith("https://"),
                    requestHeaders = headersMap,
                    responseHeaders = result.responseHeaders,
                    requestBodyPreview = draft.bodyText.take(2048),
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
                else "تم الاستلام: ${result.statusCode} (${result.durationMs}ms) وحفظه في سجل الشبكة"
            )
        }
    }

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
            DevToolsTab.STORAGE -> _webCommands.tryEmit(WebViewCommand.RequestStorageSnapshot(tab.id))
            DevToolsTab.PERFORMANCE -> _webCommands.tryEmit(WebViewCommand.RequestPerformanceSnapshot(tab.id))
            else -> Unit
        }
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
        viewModelScope.launch {
            repository.clearAllNetworkLogs()
            emitSnackbar("تم مسح جميع سجلات الشبكة من قاعدة بيانات Room")
        }
    }

    fun clearNetworkLogs() {
        val tabId = _activeTabId.value
        val clearAll = _showAllStoredNetworkLogs.value
        _selectedRequestId.value = null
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

    // --- WebView callbacks ---

    fun onPageStarted(tabId: String, url: String) {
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
        val host = UrlUtils.extractHost(url).lowercase(Locale.US)
        val enabledExtensions = extensions.value.filter { it.isEnabled && it.blockedDomainsCsv.isNotBlank() }
        for (ext in enabledExtensions) {
            val rules = ext.blockedDomainsCsv.split(",", ";", "\n")
                .map { it.trim().lowercase(Locale.US) }
                .filter { it.isNotEmpty() }
            for (domain in rules) {
                if (host == domain || host.endsWith(".$domain") || url.lowercase(Locale.US).contains(domain)) {
                    return "${ext.name} ($domain)"
                }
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

    fun recordConsoleFromWebView(tabId: String, severity: ConsoleSeverity, message: String, source: String, line: Int) {
        appendConsoleLog(
            ConsoleLogEntry(
                tabId = tabId,
                severity = severity,
                message = message,
                source = source,
                lineNumber = line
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
                        requestBodyPreview = obj.optString("requestBody"),
                        responseBodyPreview = obj.optString("responseBody"),
                        captureSource = "JS_FETCH_XHR",
                        isPersisted = !isTabPrivate(tabId)
                    )
                    storeNetworkLog(log)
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
                    val snap = PerformanceSnapshot(
                        dnsMs = obj.optLong("dnsMs"),
                        tcpMs = obj.optLong("tcpMs"),
                        ttfbMs = obj.optLong("ttfbMs"),
                        domReadyMs = obj.optLong("domReadyMs"),
                        loadMs = obj.optLong("loadMs"),
                        resourceCount = obj.optInt("resourceCount"),
                        domNodes = obj.optInt("domNodes"),
                        detectedStack = stackList,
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
    fun setDefaultDesktopMode(enabled: Boolean) = viewModelScope.launch { repository.setDefaultDesktopMode(enabled) }
    fun setAutoRecordNetwork(enabled: Boolean) = viewModelScope.launch { repository.setAutoRecordNetwork(enabled) }
    fun setJavaScriptEnabled(enabled: Boolean) = viewModelScope.launch {
        repository.setJavaScriptEnabled(enabled)
        val tab = activeTab()
        if (!tab.isHome) _webCommands.tryEmit(WebViewCommand.Reload(tab.id))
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
        } else {
            viewModelScope.launch {
                runCatching { repository.saveNetworkLog(entry) }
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
            val trimmed = if (current.size >= 250) current.takeLast(249) else current
            trimmed + entry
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

    private fun parsePairList(array: org.json.JSONArray?): List<Pair<String, String>> {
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
