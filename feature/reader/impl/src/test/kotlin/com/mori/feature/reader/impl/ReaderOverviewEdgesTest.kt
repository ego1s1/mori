package com.mori.feature.reader.impl

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.mori.core.designsystem.MoriTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Overview-sheet edges beyond the mid-book seek coverage in
 * ReaderScreenTest: the header count, the last archive page, and tapping
 * the page already being read.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ReaderOverviewEdgesTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun setOverview(
        currentPage: Int = 1,
        expandedCount: Int = 5,
        currentArchiveIndex: Int = 0,
        archivePageCount: Int = 4,
        expandedForArchive: List<Int> = listOf(0, 1, 3, 4),
        onAction: (ReaderAction) -> Unit = {},
    ) {
        composeTestRule.setContent {
            MoriTheme(expressiveMotion = false) {
                ReaderOverviewSheetContent(
                    comicId = "batman",
                    currentPage = currentPage,
                    expandedCount = expandedCount,
                    currentArchiveIndex = currentArchiveIndex,
                    archivePageCount = archivePageCount,
                    expandedForArchive = expandedForArchive,
                    cropMargins = false,
                    onAction = onAction,
                )
            }
        }
    }

    @Test
    fun overviewHeaderShowsCurrentAndTotalCounts() {
        setOverview(currentPage = 2, expandedCount = 5)

        composeTestRule.onNodeWithText("Pages", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("2 of 5", substring = true).assertIsDisplayed()
    }

    @Test
    fun lastThumbSeeksToLastExpandedPositionAndCloses() {
        val actions = mutableListOf<ReaderAction>()
        setOverview(onAction = actions::add)

        composeTestRule.onNodeWithTag(ReaderTestTags.thumbFor(3)).performClick()

        assertEquals(
            listOf(
                ReaderAction.SeekPage(4, animated = true),
                ReaderAction.CloseOverview,
            ),
            actions,
        )
    }

    @Test
    fun currentPageThumbStillSeeksAndCloses() {
        val actions = mutableListOf<ReaderAction>()
        // Archive page 1 is current; its first expanded position is 1.
        setOverview(currentPage = 2, currentArchiveIndex = 1, onAction = actions::add)

        composeTestRule.onNodeWithTag(ReaderTestTags.thumbFor(1)).performClick()

        assertEquals(
            listOf(
                ReaderAction.SeekPage(1, animated = true),
                ReaderAction.CloseOverview,
            ),
            actions,
        )
    }
}
