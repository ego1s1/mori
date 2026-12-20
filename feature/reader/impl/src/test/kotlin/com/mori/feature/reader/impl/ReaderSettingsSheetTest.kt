package com.mori.feature.reader.impl

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.mori.core.designsystem.MoriTheme
import com.mori.core.model.DisplayFilter
import com.mori.core.model.PageFit
import com.mori.core.model.ReaderNavMode
import com.mori.core.model.ReadingDirection
import com.mori.core.model.TapInvertMode
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Settings sheet parity coverage: tap inversion, navigation layout modes,
 * display filter accordion, and toggle rows render and dispatch actions.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ReaderSettingsSheetTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun setSheet(
        displayFilter: DisplayFilter = DisplayFilter(),
        invertTaps: TapInvertMode = TapInvertMode.NONE,
        navMode: ReaderNavMode = ReaderNavMode.DEFAULT,
        swipeToTurn: Boolean = true,
        showPageCounter: Boolean = true,
        onAction: (ReaderAction) -> Unit = {},
    ) {
        composeTestRule.setContent {
            MoriTheme(expressiveMotion = false) {
                ReaderSettingsSheetContent(
                    direction = ReadingDirection.LEFT_TO_RIGHT,
                    pageFit = PageFit.WIDTH,
                    cropMargins = false,
                    volumeKeys = false,
                    volumeKeysInverted = false,
                    incognito = false,
                    keepScreenOn = true,
                    showTapZones = false,
                    showPageCounter = showPageCounter,
                    swipeToTurn = swipeToTurn,
                    dualPageSplit = false,
                    dualPageInvert = false,
                    displayFilter = displayFilter,
                    hasFilterOverride = false,
                    onAction = onAction,
                    navMode = navMode,
                    invertTaps = invertTaps,
                )
            }
        }
    }

    @Test
    fun tapInvertOptionsDispatchSelection() {
        val actions = mutableListOf<ReaderAction>()
        setSheet(invertTaps = TapInvertMode.NONE, onAction = actions::add)

        composeTestRule.onNodeWithText("Preview tap zones").performScrollTo()
        composeTestRule.onNodeWithTag("Horizontal").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("Vertical").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("Both").performScrollTo().performClick()

        assertEquals(
            listOf(
                ReaderAction.SetInvertTaps(TapInvertMode.HORIZONTAL),
                ReaderAction.SetInvertTaps(TapInvertMode.VERTICAL),
                ReaderAction.SetInvertTaps(TapInvertMode.BOTH),
            ),
            actions,
        )
    }

    @Test
    fun navModeCardsRenderAndDispatchSelection() {
        val actions = mutableListOf<ReaderAction>()
        setSheet(navMode = ReaderNavMode.DEFAULT, onAction = actions::add)

        composeTestRule.onNodeWithText("L-shaped").performScrollTo().performClick()
        composeTestRule.onNodeWithText("Edge").performScrollTo().performClick()

        assertEquals(
            listOf(
                ReaderAction.SetNavMode(ReaderNavMode.L_SHAPE),
                ReaderAction.SetNavMode(ReaderNavMode.EDGE),
            ),
            actions,
        )
    }

    @Test
    fun displayFilterControlsRevealWhenEnabled() {
        setSheet(displayFilter = DisplayFilter(enabled = true, nightTint = 0.5f))

        composeTestRule.onNodeWithText("Enable filters").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Brightness").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Contrast").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Night warmth").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("50%").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun displayFilterControlsHideWhenDisabled() {
        setSheet(displayFilter = DisplayFilter(enabled = false))

        composeTestRule.onNodeWithText("Enable filters").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Brightness").assertDoesNotExist()
        composeTestRule.onNodeWithText("Night warmth").assertDoesNotExist()
    }

    @Test
    fun swipeAndPageCounterSwitchesReflectStateAndDispatch() {
        val actions = mutableListOf<ReaderAction>()
        setSheet(swipeToTurn = true, showPageCounter = false, onAction = actions::add)

        composeTestRule.onNodeWithText("Swipe to turn pages").performScrollTo().assertIsOn()
        composeTestRule.onNodeWithText("Swipe to turn pages").performClick()
        composeTestRule.onNodeWithText("Page counter").performScrollTo().assertIsOff()
        composeTestRule.onNodeWithText("Page counter").performClick()

        assertEquals(
            listOf(
                ReaderAction.ToggleSwipeToTurn,
                ReaderAction.TogglePageCounter,
            ),
            actions,
        )
    }
}
