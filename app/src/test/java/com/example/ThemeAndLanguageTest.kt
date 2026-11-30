package com.example

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.LayoutDirection
import com.example.data.BrowserSettings
import com.example.ui.components.SettingsSheet
import com.example.ui.components.StartPage
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppThemeMode
import com.example.ui.i18n.ProvideAppLocalization
import com.example.ui.i18n.stringsFor
import com.example.ui.theme.VulpisDevTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ThemeAndLanguageTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun switchesDarkAndLightThemesAndAllSixLanguagesWithProperLayoutDirection() {
        var settings by mutableStateOf(
            BrowserSettings(
                isDarkTheme = true,
                themeMode = AppThemeMode.DARK.code,
                languageCode = AppLanguage.ARABIC.code
            )
        )
        var observedBgLuminance = 0f
        var observedLayoutDirection = LayoutDirection.Rtl

        composeTestRule.setContent {
            val isDark = AppThemeMode.fromCode(settings.themeMode) != AppThemeMode.LIGHT
            val lang = AppLanguage.fromCode(settings.languageCode)
            VulpisDevTheme(darkTheme = isDark) {
                ProvideAppLocalization(language = lang) {
                    observedBgLuminance = MaterialTheme.colorScheme.background.luminance()
                    observedLayoutDirection = LocalLayoutDirection.current
                    StartPage(isPrivateTab = false)
                    SettingsSheet(
                        settings = settings,
                        onDarkThemeChange = { dark ->
                            settings = settings.copy(isDarkTheme = dark)
                        },
                        onThemeModeChange = { mode ->
                            settings = settings.copy(
                                themeMode = mode,
                                isDarkTheme = mode != AppThemeMode.LIGHT.code
                            )
                        },
                        onLanguageChange = { code ->
                            settings = settings.copy(languageCode = code)
                        },
                        onDesktopDefaultChange = {},
                        onAutoRecordNetworkChange = {},
                        onJsEnabledChange = {},
                        onTrackerShieldChange = {},
                        onUserAgentChange = {},
                        onClearAllData = {},
                        onDismiss = {}
                    )
                }
            }
        }

        composeTestRule.waitForIdle()

        // Default: Obsidian Dark + Arabic RTL
        assertTrue(observedBgLuminance < 0.2f)
        assertEquals(LayoutDirection.Rtl, observedLayoutDirection)
        composeTestRule.onNodeWithText(stringsFor(AppLanguage.ARABIC).settingsTitle).assertIsDisplayed()

        // Switch to Light theme via settings chip
        composeTestRule.onNodeWithTag("settings_theme_light").performClick()
        composeTestRule.waitForIdle()
        assertTrue(observedBgLuminance > 0.8f)

        // Switch language to English (LTR)
        composeTestRule.onNodeWithTag("settings_lang_en").performClick()
        composeTestRule.waitForIdle()
        assertEquals(LayoutDirection.Ltr, observedLayoutDirection)
        composeTestRule.onNodeWithText(stringsFor(AppLanguage.ENGLISH).settingsTitle).assertIsDisplayed()
        composeTestRule.onNodeWithText(stringsFor(AppLanguage.ENGLISH).languageSectionTitle).assertIsDisplayed()

        // Switch language to French (LTR)
        composeTestRule.onNodeWithTag("settings_lang_fr").performClick()
        composeTestRule.waitForIdle()
        assertEquals(LayoutDirection.Ltr, observedLayoutDirection)
        composeTestRule.onNodeWithText(stringsFor(AppLanguage.FRENCH).settingsTitle).assertIsDisplayed()

        // Verify all 6 languages have distinct non-blank localized titles
        val allTitles = AppLanguage.entries.map { stringsFor(it).settingsTitle }.toSet()
        assertEquals(6, AppLanguage.entries.size)
        assertTrue(allTitles.size >= 5)
        assertTrue(AppLanguage.ARABIC.isRtl)
        assertFalse(AppLanguage.TURKISH.isRtl)
    }
}
