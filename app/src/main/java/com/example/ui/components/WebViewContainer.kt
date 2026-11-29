package com.example.ui.components

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.BrowserExtensionEntity
import com.example.data.BrowserSettings
import com.example.engine.BrowserTab
import com.example.engine.ConsoleSeverity
import com.example.engine.ExtensionScripts
import com.example.engine.HOME_URL
import com.example.engine.UrlUtils
import com.example.engine.WebViewCommand
import com.example.viewmodel.BrowserViewModel
import java.io.ByteArrayInputStream

private class VulpisJsBridge(
    private val tabId: String,
    private val onTelemetry: (tabId: String, token: String, type: String, payloadJson: String) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun onTelemetry(token: String, type: String, payloadJson: String) {
        if (payloadJson.length > 65_536) return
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
    val latestExtensions = remember { mutableListOf<BrowserExtensionEntity>() }
    latestExtensions.clear()
    latestExtensions.addAll(extensions)

    val latestSettings = remember { arrayOf(settings) }
    latestSettings[0] = settings

    fun configureWebViewSettings(webView: WebView, tab: BrowserTab, currentSettings: BrowserSettings) {
        webView.settings.apply {
            javaScriptEnabled = currentSettings.javaScriptEnabled
            domStorageEnabled = true
            databaseEnabled = true
            useWideViewPort = true
            loadWithOverviewMode = true
            builtInZoomControls = true
            displayZoomControls = false
            setSupportZoom(true)
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            // Security hardening: disable local file/content URI access from web pages
            allowFileAccess = false
            allowContentAccess = false
            userAgentString = UrlUtils.resolveUserAgent(
                preset = currentSettings.userAgentPreset,
                isDesktopMode = tab.isDesktopMode
            )
            textZoom = tab.textZoom
            cacheMode = if (tab.isPrivate) WebSettings.LOAD_NO_CACHE else WebSettings.LOAD_DEFAULT
        }
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, !tab.isPrivate)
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
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    val targetUrl = request?.url?.toString() ?: return true
                    // Block unsafe schemes such as file://, content://, intent://, javascript:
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
                        if (latestSettings[0].javaScriptEnabled) {
                            view?.evaluateJavascript(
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
            webView.loadUrl(tab.url)
        }
        return webView
    }

    LaunchedEffect(viewModel) {
        viewModel.webCommands.collect { command ->
            when (command) {
                is WebViewCommand.LoadUrl -> {
                    val wv = webViewsByTab[command.tabId]
                    if (wv != null && UrlUtils.isAllowedNavigationUrl(command.url)) {
                        wv.loadUrl(command.url)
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
                        wv.reload()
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

                is WebViewCommand.DestroyTab -> {
                    webViewsByTab.remove(command.tabId)?.let { wv ->
                        (wv.parent as? ViewGroup)?.removeView(wv)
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
                wv.stopLoading()
                wv.destroy()
            }
            webViewsByTab.clear()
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
                    activeWebView.loadUrl(activeTab.url)
                }
            }
            webViewsByTab.forEach { (tabId, wv) ->
                wv.visibility = if (!activeTab.isHome && tabId == activeTab.id) View.VISIBLE else View.GONE
            }
        }
    )
}
