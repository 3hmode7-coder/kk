package com.example.engine

import com.example.data.NetworkLogDao
import com.example.data.NetworkLogEntity
import com.example.data.toEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.Headers
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import okio.Buffer
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/**
 * OkHttp network traffic interceptor that captures HTTP/HTTPS requests, response headers,
 * TLS metadata, latencies, and bounded textual body previews, persisting every transaction
 * to the Room database (`network_logs`) for the developer network analysis tool.
 */
class NetworkTrafficInterceptor(
    private val networkLogDao: NetworkLogDao,
    private val shouldRecord: () -> Boolean = { true },
    private val redactSensitiveHeaders: () -> Boolean = { true },
    private val persistScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
    private val persistSynchronouslyForTest: Boolean = false
) : Interceptor {

    companion object {
        const val HEADER_INTERNAL_TAB_ID = "X-Vulpis-Internal-Tab-Id"
        const val HEADER_INTERNAL_LOG_ID = "X-Vulpis-Internal-Log-Id"
        const val HEADER_INTERNAL_SKIP_PERSIST = "X-Vulpis-Internal-Skip-Persist"

        private const val MAX_BODY_PREVIEW_BYTES = 4096L
        private const val MAX_STORED_ROWS = 500
        private const val TRIM_INTERVAL = 25

        private val SENSITIVE_HEADER_NAMES = setOf(
            "authorization",
            "proxy-authorization",
            "cookie",
            "set-cookie",
            "x-api-key",
            "x-auth-token"
        )
    }

    private val writeCounter = AtomicInteger(0)

    override fun intercept(chain: Interceptor.Chain): Response {
        val incomingRequest = chain.request()

        // Extract internal correlation tags and strip them before forwarding upstream
        val tabId = incomingRequest.header(HEADER_INTERNAL_TAB_ID).orEmpty().ifBlank { "okhttp_global" }
        val existingLogId = incomingRequest.header(HEADER_INTERNAL_LOG_ID).orEmpty()
        val skipPersist = incomingRequest.header(HEADER_INTERNAL_SKIP_PERSIST).equals("true", ignoreCase = true)

        val outboundRequest = incomingRequest.newBuilder()
            .removeHeader(HEADER_INTERNAL_TAB_ID)
            .removeHeader(HEADER_INTERNAL_LOG_ID)
            .removeHeader(HEADER_INTERNAL_SKIP_PERSIST)
            .build()

        val recordEnabled = shouldRecord() && !skipPersist
        val redact = redactSensitiveHeaders()
        val logId = existingLogId.ifBlank { UUID.randomUUID().toString() }
        val requestUrl = outboundRequest.url.toString()
        val requestHeadersMap = extractHeadersMap(outboundRequest.headers, redact)
        val requestBodyPreview = if (recordEnabled) extractRequestBodyPreview(outboundRequest) else ""
        val timestamp = System.currentTimeMillis()
        val startNs = System.nanoTime()

        try {
            val response = chain.proceed(outboundRequest)
            val durationMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNs)

            if (recordEnabled) {
                val responseHeadersMap = extractHeadersMap(response.headers, redact)
                val mimeType = response.header("Content-Type").orEmpty()
                val handshake = response.handshake

                var redirects = 0
                var prior = response.priorResponse
                while (prior != null) {
                    redirects++
                    prior = prior.priorResponse
                }

                val bodyPreviewInfo = peekResponseBodyPreview(response, mimeType)
                val contentLength = response.body?.contentLength()?.takeIf { it >= 0 }
                    ?: bodyPreviewInfo.second

                val log = NetworkRequestLog(
                    id = logId,
                    tabId = tabId,
                    url = requestUrl,
                    host = UrlUtils.extractHost(requestUrl),
                    path = UrlUtils.extractPath(requestUrl),
                    method = outboundRequest.method.uppercase(Locale.US),
                    resourceType = UrlUtils.classifyResourceType(
                        url = requestUrl,
                        acceptHeader = outboundRequest.header("Accept") ?: mimeType,
                        isMainFrame = false
                    ),
                    statusCode = response.code,
                    statusText = response.message,
                    mimeType = mimeType,
                    durationMs = durationMs,
                    sizeBytes = contentLength,
                    timestamp = timestamp,
                    isHttps = outboundRequest.isHttps,
                    isBlocked = false,
                    blockedByRule = "",
                    requestHeaders = requestHeadersMap,
                    responseHeaders = responseHeadersMap,
                    requestBodyPreview = requestBodyPreview,
                    responseBodyPreview = bodyPreviewInfo.first,
                    protocol = response.protocol.toString().uppercase(Locale.US),
                    tlsVersion = handshake?.tlsVersion?.javaName.orEmpty(),
                    cipherSuite = handshake?.cipherSuite?.javaName.orEmpty(),
                    redirectCount = redirects,
                    captureSource = "OKHTTP_INTERCEPTOR",
                    isPersisted = true,
                    isProbed = existingLogId.isNotBlank(),
                    probeError = null
                )
                persistEntity(log.toEntity())
            }

            return response
        } catch (ioe: IOException) {
            val durationMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNs)
            if (recordEnabled) {
                val errorLog = NetworkRequestLog(
                    id = logId,
                    tabId = tabId,
                    url = requestUrl,
                    host = UrlUtils.extractHost(requestUrl),
                    path = UrlUtils.extractPath(requestUrl),
                    method = outboundRequest.method.uppercase(Locale.US),
                    resourceType = UrlUtils.classifyResourceType(
                        url = requestUrl,
                        acceptHeader = outboundRequest.header("Accept"),
                        isMainFrame = false
                    ),
                    statusCode = 0,
                    statusText = "Network Error",
                    mimeType = "",
                    durationMs = durationMs,
                    sizeBytes = 0L,
                    timestamp = timestamp,
                    isHttps = outboundRequest.isHttps,
                    requestHeaders = requestHeadersMap,
                    responseHeaders = emptyMap(),
                    requestBodyPreview = requestBodyPreview,
                    responseBodyPreview = "",
                    captureSource = "OKHTTP_INTERCEPTOR",
                    isPersisted = true,
                    isProbed = existingLogId.isNotBlank(),
                    probeError = ioe.localizedMessage ?: ioe.javaClass.simpleName
                )
                persistEntity(errorLog.toEntity())
            }
            throw ioe
        }
    }

    private fun persistEntity(entity: NetworkLogEntity) {
        if (persistSynchronouslyForTest) {
            kotlinx.coroutines.runBlocking {
                networkLogDao.upsert(entity)
                if (writeCounter.incrementAndGet() % TRIM_INTERVAL == 0) {
                    networkLogDao.trimToLatest(MAX_STORED_ROWS)
                }
            }
        } else {
            persistScope.launch {
                runCatching {
                    networkLogDao.upsert(entity)
                    if (writeCounter.incrementAndGet() % TRIM_INTERVAL == 0) {
                        networkLogDao.trimToLatest(MAX_STORED_ROWS)
                    }
                }
            }
        }
    }

    private fun extractHeadersMap(headers: Headers, redact: Boolean): Map<String, String> {
        val map = linkedMapOf<String, String>()
        for (i in 0 until headers.size) {
            val name = headers.name(i)
            val rawValue = headers.value(i)
            val value = if (redact && name.lowercase(Locale.US) in SENSITIVE_HEADER_NAMES) {
                "[REDACTED]"
            } else {
                rawValue
            }
            map[name] = map[name]?.let { "$it, $value" } ?: value
        }
        return map
    }

    private fun extractRequestBodyPreview(request: Request): String {
        val body = request.body ?: return ""
        val contentType = body.contentType()?.toString().orEmpty()
        if (!isTextualMime(contentType)) {
            return "[محتوى ثنائي — ${UrlUtils.formatBytes(runCatching { body.contentLength() }.getOrNull())}]"
        }
        return runCatching {
            val buffer = Buffer()
            body.writeTo(buffer)
            val bytesToRead = minOf(buffer.size, MAX_BODY_PREVIEW_BYTES)
            val raw = buffer.readString(bytesToRead, StandardCharsets.UTF_8)
            if (redactSensitiveHeaders()) UrlUtils.redactSensitiveBodyText(raw) else raw
        }.getOrDefault("")
    }

    private fun peekResponseBodyPreview(response: Response, mimeType: String): Pair<String, Long> {
        return runCatching {
            val peeked = response.peekBody(MAX_BODY_PREVIEW_BYTES)
            val bytes = peeked.bytes()
            if (bytes.isEmpty()) {
                "" to 0L
            } else if (isTextualMime(mimeType)) {
                String(bytes, StandardCharsets.UTF_8) to bytes.size.toLong()
            } else {
                "[محتوى ثنائي — ${UrlUtils.formatBytes(bytes.size.toLong())}]" to bytes.size.toLong()
            }
        }.getOrDefault("" to 0L)
    }

    private fun isTextualMime(mime: String): Boolean {
        if (mime.isBlank()) return true
        val lower = mime.lowercase(Locale.US)
        return lower.contains("text") ||
            lower.contains("json") ||
            lower.contains("xml") ||
            lower.contains("javascript") ||
            lower.contains("x-www-form-urlencoded") ||
            lower.contains("graphql")
    }
}
