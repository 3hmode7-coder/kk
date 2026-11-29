package com.example.engine

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

data class NetworkProbeResult(
    val statusCode: Int,
    val statusText: String,
    val protocol: String,
    val tlsVersion: String,
    val cipherSuite: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val mimeType: String,
    val redirectCount: Int,
    val responseHeaders: Map<String, String>,
    val bodyPreview: String,
    val errorMessage: String? = null
)

class NetworkProbeService(
    trafficInterceptor: NetworkTrafficInterceptor? = null
) {
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .apply {
            if (trafficInterceptor != null) {
                addInterceptor(trafficInterceptor)
            }
        }
        .build()

    suspend fun probeUrl(
        url: String,
        method: String = "GET",
        tabId: String = "okhttp_probe",
        existingLogId: String? = null,
        skipPersist: Boolean = false
    ): NetworkProbeResult =
        withContext(Dispatchers.IO) {
            if (!UrlUtils.isAllowedNavigationUrl(url) || url == HOME_URL) {
                return@withContext NetworkProbeResult(
                    statusCode = 0,
                    statusText = "Unsupported scheme",
                    protocol = "",
                    tlsVersion = "",
                    cipherSuite = "",
                    durationMs = 0,
                    sizeBytes = 0,
                    mimeType = "",
                    redirectCount = 0,
                    responseHeaders = emptyMap(),
                    bodyPreview = "",
                    errorMessage = "يسمح بالفحص المباشر لروابط HTTP/HTTPS فقط."
                )
            }

            val startNs = System.nanoTime()
            try {
                val safeMethod = if (method.equals("HEAD", ignoreCase = true)) "HEAD" else "GET"
                val requestBuilder = Request.Builder()
                    .url(url)
                    .method(safeMethod, null)
                    .header("User-Agent", UrlUtils.UA_FIREFOX_ANDROID)
                    .header("Accept", "*/*")
                    .header(NetworkTrafficInterceptor.HEADER_INTERNAL_TAB_ID, tabId)

                if (!existingLogId.isNullOrBlank()) {
                    requestBuilder.header(NetworkTrafficInterceptor.HEADER_INTERNAL_LOG_ID, existingLogId)
                }
                if (skipPersist) {
                    requestBuilder.header(NetworkTrafficInterceptor.HEADER_INTERNAL_SKIP_PERSIST, "true")
                }

                client.newCall(requestBuilder.build()).execute().use { response ->
                    val durationMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNs)
                    val headersMap = linkedMapOf<String, String>()
                    for (i in 0 until response.headers.size) {
                        val name = response.headers.name(i)
                        val value = response.headers.value(i)
                        headersMap[name] = headersMap[name]?.let { "$it, $value" } ?: value
                    }

                    var redirects = 0
                    var prior = response.priorResponse
                    while (prior != null) {
                        redirects++
                        prior = prior.priorResponse
                    }

                    val handshake = response.handshake
                    val mime = response.header("Content-Type").orEmpty()
                    val bodyBytes = response.body?.bytes() ?: ByteArray(0)
                    val isTextual = mime.contains("text", ignoreCase = true) ||
                        mime.contains("json", ignoreCase = true) ||
                        mime.contains("xml", ignoreCase = true) ||
                        mime.contains("javascript", ignoreCase = true) ||
                        mime.isBlank()

                    val preview = if (isTextual && bodyBytes.isNotEmpty()) {
                        String(bodyBytes, 0, minOf(bodyBytes.size, 4096), Charsets.UTF_8)
                    } else if (bodyBytes.isNotEmpty()) {
                        "[محتوى ثنائي — ${UrlUtils.formatBytes(bodyBytes.size.toLong())}]"
                    } else {
                        ""
                    }

                    NetworkProbeResult(
                        statusCode = response.code,
                        statusText = response.message,
                        protocol = response.protocol.toString().uppercase(),
                        tlsVersion = handshake?.tlsVersion?.javaName.orEmpty(),
                        cipherSuite = handshake?.cipherSuite?.javaName.orEmpty(),
                        durationMs = durationMs,
                        sizeBytes = bodyBytes.size.toLong(),
                        mimeType = mime,
                        redirectCount = redirects,
                        responseHeaders = headersMap,
                        bodyPreview = preview
                    )
                }
            } catch (e: Exception) {
                val durationMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNs)
                NetworkProbeResult(
                    statusCode = 0,
                    statusText = "Error",
                    protocol = "",
                    tlsVersion = "",
                    cipherSuite = "",
                    durationMs = durationMs,
                    sizeBytes = 0,
                    mimeType = "",
                    redirectCount = 0,
                    responseHeaders = emptyMap(),
                    bodyPreview = "",
                    errorMessage = e.localizedMessage ?: "فشل الاتصال بالخادم"
                )
            }
        }
}
