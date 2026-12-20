package com.mori.feature.settings.impl

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.mori.core.designsystem.MoriTheme
import com.mori.core.model.ColorSchemeChoice
import com.mori.core.model.DisplayFilter
import com.mori.core.model.MotionStyle
import com.mori.core.model.PageFit
import com.mori.core.model.ReaderPreferences
import com.mori.core.model.ReadingDirection
import com.mori.core.model.StorageUsage
import com.mori.core.model.ThemeMode
import com.mori.core.model.ThemePreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Second parity ring for settings expressive UI: slider value formatting at
 * range extremes, every category rendering under extreme prefs, and action
 * dispatch / selection parity for motion, toggles, and theme.
 *
 * Complements [SettingsScreenTest] without touching sources.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SettingsExpressiveParityTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun setScreen(
        theme: ThemePreferences = ThemePreferences(),
        reader: ReaderPreferences = ReaderPreferences(),
        motion: MotionStyle = MotionStyle.EXPRESSIVE,
        appLock: Boolean = false,
        onAction: (SettingsAction) -> Unit = {},
    ) {
        composeTestRule.setContent {
            MoriTheme(expressiveMotion = false) {
                SettingsContent(
                    theme = theme,
                    reader = reader,
                    motion = motion,
                    storage = StorageUsage(comicCount = 2, libraryBytes = 2048L, coversBytes = 512L),
                    appLock = appLock,
                    onAction = onAction,
                    appVersion = "9.9.9-t10",
                )
            }
        }
    }

    private fun openCategory(category: SettingsCategory) {
        composeTestRule.onNodeWithTag(SettingsTestTags.categoryFor(category)).performScrollTo()
        composeTestRule.onNodeWithTag(SettingsTestTags.categoryFor(category)).performClick()
    }

    @Test
    fun `defaults match the parity baseline`() {
        val state = SettingsUiState.Ready(
            theme = ThemePreferences(),
            reader = ReaderPreferences(),
            motion = MotionStyle.EXPRESSIVE,
            storage = null,
        )
        assertEquals(ThemeMode.SYSTEM, state.theme.mode)
        assertEquals(MotionStyle.EXPRESSIVE, state.motion)
        assertEquals(ReadingDirection.LEFT_TO_RIGHT, state.reader.direction)
        assertEquals(PageFit.WIDTH, state.reader.pageFit)
        assertFalse(state.appLock)
    }

    @Test
    fun `display filter slider minimums format as parity copy`() {
        setScreen(
            reader = ReaderPreferences(
                displayFilter = DisplayFilter(
                    enabled = true,
                    brightness = -1f,
                    contrast = -0.5f,
                    nightTint = 0f,
                ),
            ),
        )
        openCategory(SettingsCategory.READER)
        composeTestRule.onNodeWithText("-100%").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("-50%").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("0%").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `display filter slider maximums format as parity copy`() {
        setScreen(
            reader = ReaderPreferences(
                displayFilter = DisplayFilter(
                    enabled = true,
                    brightness = 1f,
                    contrast = 0.5f,
                    nightTint = 0.8f,
                ),
            ),
        )
        openCategory(SettingsCategory.READER)
        composeTestRule.onNodeWithText("100%").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("50%").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("80%").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `all categories render under extreme prefs`() {
        setScreen(
            theme = ThemePreferences(
                mode = ThemeMode.DARK,
                amoled = true,
                dynamicColor = false,
                colorScheme = ColorSchemeChoice.FOREST,
            ),
            motion = MotionStyle.CALM,
            reader = ReaderPreferences(
                pageFit = PageFit.HEIGHT,
                keepScreenOn = false,
                displayFilter = DisplayFilter(enabled = true),
            ),
            appLock = true,
        )
        SettingsCategory.entries.forEach { category ->
            val tag = SettingsTestTags.categoryFor(category)
            composeTestRule.onNodeWithTag(tag).performScrollTo().assertIsDisplayed()
        }
        openCategory(SettingsCategory.ABOUT)
        composeTestRule.onNodeWithText("Version 9.9.9-t10").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `motion toggle renders calm and expressive`() {
        setScreen(motion = MotionStyle.EXPRESSIVE)
        openCategory(SettingsCategory.APPEARANCE)
        composeTestRule.onNodeWithText("Expressive").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Calm").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag(SettingsTestTags.segmentFor("Expressive")).assertIsSelected()
    }

    @Test
    fun `motion selection reflects calm state`() {
        setScreen(motion = MotionStyle.CALM)
        openCategory(SettingsCategory.APPEARANCE)
        composeTestRule.onNodeWithTag(SettingsTestTags.segmentFor("Calm")).assertIsSelected()
    }

    @Test
    fun `pure black dispatches when dark`() {
        val actions = mutableListOf<SettingsAction>()
        setScreen(
            theme = ThemePreferences(mode = ThemeMode.DARK, amoled = false),
            onAction = actions::add,
        )
        openCategory(SettingsCategory.APPEARANCE)
        composeTestRule.onNodeWithText("AMOLED black").performScrollTo().performClick()
        assertTrue(actions.any { it is SettingsAction.SetAmoled && it.enabled })
    }

    @Test
    fun `pure black never dispatches when light`() {
        val actions = mutableListOf<SettingsAction>()
        setScreen(
            theme = ThemePreferences(mode = ThemeMode.LIGHT, amoled = false),
            onAction = actions::add,
        )
        openCategory(SettingsCategory.APPEARANCE)
        runCatching {
            composeTestRule.onNodeWithText("AMOLED black").performScrollTo().performClick()
        }
        assertTrue(actions.none { it is SettingsAction.SetAmoled })
    }

    @Test
    fun `reading toggles dispatch volume-keys`() {
        val actions = mutableListOf<SettingsAction>()
        setScreen(onAction = actions::add)
        openCategory(SettingsCategory.READER)
        composeTestRule.onNodeWithText("Volume keys turn pages").performScrollTo().performClick()
        assertTrue(actions.any { it is SettingsAction.ToggleVolumeKeys })
    }

    @Test
    fun `incognito toggle dispatches`() {
        val actions = mutableListOf<SettingsAction>()
        setScreen(onAction = actions::add)
        openCategory(SettingsCategory.PRIVACY)
        composeTestRule.onNodeWithText("Incognito").performScrollTo().performClick()
        assertTrue(actions.any { it is SettingsAction.ToggleIncognito })
    }

    @Test
    fun `dynamic color switch dispatches`() {
        val actions = mutableListOf<SettingsAction>()
        setScreen(
            theme = ThemePreferences(dynamicColor = false),
            onAction = actions::add,
        )
        openCategory(SettingsCategory.APPEARANCE)
        composeTestRule.onNodeWithText("Dynamic color").performScrollTo().performClick()
        assertTrue(actions.any { it is SettingsAction.SetDynamicColor && it.enabled })
    }

    @Test
    fun `scheme picker renders dynamic and forest preset`() {
        setScreen()
        openCategory(SettingsCategory.APPEARANCE)
        composeTestRule.onNodeWithText("Dynamic").assertExists()
        composeTestRule.onNodeWithText("Forest").assertExists()
    }
}
