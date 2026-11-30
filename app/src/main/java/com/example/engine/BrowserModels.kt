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
    ELEMENTS("DOM"),
    SOURCE("المصدر"),
    STORAGE("التخزين"),
    PERFORMANCE("الأداء"),
    SECURITY("الأمان")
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
    API_COMPOSER,
    BROWSER_MANAGER,
    VPN,
    WALLPAPER_PICKER
}

enum class BrowserWallpaper(val code: String) {
    AURORA("AURORA"),
    LIQUID_VIOLET("LIQUID_VIOLET"),
    EMBER_DUNES("EMBER_DUNES"),
    OBSIDIAN("OBSIDIAN");

    companion object {
        fun fromCode(code: String?): BrowserWallpaper =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: AURORA
    }
}

enum class ConsoleSeverity {
    LOG,
    INFO,
    WARN,
    ERROR,
    COMMAND,
    RESULT
}

enum class ApiAuthType(val labelAr: String) {
    NONE("بدون مصادقة"),
    BEARER("Bearer Token"),
    API_KEY("API Key")
}

enum class SourceKind(val label: String) {
    HTML("HTML"),
    CSS("CSS"),
    JS("JS"),
    JSON("JSON")
}

enum class ViewportPreset(val tagSuffix: String, val shortLabel: String, val widthPx: Int) {
    AUTO("auto", "Auto", 0),
    MOBILE("mobile", "375px", 375),
    TABLET("tablet", "768px", 768),
    DESKTOP("desktop", "1280px", 1280)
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
    val queryParamsText: String = "",
    val headersText: String = "Accept: application/json\nUser-Agent: Vulpis-Dev/1.0",
    val bodyText: String = "",
    val authType: ApiAuthType = ApiAuthType.NONE,
    val bearerToken: String = "",
    val apiKeyHeader: String = "X-API-Key",
    val apiKeyValue: String = ""
)

data class SessionStats(
    val openTabsCount: Int = 1,
    val privateTabsCount: Int = 0,
    val totalRequestsCaptured: Int = 0,
    val totalTrackersBlocked: Int = 0,
    val historyCount: Int = 0,
    val downloadsCount: Int = 0,
    val activeExtensionsCount: Int = 0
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
    val blockedCount: Int = 0,
    val viewportPreset: ViewportPreset = ViewportPreset.AUTO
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
    val stackTrace: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

data class ResourceTimingItem(
    val name: String,
    val initiatorType: String,
    val durationMs: Long,
    val transferSize: Long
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
    val resources: List<ResourceTimingItem> = emptyList(),
    val capturedAt: Long = 0L
)

data class StorageSnapshot(
    val cookies: List<Pair<String, String>> = emptyList(),
    val localStorage: List<Pair<String, String>> = emptyList(),
    val sessionStorage: List<Pair<String, String>> = emptyList(),
    val capturedAt: Long = 0L
)

data class DomElementInspection(
    val selector: String = "",
    val tagName: String = "",
    val textPreview: String = "",
    val attributes: List<Pair<String, String>> = emptyList(),
    val computedStyles: List<Pair<String, String>> = emptyList(),
    val statusMessage: String = ""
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
    val queryResults: List<String> = emptyList(),
    val inspectedElement: DomElementInspection? = null
)

data class SourceBundleSnapshot(
    val url: String = "",
    val html: String = "",
    val css: String = "",
    val javascript: String = "",
    val json: String = "",
    val capturedAt: Long = 0L
)

data class SecurityHeaderCheck(
    val headerName: String,
    val present: Boolean,
    val value: String = "",
    val noteAr: String = ""
)

data class SecurityAuditSnapshot(
    val url: String = "",
    val isHttps: Boolean = false,
    val score: Int = 0,
    val headerChecks: List<SecurityHeaderCheck> = emptyList(),
    val mixedContentUrls: List<String> = emptyList(),
    val insecureFormCount: Int = 0,
    val metaCsp: String = "",
    val warnings: List<String> = emptyList(),
    val capturedAt: Long = 0L
)

sealed interface WebViewCommand {
    data class LoadUrl(val tabId: String, val url: String) : WebViewCommand
    data class GoBack(val tabId: String) : WebViewCommand
    data class GoForward(val tabId: String) : WebViewCommand
    data class Reload(val tabId: String) : WebViewCommand
    data class ApplyDesktopMode(val tabId: String, val isDesktopMode: Boolean, val targetUrl: String) : WebViewCommand
    data class Stop(val tabId: String) : WebViewCommand
    data class EvaluateJs(val tabId: String, val script: String, val echoToConsole: Boolean = true) : WebViewCommand
    data class RequestDomSnapshot(val tabId: String) : WebViewCommand
    data class RunCssQuery(val tabId: String, val selector: String) : WebViewCommand
    data class InspectElement(val tabId: String, val selector: String) : WebViewCommand
    data class EditDomLocally(
        val tabId: String,
        val selector: String,
        val action: String,
        val property: String,
        val value: String
    ) : WebViewCommand
    data class RequestSourceBundle(val tabId: String) : WebViewCommand
    data class RequestStorageSnapshot(val tabId: String) : WebViewCommand
    data class DeleteStorageItem(val tabId: String, val storageType: String, val key: String) : WebViewCommand
    data class ClearWebStorage(val tabId: String, val storageType: String) : WebViewCommand
    data class RequestPerformanceSnapshot(val tabId: String) : WebViewCommand
    data class RequestSecurityScan(val tabId: String) : WebViewCommand
    data class ReapplyExtensions(val tabId: String) : WebViewCommand
    data class FindInPage(val tabId: String, val query: String) : WebViewCommand
    data class FindNext(val tabId: String, val forward: Boolean) : WebViewCommand
    data class ClearFind(val tabId: String) : WebViewCommand
    data class SetTextZoom(val tabId: String, val textZoom: Int) : WebViewCommand
    data class ApplyViewportPreset(val tabId: String, val widthPx: Int) : WebViewCommand
    data class CaptureScreenshot(val tabId: String) : WebViewCommand
    data class SavePageAsPdf(val tabId: String) : WebViewCommand
    data class DestroyTab(val tabId: String) : WebViewCommand
    data object ClearAllWebData : WebViewCommand
}
