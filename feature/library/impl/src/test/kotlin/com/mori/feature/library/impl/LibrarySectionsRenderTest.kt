package com.mori.feature.library.impl

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import com.mori.core.designsystem.MoriTheme
import com.mori.core.model.LibraryQuery
import com.mori.core.model.UserCollection
import com.mori.core.testing.FakeComicsRepository
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Sectioned-grid rendering and the rescan progress bar: shelf headers
 * toggle their section, a collapsed section hides its cards (header
 * stays), and an in-flight rescan shows the labelled progress bar.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LibrarySectionsRenderTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val shelf = UserCollection(id = 7L, name = "Picks", bookCount = 1, createdAt = 1L)

    private fun sectioned(
        shelfCollapsed: Boolean = false,
        refreshing: Boolean = false,
        indexProgress: IndexProgress? = null,
    ) = LibraryUiState.Success(
        comics = listOf(
            FakeComicsRepository.comic("a", title = "Apple"),
            FakeComicsRepository.comic("b", title = "Banana"),
        ),
        query = LibraryQuery(),
        refreshing = refreshing,
        filterOpen = false,
        linked = true,
        indexProgress = indexProgress,
        sections = listOf(
            ShelfSection(
                collection = shelf,
                comics = listOf(FakeComicsRepository.comic("a", title = "Apple")),
                collapsed = shelfCollapsed,
            ),
            ShelfSection(
                collection = null,
                comics = listOf(FakeComicsRepository.comic("b", title = "Banana")),
                collapsed = false,
            ),
        ),
    )

    private fun setScreen(
        uiState: LibraryUiState.Success,
        actions: MutableList<LibraryAction> = mutableListOf(),
    ) {
        composeTestRule.setContent {
            MoriTheme {
                LibraryScreen(
                    uiState = uiState,
                    onAction = actions::add,
                    onReadClick = { _, _ -> },
                    onComicLongClick = {},
                )
            }
        }
    }

    private fun swipeGridUp() {
        composeTestRule.onNodeWithTag(LibraryTestTags.Grid).performTouchInput { swipeUp() }
    }

    @Test
    fun sectionHeadersRenderAndToggleDispatches() {
        val actions = mutableListOf<LibraryAction>()
        setScreen(sectioned(), actions)

        // Header composes near the top; its books sit below the fold.
        composeTestRule.onNodeWithTag(LibraryTestTags.shelfHeader(7L)).assertExists()
        composeTestRule.onNodeWithText("Picks").assertExists()

        composeTestRule.onNodeWithTag(LibraryTestTags.Grid)
            .performScrollToNode(hasTestTag(LibraryTestTags.cardFor("a")))
        composeTestRule.onNodeWithTag(LibraryTestTags.cardFor("a")).assertIsDisplayed()
        composeTestRule.onNodeWithTag(LibraryTestTags.Grid)
            .performScrollToNode(
                hasTestTag(LibraryTestTags.shelfHeader(ShelfSection.UNSORTED_SHELF_ID)),
            )
        composeTestRule.onNodeWithTag(
            LibraryTestTags.shelfHeader(ShelfSection.UNSORTED_SHELF_ID),
        ).assertExists()
        composeTestRule.onNodeWithText("Unsorted").assertExists()

        // Scroll back so the Picks header is on screen, then tap it.
        composeTestRule.onNodeWithTag(LibraryTestTags.Grid)
            .performScrollToNode(hasTestTag(LibraryTestTags.shelfHeader(7L)))
        composeTestRule.onNodeWithTag(LibraryTestTags.shelfHeader(7L))
            .assertIsDisplayed()
            .performClick()

        assertTrue(actions.contains(LibraryAction.ToggleShelfCollapsed(7L)))
    }

    @Test
    fun collapsedSectionHidesItsCardsButKeepsHeaderAndOtherSections() {
        setScreen(sectioned(shelfCollapsed = true))

        composeTestRule.onNodeWithTag(LibraryTestTags.shelfHeader(7L)).assertExists()

        swipeGridUp()

        // The header stays tappable; its books leave the grid entirely,
        // while the expanded unsorted section still shows its book.
        composeTestRule.onNodeWithTag(LibraryTestTags.cardFor("a")).assertDoesNotExist()
        composeTestRule.onNodeWithTag(LibraryTestTags.cardFor("b")).assertExists()
    }

    @Test
    fun rescanProgressShowsLabelledBarWhileIndexing() {
        setScreen(sectioned(refreshing = true, indexProgress = IndexProgress(done = 1, total = 4)))

        composeTestRule.onNodeWithContentDescription("Scanning library").assertExists()
    }

    @Test
    fun rescanProgressBarAbsentWhenIdle() {
        setScreen(sectioned())

        composeTestRule.onNodeWithContentDescription("Scanning library").assertDoesNotExist()
    }
}
