package com.example.data

import com.example.engine.BuiltInExtensionsCatalog
import com.example.engine.NetworkRequestLog
import com.example.engine.UrlUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger

class BrowserRepository(
    private val database: VulpisDatabase,
    private val preferences: BrowserPreferences
) {
    private val extensionDao = database.extensionDao()
    private val bookmarkDao = database.bookmarkDao()
    private val historyDao = database.historyDao()
    val networkLogDao: NetworkLogDao = database.networkLogDao()
    private val downloadDao = database.downloadDao()
    private val sitePermissionDao = database.sitePermissionDao()
    private val savedSessionDao = database.savedSessionDao()

    private val networkWriteCounter = AtomicInteger(0)

    val extensions: Flow<List<BrowserExtensionEntity>> = extensionDao.observeAll()
    val bookmarks: Flow<List<BookmarkEntity>> = bookmarkDao.observeAll()
    val history: Flow<List<HistoryEntity>> = historyDao.observeRecent()
    val downloads: Flow<List<DownloadEntity>> = downloadDao.observeAll()
    val sitePermissions: Flow<List<SitePermissionEntity>> = sitePermissionDao.observeAll()
    val savedSessions: Flow<List<SavedSessionEntity>> = savedSessionDao.observeAll()
    val settings: Flow<BrowserSettings> = preferences.settingsFlow

    val persistedNetworkLogs: Flow<List<NetworkRequestLog>> = networkLogDao.observeRecent(400)
        .map { entities -> entities.map { it.toDomain() } }

    fun observeFilteredNetworkLogs(query: String): Flow<List<NetworkRequestLog>> =
        networkLogDao.observeFiltered(query.trim(), 400)
            .map { entities -> entities.map { it.toDomain() } }

    suspend fun ensureSeeded() {
        if (extensionDao.count() == 0) {
            extensionDao.insertAllIgnore(BuiltInExtensionsCatalog.defaultExtensions())
        }
        if (bookmarkDao.count() == 0) {
            bookmarkDao.insertAll(defaultDeveloperBookmarks())
        }
    }

    suspend fun saveNetworkLog(log: NetworkRequestLog) {
        val sanitized = sanitizeNetworkLog(log)
        networkLogDao.upsert(sanitized.toEntity())
        if (networkWriteCounter.incrementAndGet() % 25 == 0) {
            networkLogDao.trimToLatest(500)
        }
    }

    suspend fun saveNetworkLogsBatch(logs: List<NetworkRequestLog>) {
        if (logs.isEmpty()) return
        val entities = logs.map { sanitizeNetworkLog(it).toEntity() }
        networkLogDao.upsertAll(entities)
        if (networkWriteCounter.addAndGet(entities.size) >= 40) {
            networkWriteCounter.set(0)
            networkLogDao.trimToLatest(500)
        }
    }

    private fun sanitizeNetworkLog(log: NetworkRequestLog): NetworkRequestLog = log.copy(
        requestHeaders = redactSensitiveHeaders(log.requestHeaders),
        responseHeaders = redactSensitiveHeaders(log.responseHeaders),
        requestBodyPreview = UrlUtils.redactSensitiveBodyText(log.requestBodyPreview),
        isPersisted = true
    )

    suspend fun clearNetworkLogsForTab(tabId: String) {
        networkLogDao.deleteByTab(tabId)
    }

    suspend fun clearAllNetworkLogs() {
        networkLogDao.clearAll()
    }

    suspend fun toggleExtension(id: String, enabled: Boolean) {
        extensionDao.setEnabled(id, enabled)
    }

    suspend fun saveExtension(extension: BrowserExtensionEntity) {
        extensionDao.upsert(extension)
    }

    suspend fun deleteCustomExtension(id: String) {
        extensionDao.deleteCustom(id)
    }

    suspend fun toggleBookmark(title: String, url: String): Boolean {
        val existing = bookmarkDao.findByUrl(url)
        return if (existing != null) {
            bookmarkDao.deleteByUrl(url)
            false
        } else {
            bookmarkDao.insert(
                BookmarkEntity(
                    title = title.ifBlank { url },
                    url = url,
                    category = "مفضلة"
                )
            )
            true
        }
    }

    suspend fun deleteBookmark(id: Long) {
        bookmarkDao.deleteById(id)
    }

    suspend fun recordVisit(title: String, url: String) {
        if (url.startsWith("http://") || url.startsWith("https://")) {
            historyDao.insert(
                HistoryEntity(
                    title = title.ifBlank { url },
                    url = url,
                    visitedAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun deleteHistoryItem(id: Long) = historyDao.deleteById(id)
    suspend fun clearHistory() = historyDao.clearAll()

    // Downloads management
    suspend fun recordDownload(entity: DownloadEntity): Long = downloadDao.insert(entity)
    suspend fun updateDownloadStatus(id: Long, status: String) = downloadDao.updateStatus(id, status)
    suspend fun deleteDownload(id: Long) = downloadDao.deleteById(id)
    suspend fun clearDownloads() = downloadDao.clearAll()

    // Site permissions management
    suspend fun getSitePermission(host: String): SitePermissionEntity? =
        sitePermissionDao.getByHost(host.lowercase(Locale.US))

    suspend fun upsertSitePermission(permission: SitePermissionEntity) {
        sitePermissionDao.upsert(
            permission.copy(
                host = permission.host.trim().lowercase(Locale.US),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteSitePermission(host: String) =
        sitePermissionDao.deleteByHost(host.lowercase(Locale.US))

    suspend fun clearSitePermissions() = sitePermissionDao.clearAll()

    // Saved tab sessions
    suspend fun saveSession(session: SavedSessionEntity): Long = savedSessionDao.insert(session)
    suspend fun deleteSession(id: Long) = savedSessionDao.deleteById(id)

    suspend fun setDarkTheme(enabled: Boolean) = preferences.setDarkTheme(enabled)
    suspend fun setThemeMode(mode: String) = preferences.setThemeMode(mode)
    suspend fun setLanguageCode(code: String) = preferences.setLanguageCode(code)
    suspend fun setSearchEngine(engineCode: String) = preferences.setSearchEngine(engineCode)
    suspend fun setWallpaper(wallpaperCode: String) = preferences.setWallpaper(wallpaperCode)
    suspend fun setVpnDnsProfile(profileCode: String) = preferences.setVpnDnsProfile(profileCode)
    suspend fun setVpnProxyConfig(host: String, port: String) = preferences.setVpnProxyConfig(host, port)
    suspend fun setDefaultDesktopMode(enabled: Boolean) = preferences.setDefaultDesktopMode(enabled)
    suspend fun setAutoRecordNetwork(enabled: Boolean) = preferences.setAutoRecordNetwork(enabled)
    suspend fun setJavaScriptEnabled(enabled: Boolean) = preferences.setJavaScriptEnabled(enabled)
    suspend fun setTrackerShieldEnabled(enabled: Boolean) = preferences.setTrackerShieldEnabled(enabled)
    suspend fun setUserAgentPreset(preset: String) = preferences.setUserAgentPreset(preset)

    private fun redactSensitiveHeaders(headers: Map<String, String>): Map<String, String> {
        if (headers.isEmpty()) return headers
        val sensitive = setOf(
            "authorization",
            "proxy-authorization",
            "cookie",
            "set-cookie",
            "x-api-key",
            "x-auth-token",
            "api-key",
            "x-access-token"
        )
        return headers.mapValues { (key, value) ->
            if (key.lowercase(Locale.US) in sensitive) "[REDACTED]" else value
        }
    }

    private fun defaultDeveloperBookmarks(): List<BookmarkEntity> = listOf(
        BookmarkEntity(
            title = "MDN Web Docs",
            url = "https://developer.mozilla.org",
            category = "توثيق"
        ),
        BookmarkEntity(
            title = "GitHub",
            url = "https://github.com",
            category = "برمجة"
        ),
        BookmarkEntity(
            title = "HTTPBin API Inspector",
            url = "https://httpbin.org/get",
            category = "اختبار الشبكة"
        ),
        BookmarkEntity(
            title = "JSONPlaceholder API",
            url = "https://jsonplaceholder.typicode.com/posts/1",
            category = "JSON"
        ),
        BookmarkEntity(
            title = "ويكيبيديا العربية",
            url = "https://ar.wikipedia.org",
            category = "معرفة"
        ),
        BookmarkEntity(
            title = "Example Domain",
            url = "https://example.com",
            category = "اختبار"
        )
    )
}
