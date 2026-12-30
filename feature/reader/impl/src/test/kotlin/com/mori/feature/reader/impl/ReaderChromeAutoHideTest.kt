package com.mori.feature.reader.impl

import androidx.compose.ui.test.junit4.createComposeRule
import com.mori.core.designsystem.MoriTheme
import com.mori.core.model.PageFit
import com.mori.core.model.ReadingDirection
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Chrome auto-hide timing: the stillness token is 3 seconds and it never
 * fires while the chrome is already hidden. Restart-on-interaction is
 * keyed into the effect in ReaderScreen but is not exercisable here:
 * Compose idle-wait pumping under Robolectric runs the clock past the
 * original deadline before a tap or page change lands.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ReaderChromeAutoHideTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun readyState(
        pageIndex: Int = 12,
        chromeVisible: Boolean = true,
    ) = ReaderUiState.Ready(
        comicId = "batman",
        title = "Batman",
        subtitle = "Court of Owls (2012)",
        bookmarked = false,
        pageIndex = pageIndex,
        pageCount = 173,
        chromeVisible = chromeVisible,
        direction = ReadingDirection.LEFT_TO_RIGHT,
        pageFit = PageFit.WIDTH,
        cropMargins = false,
        settingsOpen = false,
        overviewOpen = false,
        volumeKeys = false,
        volumeKeysInverted = false,
        incognito = false,
        keepScreenOn = true,
        showTapZones = false,
        showPageCounter = true,
        swipeToTurn = true,
    )

    private fun List<ReaderAction>.hideCount() = count { it is ReaderAction.HideChrome }

    @Test
    fun chromeAutoHidesAfterThreeSecondsOfStillness() {
        composeTestRule.mainClock.autoAdvance = false
        val actions = mutableListOf<ReaderAction>()
        composeTestRule.setContent {
            MoriTheme(expressiveMotion = false) {
                ReaderScreen(
                    uiState = readyState(),
                    onAction = actions::add,
                    onBackClick = {},
                )
            }
        }

        composeTestRule.mainClock.advanceTimeBy(2_900)
        assertEquals(0, actions.hideCount())

        composeTestRule.mainClock.advanceTimeBy(600)
        assertEquals(1, actions.hideCount())

        // The timer does not re-arm on its own: stillness past the token
        // must not dispatch a second hide.
        composeTestRule.mainClock.advanceTimeBy(3_000)
        assertEquals(1, actions.hideCount())
    }

    @Test
    fun autoHideDoesNotFireWhenChromeAlreadyHidden() {
        composeTestRule.mainClock.autoAdvance = false
        val actions = mutableListOf<ReaderAction>()
        composeTestRule.setContent {
            MoriTheme(expressiveMotion = false) {
                ReaderScreen(
                    uiState = readyState(chromeVisible = false),
                    onAction = actions::add,
                    onBackClick = {},
                )
            }
        }

        composeTestRule.mainClock.advanceTimeBy(6_000)
        assertEquals(0, actions.hideCount())
    }
}
