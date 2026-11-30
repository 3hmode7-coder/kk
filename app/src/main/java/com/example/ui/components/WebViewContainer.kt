package com.example.ui.components

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.CookieManager
import android.webkit.GeolocationPermissions
import android.webkit.JavascriptInterface
import android.webkit.PermissionRequest
import android.webkit.URLUtil
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.BrowserExtensionEntity
import com.example.data.BrowserSettings
import com.example.engine.BrowserTab
import com.example.engine.ConsoleSeverity
import com.example.engine.ExtensionScripts
import com.example.engine.HOME_URL
import com.example.engine.PageCaptureHelper
import com.example.engine.UrlUtils
import com.example.engine.ViewportPreset
import com.example.engine.WebViewCommand
import com.example.viewmodel.BrowserViewModel
import kotlinx.coroutines.launch
import java.io.ByteArrayInputStream

private val ALLOWED_TELEMETRY_TYPES = setOf(
    "xhr_fetch",
    "resource_timing",
    "console_stack",
    "perf",
    "dom",
    "css_query",
    "dom_inspect",
    "sources",
    "security_scan",
    "storage"
)

private class VulpisJsBridge(
    private val tabId: String,
    private val onTelemetry: (tabId: String, token: String, type: String, payloadJson: String) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun onTelemetry(token: String, type: String, payloadJson: String) {
        if (type !in ALLOWED_TELEMETRY_TYPES) return
        if (payloadJson.length > 131_072) return
        mainHandler.post {
            onTelemetry(tabId, token, type, payloadJson)
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebViewContainer(
    activeTab: BrowserTab,
    settings: BrowserSettings,
    extensions: List<BrowserExtensionEntity>,
    viewModel: BrowserViewModel,
    modifier: Modifier = Modifier
) {
    val webViewsByTab = remember { mutableMapOf<String, WebView>() }
    val desktopModeByTab = remember { mutableMapOf<String, Boolean>() }
    val latestExtensions = remember { mutableListOf<BrowserExtensionEntity>() }
    latestExtensions.clear()
    latestExtensions.addAll(extensions)

    val latestSettings = remember { arrayOf(settings) }
    latestSettings[0] = settings

    val coroutineScope = rememberCoroutineScope()

    fun isTabDesktopLive(tabId: String): Boolean =
        viewModel.tabs.value.firstOrNull { it.id == tabId }?.isDesktopMode == true

    fun liveViewportPreset(tabId: String): ViewportPreset =
        viewModel.tabs.value.firstOrNull { it.id == tabId }?.viewportPreset ?: ViewportPreset.AUTO

    fun measureViewportWidthDp(webView: WebView): Int {
        val dm = webView.resources.displayMetrics
        val widthPx = if (webView.width > 0) webView.width else dm.widthPixels
        val density = dm.density.takeIf { it > 0f } ?: 1f
        return (widthPx / density).toInt().coerceAtLeast(320)
    }

    fun configureWebViewSettings(webView: WebView, tab: BrowserTab, currentSettings: BrowserSettings) {
        val host = UrlUtils.extractHost(tab.url)
        val siteRule = viewModel.permissionForHost(host)
        val allowJs = siteRule?.allowJavaScript ?: currentSettings.javaScriptEnabled
        val allowCookies = (siteRule?.allowCookies ?: true) && !tab.isPrivate
        val previousDesktopMode = desktopModeByTab[tab.id]
        val resolvedUa = UrlUtils.resolveUserAgent(
            preset = currentSettings.userAgentPreset,
            isDesktopMode = tab.isDesktopMode
        )

        webView.settings.apply {
            javaScriptEnabled = allowJs
            domStorageEnabled = true
            databaseEnabled = true
            useWideViewPort = true
            loadWithOverviewMode = true
            layoutAlgorithm = WebSettings.LayoutAlgorithm.TEXT_AUTOSIZING
            builtInZoomControls = true
            displayZoomControls = false
            setSupportZoom(true)
            // Strict TLS & CORS isolation: never weaken file/CORS policies or bypass SSL errors
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            allowFileAccess = false
            allowContentAccess = false
            @Suppress("DEPRECATION")
            allowFileAccessFromFileURLs = false
            @Suppress("DEPRECATION")
            allowUniversalAccessFromFileURLs = false
            if (userAgentString != resolvedUa) {
                userAgentString = resolvedUa
            }
            textZoom = tab.textZoom
            cacheMode = if (tab.isPrivate) WebSettings.LOAD_NO_CACHE else WebSettings.LOAD_DEFAULT
        }
        if (previousDesktopMode == null || previousDesktopMode != tab.isDesktopMode) {
            webView.setInitialScale(0)
        }
        desktopModeByTab[tab.id] = tab.isDesktopMode
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, allowCookies)
    }

    fun getOrCreateWebView(container: FrameLayout, tab: BrowserTab): WebView {
        val existing = webViewsByTab[tab.id]
        if (existing != null) {
            configureWebViewSettings(existing, tab, latestSettings[0])
            return existing
        }

        val webView = WebView(container.context).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            addJavascriptInterface(
                VulpisJsBridge(tab.id) { tId, token, type, payload ->
                    viewModel.handleTelemetryFromBridge(tId, token, type, payload)
                },
                "VulpisDevBridge"
            )
            setDownloadListener { downloadUrl, userAgent, contentDisposition, mimetype, contentLength ->
                if (!UrlUtils.isAllowedNavigationUrl(downloadUrl)) return@setDownloadListener
                val guessedName = URLUtil.guessFileName(downloadUrl, contentDisposition, mimetype)
                    .ifBlank { "vulpis_download" }
                val dmId = runCatching {
                    val dm = container.context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
                    val req = DownloadManager.Request(Uri.parse(downloadUrl)).apply {
                        setTitle(guessedName)
                        setDescription("تنزيل عبر Vulpis Dev")
                        setMimeType(mimetype)
                        addRequestHeader("User-Agent", userAgent)
                        val cookie = CookieManager.getInstance().getCookie(downloadUrl)
                        if (!cookie.isNullOrBlank()) addRequestHeader("Cookie", cookie)
                        setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                        setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, guessedName)
                    }
                    dm?.enqueue(req) ?: -1L
                }.getOrDefault(-1L)

                viewModel.recordDownload(
                    downloadManagerId = dmId,
                    fileName = guessedName,
                    url = downloadUrl,
                    mimeType = mimetype.orEmpty(),
                    sizeBytes = contentLength,
                    status = if (dmId > 0L) "ENQUEUED" else "RECORDED"
                )
            }
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    val targetUrl = request?.url?.toString() ?: return true
                    return !UrlUtils.isAllowedNavigationUrl(targetUrl)
                }

                override fun shouldInterceptRequest(
                    view: WebView?,
                    request: WebResourceRequest?
                ): WebResourceResponse? {
                    val req = request ?: return null
                    val url = req.url?.toString().orEmpty()
                    if (!url.startsWith("http://") && !url.startsWith("https://")) {
                        return null
                    }
                    val method = req.method ?: "GET"
                    val headers = req.requestHeaders ?: emptyMap()
                    val blockedBy = if (!req.isForMainFrame) viewModel.shouldBlockUrl(url) else null

                    viewModel.recordInterceptedRequest(
                        tabId = tab.id,
                        url = url,
                        method = method,
                        headers = headers,
                        isMainFrame = req.isForMainFrame,
                        blockedByRule = blockedBy
                    )

                    return if (blockedBy != null) {
                        WebResourceResponse(
                            "text/plain",
                            "utf-8",
                            204,
                            "Blocked by Vulpis Shield",
                            mapOf("X-Vulpis-Blocked" to blockedBy),
                            ByteArrayInputStream(ByteArray(0))
                        )
                    } else {
                        null
                    }
                }

                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    if (!url.isNullOrBlank()) {
                        viewModel.onPageStarted(tab.id, url)
                        if (view != null && latestSettings[0].javaScriptEnabled) {
                            val vwDp = measureViewportWidthDp(view)
                            val vpPreset = liveViewportPreset(tab.id)
                            when {
                                isTabDesktopLive(tab.id) -> view.evaluateJavascript(
                                    ExtensionScripts.buildDesktopViewportScript(vwDp),
                                    null
                                )
                                vpPreset != ViewportPreset.AUTO -> view.evaluateJavascript(
                                    ExtensionScripts.buildViewportPresetScript(vpPreset.widthPx, vwDp),
                                    null
                                )
                                else -> view.evaluateJavascript(
                                    ExtensionScripts.buildAutoFitScreenScript(vwDp),
                                    null
                                )
                            }
                            view.evaluateJavascript(
                                ExtensionScripts.buildTelemetryBootstrapScript(viewModel.bridgeSessionToken),
                                null
                            )
                        }
                    }
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    if (view == null || url.isNullOrBlank()) return
                    viewModel.onPageFinished(
                        tabId = tab.id,
                        url = url,
                        title = view.title,
                        canGoBack = view.canGoBack(),
                        canGoForward = view.canGoForward(),
                        certificate = view.certificate
                    )
                    if (latestSettings[0].javaScriptEnabled) {
                        val vwDp = measureViewportWidthDp(view)
                        val vpPreset = liveViewportPreset(tab.id)
                        when {
                            vpPreset != ViewportPreset.AUTO -> view.evaluateJavascript(
                                ExtensionScripts.buildViewportPresetScript(vpPreset.widthPx, vwDp),
                                null
                            )
                            isTabDesktopLive(tab.id) -> view.evaluateJavascript(
                                ExtensionScripts.buildDesktopViewportScript(vwDp),
                                null
                            )
                            else -> view.evaluateJavascript(
                                ExtensionScripts.buildAutoFitScreenScript(vwDp),
                                null
                            )
                        }
                        view.evaluateJavascript(
                            ExtensionScripts.buildTelemetryBootstrapScript(viewModel.bridgeSessionToken),
                            null
                        )
                        view.evaluateJavascript(
                            ExtensionScripts.buildExtensionInjectionScript(latestExtensions.toList(), url),
                            null
                        )
                    }
                    val cookies = runCatching { CookieManager.getInstance().getCookie(url) }.getOrNull()
                    viewModel.updateCookiesForTab(tab.id, cookies)
                }
            }
            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    viewModel.onProgressChanged(tab.id, newProgress, view?.title)
                }

                override fun onPermissionRequest(request: PermissionRequest?) {
                    if (request == null) return
                    val origin = request.origin?.toString().orEmpty()
                    if (viewModel.isOriginMediaAllowed(origin)) {
                        request.grant(request.resources)
                    } else {
                        request.deny()
                        viewModel.emitSnackbar("تم رفض إذن الوسائط للموقع (${UrlUtils.extractHost(origin)}) — يمكنك تفعيله من مدير أذونات المواقع")
                    }
                }

                override fun onGeolocationPermissionsShowPrompt(
                    origin: String?,
                    callback: GeolocationPermissions.Callback?
                ) {
                    val allowed = !origin.isNullOrBlank() && viewModel.isOriginLocationAllowed(origin)
                    callback?.invoke(origin, allowed, false)
                    if (!allowed && !origin.isNullOrBlank()) {
                        viewModel.emitSnackbar("تم رفض الموقع الجغرافي للموقع (${UrlUtils.extractHost(origin)})")
                    }
                }

                override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                    if (consoleMessage != null) {
                        val sev = when (consoleMessage.messageLevel()) {
                            ConsoleMessage.MessageLevel.ERROR -> ConsoleSeverity.ERROR
                            ConsoleMessage.MessageLevel.WARNING -> ConsoleSeverity.WARN
                            ConsoleMessage.MessageLevel.TIP -> ConsoleSeverity.INFO
                            else -> ConsoleSeverity.LOG
                        }
                        viewModel.recordConsoleFromWebView(
                            tabId = tab.id,
                            severity = sev,
                            message = consoleMessage.message().orEmpty(),
                            source = UrlUtils.extractHost(consoleMessage.sourceId().orEmpty()),
                            line = consoleMessage.lineNumber()
                        )
                    }
                    return true
                }
            }
            setFindListener { activeMatchOrdinal, numberOfMatches, _ ->
                viewModel.onFindMatchesUpdated(activeMatchOrdinal, numberOfMatches)
            }
        }

        configureWebViewSettings(webView, tab, latestSettings[0])
        webViewsByTab[tab.id] = webView
        container.addView(webView)
        if (!tab.isHome && UrlUtils.isAllowedNavigationUrl(tab.url)) {
            if (tab.isDesktopMode) {
                webView.loadUrl(tab.url, UrlUtils.desktopModeHeaders(isDesktopMode = true))
            } else {
                webView.loadUrl(tab.url)
            }
        }
        return webView
    }

    LaunchedEffect(viewModel) {
        viewModel.webCommands.collect { command ->
            when (command) {
                is WebViewCommand.LoadUrl -> {
                    val wv = webViewsByTab[command.tabId]
                    if (wv != null && UrlUtils.isAllowedNavigationUrl(command.url)) {
                        val tabObj = viewModel.tabs.value.firstOrNull { it.id == command.tabId }
                        if (tabObj != null) configureWebViewSettings(wv, tabObj, latestSettings[0])
                        wv.setInitialScale(0)
                        if (tabObj?.isDesktopMode == true) {
                            wv.loadUrl(command.url, UrlUtils.desktopModeHeaders(isDesktopMode = true))
                        } else {
                            wv.loadUrl(command.url)
                        }
                    }
                }

                is WebViewCommand.GoBack -> {
                    webViewsByTab[command.tabId]?.let { if (it.canGoBack()) it.goBack() }
                }

                is WebViewCommand.GoForward -> {
                    webViewsByTab[command.tabId]?.let { if (it.canGoForward()) it.goForward() }
                }

                is WebViewCommand.Reload -> {
                    val wv = webViewsByTab[command.tabId]
                    if (wv != null) {
                        val tabObj = viewModel.tabs.value.firstOrNull { it.id == command.tabId }
                        if (tabObj != null) configureWebViewSettings(wv, tabObj, latestSettings[0])
                        val currentUrl = wv.url
                        if (tabObj?.isDesktopMode == true && !currentUrl.isNullOrBlank() && UrlUtils.isAllowedNavigationUrl(currentUrl)) {
                            wv.loadUrl(currentUrl, UrlUtils.desktopModeHeaders(isDesktopMode = true, forceRefresh = true))
                        } else {
                            wv.reload()
                        }
                    }
                }

                is WebViewCommand.ApplyDesktopMode -> {
                    val wv = webViewsByTab[command.tabId]
                    if (wv != null) {
                        val tabObj = viewModel.tabs.value.firstOrNull { it.id == command.tabId }
                        val effectiveTab = (tabObj ?: BrowserTab(id = command.tabId, url = command.targetUrl))
                            .copy(isDesktopMode = command.isDesktopMode, url = command.targetUrl)
                        configureWebViewSettings(wv, effectiveTab, latestSettings[0])
                        wv.stopLoading()
                        wv.setInitialScale(0)
                        wv.clearCache(false)
                        val reloadUrl = command.targetUrl.ifBlank { wv.url.orEmpty() }
                        if (UrlUtils.isAllowedNavigationUrl(reloadUrl)) {
                            wv.loadUrl(
                                reloadUrl,
                                UrlUtils.desktopModeHeaders(
                                    isDesktopMode = command.isDesktopMode,
                                    forceRefresh = true
                                )
                            )
                        } else {
                            wv.reload()
                        }
                    }
                }

                is WebViewCommand.Stop -> {
                    webViewsByTab[command.tabId]?.stopLoading()
                }

                is WebViewCommand.EvaluateJs -> {
                    val wv = webViewsByTab[command.tabId]
                    wv?.evaluateJavascript(command.script) { result ->
                        if (command.echoToConsole) {
                            viewModel.recordConsoleFromWebView(
                                tabId = command.tabId,
                                severity = ConsoleSeverity.RESULT,
                                message = result ?: "undefined",
                                source = "REPL",
                                line = 0
                            )
                        }
                    }
                }

                is WebViewCommand.RequestDomSnapshot -> {
                    webViewsByTab[command.tabId]?.evaluateJavascript(
                        "if (window.__vulpisCollectDom) window.__vulpisCollectDom();",
                        null
                    )
                }

                is WebViewCommand.RunCssQuery -> {
                    webViewsByTab[command.tabId]?.evaluateJavascript(
                        ExtensionScripts.buildCssSelectorQueryScript(
                            bridgeToken = viewModel.bridgeSessionToken,
                            selector = command.selector
                        ),
                        null
                    )
                }

                is WebViewCommand.InspectElement -> {
                    webViewsByTab[command.tabId]?.evaluateJavascript(
                        ExtensionScripts.buildInspectElementScript(
                            bridgeToken = viewModel.bridgeSessionToken,
                            selector = command.selector
                        ),
                        null
                    )
                }

                is WebViewCommand.EditDomLocally -> {
                    webViewsByTab[command.tabId]?.evaluateJavascript(
                        ExtensionScripts.buildEditDomScript(
                            bridgeToken = viewModel.bridgeSessionToken,
                            selector = command.selector,
                            action = command.action,
                            property = command.property,
                            value = command.value
                        ),
                        null
                    )
                }

                is WebViewCommand.RequestSourceBundle -> {
                    webViewsByTab[command.tabId]?.evaluateJavascript(
                        "if (window.__vulpisCollectSources) window.__vulpisCollectSources();",
                        null
                    )
                }

                is WebViewCommand.RequestSecurityScan -> {
                    webViewsByTab[command.tabId]?.evaluateJavascript(
                        "if (window.__vulpisScanSecurity) window.__vulpisScanSecurity();",
                        null
                    )
                }

                is WebViewCommand.RequestStorageSnapshot -> {
                    val wv = webViewsByTab[command.tabId]
                    if (wv != null) {
                        val currentUrl = wv.url.orEmpty()
                        if (currentUrl.isNotBlank()) {
                            val cookies = runCatching { CookieManager.getInstance().getCookie(currentUrl) }.getOrNull()
                            viewModel.updateCookiesForTab(command.tabId, cookies)
                        }
                        wv.evaluateJavascript(
                            "if (window.__vulpisCollectStorage) window.__vulpisCollectStorage();",
                            null
                        )
                    }
                }

                is WebViewCommand.DeleteStorageItem -> {
                    val wv = webViewsByTab[command.tabId]
                    if (wv != null) {
                        if (command.storageType == "cookies") {
                            val currentUrl = wv.url.orEmpty()
                            if (currentUrl.isNotBlank()) {
                                CookieManager.getInstance().setCookie(
                                    currentUrl,
                                    "${command.key}=; Max-Age=0; path=/"
                                )
                                CookieManager.getInstance().flush()
                                val cookies = runCatching { CookieManager.getInstance().getCookie(currentUrl) }.getOrNull()
                                viewModel.updateCookiesForTab(command.tabId, cookies)
                            }
                        } else {
                            wv.evaluateJavascript(
                                ExtensionScripts.buildDeleteStorageScript(command.storageType, command.key),
                                null
                            )
                        }
                    }
                }

                is WebViewCommand.ClearWebStorage -> {
                    val wv = webViewsByTab[command.tabId]
                    if (wv != null) {
                        if (command.storageType == "cookies") {
                            CookieManager.getInstance().removeAllCookies {
                                CookieManager.getInstance().flush()
                                viewModel.updateCookiesForTab(command.tabId, "")
                            }
                        } else {
                            wv.evaluateJavascript(
                                ExtensionScripts.buildClearStorageScript(command.storageType),
                                null
                            )
                        }
                    }
                }

                is WebViewCommand.RequestPerformanceSnapshot -> {
                    webViewsByTab[command.tabId]?.evaluateJavascript(
                        "if (window.__vulpisCollectPerf) window.__vulpisCollectPerf();",
                        null
                    )
                }

                is WebViewCommand.ReapplyExtensions -> {
                    val wv = webViewsByTab[command.tabId]
                    val currentUrl = wv?.url
                    if (wv != null && !currentUrl.isNullOrBlank() && currentUrl != HOME_URL) {
                        wv.evaluateJavascript(
                            ExtensionScripts.buildExtensionInjectionScript(latestExtensions.toList(), currentUrl),
                            null
                        )
                    }
                }

                is WebViewCommand.FindInPage -> {
                    webViewsByTab[command.tabId]?.findAllAsync(command.query)
                }

                is WebViewCommand.FindNext -> {
                    webViewsByTab[command.tabId]?.findNext(command.forward)
                }

                is WebViewCommand.ClearFind -> {
                    webViewsByTab[command.tabId]?.clearMatches()
                }

                is WebViewCommand.SetTextZoom -> {
                    webViewsByTab[command.tabId]?.settings?.textZoom = command.textZoom
                }

                is WebViewCommand.ApplyViewportPreset -> {
                    val wv = webViewsByTab[command.tabId]
                    if (wv != null) {
                        val vwDp = measureViewportWidthDp(wv)
                        wv.setInitialScale(0)
                        val script = if (command.widthPx <= 0 && !isTabDesktopLive(command.tabId)) {
                            ExtensionScripts.buildAutoFitScreenScript(vwDp)
                        } else {
                            ExtensionScripts.buildViewportPresetScript(command.widthPx, vwDp)
                        }
                        wv.evaluateJavascript(script, null)
                    }
                }

                is WebViewCommand.CaptureScreenshot -> {
                    val wv = webViewsByTab[command.tabId]
                    if (wv != null) {
                        val bitmap = PageCaptureHelper.captureWebViewBitmap(wv)
                        val title = wv.title.orEmpty().ifBlank { UrlUtils.extractHost(wv.url.orEmpty()) }
                        if (bitmap != null) {
                            val appContext = wv.context.applicationContext
                            coroutineScope.launch {
                                val saved = PageCaptureHelper.saveScreenshotBitmap(appContext, bitmap, title)
                                saved.onSuccess { fileName ->
                                    viewModel.emitSnackbar("PNG saved: Pictures/VulpisDev/$fileName")
                                }.onFailure {
                                    viewModel.emitSnackbar("Screenshot failed")
                                }
                            }
                        } else {
                            viewModel.emitSnackbar("Screenshot unavailable")
                        }
                    }
                }

                is WebViewCommand.SavePageAsPdf -> {
                    val wv = webViewsByTab[command.tabId]
                    if (wv != null) {
                        val title = wv.title.orEmpty().ifBlank { UrlUtils.extractHost(wv.url.orEmpty()) }
                        val started = PageCaptureHelper.printWebViewToPdf(wv.context, wv, title)
                        if (!started) {
                            viewModel.emitSnackbar("PDF export unavailable")
                        }
                    }
                }

                is WebViewCommand.DestroyTab -> {
                    desktopModeByTab.remove(command.tabId)
                    webViewsByTab.remove(command.tabId)?.let { wv ->
                        (wv.parent as? ViewGroup)?.removeView(wv)
                        wv.removeJavascriptInterface("VulpisDevBridge")
                        wv.stopLoading()
                        wv.destroy()
                    }
                }

                WebViewCommand.ClearAllWebData -> {
                    CookieManager.getInstance().removeAllCookies(null)
                    CookieManager.getInstance().flush()
                    WebStorage.getInstance().deleteAllData()
                    webViewsByTab.values.forEach { it.clearCache(true) }
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewsByTab.values.forEach { wv ->
                wv.removeJavascriptInterface("VulpisDevBridge")
                wv.stopLoading()
                wv.destroy()
            }
            webViewsByTab.clear()
            desktopModeByTab.clear()
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { context ->
            FrameLayout(context).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            }
        },
        update = { container ->
            if (!activeTab.isHome) {
                val activeWebView = getOrCreateWebView(container, activeTab)
                val loadedUrl = activeWebView.url
                if ((loadedUrl.isNullOrBlank() || loadedUrl == "about:blank") &&
                    UrlUtils.isAllowedNavigationUrl(activeTab.url)
                ) {
                    if (activeTab.isDesktopMode) {
                        activeWebView.loadUrl(activeTab.url, UrlUtils.desktopModeHeaders(isDesktopMode = true))
                    } else {
                        activeWebView.loadUrl(activeTab.url)
                    }
                }
            }
            webViewsByTab.forEach { (tabId, wv) ->
                wv.visibility = if (!activeTab.isHome && tabId == activeTab.id) View.VISIBLE else View.GONE
            }
        }
    )
}
