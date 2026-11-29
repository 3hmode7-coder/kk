package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.VulpisDatabase
import com.example.data.toDomain
import com.example.engine.NetworkTrafficInterceptor
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NetworkTrafficInterceptorTest {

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
    fun interceptLogsRequestAndResponseToRoomAndRedactsSensitiveHeaders() = runTest {
        var upstreamRequest: Request? = null
        val trafficInterceptor = NetworkTrafficInterceptor(
            networkLogDao = database.networkLogDao(),
            shouldRecord = { true },
            redactSensitiveHeaders = { true },
            persistSynchronouslyForTest = true
        )

        val stubBackend = Interceptor { chain ->
            upstreamRequest = chain.request()
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_2)
                .code(201)
                .message("Created")
                .header("Content-Type", "application/json; charset=utf-8")
                .header("Set-Cookie", "session=secret-cookie-value")
                .header("X-Trace-Id", "trace-99")
                .body("""{"ok":true,"id":42}""".toResponseBody("application/json".toMediaType()))
                .build()
        }

        val client = OkHttpClient.Builder()
            .addInterceptor(trafficInterceptor)
            .addInterceptor(stubBackend)
            .build()

        val request = Request.Builder()
            .url("https://api.example.com/v1/items?active=1")
            .post("""{"name":"vulpis"}""".toRequestBody("application/json".toMediaType()))
            .header("Authorization", "Bearer super-secret-token")
            .header("X-Client", "VulpisDev")
            .header(NetworkTrafficInterceptor.HEADER_INTERNAL_TAB_ID, "tab-alpha")
            .build()

        client.newCall(request).execute().use { response ->
            assertEquals(201, response.code)
            assertEquals("""{"ok":true,"id":42}""", response.body?.string())
        }

        // Verify internal correlation header was stripped before reaching upstream server
        assertNotNull(upstreamRequest)
        assertNull(upstreamRequest?.header(NetworkTrafficInterceptor.HEADER_INTERNAL_TAB_ID))

        // Verify persisted Room database record
        val stored = database.networkLogDao().observeByTab("tab-alpha").first()
        assertEquals(1, stored.size)
        val domain = stored.first().toDomain()
        assertEquals("POST", domain.method)
        assertEquals(201, domain.statusCode)
        assertEquals("api.example.com", domain.host)
        assertEquals("/v1/items?active=1", domain.path)
        assertEquals("OKHTTP_INTERCEPTOR", domain.captureSource)
        assertEquals("""{"name":"vulpis"}""", domain.requestBodyPreview)
        assertEquals("""{"ok":true,"id":42}""", domain.responseBodyPreview)
        assertEquals("[REDACTED]", domain.requestHeaders["Authorization"])
        assertEquals("VulpisDev", domain.requestHeaders["X-Client"])
        assertEquals("[REDACTED]", domain.responseHeaders["Set-Cookie"])
        assertEquals("trace-99", domain.responseHeaders["X-Trace-Id"])
    }

    @Test
    fun interceptLogsNetworkFailuresAndRethrowsException() = runTest {
        val trafficInterceptor = NetworkTrafficInterceptor(
            networkLogDao = database.networkLogDao(),
            shouldRecord = { true },
            persistSynchronouslyForTest = true
        )

        val failingBackend = Interceptor {
            throw IOException("Connection reset by peer")
        }

        val client = OkHttpClient.Builder()
            .addInterceptor(trafficInterceptor)
            .addInterceptor(failingBackend)
            .build()

        var caught = false
        try {
            client.newCall(
                Request.Builder()
                    .url("https://unreachable.example.com/health")
                    .header(NetworkTrafficInterceptor.HEADER_INTERNAL_TAB_ID, "tab-err")
                    .build()
            ).execute()
        } catch (e: IOException) {
            caught = true
        }

        assertTrue(caught)
        val stored = database.networkLogDao().observeByTab("tab-err").first()
        assertEquals(1, stored.size)
        assertEquals(0, stored.first().statusCode)
        assertTrue(stored.first().probeError.orEmpty().contains("Connection reset"))
    }
}
