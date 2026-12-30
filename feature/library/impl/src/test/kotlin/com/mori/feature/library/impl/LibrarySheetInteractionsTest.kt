package com.mori.feature.library.impl

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.mori.core.designsystem.MoriTheme
import com.mori.core.model.LibraryDisplayMode
import com.mori.core.model.LibraryFilter
import com.mori.core.model.LibraryQuery
import com.mori.core.model.LibrarySortOrder
import com.mori.core.model.UserCollection
import com.mori.core.testing.FakeComicsRepository
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Sort/filter sheet interactions and full-screen wiring not covered by
 * [LibraryScreenTest]: choosing sort/display/columns dispatches, the
 * hide-errors switch flips, "All" clears a shelf selection, the search
 * no-match empty state differs from the empty library, and the top-bar
 * dot lights only for non-default queries.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LibrarySheetInteractionsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun setSheetContent(
        query: LibraryQuery = LibraryQuery(),
        actions: MutableList<LibraryAction> = mutableListOf(),
        collections: List<UserCollection> = emptyList(),
        selectedCollectionId: Long? = null,
    ) {
        composeTestRule.setContent {
            MoriTheme {
                LibrarySortFilterContent(
                    query = query,
                    onAction = actions::add,
                    collections = collections,
                    selectedCollectionId = selectedCollectionId,
                )
            }
        }
    }

    private fun setScreen(state: LibraryUiState.Success) {
        composeTestRule.setContent {
            MoriTheme {
                LibraryScreen(
                    uiState = state,
                    onAction = {},
                    onReadClick = { _, _ -> },
                    onComicLongClick = {},
                )
            }
        }
    }

    private fun success(
        query: LibraryQuery = LibraryQuery(),
        comics: List<com.mori.core.model.Comic> = listOf(
            FakeComicsRepository.comic("a", title = "Apple"),
            FakeComicsRepository.comic("b", title = "Banana"),
        ),
        collections: List<UserCollection> = emptyList(),
        selectedCollectionId: Long? = null,
    ) = LibraryUiState.Success(
        comics = comics,
        query = query,
        refreshing = false,
        filterOpen = false,
        linked = true,
        collections = collections,
        selectedCollectionId = selectedCollectionId,
    )

    @Test
    fun sortChoiceDispatchesAndMarksSelection() {
        val actions = mutableListOf<LibraryAction>()
        setSheetContent(query = LibraryQuery(sortOrder = LibrarySortOrder.TITLE), actions = actions)

        // The persisted sort is the checked pill; others are unchecked.
        composeTestRule.onNodeWithTag("Title").assertIsSelected()
        composeTestRule.onNodeWithTag("Recently added").assertIsNotSelected()

        composeTestRule.onNodeWithTag("Unfinished first").performScrollTo().performClick()
        assertTrue(actions.contains(LibraryAction.SortSelected(LibrarySortOrder.UNFINISHED_FIRST)))
    }

    @Test
    fun displayChoiceDispatches() {
        val actions = mutableListOf<LibraryAction>()
        setSheetContent(actions = actions)

        composeTestRule.onNodeWithTag("Cover only").performScrollTo().performClick()

        assertTrue(actions.contains(LibraryAction.SetDisplayMode(LibraryDisplayMode.COVER_ONLY_GRID)))
    }

    @Test
    fun listDisplayHidesGridColumnsChoice() {
        setSheetContent(query = LibraryQuery(displayMode = LibraryDisplayMode.LIST))

        // Column counts are meaningless for a single-column list.
        composeTestRule.onNodeWithText("Grid columns").assertDoesNotExist()
        composeTestRule.onNodeWithTag("Auto").assertDoesNotExist()
    }

    @Test
    fun gridColumnsChoiceDispatches() {
        val actions = mutableListOf<LibraryAction>()
        setSheetContent(actions = actions)

        composeTestRule.onNodeWithTag("3").performScrollTo().performClick()

        assertTrue(actions.contains(LibraryAction.SetGridColumns(3)))
    }

    @Test
    fun hideErrorsSwitchReflectsStateAndDispatchesFlip() {
        val actions = mutableListOf<LibraryAction>()
        setSheetContent(query = LibraryQuery(hideErrors = false), actions = actions)

        composeTestRule.onNodeWithText("Hide unreadable comics")
            .performScrollTo()
            .assertIsOff()
            .performClick()

        assertTrue(actions.contains(LibraryAction.ToggleHideErrors(true)))
    }

    @Test
    fun hideErrorsSwitchStartsOnWhenQueryHidesErrors() {
        setSheetContent(query = LibraryQuery(hideErrors = true))

        composeTestRule.onNodeWithText("Hide unreadable comics")
            .performScrollTo()
            .assertIsOn()
    }

    @Test
    fun allShelfChipClearsSelection() {
        val actions = mutableListOf<LibraryAction>()
        setSheetContent(
            actions = actions,
            collections = listOf(
                UserCollection(id = 7L, name = "Picks", bookCount = 1, createdAt = 1L),
            ),
            selectedCollectionId = 7L,
        )

        composeTestRule.onNodeWithTag(LibraryTestTags.collectionChip(7L)).assertIsSelected()
        composeTestRule.onNodeWithTag("collection:all").performClick()

        assertTrue(actions.contains(LibraryAction.SelectCollection(null)))
    }

    @Test
    fun searchNoMatchShowsSearchEmptyStateWithoutRescueActions() {
        setScreen(
            success(
                query = LibraryQuery(text = "zzz"),
                comics = emptyList(),
            ),
        )

        composeTestRule.onNodeWithTag(LibraryTestTags.EmptyState).assertIsDisplayed()
        composeTestRule.onNodeWithText("No comics match your search").assertIsDisplayed()
        composeTestRule.onNodeWithText("Your library is empty").assertDoesNotExist()
        composeTestRule.onNodeWithTag(LibraryTestTags.EmptyRescan).assertDoesNotExist()
        composeTestRule.onNodeWithTag(LibraryTestTags.EmptyChooseFolder).assertDoesNotExist()
    }

    @Test
    fun filterDotHiddenForDefaultQuery() {
        setScreen(success())

        composeTestRule.onNodeWithTag(LibraryTestTags.FilterDot).assertDoesNotExist()
    }

    @Test
    fun filterDotShownForNonDefaultFilter() {
        setScreen(success(query = LibraryQuery(filter = LibraryFilter.FINISHED)))

        composeTestRule.onNodeWithTag(LibraryTestTags.FilterDot).assertIsDisplayed()
    }

    @Test
    fun filterDotShownWhenShelfSelected() {
        setScreen(
            success(
                collections = listOf(
                    UserCollection(id = 7L, name = "Picks", bookCount = 1, createdAt = 1L),
                ),
                selectedCollectionId = 7L,
            ),
        )

        composeTestRule.onNodeWithTag(LibraryTestTags.FilterDot).assertIsDisplayed()
    }
}
