package com.mori.feature.detail.impl

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.mori.core.designsystem.MoriTheme
import com.mori.core.model.ComicError
import com.mori.core.model.UserCollection
import com.mori.core.testing.FakeComicsRepository
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Detail screen behaviors not covered by [DetailScreenTest]: the
 * loading state, the shelves dialog (empty copy, membership switches,
 * create gating and dispatch), the overflow Rescan/Remove entries,
 * state-aware bookmark labelling, progress-line visibility for unread
 * comics, and the error state hiding Read/Shelves.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DetailShelvesAndActionsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun ready(
        pageCount: Int = 10,
        lastPageIndex: Int = 2,
        error: ComicError? = null,
        bookmarked: Boolean = false,
        shelves: ShelvesSheet? = null,
    ) = DetailUiState.Ready(
        comic = FakeComicsRepository.comic(
            "a",
            title = "Apple",
            pageCount = pageCount,
            lastPageIndex = lastPageIndex,
            error = error,
            bookmarked = bookmarked,
        ),
        refreshing = false,
        confirmRemove = false,
        removed = false,
        shelves = shelves,
    )

    private fun setScreen(
        uiState: DetailUiState,
        actions: MutableList<DetailAction> = mutableListOf(),
        onReadClick: (String, Int) -> Unit = { _, _ -> },
    ) {
        composeTestRule.setContent {
            MoriTheme {
                DetailScreen(
                    uiState = uiState,
                    onAction = actions::add,
                    onBackClick = {},
                    onReadClick = onReadClick,
                )
            }
        }
    }

    @Test
    fun loadingShowsSpinnerWithoutHeroOrActions() {
        setScreen(DetailUiState.Loading)

        composeTestRule.onNodeWithTag(DetailTestTags.Loading).assertIsDisplayed()
        composeTestRule.onNodeWithTag(DetailTestTags.Hero).assertDoesNotExist()
        composeTestRule.onNodeWithTag(DetailTestTags.ReadButton).assertDoesNotExist()
    }

    @Test
    fun shelvesButtonDispatchesOpenShelves() {
        val actions = mutableListOf<DetailAction>()
        setScreen(ready(), actions = actions)

        composeTestRule.onNodeWithTag(DetailTestTags.ShelvesButton).performClick()

        assertTrue(actions.contains(DetailAction.OpenShelves))
    }

    @Test
    fun shelvesDialogEmptyStateAndCreateGating() {
        val actions = mutableListOf<DetailAction>()
        setScreen(ready(shelves = ShelvesSheet(emptyList(), emptySet())), actions = actions)

        composeTestRule.onNodeWithTag(DetailTestTags.ShelvesDialog).assertIsDisplayed()
        composeTestRule.onNodeWithText("No shelves yet — create one below.").assertIsDisplayed()
        composeTestRule.onNodeWithTag(DetailTestTags.ShelfCreateConfirm).assertIsNotEnabled()

        composeTestRule.onNodeWithTag(DetailTestTags.ShelfCreateField).performTextInput("Picks")
        composeTestRule.onNodeWithTag(DetailTestTags.ShelfCreateConfirm)
            .assertIsEnabled()
            .performClick()

        assertTrue(actions.contains(DetailAction.CreateShelf("Picks")))
    }

    @Test
    fun shelvesDialogShowsMembershipAndDispatchesToggleAndClose() {
        val actions = mutableListOf<DetailAction>()
        val picks = UserCollection(id = 7L, name = "Picks", bookCount = 1, createdAt = 1L)
        val other = UserCollection(id = 8L, name = "Later", bookCount = 0, createdAt = 2L)
        setScreen(
            ready(shelves = ShelvesSheet(listOf(picks, other), memberIds = setOf(7L))),
            actions = actions,
        )

        composeTestRule.onNodeWithTag(DetailTestTags.shelfRow(7L)).assertIsOn()
        composeTestRule.onNodeWithTag(DetailTestTags.shelfRow(8L)).assertIsOff()

        composeTestRule.onNodeWithTag(DetailTestTags.shelfRow(8L)).performClick()
        assertTrue(actions.contains(DetailAction.ToggleShelfMember(8L)))

        composeTestRule.onNodeWithText("Done").performClick()
        assertTrue(actions.contains(DetailAction.CloseShelves))
    }

    @Test
    fun overflowMenuDispatchesRefreshAndRemove() {
        val actions = mutableListOf<DetailAction>()
        setScreen(ready(), actions = actions)

        composeTestRule.onNodeWithTag(DetailTestTags.OverflowButton).performClick()
        composeTestRule.onNodeWithTag(DetailTestTags.RefreshButton).performClick()
        assertTrue(actions.contains(DetailAction.Refresh))

        composeTestRule.onNodeWithTag(DetailTestTags.OverflowButton).performClick()
        composeTestRule.onNodeWithTag(DetailTestTags.RemoveButton).performClick()
        assertTrue(actions.contains(DetailAction.AskRemove))
    }

    @Test
    fun unbookmarkedComicLabelsBookmarkAsAddToFavorites() {
        setScreen(ready(bookmarked = false))

        composeTestRule.onNodeWithContentDescription("Add to favorites").assertExists()
        composeTestRule.onNodeWithContentDescription("Remove from favorites").assertDoesNotExist()
    }

    @Test
    fun bookmarkedComicLabelsBookmarkAsRemoveFromFavorites() {
        setScreen(ready(bookmarked = true))

        composeTestRule.onNodeWithContentDescription("Remove from favorites").assertExists()
        composeTestRule.onNodeWithContentDescription("Add to favorites").assertDoesNotExist()
    }

    @Test
    fun unreadComicHidesPositionLine() {
        setScreen(ready(pageCount = 10, lastPageIndex = 0))

        composeTestRule.onNodeWithTag(DetailTestTags.Hero).assertIsDisplayed()
        composeTestRule.onNodeWithText("Page 1 of 10").assertDoesNotExist()
    }

    @Test
    fun errorComicHidesReadAndShelvesButtons() {
        setScreen(ready(error = ComicError.CORRUPT))

        composeTestRule.onNodeWithTag(DetailTestTags.ErrorCard).assertIsDisplayed()
        composeTestRule.onNodeWithTag(DetailTestTags.ReadButton).assertDoesNotExist()
        composeTestRule.onNodeWithTag(DetailTestTags.ShelvesButton).assertDoesNotExist()
    }
}
