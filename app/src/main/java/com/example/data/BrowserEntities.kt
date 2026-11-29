package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.engine.NetworkRequestLog
import org.json.JSONObject

@Entity(tableName = "extensions")
data class BrowserExtensionEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val version: String,
    val author: String,
    val category: String,
    val iconKey: String,
    val urlPattern: String = "*",
    val jsCode: String = "",
    val cssCode: String = "",
    val blockedDomainsCsv: String = "",
    val isEnabled: Boolean = true,
    val isBuiltIn: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val url: String,
    val category: String = "عام",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "history")
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val url: String,
    val visitedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "network_logs",
    indices = [
        Index(value = ["tabId"]),
        Index(value = ["timestamp"])
    ]
)
data class NetworkLogEntity(
    @PrimaryKey val id: String,
    val tabId: String,
    val url: String,
    val host: String,
    val path: String,
    val method: String,
    val resourceType: String,
    val statusCode: Int?,
    val statusText: String,
    val mimeType: String,
    val durationMs: Long?,
    val sizeBytes: Long?,
    val timestamp: Long,
    val isHttps: Boolean,
    val isBlocked: Boolean,
    val blockedByRule: String,
    val requestHeadersJson: String,
    val responseHeadersJson: String,
    val requestBodyPreview: String,
    val responseBodyPreview: String,
    val protocol: String,
    val tlsVersion: String,
    val cipherSuite: String,
    val redirectCount: Int,
    val captureSource: String,
    val isProbed: Boolean,
    val probeError: String?
)

@Entity(
    tableName = "downloads",
    indices = [Index(value = ["createdAt"])]
)
data class DownloadEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val downloadManagerId: Long = -1L,
    val fileName: String,
    val url: String,
    val mimeType: String = "",
    val sizeBytes: Long = -1L,
    val status: String = "COMPLETED",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "site_permissions")
data class SitePermissionEntity(
    @PrimaryKey val host: String,
    val allowJavaScript: Boolean = true,
    val allowCookies: Boolean = true,
    val allowMedia: Boolean = false,
    val allowLocation: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "saved_sessions",
    indices = [Index(value = ["savedAt"])]
)
data class SavedSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val tabCount: Int,
    val tabsJson: String,
    val activeIndex: Int = 0,
    val savedAt: Long = System.currentTimeMillis()
)

fun NetworkLogEntity.toDomain(): NetworkRequestLog = NetworkRequestLog(
    id = id,
    tabId = tabId,
    url = url,
    host = host,
    path = path,
    method = method,
    resourceType = resourceType,
    statusCode = statusCode,
    statusText = statusText,
    mimeType = mimeType,
    durationMs = durationMs,
    sizeBytes = sizeBytes,
    timestamp = timestamp,
    isHttps = isHttps,
    isBlocked = isBlocked,
    blockedByRule = blockedByRule,
    requestHeaders = deserializeHeadersMap(requestHeadersJson),
    responseHeaders = deserializeHeadersMap(responseHeadersJson),
    requestBodyPreview = requestBodyPreview,
    responseBodyPreview = responseBodyPreview,
    protocol = protocol,
    tlsVersion = tlsVersion,
    cipherSuite = cipherSuite,
    redirectCount = redirectCount,
    captureSource = captureSource,
    isPersisted = true,
    isProbed = isProbed,
    probeError = probeError
)

fun NetworkRequestLog.toEntity(): NetworkLogEntity = NetworkLogEntity(
    id = id,
    tabId = tabId,
    url = url,
    host = host,
    path = path,
    method = method,
    resourceType = resourceType,
    statusCode = statusCode,
    statusText = statusText,
    mimeType = mimeType,
    durationMs = durationMs,
    sizeBytes = sizeBytes,
    timestamp = timestamp,
    isHttps = isHttps,
    isBlocked = isBlocked,
    blockedByRule = blockedByRule,
    requestHeadersJson = serializeHeadersMap(requestHeaders),
    responseHeadersJson = serializeHeadersMap(responseHeaders),
    requestBodyPreview = requestBodyPreview.take(4096),
    responseBodyPreview = responseBodyPreview.take(4096),
    protocol = protocol,
    tlsVersion = tlsVersion,
    cipherSuite = cipherSuite,
    redirectCount = redirectCount,
    captureSource = captureSource,
    isProbed = isProbed,
    probeError = probeError
)

internal fun serializeHeadersMap(headers: Map<String, String>): String {
    if (headers.isEmpty()) return "{}"
    val obj = JSONObject()
    headers.forEach { (key, value) ->
        obj.put(key, value)
    }
    return obj.toString()
}

internal fun deserializeHeadersMap(rawJson: String): Map<String, String> {
    if (rawJson.isBlank() || rawJson == "{}") return emptyMap()
    return runCatching {
        val obj = JSONObject(rawJson)
        val result = linkedMapOf<String, String>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            result[key] = obj.optString(key)
        }
        result
    }.getOrDefault(emptyMap())
}
