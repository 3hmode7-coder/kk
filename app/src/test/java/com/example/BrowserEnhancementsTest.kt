package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.data.BookmarkEntity
import com.example.data.BrowserSettings
import com.example.data.HistoryEntity
import com.example.engine.ApiComposerDraft
import com.example.engine.BrowserTab
import com.example.engine.DevToolsDockState
import com.example.engine.DevToolsTab
import com.example.engine.ExtensionScripts
import com.example.engine.NetworkFilter
import com.example.engine.OmniboxSuggestionType
import com.example.engine.SearchEngine
import com.example.engine.UrlUtils
import com.example.engine.ViewportPreset
import com.example.ui.components.ApiComposerSheet
import com.example.ui.components.BrowserManagerSheet
import com.example.ui.components.DevToolsPanel
import com.example.ui.components.FloatingToolsOverlay
import com.example.ui.components.SettingsSheet
import com.example.ui.components.TabsSwitcherSheet
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.ProvideAppLocalization
import com.example.ui.i18n.stringsFor
import com.example.ui.theme.VulpisDevTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BrowserEnhancementsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun normalizeInputUsesSelectedSearchEngineAndBlocksUnsafeSchemes() {
        val google = UrlUtils.normalizeInputToSafeUrl("jetpack compose", SearchEngine.GOOGLE)
        assertEquals("https://www.google.com/search?q=jetpack+compose", google)

        val ddg = UrlUtils.normalizeInputToSafeUrl("jetpack compose", SearchEngine.DUCKDUCKGO)
        assertEquals("https://duckduckgo.com/?q=jetpack+compose", ddg)

        val bing = UrlUtils.normalizeInputToSafeUrl("android devtools", SearchEngine.BING)
        assertEquals("https://www.bing.com/search?q=android+devtools", bing)

        val brave = UrlUtils.normalizeInputToSafeUrl("kotlin coroutines", SearchEngine.BRAVE)
        assertEquals("https://search.brave.com/search?q=kotlin+coroutines", brave)

        val directDomain = UrlUtils.normalizeInputToSafeUrl("developer.android.com", SearchEngine.GOOGLE)
        assertEquals("https://developer.android.com", directDomain)

        val blockedJs = UrlUtils.normalizeInputToSafeUrl("javascript:alert(1)", SearchEngine.BRAVE)
        assertTrue(blockedJs.startsWith(SearchEngine.BRAVE.searchUrlPrefix))
    }

    @Test
    fun suggestOmniboxEntriesRanksBookmarksHistoryDeduplicatesAndAppendsSearch() {
        val bookmarks = listOf(
            BookmarkEntity(id = 1, title = "Kotlin Docs", url = "https://kotlinlang.org/docs", createdAt = 100L),
            BookmarkEntity(id = 2, title = "Android Developers", url = "https://developer.android.com", createdAt = 200L)
        )
        val history = listOf(
            // Duplicate of bookmark URL should be deduplicated
            HistoryEntity(id = 10, title = "Kotlin Docs", url = "https://kotlinlang.org/docs", visitedAt = 300L),
            HistoryEntity(id = 11, title = "Kotlin Flow Guide", url = "https://kotlinlang.org/flow", visitedAt = 400L)
        )

        val suggestions = UrlUtils.suggestOmniboxEntries(
            query = "kotlin",
            bookmarks = bookmarks,
            history = history,
            searchEngine = SearchEngine.GOOGLE
        )

        assertTrue(suggestions.size >= 3)
        assertEquals(OmniboxSuggestionType.BOOKMARK, suggestions[0].type)
        assertEquals("https://kotlinlang.org/docs", suggestions[0].targetInput)
        assertEquals(OmniboxSuggestionType.HISTORY, suggestions[1].type)
        assertEquals("https://kotlinlang.org/flow", suggestions[1].targetInput)
        assertEquals(OmniboxSuggestionType.SEARCH, suggestions.last().type)
        assertEquals("kotlin", suggestions.last().targetInput)
        assertEquals("Google", suggestions.last().subtitle)
    }

    @Test
    fun viewportPresetScriptEmulatesResponsiveWidthsAndResetsToAuto() {
        val autoScript = ExtensionScripts.buildViewportPresetScript(ViewportPreset.AUTO.widthPx)
        assertTrue(autoScript.contains("device-width"))
        assertTrue(autoScript.contains("dispatchEvent(new Event('resize'))"))

        val mobileScript = ExtensionScripts.buildViewportPresetScript(ViewportPreset.MOBILE.widthPx)
        assertTrue(mobileScript.contains("width=375"))
        assertTrue(mobileScript.contains("375px"))
        assertTrue(mobileScript.contains("dispatchEvent(new Event('resize'))"))

        val tabletScript = ExtensionScripts.buildViewportPresetScript(ViewportPreset.TABLET.widthPx)
        assertTrue(tabletScript.contains("width=768"))
        assertTrue(tabletScript.contains("768px"))

        val desktopScript = ExtensionScripts.buildViewportPresetScript(ViewportPreset.DESKTOP.widthPx, screenWidthDp = 412)
        assertTrue(desktopScript.contains("width=1280"))
        assertTrue(desktopScript.contains("1280px"))
        assertTrue(desktopScript.contains("viewport-fit=cover"))

        val autoFitScript = ExtensionScripts.buildAutoFitScreenScript(viewportWidthDp = 412)
        assertTrue(autoFitScript.contains("width=device-width"))
        assertTrue(autoFitScript.contains("viewport-fit=cover"))
        assertTrue(autoFitScript.contains("overflow-x: clip"))
        assertTrue(autoFitScript.contains("412"))

        val desktopFitScript = ExtensionScripts.buildDesktopViewportScript(screenWidthDp = 412)
        assertTrue(desktopFitScript.contains("DESKTOP_WIDTH = 1280"))
        assertTrue(desktopFitScript.contains("initial-scale="))
        assertTrue(desktopFitScript.contains("412"))
    }

    @Test
    fun settingsSheetRendersSearchEnginePickerAndTriggersSelection() {
        var selectedEngine by mutableStateOf("DUCKDUCKGO")

        composeTestRule.setContent {
            VulpisDevTheme(darkTheme = true) {
                ProvideAppLocalization(language = AppLanguage.ENGLISH) {
                    SettingsSheet(
                        settings = BrowserSettings(searchEngine = selectedEngine),
                        onDarkThemeChange = {},
                        onThemeModeChange = {},
                        onLanguageChange = {},
                        onSearchEngineChange = { selectedEngine = it },
                        onDesktopDefaultChange = {},
                        onAutoRecordNetworkChange = {},
                        onJsEnabledChange = {},
                        onTrackerShieldChange = {},
                        onUserAgentChange = {},
                        onClearAllData = {},
                        onDismiss = {}
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_search_google").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_search_duckduckgo").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_search_bing").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_search_brave").assertIsDisplayed()

        composeTestRule.onNodeWithTag("settings_search_google").performClick()
        composeTestRule.waitForIdle()
        assertEquals("GOOGLE", selectedEngine)

        composeTestRule.onNodeWithTag("settings_search_brave").performClick()
        composeTestRule.waitForIdle()
        assertEquals("BRAVE", selectedEngine)
    }

    @Test
    fun devToolsPanelRendersViewportEmulatorChipsAndSelectsPresets() {
        var activePreset by mutableStateOf(ViewportPreset.AUTO)

        composeTestRule.setContent {
            VulpisDevTheme(darkTheme = true) {
                ProvideAppLocalization(language = AppLanguage.ENGLISH) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        DevToolsPanel(
                            activeTab = BrowserTab(
                                id = "tab-1",
                                title = "Example",
                                url = "https://example.com",
                                viewportPreset = activePreset
                            ),
                            dockState = DevToolsDockState.HALF,
                            selectedTab = DevToolsTab.NETWORK,
                            networkLogs = emptyList(),
                            networkFilter = NetworkFilter.ALL,
                            networkSearchQuery = "",
                            isRecording = true,
                            showAllStoredLogs = false,
                            totalStoredLogsCount = 0,
                            consoleLogs = emptyList(),
                            domSummary = null,
                            sourceBundle = null,
                            storageSnapshot = null,
                            performanceSnapshot = null,
                            securityAudit = null,
                            isAuditingSecurity = false,
                            extensions = emptyList(),
                            onSelectTab = {},
                            onCycleHeight = {},
                            onClose = {},
                            onToggleRecording = {},
                            onToggleShowAllStoredLogs = {},
                            onCaptureViaOkHttp = {},
                            onOpenApiComposer = {},
                            onOpenFullLogsScreen = {},
                            onClearNetwork = {},
                            onFilterChange = {},
                            onSearchChange = {},
                            onInspectRequest = {},
                            onRunConsoleCommand = {},
                            onClearConsole = {},
                            onRefreshSnapshots = {},
                            onRunCssQuery = {},
                            onInspectElement = {},
                            onEditDomLocally = { _, _, _, _ -> },
                            onDeleteStorageItem = { _, _ -> },
                            onClearWebStorage = {},
                            onRunSecurityAudit = {},
                            onToggleExtension = { _, _ -> },
                            onCopyMessage = {},
                            onSelectViewportPreset = { activePreset = it }
                        )
                    }
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("devtools_viewport_auto").assertIsDisplayed()
        composeTestRule.onNodeWithTag("devtools_viewport_mobile").assertIsDisplayed()
        composeTestRule.onNodeWithTag("devtools_viewport_tablet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("devtools_viewport_desktop").assertIsDisplayed()

        composeTestRule.onNodeWithTag("devtools_viewport_tablet").performClick()
        composeTestRule.waitForIdle()
        assertEquals(ViewportPreset.TABLET, activePreset)

        composeTestRule.onNodeWithTag("devtools_viewport_mobile").performClick()
        composeTestRule.waitForIdle()
        assertEquals(ViewportPreset.MOBILE, activePreset)
    }

    @Test
    fun internalSheetsRespectDynamicLocalizationAcrossLanguages() {
        var language by mutableStateOf(AppLanguage.ARABIC)
        var shownSheet by mutableStateOf("TABS")

        composeTestRule.setContent {
            VulpisDevTheme(darkTheme = true) {
                ProvideAppLocalization(language = language) {
                    when (shownSheet) {
                        "TABS" -> TabsSwitcherSheet(
                            tabs = listOf(BrowserTab(id = "t1", title = "Home", url = "about:vulpis")),
                            activeTabId = "t1",
                            savedSessions = emptyList(),
                            onSelectTab = {},
                            onCloseTab = {},
                            onNewTab = {},
                            onSaveSession = {},
                            onRestoreSession = {},
                            onDeleteSession = {},
                            onDismiss = {}
                        )
                        "MANAGER" -> BrowserManagerSheet(
                            currentHost = "example.com",
                            downloads = emptyList(),
                            sitePermissions = emptyList(),
                            onDeleteDownload = {},
                            onClearDownloads = {},
                            onUpsertSitePermission = {},
                            onDeleteSitePermission = {},
                            onCopyMessage = {},
                            onDismiss = {}
                        )
                        else -> ApiComposerSheet(
                            draft = ApiComposerDraft(),
                            result = null,
                            isExecuting = false,
                            isHardwareKeystoreReady = true,
                            onDraftChange = {},
                            onSaveAuthKeystore = {},
                            onClearAuthKeystore = {},
                            onSendRequest = {},
                            onCopyMessage = {},
                            onDismiss = {}
                        )
                    }
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText(stringsFor(AppLanguage.ARABIC).tabsTitle, substring = true).assertIsDisplayed()

        language = AppLanguage.ENGLISH
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText(stringsFor(AppLanguage.ENGLISH).tabsTitle, substring = true).assertIsDisplayed()

        shownSheet = "MANAGER"
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText(stringsFor(AppLanguage.ENGLISH).browserManagerTitle).assertIsDisplayed()

        shownSheet = "API"
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText(stringsFor(AppLanguage.ENGLISH).apiExplorerTitle).assertIsDisplayed()

        // Confirm all 6 languages supply non-blank translations for the newly localized features
        for (lang in AppLanguage.entries) {
            val s = stringsFor(lang)
            assertTrue(s.searchEngineSectionTitle.isNotBlank())
            assertTrue(s.viewportLabel.isNotBlank())
            assertTrue(s.actionScanQr.isNotBlank())
            assertTrue(s.actionScreenshot.isNotBlank())
            assertTrue(s.actionSavePdf.isNotBlank())
            assertTrue(s.browserManagerTitle.isNotBlank())
            assertTrue(s.apiExplorerTitle.isNotBlank())
            assertTrue(s.actionShowAddressBar.isNotBlank())
            assertTrue(s.actionFullScreen.isNotBlank())
        }
    }

    @Test
    fun floatingToolsMenuProvidesFullScreenAndAddressBarToggleOnWebsites() {
        var isAddressBarVisible by mutableStateOf(false)

        composeTestRule.setContent {
            VulpisDevTheme(darkTheme = true) {
                ProvideAppLocalization(language = AppLanguage.ARABIC) {
                    FloatingToolsOverlay(
                        isOpen = true,
                        onToggleOpen = {},
                        onDismiss = {},
                        activeTab = BrowserTab(
                            id = "web-1",
                            title = "Example",
                            url = "https://example.com"
                        ),
                        tabCount = 1,
                        isBookmarked = false,
                        devToolsOpen = false,
                        capturedRequestsCount = 0,
                        activeExtensionsCount = 0,
                        downloadsCount = 0,
                        onBack = {},
                        onForward = {},
                        onHome = {},
                        onReloadOrStop = {},
                        onToggleDevTools = {},
                        onOpenNetworkLogs = {},
                        onOpenApiComposer = {},
                        onOpenExtensions = {},
                        onOpenBrowserManager = {},
                        onOpenTabs = {},
                        onNewTab = {},
                        onOpenFindInPage = {},
                        onShareCurrentUrl = {},
                        onAdjustZoom = {},
                        onToggleBookmark = {},
                        onToggleDesktop = {},
                        onToggleTheme = {},
                        onOpenLibrary = {},
                        onOpenSettings = {},
                        isAddressBarVisible = isAddressBarVisible,
                        onToggleAddressBar = { isAddressBarVisible = !isAddressBarVisible }
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sidebar_toggle_address_bar_btn")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()
        assertTrue(isAddressBarVisible)
    }
}
