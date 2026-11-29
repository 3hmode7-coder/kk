package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.DownloadEntity
import com.example.data.SavedSessionEntity
import com.example.data.SitePermissionEntity
import com.example.data.VulpisDatabase
import com.example.engine.ConsoleLogEntry
import com.example.engine.ConsoleSeverity
import com.example.engine.SourceKind
import com.example.engine.UrlUtils
import com.example.security.SecureCredentialStore
import com.example.security.StoredApiAuth
import com.example.ui.components.CodeSyntaxHighlighter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DeveloperFeaturesTest {

    private lateinit var context: Context
    private lateinit var db: VulpisDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, VulpisDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `secure credential store encrypts, loads, and clears API auth`() {
        val store = SecureCredentialStore(context)
        val rawToken = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.secret-payload"
        val rawApiKey = "sk_live_9876543210abcdef"

        val encrypted = store.encrypt(rawToken)
        assertTrue(encrypted.isNotBlank())
        assertNotEquals(rawToken, encrypted)
        assertEquals(rawToken, store.decrypt(encrypted))

        store.saveApiAuth(
            StoredApiAuth(
                authType = "BEARER",
                bearerToken = rawToken,
                apiKeyHeader = "X-Custom-Key",
                apiKeyValue = rawApiKey
            )
        )

        val loaded = store.loadApiAuth()
        assertEquals("BEARER", loaded.authType)
        assertEquals(rawToken, loaded.bearerToken)
        assertEquals("X-Custom-Key", loaded.apiKeyHeader)
        assertEquals(rawApiKey, loaded.apiKeyValue)

        store.clearApiAuth()
        val cleared = store.loadApiAuth()
        assertEquals("NONE", cleared.authType)
        assertEquals("", cleared.bearerToken)
        assertEquals("", cleared.apiKeyValue)
    }

    @Test
    fun `room v3 DAOs persist downloads, site permissions, and saved sessions`() = runBlocking {
        // Downloads CRUD
        val downloadId = db.downloadDao().insert(
            DownloadEntity(
                downloadManagerId = 42L,
                fileName = "release-bundle.json",
                url = "https://api.example.com/release-bundle.json",
                mimeType = "application/json",
                sizeBytes = 2048L,
                status = "DOWNLOADING"
            )
        )
        db.downloadDao().updateStatus(downloadId, "COMPLETED")
        val downloads = db.downloadDao().observeAll().first()
        assertEquals(1, downloads.size)
        assertEquals("COMPLETED", downloads.first().status)
        assertEquals("release-bundle.json", downloads.first().fileName)

        // Site Permissions CRUD
        db.sitePermissionDao().upsert(
            SitePermissionEntity(
                host = "dev.example.com",
                allowJavaScript = true,
                allowCookies = true,
                allowMedia = false,
                allowLocation = true
            )
        )
        val fetchedPerm = db.sitePermissionDao().getByHost("dev.example.com")
        assertNotNull(fetchedPerm)
        assertTrue(fetchedPerm!!.allowLocation)
        assertFalse(fetchedPerm.allowMedia)

        // Saved Sessions CRUD
        val sessionId = db.savedSessionDao().insert(
            SavedSessionEntity(
                name = "API Debug Session",
                tabCount = 2,
                tabsJson = """[{"title":"Docs","url":"https://developer.android.com"},{"title":"API","url":"https://httpbin.org"}]""",
                activeIndex = 1
            )
        )
        val sessions = db.savedSessionDao().observeAll().first()
        assertEquals(1, sessions.size)
        assertEquals("API Debug Session", sessions.first().name)
        assertEquals(2, sessions.first().tabCount)

        db.savedSessionDao().deleteById(sessionId)
        assertTrue(db.savedSessionDao().observeAll().first().isEmpty())
    }

    @Test
    fun `redactSensitiveBodyText masks passwords and tokens in JSON and form payloads`() {
        val jsonBody = """{"username":"alice","password":"SuperSecret123!","access_token":"tok_abc","api_key":"key_999"}"""
        val redactedJson = UrlUtils.redactSensitiveBodyText(jsonBody)
        assertTrue(redactedJson.contains("\"username\":\"alice\""))
        assertFalse(redactedJson.contains("SuperSecret123!"))
        assertFalse(redactedJson.contains("tok_abc"))
        assertFalse(redactedJson.contains("key_999"))
        assertTrue(redactedJson.contains("[REDACTED]"))

        val formBody = "user=alice&password=MyPassword9&refresh_token=ref_xyz&role=dev"
        val redactedForm = UrlUtils.redactSensitiveBodyText(formBody)
        assertTrue(redactedForm.contains("user=alice"))
        assertTrue(redactedForm.contains("role=dev"))
        assertFalse(redactedForm.contains("MyPassword9"))
        assertFalse(redactedForm.contains("ref_xyz"))
        assertTrue(redactedForm.contains("password=[REDACTED]"))
    }

    @Test
    fun `appendQueryParams encodes and appends query parameters cleanly`() {
        val freshUrl = UrlUtils.appendQueryParams(
            "https://api.example.com/v1/items",
            "page=2\nsearch=hello world\n#ignored=1"
        )
        assertEquals("https://api.example.com/v1/items?page=2&search=hello+world", freshUrl)

        val existingQueryUrl = UrlUtils.appendQueryParams(
            "https://api.example.com/v1/items?sort=desc",
            "limit=25"
        )
        assertEquals("https://api.example.com/v1/items?sort=desc&limit=25", existingQueryUrl)
    }

    @Test
    fun `formatConsoleLogsAsText preserves severity, source, and stack trace`() {
        val logs = listOf(
            ConsoleLogEntry(
                tabId = "tab-1",
                severity = ConsoleSeverity.ERROR,
                message = "TypeError: Cannot read properties of undefined",
                source = "https://app.example.com/main.js",
                lineNumber = 42,
                stackTrace = "TypeError: Cannot read properties of undefined\n    at render (main.js:42:11)"
            )
        )
        val formatted = UrlUtils.formatConsoleLogsAsText(logs)
        assertTrue(formatted.contains("[ERROR]"))
        assertTrue(formatted.contains("main.js:42"))
        assertTrue(formatted.contains("at render (main.js:42:11)"))
    }

    @Test
    fun `formatCodePretty and CodeSyntaxHighlighter handle JSON, HTML, CSS, and search`() {
        val prettyJson = UrlUtils.formatCodePretty("""{"status":"ok","count":3}""", SourceKind.JSON)
        assertTrue(prettyJson.contains("\n"))
        assertTrue(prettyJson.contains("\"status\": \"ok\""))

        val prettyHtml = UrlUtils.formatCodePretty("<div><span>Hello</span></div>", SourceKind.HTML)
        assertTrue(prettyHtml.contains("<div>\n<span>"))

        val htmlHighlighted = CodeSyntaxHighlighter.highlight(
            code = """<div class="glass">Vulpis Dev</div>""",
            kind = SourceKind.HTML,
            searchQuery = "vulpis"
        )
        assertTrue(htmlHighlighted.spanStyles.isNotEmpty())
        assertEquals(1, CodeSyntaxHighlighter.countMatches(htmlHighlighted.text, "vulpis"))

        val jsHighlighted = CodeSyntaxHighlighter.highlight(
            code = "const count = 42; // comment\nreturn count;",
            kind = SourceKind.JS,
            searchQuery = "count"
        )
        assertTrue(jsHighlighted.spanStyles.isNotEmpty())
        assertEquals(2, CodeSyntaxHighlighter.countMatches(jsHighlighted.text, "count"))
    }
}
