package com.example.engine

import java.util.UUID

const val HOME_URL = "vulpis://home"

enum class DevToolsDockState {
    CLOSED,
    HALF,
    EXPANDED
}

enum class DevToolsTab(val labelAr: String) {
    NETWORK("الشبكة"),
    CONSOLE("الطرفية"),
    ELEMENTS("العناصر"),
    STORAGE("التخزين والأمان"),
    PERFORMANCE("الأداء")
}

enum class NetworkFilter(val labelAr: String) {
    ALL("الكل"),
    XHR_FETCH("XHR/Fetch"),
    SCRIPT("JS"),
    STYLE("CSS"),
    IMAGE("صور"),
    BLOCKED("محظور"),
    ERRORS("أخطاء")
}

enum class ActiveOverlay {
    NONE,
    TABS,
    EXTENSIONS,
    LIBRARY,
    SETTINGS,
    NETWORK_LOGS_SCREEN,
    API_COMPOSER
}

enum class ConsoleSeverity {
    LOG,
    INFO,
    WARN,
    ERROR,
    COMMAND,
    RESULT
}

data class FindInPageState(
    val isOpen: Boolean = false,
    val query: String = "",
    val activeMatchOrdinal: Int = 0,
    val numberOfMatches: Int = 0
)

data class ApiComposerDraft(
    val url: String = "https://httpbin.org/get",
    val method: String = "GET",
    val headersText: String = "Accept: application/json\nUser-Agent: Vulpis-Dev/1.0",
    val bodyText: String = ""
)

data class BrowserTab(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "صفحة البداية",
    val url: String = HOME_URL,
    val isLoading: Boolean = false,
    val progress: Int = 0,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val isDesktopMode: Boolean = false,
    val isPrivate: Boolean = false,
    val isSecure: Boolean = true,
    val textZoom: Int = 100,
    val tlsIssuedTo: String = "",
    val tlsIssuedBy: String = "",
    val tlsValidUntil: String = "",
    val blockedCount: Int = 0
) {
    val isHome: Boolean get() = url == HOME_URL
}

data class NetworkRequestLog(
    val id: String = UUID.randomUUID().toString(),
    val tabId: String,
    val url: String,
    val host: String,
    val path: String,
    val method: String = "GET",
    val resourceType: String = "Other",
    val statusCode: Int? = null,
    val statusText: String = "",
    val mimeType: String = "",
    val durationMs: Long? = null,
    val sizeBytes: Long? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val isHttps: Boolean = url.startsWith("https://"),
    val isBlocked: Boolean = false,
    val blockedByRule: String = "",
    val requestHeaders: Map<String, String> = emptyMap(),
    val responseHeaders: Map<String, String> = emptyMap(),
    val requestBodyPreview: String = "",
    val responseBodyPreview: String = "",
    val protocol: String = "",
    val tlsVersion: String = "",
    val cipherSuite: String = "",
    val redirectCount: Int = 0,
    val captureSource: String = "WEBVIEW",
    val isPersisted: Boolean = false,
    val isProbed: Boolean = false,
    val probeError: String? = null
)

data class ConsoleLogEntry(
    val id: String = UUID.randomUUID().toString(),
    val tabId: String,
    val severity: ConsoleSeverity,
    val message: String,
    val source: String = "",
    val lineNumber: Int = 0,
    val timestamp: Long = System.currentTimeMillis()
)

data class PerformanceSnapshot(
    val dnsMs: Long = 0,
    val tcpMs: Long = 0,
    val ttfbMs: Long = 0,
    val domReadyMs: Long = 0,
    val loadMs: Long = 0,
    val resourceCount: Int = 0,
    val domNodes: Int = 0,
    val detectedStack: List<String> = emptyList(),
    val capturedAt: Long = 0L
)

data class StorageSnapshot(
    val cookies: List<Pair<String, String>> = emptyList(),
    val localStorage: List<Pair<String, String>> = emptyList(),
    val sessionStorage: List<Pair<String, String>> = emptyList(),
    val capturedAt: Long = 0L
)

data class DomSummary(
    val title: String = "",
    val metaCount: Int = 0,
    val linkCount: Int = 0,
    val scriptCount: Int = 0,
    val imageCount: Int = 0,
    val formCount: Int = 0,
    val htmlPreview: String = "",
    val lastSelector: String = "",
    val queryResults: List<String> = emptyList()
)

sealed interface WebViewCommand {
    data class LoadUrl(val tabId: String, val url: String) : WebViewCommand
    data class GoBack(val tabId: String) : WebViewCommand
    data class GoForward(val tabId: String) : WebViewCommand
    data class Reload(val tabId: String) : WebViewCommand
    data class Stop(val tabId: String) : WebViewCommand
    data class EvaluateJs(val tabId: String, val script: String, val echoToConsole: Boolean = true) : WebViewCommand
    data class RequestDomSnapshot(val tabId: String) : WebViewCommand
    data class RunCssQuery(val tabId: String, val selector: String) : WebViewCommand
    data class RequestStorageSnapshot(val tabId: String) : WebViewCommand
    data class RequestPerformanceSnapshot(val tabId: String) : WebViewCommand
    data class ReapplyExtensions(val tabId: String) : WebViewCommand
    data class FindInPage(val tabId: String, val query: String) : WebViewCommand
    data class FindNext(val tabId: String, val forward: Boolean) : WebViewCommand
    data class ClearFind(val tabId: String) : WebViewCommand
    data class SetTextZoom(val tabId: String, val textZoom: Int) : WebViewCommand
    data class DestroyTab(val tabId: String) : WebViewCommand
    data object ClearAllWebData : WebViewCommand
}
