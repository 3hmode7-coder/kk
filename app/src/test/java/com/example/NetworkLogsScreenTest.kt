package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.NetworkLogEntity
import com.example.data.VulpisDatabase
import com.example.data.toDomain
import com.example.ui.NetworkLogsScreen
import com.example.ui.formatLogTimestamp
import com.example.ui.theme.VulpisDevTheme
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NetworkLogsScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var database: VulpisDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, VulpisDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun displaysRoomLoggedRequestsWithStatusCodesUrlsAndTimestamps() {
        val ts1 = 1764450000000L
        val ts2 = 1764450065000L

        runBlocking {
            database.networkLogDao().upsert(
                NetworkLogEntity(
                    id = "log-1",
                    tabId = "tab-1",
                    url = "https://api.example.com/v1/users",
                    host = "api.example.com",
                    path = "/v1/users",
                    method = "GET",
                    resourceType = "XHR/Fetch",
                    statusCode = 200,
                    statusText = "OK",
                    mimeType = "application/json",
                    durationMs = 84L,
                    sizeBytes = 1024L,
                    timestamp = ts1,
                    isHttps = true,
                    isBlocked = false,
                    blockedByRule = "",
                    requestHeadersJson = "{}",
                    responseHeadersJson = "{}",
                    requestBodyPreview = "",
                    responseBodyPreview = "[]",
                    protocol = "H2",
                    tlsVersion = "TLSv1.3",
                    cipherSuite = "",
                    redirectCount = 0,
                    captureSource = "OKHTTP_INTERCEPTOR",
                    isProbed = false,
                    probeError = null
                )
            )
            database.networkLogDao().upsert(
                NetworkLogEntity(
                    id = "log-2",
                    tabId = "tab-1",
                    url = "https://cdn.example.org/missing.js",
                    host = "cdn.example.org",
                    path = "/missing.js",
                    method = "GET",
                    resourceType = "Script",
                    statusCode = 404,
                    statusText = "Not Found",
                    mimeType = "text/plain",
                    durationMs = 42L,
                    sizeBytes = 64L,
                    timestamp = ts2,
                    isHttps = true,
                    isBlocked = false,
                    blockedByRule = "",
                    requestHeadersJson = "{}",
                    responseHeadersJson = "{}",
                    requestBodyPreview = "",
                    responseBodyPreview = "",
                    protocol = "H2",
                    tlsVersion = "TLSv1.3",
                    cipherSuite = "",
                    redirectCount = 0,
                    captureSource = "WEBVIEW_INTERCEPT",
                    isProbed = false,
                    probeError = null
                )
            )
        }

        val logsFlow = database.networkLogDao().observeFiltered("").map { list -> list.map { it.toDomain() } }

        composeTestRule.setContent {
            val logs by logsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
            VulpisDevTheme(darkTheme = true) {
                NetworkLogsScreen(
                    logs = logs,
                    searchQuery = "",
                    onSearchQueryChange = {},
                    onSelectLog = {},
                    onCaptureSampleOkHttp = {},
                    onClearAllLogs = {},
                    onNavigateBack = {}
                )
            }
        }

        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("404").assertIsDisplayed()
        composeTestRule.onNodeWithText("https://cdn.example.org/missing.js").assertIsDisplayed()
        composeTestRule.onNodeWithText(formatLogTimestamp(ts2)).assertIsDisplayed()

        composeTestRule.onNodeWithTag("network_logs_list")
            .performScrollToNode(hasText("https://api.example.com/v1/users"))
        composeTestRule.onNodeWithText("200").assertIsDisplayed()
        composeTestRule.onNodeWithText("https://api.example.com/v1/users").assertIsDisplayed()
        composeTestRule.onNodeWithText(formatLogTimestamp(ts1)).assertIsDisplayed()

        // Filter to errors only (4xx / 5xx)
        composeTestRule.onNodeWithTag("network_logs_filter_error").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("404").assertIsDisplayed()
    }
}
