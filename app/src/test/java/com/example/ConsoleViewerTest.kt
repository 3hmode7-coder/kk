package com.example

import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.engine.ConsoleLogEntry
import com.example.engine.ConsoleSeverity
import com.example.ui.components.ConsoleTab
import com.example.ui.theme.VulpisDevTheme
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ConsoleViewerTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun streamsLogsInRealTimeWithFilteringSearchPauseAndReplExecution() {
        val logsFlow = MutableStateFlow(
            listOf(
                ConsoleLogEntry(
                    id = "c1",
                    tabId = "tab-1",
                    severity = ConsoleSeverity.LOG,
                    message = "App boot complete {\"ready\":true}",
                    source = "https://app.example.dev/main.js",
                    lineNumber = 12,
                    timestamp = 1764450000123L
                ),
                ConsoleLogEntry(
                    id = "c2",
                    tabId = "tab-1",
                    severity = ConsoleSeverity.WARN,
                    message = "Deprecated API call detected",
                    source = "https://app.example.dev/legacy.js",
                    lineNumber = 48,
                    timestamp = 1764450001456L
                ),
                ConsoleLogEntry(
                    id = "c3",
                    tabId = "tab-1",
                    severity = ConsoleSeverity.ERROR,
                    message = "TypeError: Cannot read properties of null",
                    source = "https://app.example.dev/checkout.js",
                    lineNumber = 99,
                    stackTrace = "at submitOrder (checkout.js:99:14)",
                    timestamp = 1764450002789L
                )
            )
        )
        val executedCommands = mutableListOf<String>()

        composeTestRule.setContent {
            val liveLogs by logsFlow.collectAsStateWithLifecycle()
            VulpisDevTheme(darkTheme = true) {
                ConsoleTab(
                    logs = liveLogs,
                    onRunCommand = { executedCommands.add(it) },
                    onClear = { logsFlow.value = emptyList() },
                    onCopyMessage = {}
                )
            }
        }

        composeTestRule.waitForIdle()

        // Verify live badge & initial log entries including stack trace
        composeTestRule.onNodeWithText("LIVE • 3").assertIsDisplayed()
        composeTestRule.onNodeWithTag("console_log_list")
            .performScrollToNode(hasTestTag("console_entry_c3"))
        composeTestRule.onNodeWithTag("console_entry_c3").assertIsDisplayed()
        composeTestRule.onNodeWithText("at submitOrder (checkout.js:99:14)").assertIsDisplayed()

        // Filter to Errors only
        composeTestRule.onNodeWithTag("console_filter_error").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("console_entry_c3").assertIsDisplayed()
        composeTestRule.onNodeWithTag("console_entry_c1").assertDoesNotExist()
        composeTestRule.onNodeWithTag("console_entry_c2").assertDoesNotExist()

        // Reset filter to All & test real-time search
        composeTestRule.onNodeWithTag("console_filter_all").performClick()
        composeTestRule.onNodeWithTag("console_search_input").performTextInput("Deprecated")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("console_entry_c2").assertIsDisplayed()
        composeTestRule.onNodeWithTag("console_entry_c1").assertDoesNotExist()
        composeTestRule.onNodeWithTag("console_search_clear_btn").performClick()
        composeTestRule.waitForIdle()

        // Pause stream, emit a new log in real time, verify frozen view + pending count
        composeTestRule.onNodeWithTag("console_pause_btn").performClick()
        composeTestRule.waitForIdle()
        logsFlow.value = logsFlow.value + ConsoleLogEntry(
            id = "c4",
            tabId = "tab-1",
            severity = ConsoleSeverity.INFO,
            message = "WebSocket connected",
            source = "https://app.example.dev/ws.js",
            lineNumber = 7,
            timestamp = 1764450004000L
        )
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("PAUSED (+1)").assertIsDisplayed()
        composeTestRule.onNodeWithTag("console_entry_c4").assertDoesNotExist()

        // Resume stream and confirm newly arrived entry is displayed immediately
        composeTestRule.onNodeWithTag("console_pause_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("LIVE • 4").assertIsDisplayed()
        composeTestRule.onNodeWithTag("console_log_list")
            .performScrollToNode(hasTestTag("console_entry_c4"))
        composeTestRule.onNodeWithTag("console_entry_c4").assertIsDisplayed()

        // Run a JS REPL command
        composeTestRule.onNodeWithTag("console_repl_input").performTextInput("window.location.href")
        composeTestRule.onNodeWithTag("console_run_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals(listOf("window.location.href"), executedCommands)
    }
}
