package com.mori.feature.reader.impl

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import com.mori.core.designsystem.MoriTheme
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
 * Reader-chrome parity coverage: scrubber slider semantics, dock action
 * dispatch, and tap-zone inversion mapping.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ReaderChromeTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun readyState(
        pageIndex: Int = 12,
        pageCount: Int = 173,
    ) = ReaderUiState.Ready(
        comicId = "batman",
        title = "Batman",
        subtitle = "Court of Owls (2012)",
        bookmarked = false,
        pageIndex = pageIndex,
        pageCount = pageCount,
        chromeVisible = true,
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

    @Test
    fun scrubberIslandShowsCounterAndSlider() {
        composeTestRule.setContent {
            MoriTheme(expressiveMotion = false) {
                ReaderScreen(
                    uiState = readyState(),
                    onAction = {},
                    onBackClick = {},
                )
            }
        }

        composeTestRule.onNodeWithTag(ReaderTestTags.TopBar).assertIsDisplayed()
        composeTestRule.onNodeWithText("173").assertIsDisplayed()
        composeTestRule.onNodeWithTag(ReaderTestTags.Slider).assertIsDisplayed()
        composeTestRule.onNodeWithTag(ReaderTestTags.DirectionButton).assertIsDisplayed()
        composeTestRule.onNodeWithTag(ReaderTestTags.FitButton).assertIsDisplayed()
        composeTestRule.onNodeWithTag(ReaderTestTags.CropButton).assertIsDisplayed()
        composeTestRule.onNodeWithTag(ReaderTestTags.OverviewButton).assertIsDisplayed()
        composeTestRule.onNodeWithTag(ReaderTestTags.SettingsButton).assertIsDisplayed()
    }

    @Test
    fun scrubberSliderAcceptsProgressSemanticsAction() {
        composeTestRule.setContent {
            MoriTheme(expressiveMotion = false) {
                ReaderScreen(
                    uiState = readyState(),
                    onAction = {},
                    onBackClick = {},
                )
            }
        }

        composeTestRule.onNodeWithTag(ReaderTestTags.Slider)
            .performSemanticsAction(SemanticsActions.SetProgress) { it(86f) }
    }

    @Test
    fun dockButtonsDispatchDirectionFitAndCropActions() {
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

        composeTestRule.onNodeWithTag(ReaderTestTags.DirectionButton).performClick()
        composeTestRule.onNodeWithTag(ReaderTestTags.FitButton).performClick()
        composeTestRule.onNodeWithTag(ReaderTestTags.CropButton).performClick()

        assertEquals(
            listOf(
                ReaderAction.SetDirection(ReadingDirection.RIGHT_TO_LEFT),
                ReaderAction.SetPageFit(PageFit.HEIGHT),
                ReaderAction.ToggleCrop,
            ),
            actions.filterNot { it is ReaderAction.PageChanged },
        )
    }

    @Test
    fun horizontalInvertMirrorsDefaultTapZones() {
        assertEquals(
            ReaderZone.NEXT,
            zoneForTap(
                fractionX = 0.1f,
                fractionY = 0.5f,
                direction = ReadingDirection.LEFT_TO_RIGHT,
                navMode = ReaderNavMode.DEFAULT,
                invertMode = TapInvertMode.HORIZONTAL,
            ),
        )
        assertEquals(
            ReaderZone.MENU,
            zoneForTap(
                fractionX = 0.5f,
                fractionY = 0.5f,
                direction = ReadingDirection.LEFT_TO_RIGHT,
                navMode = ReaderNavMode.DEFAULT,
                invertMode = TapInvertMode.HORIZONTAL,
            ),
        )
        assertEquals(
            ReaderZone.PREV,
            zoneForTap(
                fractionX = 0.9f,
                fractionY = 0.5f,
                direction = ReadingDirection.LEFT_TO_RIGHT,
                navMode = ReaderNavMode.DEFAULT,
                invertMode = TapInvertMode.HORIZONTAL,
            ),
        )
    }
}
