package com.example.engine

import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.example.data.BookmarkEntity
import com.example.data.HistoryEntity
import java.util.TimeZone

enum class SearchEngine(
    val code: String,
    val displayName: String,
    val searchUrlPrefix: String
) {
    GOOGLE("GOOGLE", "Google", "https://www.google.com/search?q="),
    DUCKDUCKGO("DUCKDUCKGO", "DuckDuckGo", "https://duckduckgo.com/?q="),
    BING("BING", "Bing", "https://www.bing.com/search?q="),
    BRAVE("BRAVE", "Brave", "https://search.brave.com/search?q=");

    companion object {
        fun fromCode(code: String?): SearchEngine =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: DUCKDUCKGO
    }
}

enum class OmniboxSuggestionType {
    BOOKMARK,
    HISTORY,
    SEARCH
}

data class OmniboxSuggestion(
    val title: String,
    val subtitle: String,
    val targetInput: String,
    val type: OmniboxSuggestionType
)

object UrlUtils {
    private val ALLOWED_SCHEMES = setOf("http", "https")

    const val UA_FIREFOX_ANDROID =
        "Mozilla/5.0 (Android 14; Mobile; rv:132.0) Gecko/132.0 Firefox/132.0"
    const val UA_FIREFOX_DESKTOP =
        "Mozilla/5.0 (X11; Linux x86_64; rv:132.0) Gecko/20100101 Firefox/132.0"
    const val UA_CHROME_DESKTOP =
        "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
    const val UA_CHROME_MOBILE =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

    fun resolveUserAgent(preset: String, isDesktopMode: Boolean): String {
        if (isDesktopMode) {
            return if (preset == "FIREFOX_DESKTOP") UA_FIREFOX_DESKTOP else UA_CHROME_DESKTOP
        }
        return when (preset) {
            "FIREFOX_DESKTOP" -> UA_FIREFOX_DESKTOP
            "CHROME_MOBILE" -> UA_CHROME_MOBILE
            else -> UA_FIREFOX_ANDROID
        }
    }

    /**
     * Converts mobile-only subdomains (e.g. m.youtube.com, en.m.wikipedia.org, mobile.twitter.com)
     * into their canonical desktop URLs while keeping path, query, and fragment intact.
     */
    fun toDesktopUrl(rawUrl: String): String {
        if (!isAllowedNavigationUrl(rawUrl)) return rawUrl
        return runCatching {
            val uri = Uri.parse(rawUrl)
            val host = uri.host?.lowercase(Locale.US) ?: return rawUrl
            val desktopHost = when {
                host == "m.youtube.com" -> "www.youtube.com"
                host == "m.facebook.com" || host == "mbasic.facebook.com" || host == "touch.facebook.com" ->
                    "www.facebook.com"
                host == "mobile.twitter.com" || host == "m.twitter.com" -> "twitter.com"
                host == "mobile.x.com" || host == "m.x.com" -> "x.com"
                host.contains(".m.wikipedia.org") -> host.replace(".m.wikipedia.org", ".wikipedia.org")
                host.startsWith("m.") && host.count { it == '.' } >= 2 -> host.removePrefix("m.")
                host.startsWith("mobile.") && host.count { it == '.' } >= 2 -> host.removePrefix("mobile.")
                else -> host
            }

            val builder = uri.buildUpon()
            if (desktopHost != host) {
                val authority = if (uri.port != -1) "$desktopHost:${uri.port}" else desktopHost
                builder.encodedAuthority(authority)
            }

            // Strip YouTube mobile lock query parameter (app=m) if present
            if (desktopHost.endsWith("youtube.com") && uri.queryParameterNames.contains("app")) {
                builder.clearQuery()
                for (name in uri.queryParameterNames) {
                    if (name.equals("app", ignoreCase = true)) continue
                    for (value in uri.getQueryParameters(name)) {
                        builder.appendQueryParameter(name, value)
                    }
                }
            }

            builder.build().toString()
        }.getOrDefault(rawUrl)
    }

    fun desktopModeHeaders(isDesktopMode: Boolean, forceRefresh: Boolean = false): Map<String, String> {
        val headers = LinkedHashMap<String, String>(4)
        if (isDesktopMode) {
            headers["Sec-CH-UA-Mobile"] = "?0"
            headers["Sec-CH-UA-Platform"] = "\"Linux\""
        } else {
            headers["Sec-CH-UA-Mobile"] = "?1"
            headers["Sec-CH-UA-Platform"] = "\"Android\""
        }
        if (forceRefresh) {
            headers["Cache-Control"] = "no-cache"
            headers["Pragma"] = "no-cache"
        }
        return headers
    }

    /**
     * Converts raw omnibox input into a safe navigable http/https URL or search URL using the selected engine.
     * Blocks dangerous schemes such as file://, content://, intent://, and javascript:.
     */
    fun normalizeInputToSafeUrl(
        rawInput: String,
        searchEngine: SearchEngine = SearchEngine.DUCKDUCKGO
    ): String {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty() || trimmed.equals(HOME_URL, ignoreCase = true)) {
            return HOME_URL
        }

        val lower = trimmed.lowercase(Locale.US)
        if (lower.startsWith("javascript:") ||
            lower.startsWith("file:") ||
            lower.startsWith("content:") ||
            lower.startsWith("intent:") ||
            lower.startsWith("data:")
        ) {
            val encoded = URLEncoder.encode(trimmed, StandardCharsets.UTF_8.name())
            return "${searchEngine.searchUrlPrefix}$encoded"
        }

        if (lower.startsWith("http://") || lower.startsWith("https://")) {
            return trimmed
        }

        val looksLikeDomain = !trimmed.contains(" ") &&
            trimmed.contains(".") &&
            !trimmed.startsWith(".") &&
            !trimmed.endsWith(".")

        if (looksLikeDomain || lower.startsWith("localhost")) {
            val scheme = if (lower.startsWith("localhost")) "http://" else "https://"
            return "$scheme$trimmed"
        }

        val encoded = URLEncoder.encode(trimmed, StandardCharsets.UTF_8.name())
        return "${searchEngine.searchUrlPrefix}$encoded"
    }

    /**
     * Produces ranked autocomplete suggestions from Bookmarks, History, and direct Search query.
     */
    fun suggestOmniboxEntries(
        query: String,
        bookmarks: List<BookmarkEntity>,
        history: List<HistoryEntity>,
        searchEngine: SearchEngine,
        limit: Int = 5
    ): List<OmniboxSuggestion> {
        val trimmed = query.trim()
        if (trimmed.isEmpty() || trimmed.equals(HOME_URL, ignoreCase = true)) return emptyList()
        val q = trimmed.lowercase(Locale.ROOT)
        val seenUrls = HashSet<String>()
        val results = ArrayList<OmniboxSuggestion>(limit + 1)

        val bookmarkMatches = bookmarks
            .filter {
                it.title.lowercase(Locale.ROOT).contains(q) ||
                    it.url.lowercase(Locale.ROOT).contains(q)
            }
            .sortedByDescending {
                val lowerUrl = it.url.lowercase(Locale.ROOT)
                val lowerTitle = it.title.lowercase(Locale.ROOT)
                when {
                    lowerTitle.startsWith(q) -> 3
                    extractHost(lowerUrl).startsWith(q) -> 2
                    else -> 1
                }
            }
        for (bm in bookmarkMatches) {
            if (results.size >= limit) break
            val key = bm.url.lowercase(Locale.US)
            if (seenUrls.add(key)) {
                results.add(
                    OmniboxSuggestion(
                        title = bm.title.ifBlank { extractHost(bm.url) },
                        subtitle = bm.url,
                        targetInput = bm.url,
                        type = OmniboxSuggestionType.BOOKMARK
                    )
                )
            }
        }

        val historyMatches = history
            .filter {
                it.title.lowercase(Locale.ROOT).contains(q) ||
                    it.url.lowercase(Locale.ROOT).contains(q)
            }
            .sortedByDescending { it.visitedAt }
        for (item in historyMatches) {
            if (results.size >= limit) break
            val key = item.url.lowercase(Locale.US)
            if (seenUrls.add(key)) {
                results.add(
                    OmniboxSuggestion(
                        title = item.title.ifBlank { extractHost(item.url) },
                        subtitle = item.url,
                        targetInput = item.url,
                        type = OmniboxSuggestionType.HISTORY
                    )
                )
            }
        }

        // Always append a direct search suggestion so the user can search with 1 tap
        results.add(
            OmniboxSuggestion(
                title = trimmed,
                subtitle = searchEngine.displayName,
                targetInput = trimmed,
                type = OmniboxSuggestionType.SEARCH
            )
        )
        return results
    }

    fun isAllowedNavigationUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        if (url == HOME_URL || url == "about:blank") return true
        val scheme = runCatching { Uri.parse(url).scheme?.lowercase(Locale.US) }.getOrNull()
        return scheme in ALLOWED_SCHEMES
    }

    fun extractHost(url: String): String {
        if (url == HOME_URL) return "vulpis://home"
        return runCatching { Uri.parse(url).host.orEmpty() }
            .getOrDefault("")
            .ifBlank { url.take(40) }
    }

    fun extractPath(url: String): String {
        return runCatching {
            val uri = Uri.parse(url)
            val path = uri.encodedPath.orEmpty().ifBlank { "/" }
            val query = uri.encodedQuery
            if (query.isNullOrBlank()) path else "$path?$query"
        }.getOrDefault("/")
    }

    fun classifyResourceType(
        url: String,
        acceptHeader: String?,
        isMainFrame: Boolean
    ): String {
        if (isMainFrame) return "Document"
        val cleanPath = runCatching { Uri.parse(url).path.orEmpty().lowercase(Locale.US) }
            .getOrDefault("")
        val accept = acceptHeader.orEmpty().lowercase(Locale.US)
        return when {
            cleanPath.endsWith(".js") || cleanPath.endsWith(".mjs") || accept.contains("javascript") -> "Script"
            cleanPath.endsWith(".css") || accept.contains("text/css") -> "Stylesheet"
            cleanPath.endsWith(".png") || cleanPath.endsWith(".jpg") || cleanPath.endsWith(".jpeg") ||
                cleanPath.endsWith(".webp") || cleanPath.endsWith(".gif") || cleanPath.endsWith(".svg") ||
                cleanPath.endsWith(".ico") || accept.contains("image/") -> "Image"
            cleanPath.endsWith(".woff") || cleanPath.endsWith(".woff2") || cleanPath.endsWith(".ttf") ||
                cleanPath.endsWith(".otf") -> "Font"
            cleanPath.endsWith(".json") || accept.contains("application/json") -> "XHR/Fetch"
            cleanPath.endsWith(".mp4") || cleanPath.endsWith(".webm") || cleanPath.endsWith(".m3u8") -> "Media"
            accept.contains("text/html") -> "Document"
            else -> "Other"
        }
    }

    fun matchesExtensionPattern(url: String, pattern: String): Boolean {
        val trimmed = pattern.trim()
        if (trimmed.isEmpty() || trimmed == "*" || trimmed == "<all_urls>") return true
        val host = extractHost(url).lowercase(Locale.US)
        val lowerUrl = url.lowercase(Locale.US)
        return trimmed.split(",", ";", "\n")
            .map { it.trim().lowercase(Locale.US) }
            .filter { it.isNotEmpty() }
            .any { rule ->
                when {
                    rule == "*" -> true
                    rule.startsWith("*.") -> {
                        val suffix = rule.removePrefix("*.")
                        host == suffix || host.endsWith(".$suffix")
                    }
                    else -> host.contains(rule) || lowerUrl.contains(rule)
                }
            }
    }

    fun formatBytes(bytes: Long?): String {
        if (bytes == null || bytes < 0) return "—"
        return when {
            bytes < 1024 -> "${bytes} B"
            bytes < 1024 * 1024 -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
            else -> String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
        }
    }

    fun buildCurlCommand(log: NetworkRequestLog): String {
        val sb = StringBuilder()
        sb.append("curl -X ").append(log.method)
        log.requestHeaders.forEach { (key, value) ->
            val safeVal = value.replace("'", "'\\''")
            sb.append(" \\\n  -H '").append(key).append(": ").append(safeVal).append("'")
        }
        if (log.requestBodyPreview.isNotBlank()) {
            val safeBody = log.requestBodyPreview.replace("'", "'\\''")
            sb.append(" \\\n  --data-raw '").append(safeBody).append("'")
        }
        val safeUrl = log.url.replace("'", "'\\''")
        sb.append(" \\\n  '").append(safeUrl).append("'")
        return sb.toString()
    }

    fun formatNetworkLogAsText(log: NetworkRequestLog): String {
        val sb = StringBuilder()
        val statusText = when {
            log.isBlocked -> "BLOCKED (${log.blockedByRule.ifBlank { "Shield" }})"
            log.statusCode != null && log.statusCode > 0 -> "${log.statusCode} ${log.statusText}".trim()
            log.probeError != null -> "ERROR: ${log.probeError}"
            else -> "PENDING"
        }
        sb.appendLine("${log.method} ${log.url}")
        sb.appendLine("Status: $statusText")
        sb.appendLine("Type: ${log.resourceType} | Source: ${log.captureSource}")
        if (log.protocol.isNotBlank() || log.tlsVersion.isNotBlank()) {
            sb.appendLine("Protocol: ${log.protocol.ifBlank { "-" }} | TLS: ${log.tlsVersion.ifBlank { "-" }}")
        }
        sb.appendLine("Duration: ${log.durationMs?.let { "${it} ms" } ?: "—"} | Size: ${formatBytes(log.sizeBytes)}")
        if (log.requestHeaders.isNotEmpty()) {
            sb.appendLine("\n--- Request Headers ---")
            log.requestHeaders.forEach { (k, v) -> sb.appendLine("$k: $v") }
        }
        if (log.responseHeaders.isNotEmpty()) {
            sb.appendLine("\n--- Response Headers ---")
            log.responseHeaders.forEach { (k, v) -> sb.appendLine("$k: $v") }
        }
        if (log.requestBodyPreview.isNotBlank()) {
            sb.appendLine("\n--- Request Body ---")
            sb.appendLine(log.requestBodyPreview)
        }
        if (log.responseBodyPreview.isNotBlank()) {
            sb.appendLine("\n--- Response Preview ---")
            sb.appendLine(log.responseBodyPreview)
        }
        return sb.toString().trim()
    }

    fun formatNetworkLogsSummary(logs: List<NetworkRequestLog>): String {
        if (logs.isEmpty()) return ""
        return logs.joinToString(separator = "\n") { log ->
            val status = when {
                log.isBlocked -> "BLOCKED"
                log.statusCode != null && log.statusCode > 0 -> log.statusCode.toString()
                log.probeError != null -> "ERR"
                else -> "REQ"
            }
            val duration = log.durationMs?.let { "${it}ms" } ?: "-"
            val size = formatBytes(log.sizeBytes)
            "[$status] ${log.method} ${log.url} ($duration | $size | ${log.resourceType})"
        }
    }

    fun prettyPrintJsonIfPossible(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return raw
        return runCatching {
            when {
                trimmed.startsWith("{") -> JSONObject(trimmed).toString(2)
                trimmed.startsWith("[") -> JSONArray(trimmed).toString(2)
                else -> raw
            }
        }.getOrDefault(raw)
    }

    fun parseHeadersText(raw: String): Map<String, String> {
        val result = linkedMapOf<String, String>()
        raw.lines().forEach { line ->
            val idx = line.indexOf(':')
            if (idx > 0) {
                val key = line.substring(0, idx).trim()
                val value = line.substring(idx + 1).trim()
                if (key.isNotEmpty()) {
                    result[key] = value
                }
            }
        }
        return result
    }

    fun buildHarExportJson(logs: List<NetworkRequestLog>): String {
        val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val entries = JSONArray()
        logs.forEach { log ->
            val reqHeadersArr = JSONArray()
            log.requestHeaders.forEach { (k, v) ->
                reqHeadersArr.put(JSONObject().put("name", k).put("value", v))
            }
            val respHeadersArr = JSONArray()
            log.responseHeaders.forEach { (k, v) ->
                respHeadersArr.put(JSONObject().put("name", k).put("value", v))
            }
            val requestObj = JSONObject()
                .put("method", log.method)
                .put("url", log.url)
                .put("httpVersion", log.protocol.ifBlank { "HTTP/1.1" })
                .put("headers", reqHeadersArr)
                .put("bodySize", log.requestBodyPreview.length)
            if (log.requestBodyPreview.isNotBlank()) {
                requestObj.put(
                    "postData",
                    JSONObject()
                        .put("mimeType", log.requestHeaders["Content-Type"] ?: "text/plain")
                        .put("text", log.requestBodyPreview)
                )
            }

            val responseObj = JSONObject()
                .put("status", log.statusCode ?: 0)
                .put("statusText", log.statusText)
                .put("httpVersion", log.protocol.ifBlank { "HTTP/1.1" })
                .put("headers", respHeadersArr)
                .put(
                    "content",
                    JSONObject()
                        .put("size", log.sizeBytes ?: log.responseBodyPreview.length.toLong())
                        .put("mimeType", log.mimeType.ifBlank { "application/octet-stream" })
                        .put("text", log.responseBodyPreview)
                )
                .put("bodySize", log.sizeBytes ?: -1)

            val entryObj = JSONObject()
                .put("startedDateTime", isoFormat.format(Date(log.timestamp)))
                .put("time", log.durationMs ?: 0L)
                .put("request", requestObj)
                .put("response", responseObj)
                .put("comment", "source=${log.captureSource}; type=${log.resourceType}; blocked=${log.isBlocked}")
            entries.put(entryObj)
        }

        val root = JSONObject().put(
            "log",
            JSONObject()
                .put("version", "1.2")
                .put(
                    "creator",
                    JSONObject()
                        .put("name", "Vulpis Dev")
                        .put("version", "1.0")
                )
                .put("entries", entries)
        )
        return root.toString(2)
    }

    private val SENSITIVE_JSON_FIELD_REGEX = Regex(
        pattern = """"(password|passwd|pwd|secret|token|access_token|refresh_token|api_key|apikey|client_secret|authorization)"\s*:\s*"[^"]*"""",
        option = RegexOption.IGNORE_CASE
    )
    private val SENSITIVE_FORM_FIELD_REGEX = Regex(
        pattern = """(?i)(^|&)(password|passwd|pwd|secret|token|access_token|refresh_token|api_key|apikey|client_secret)=([^&]*)"""
    )

    /**
     * Masks password, secret, and token fields in JSON or URL-encoded bodies before persistence/export.
     */
    fun redactSensitiveBodyText(raw: String): String {
        if (raw.isBlank()) return raw
        val pass1 = SENSITIVE_JSON_FIELD_REGEX.replace(raw) { match ->
            """"${match.groupValues[1]}": "[REDACTED]""""
        }
        return SENSITIVE_FORM_FIELD_REGEX.replace(pass1) { match ->
            "${match.groupValues[1]}${match.groupValues[2]}=[REDACTED]"
        }
    }

    /**
     * Parses `key=value` lines and appends them cleanly to an http/https URL.
     */
    fun appendQueryParams(baseUrl: String, paramsText: String): String {
        val trimmedBase = baseUrl.trim()
        if (paramsText.isBlank()) return trimmedBase
        val pairs = paramsText.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .mapNotNull { line ->
                val idx = line.indexOf('=')
                if (idx > 0) {
                    val key = line.substring(0, idx).trim()
                    val value = line.substring(idx + 1).trim()
                    if (key.isNotEmpty()) key to value else null
                } else null
            }
        if (pairs.isEmpty()) return trimmedBase

        val encodedPairs = pairs.joinToString("&") { (k, v) ->
            "${URLEncoder.encode(k, StandardCharsets.UTF_8.name())}=${URLEncoder.encode(v, StandardCharsets.UTF_8.name())}"
        }
        val separator = if (trimmedBase.contains("?")) {
            if (trimmedBase.endsWith("?") || trimmedBase.endsWith("&")) "" else "&"
        } else {
            "?"
        }
        return "$trimmedBase$separator$encodedPairs"
    }

    fun formatConsoleLogsAsText(logs: List<ConsoleLogEntry>): String {
        if (logs.isEmpty()) return ""
        val timeFmt = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)
        return logs.joinToString("\n\n") { entry ->
            val ts = timeFmt.format(Date(entry.timestamp))
            val header = "[$ts] [${entry.severity.name}] ${entry.message}"
            val src = if (entry.source.isNotBlank()) "\n  at ${entry.source}:${entry.lineNumber}" else ""
            val stack = if (entry.stackTrace.isNotBlank()) "\n${entry.stackTrace}" else ""
            header + src + stack
        }
    }

    fun formatCodePretty(code: String, kind: SourceKind): String {
        if (code.isBlank()) return code
        return when (kind) {
            SourceKind.JSON -> prettyPrintJsonIfPossible(code)
            SourceKind.CSS -> code
                .replace(Regex("\\s*\\{\\s*"), " {\n  ")
                .replace(Regex(";\\s*"), ";\n  ")
                .replace(Regex("\\s*\\}\\s*"), "\n}\n\n")
                .replace(Regex("  \\n\\}"), "}")
                .trim()
            SourceKind.HTML -> code
                .replace(Regex("><"), ">\n<")
                .trim()
            SourceKind.JS -> code
                .replace(Regex(";\\s*(?=[^\\n])"), ";\n")
                .trim()
        }
    }
}
