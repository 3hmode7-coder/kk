package com.example.engine

import android.net.Uri
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale

object UrlUtils {
    private val ALLOWED_SCHEMES = setOf("http", "https")

    const val UA_FIREFOX_ANDROID =
        "Mozilla/5.0 (Android 14; Mobile; rv:132.0) Gecko/132.0 Firefox/132.0"
    const val UA_FIREFOX_DESKTOP =
        "Mozilla/5.0 (X11; Linux x86_64; rv:132.0) Gecko/20100101 Firefox/132.0"
    const val UA_CHROME_MOBILE =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Mobile Safari/537.36"

    fun resolveUserAgent(preset: String, isDesktopMode: Boolean): String {
        if (isDesktopMode) return UA_FIREFOX_DESKTOP
        return when (preset) {
            "FIREFOX_DESKTOP" -> UA_FIREFOX_DESKTOP
            "CHROME_MOBILE" -> UA_CHROME_MOBILE
            else -> UA_FIREFOX_ANDROID
        }
    }

    /**
     * Converts raw omnibox input into a safe navigable http/https URL or DuckDuckGo search URL.
     * Blocks dangerous schemes such as file://, content://, intent://, and javascript:.
     */
    fun normalizeInputToSafeUrl(rawInput: String): String {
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
            return "https://duckduckgo.com/?q=$encoded"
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
        return "https://duckduckgo.com/?q=$encoded"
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
}
