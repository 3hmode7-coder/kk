package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.vulpisDataStore by preferencesDataStore(name = "vulpis_dev_prefs")

data class BrowserSettings(
    val isDarkTheme: Boolean = true,
    val themeMode: String = "DARK",
    val languageCode: String = "ar",
    val searchEngine: String = "DUCKDUCKGO",
    val wallpaper: String = "AURORA",
    val vpnDnsProfile: String = "CLOUDFLARE",
    val vpnProxyHost: String = "",
    val vpnProxyPort: String = "",
    val defaultDesktopMode: Boolean = false,
    val autoRecordNetwork: Boolean = true,
    val javaScriptEnabled: Boolean = true,
    val trackerShieldEnabled: Boolean = true,
    val userAgentPreset: String = "FIREFOX_ANDROID"
)

class BrowserPreferences(private val context: Context) {
    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val SEARCH_ENGINE = stringPreferencesKey("search_engine")
        val WALLPAPER = stringPreferencesKey("browser_wallpaper")
        val VPN_DNS_PROFILE = stringPreferencesKey("vpn_dns_profile")
        val VPN_PROXY_HOST = stringPreferencesKey("vpn_proxy_host")
        val VPN_PROXY_PORT = stringPreferencesKey("vpn_proxy_port")
        val DESKTOP_MODE = booleanPreferencesKey("default_desktop_mode")
        val AUTO_RECORD_NETWORK = booleanPreferencesKey("auto_record_network")
        val JS_ENABLED = booleanPreferencesKey("js_enabled")
        val TRACKER_SHIELD = booleanPreferencesKey("tracker_shield_enabled")
        val USER_AGENT_PRESET = stringPreferencesKey("user_agent_preset")
    }

    val settingsFlow: Flow<BrowserSettings> = context.vulpisDataStore.data.map { prefs ->
        val legacyDark = prefs[Keys.DARK_THEME] ?: true
        val resolvedThemeMode = prefs[Keys.THEME_MODE] ?: if (legacyDark) "DARK" else "LIGHT"
        BrowserSettings(
            isDarkTheme = resolvedThemeMode != "LIGHT",
            themeMode = resolvedThemeMode,
            languageCode = prefs[Keys.LANGUAGE_CODE] ?: "ar",
            searchEngine = prefs[Keys.SEARCH_ENGINE] ?: "DUCKDUCKGO",
            wallpaper = prefs[Keys.WALLPAPER] ?: "AURORA",
            vpnDnsProfile = prefs[Keys.VPN_DNS_PROFILE] ?: "CLOUDFLARE",
            vpnProxyHost = prefs[Keys.VPN_PROXY_HOST] ?: "",
            vpnProxyPort = prefs[Keys.VPN_PROXY_PORT] ?: "",
            defaultDesktopMode = prefs[Keys.DESKTOP_MODE] ?: false,
            autoRecordNetwork = prefs[Keys.AUTO_RECORD_NETWORK] ?: true,
            javaScriptEnabled = prefs[Keys.JS_ENABLED] ?: true,
            trackerShieldEnabled = prefs[Keys.TRACKER_SHIELD] ?: true,
            userAgentPreset = prefs[Keys.USER_AGENT_PRESET] ?: "FIREFOX_ANDROID"
        )
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.vulpisDataStore.edit {
            it[Keys.DARK_THEME] = enabled
            it[Keys.THEME_MODE] = if (enabled) "DARK" else "LIGHT"
        }
    }

    suspend fun setThemeMode(mode: String) {
        val normalized = when (mode.uppercase()) {
            "LIGHT" -> "LIGHT"
            "SYSTEM" -> "SYSTEM"
            else -> "DARK"
        }
        context.vulpisDataStore.edit {
            it[Keys.THEME_MODE] = normalized
            if (normalized != "SYSTEM") {
                it[Keys.DARK_THEME] = normalized == "DARK"
            }
        }
    }

    suspend fun setLanguageCode(code: String) {
        context.vulpisDataStore.edit {
            it[Keys.LANGUAGE_CODE] = code.lowercase()
        }
    }

    suspend fun setSearchEngine(engineCode: String) {
        context.vulpisDataStore.edit {
            it[Keys.SEARCH_ENGINE] = engineCode.uppercase()
        }
    }

    suspend fun setWallpaper(wallpaperCode: String) {
        context.vulpisDataStore.edit {
            it[Keys.WALLPAPER] = wallpaperCode.uppercase()
        }
    }

    suspend fun setVpnDnsProfile(profileCode: String) {
        context.vulpisDataStore.edit {
            it[Keys.VPN_DNS_PROFILE] = profileCode.uppercase()
        }
    }

    suspend fun setVpnProxyConfig(host: String, port: String) {
        context.vulpisDataStore.edit {
            it[Keys.VPN_PROXY_HOST] = host.trim()
            it[Keys.VPN_PROXY_PORT] = port.trim()
        }
    }

    suspend fun setDefaultDesktopMode(enabled: Boolean) {
        context.vulpisDataStore.edit { it[Keys.DESKTOP_MODE] = enabled }
    }

    suspend fun setAutoRecordNetwork(enabled: Boolean) {
        context.vulpisDataStore.edit { it[Keys.AUTO_RECORD_NETWORK] = enabled }
    }

    suspend fun setJavaScriptEnabled(enabled: Boolean) {
        context.vulpisDataStore.edit { it[Keys.JS_ENABLED] = enabled }
    }

    suspend fun setTrackerShieldEnabled(enabled: Boolean) {
        context.vulpisDataStore.edit { it[Keys.TRACKER_SHIELD] = enabled }
    }

    suspend fun setUserAgentPreset(preset: String) {
        context.vulpisDataStore.edit { it[Keys.USER_AGENT_PRESET] = preset }
    }
}
