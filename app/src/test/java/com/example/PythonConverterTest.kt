package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.engine.ApiAuthType
import com.example.engine.ApiComposerDraft
import com.example.engine.NetworkRequestLog
import com.example.engine.PythonCodeGenerator
import com.example.engine.PythonHttpLibrary
import com.example.ui.components.NetworkDetailSheet
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.ProvideAppLocalization
import com.example.ui.theme.VulpisDevTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PythonConverterTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun generatesValidPythonForRequestsHttpxAndUrllibWithJsonCookiesAndParams() {
        val log = NetworkRequestLog(
            id = "req-py-1",
            tabId = "tab-1",
            url = "https://api.example.com/v1/users?active=true&limit=20",
            host = "api.example.com",
            path = "/v1/users?active=true&limit=20",
            method = "POST",
            requestHeaders = mapOf(
                "Content-Type" to "application/json",
                "Authorization" to "Bearer secret_demo",
                "Cookie" to "session_id=abc123; theme=dark"
            ),
            requestBodyPreview = """{"name":"Vulpis","admin":true,"deleted":false,"meta":null}"""
        )

        val reqCode = PythonCodeGenerator.generateFromNetworkLog(log, PythonHttpLibrary.REQUESTS)
        assertTrue(reqCode.contains("import requests"))
        assertTrue(reqCode.contains("url = 'https://api.example.com/v1/users'"))
        assertTrue(reqCode.contains("'active': 'true'"))
        assertTrue(reqCode.contains("'limit': '20'"))
        assertTrue(reqCode.contains("cookies = {"))
        assertTrue(reqCode.contains("'session_id': 'abc123'"))
        assertTrue(reqCode.contains("'admin': True"))
        assertTrue(reqCode.contains("'deleted': False"))
        assertTrue(reqCode.contains("'meta': None"))
        assertTrue(reqCode.contains("requests.post("))

        val httpxCode = PythonCodeGenerator.generateFromNetworkLog(log, PythonHttpLibrary.HTTPX)
        assertTrue(httpxCode.contains("import httpx"))
        assertTrue(httpxCode.contains("with httpx.Client(http2=True"))
        assertTrue(httpxCode.contains("client.post("))

        val urllibCode = PythonCodeGenerator.generateFromNetworkLog(log, PythonHttpLibrary.URLLIB)
        assertTrue(urllibCode.contains("import urllib.request"))
        assertTrue(urllibCode.contains("urllib.request.Request("))
        assertTrue(urllibCode.contains("method='POST'"))
    }

    @Test
    fun generatesPythonFromApiDraftAndBatchConnections() {
        val draft = ApiComposerDraft(
            method = "PUT",
            url = "https://api.example.com/v1/profile",
            queryParamsText = "lang=ar",
            headersText = "Content-Type: application/json",
            bodyText = """{"verified": true}""",
            authType = ApiAuthType.BEARER,
            bearerToken = "tok_999"
        )
        val draftPy = PythonCodeGenerator.generateFromApiDraft(draft)
        assertTrue(draftPy.contains("requests.put("))
        assertTrue(draftPy.contains("'Authorization': 'Bearer tok_999'"))
        assertTrue(draftPy.contains("'lang': 'ar'"))
        assertTrue(draftPy.contains("'verified': True"))

        val batch = listOf(
            NetworkRequestLog(
                id = "1",
                tabId = "t",
                url = "https://a.example.com/one",
                host = "a.example.com",
                path = "/one",
                method = "GET"
            ),
            NetworkRequestLog(
                id = "2",
                tabId = "t",
                url = "https://b.example.com/two",
                host = "b.example.com",
                path = "/two",
                method = "DELETE"
            )
        )
        val batchPy = PythonCodeGenerator.generateBatchScript(batch, PythonHttpLibrary.REQUESTS)
        assertTrue(batchPy.contains("session = requests.Session()"))
        assertTrue(batchPy.contains("session.get(url_1"))
        assertTrue(batchPy.contains("session.delete(url_2"))
    }

    @Test
    fun networkDetailSheetSwitchesPythonLibrariesAndCopiesCode() {
        var copiedMessage = ""
        val sampleLog = NetworkRequestLog(
            id = "req-ui-1",
            tabId = "tab-1",
            url = "https://httpbin.org/get?foo=bar",
            host = "httpbin.org",
            path = "/get?foo=bar",
            method = "GET",
            statusCode = 200,
            statusText = "OK"
        )

        composeTestRule.setContent {
            VulpisDevTheme(darkTheme = true) {
                ProvideAppLocalization(language = AppLanguage.ARABIC) {
                    NetworkDetailSheet(
                        request = sampleLog,
                        isProbing = false,
                        onProbeNow = {},
                        onEditAndReplay = {},
                        onCopyCurl = { copiedMessage = it },
                        onDismiss = {}
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("network_python_converter_card").performScrollTo().assertIsDisplayed()

        // Tap httpx library chip -> opens live preview with httpx import
        composeTestRule.onNodeWithTag("python_lib_httpx").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("network_python_code_preview").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("import httpx", substring = true).assertIsDisplayed()

        // Tap urllib library chip -> switches preview to urllib
        composeTestRule.onNodeWithTag("python_lib_urllib").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("network_python_code_preview").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("import urllib.request", substring = true).assertIsDisplayed()

        // Tap copy button -> emits confirmation message
        composeTestRule.onNodeWithTag("network_copy_python_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(copiedMessage.isNotBlank())
    }
}
