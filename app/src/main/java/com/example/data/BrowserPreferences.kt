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
    val defaultDesktopMode: Boolean = false,
    val autoRecordNetwork: Boolean = true,
    val javaScriptEnabled: Boolean = true,
    val trackerShieldEnabled: Boolean = true,
    val userAgentPreset: String = "FIREFOX_ANDROID"
)

class BrowserPreferences(private val context: Context) {
    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val DESKTOP_MODE = booleanPreferencesKey("default_desktop_mode")
        val AUTO_RECORD_NETWORK = booleanPreferencesKey("auto_record_network")
        val JS_ENABLED = booleanPreferencesKey("js_enabled")
        val TRACKER_SHIELD = booleanPreferencesKey("tracker_shield_enabled")
        val USER_AGENT_PRESET = stringPreferencesKey("user_agent_preset")
    }

    val settingsFlow: Flow<BrowserSettings> = context.vulpisDataStore.data.map { prefs ->
        BrowserSettings(
            isDarkTheme = prefs[Keys.DARK_THEME] ?: true,
            defaultDesktopMode = prefs[Keys.DESKTOP_MODE] ?: false,
            autoRecordNetwork = prefs[Keys.AUTO_RECORD_NETWORK] ?: true,
            javaScriptEnabled = prefs[Keys.JS_ENABLED] ?: true,
            trackerShieldEnabled = prefs[Keys.TRACKER_SHIELD] ?: true,
            userAgentPreset = prefs[Keys.USER_AGENT_PRESET] ?: "FIREFOX_ANDROID"
        )
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.vulpisDataStore.edit { it[Keys.DARK_THEME] = enabled }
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
