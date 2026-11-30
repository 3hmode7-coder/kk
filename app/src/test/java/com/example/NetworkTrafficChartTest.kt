package com.example

import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.engine.NetworkRequestLog
import com.example.engine.NetworkTrafficAggregator
import com.example.engine.TrafficTimeWindow
import com.example.ui.components.NetworkTrafficChartCard
import com.example.ui.theme.VulpisDevTheme
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NetworkTrafficChartTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun aggregatorBucketsOutgoingAndIncomingTrafficAcrossTimeWindows() {
        val nowMs = 1_764_450_100_000L
        val recentPost = NetworkRequestLog(
            id = "n1",
            tabId = "tab-1",
            url = "https://api.example.dev/v1/upload",
            host = "api.example.dev",
            path = "/v1/upload",
            method = "POST",
            statusCode = 200,
            sizeBytes = 4096L,
            timestamp = nowMs - 4_000L,
            requestHeaders = mapOf("Content-Type" to "application/json", "Content-Length" to "2048"),
            responseHeaders = mapOf("Content-Type" to "application/json")
        )
        val blockedReq = NetworkRequestLog(
            id = "n2",
            tabId = "tab-1",
            url = "https://tracker.example.net/pixel.gif",
            host = "tracker.example.net",
            path = "/pixel.gif",
            method = "GET",
            statusCode = 0,
            isBlocked = true,
            sizeBytes = 9999L,
            timestamp = nowMs - 2_000L
        )
        val olderGet = NetworkRequestLog(
            id = "n3",
            tabId = "tab-1",
            url = "https://cdn.example.dev/bundle.js",
            host = "cdn.example.dev",
            path = "/bundle.js",
            method = "GET",
            statusCode = 200,
            sizeBytes = 10_240L,
            timestamp = nowMs - 45_000L
        )

        val snapshot30s = NetworkTrafficAggregator.aggregate(
            logs = listOf(recentPost, blockedReq, olderGet),
            nowMs = nowMs,
            window = TrafficTimeWindow.LIVE_30S
        )
        assertEquals(15, snapshot30s.points.size)
        assertEquals(2, snapshot30s.totalRequests)
        assertEquals(0L, NetworkTrafficAggregator.estimateIncomingBytes(blockedReq))
        assertTrue(snapshot30s.totalIncomingBytes >= 4096L)
        assertTrue(snapshot30s.totalOutgoingBytes >= 2048L)

        val snapshot1m = NetworkTrafficAggregator.aggregate(
            logs = listOf(recentPost, blockedReq, olderGet),
            nowMs = nowMs,
            window = TrafficTimeWindow.LIVE_1M
        )
        assertEquals(20, snapshot1m.points.size)
        assertEquals(3, snapshot1m.totalRequests)
        assertTrue(snapshot1m.totalIncomingBytes >= 14_336L)
        assertTrue(snapshot1m.peakBytes >= 10_240L)
    }

    @Test
    fun chartCardUpdatesInRealTimeSwitchesWindowAndTogglesCollapse() {
        val nowMs = 1_764_450_100_000L
        val olderLog = NetworkRequestLog(
            id = "old-1",
            tabId = "tab-1",
            url = "https://cdn.example.dev/app.js",
            host = "cdn.example.dev",
            path = "/app.js",
            method = "GET",
            statusCode = 200,
            sizeBytes = 20_480L,
            timestamp = nowMs - 45_000L
        )
        val recentLog = NetworkRequestLog(
            id = "live-1",
            tabId = "tab-1",
            url = "https://api.example.dev/data",
            host = "api.example.dev",
            path = "/data",
            method = "POST",
            statusCode = 200,
            sizeBytes = 4096L,
            timestamp = nowMs - 3_000L,
            requestHeaders = mapOf("Content-Length" to "1024")
        )
        val logsFlow = MutableStateFlow(listOf(olderLog, recentLog))

        composeTestRule.setContent {
            val logs by logsFlow.collectAsStateWithLifecycle()
            VulpisDevTheme(darkTheme = true) {
                NetworkTrafficChartCard(
                    logs = logs,
                    isRecording = true,
                    fixedNowMs = nowMs
                )
            }
        }

        composeTestRule.waitForIdle()

        // Verify live badge, canvas chart, and initial 30s totals (recentLog only: ~4.0 KB in)
        composeTestRule.onNodeWithText("LIVE").assertIsDisplayed()
        composeTestRule.onNodeWithTag("network_traffic_canvas").assertIsDisplayed()
        composeTestRule.onNodeWithText("IN 4.0 KB").assertIsDisplayed()

        // Emit a new real-time network response and verify live total increases immediately
        logsFlow.value = logsFlow.value + NetworkRequestLog(
            id = "live-2",
            tabId = "tab-1",
            url = "https://api.example.dev/image.webp",
            host = "api.example.dev",
            path = "/image.webp",
            method = "GET",
            statusCode = 200,
            sizeBytes = 6144L,
            timestamp = nowMs - 1_000L
        )
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("IN 10.0 KB").assertIsDisplayed()

        // Switch time window to 1m so olderLog (20.0 KB at -45s) is included
        composeTestRule.onNodeWithTag("traffic_window_1m").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("IN 30.0 KB").assertIsDisplayed()

        // Collapse chart and verify canvas hides, then expand again
        composeTestRule.onNodeWithTag("traffic_chart_toggle_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("network_traffic_canvas").assertDoesNotExist()

        composeTestRule.onNodeWithTag("traffic_chart_toggle_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("network_traffic_canvas").assertIsDisplayed()
    }
}
