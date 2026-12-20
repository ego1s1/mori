package com.mori.feature.library.impl

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.AnnotatedString
import com.mori.core.designsystem.MoriTheme
import com.mori.core.model.LibraryFilter
import com.mori.core.model.LibraryQuery
import com.mori.core.testing.FakeComicsRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Chrome parity tests adapted from iridium's LibraryChromeTest:
 * covers top bar active-filter dot, search field SetText/clear, and quick filter pills.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@OptIn(ExperimentalMaterial3Api::class)
class LibraryChromeTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    // --- Collapsing top bar ---

    @Test
    fun `top bar shows title and filter action with active dot`() {
        val actions = mutableListOf<LibraryAction>()
        composeTestRule.setContent {
            MoriTheme(expressiveMotion = false) {
                LibraryTopBar(
                    filterActive = true,
                    onAction = actions::add,
                    scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior(),
                )
            }
        }
        composeTestRule.onNodeWithTag(LibraryTestTags.TopBar).assertIsDisplayed()
        composeTestRule.onNodeWithText("Library").assertIsDisplayed()
        composeTestRule.onNodeWithTag(LibraryTestTags.FilterDot).assertIsDisplayed()
        composeTestRule.onNodeWithTag(LibraryTestTags.FilterButton).performClick()
        assertTrue(actions.contains(LibraryAction.OpenFilter))
    }

    @Test
    fun `top bar hides the active dot when no filter applies`() {
        composeTestRule.setContent {
            MoriTheme(expressiveMotion = false) {
                LibraryTopBar(
                    filterActive = false,
                    onAction = {},
                    scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior(),
                )
            }
        }
        composeTestRule.onNodeWithTag(LibraryTestTags.FilterDot).assertDoesNotExist()
    }

    // --- Search island ---

    @Test
    fun `search field reports typed text`() {
        val actions = mutableListOf<LibraryAction>()
        composeTestRule.setContent {
            MoriTheme(expressiveMotion = false) {
                LibraryScreen(
                    uiState = LibraryUiState.Success(
                        comics = listOf(FakeComicsRepository.comic("1", title = "Akira")),
                        query = LibraryQuery(),
                        refreshing = false,
                        filterOpen = false,
                        linked = true,
                    ),
                    onAction = actions::add,
                    onReadClick = { _, _ -> },
                    onComicLongClick = {},
                )
            }
        }
        composeTestRule.onNodeWithTag(LibraryTestTags.SearchField)
            .performSemanticsAction(SemanticsActions.SetText) { it(AnnotatedString("akira")) }
        assertTrue(actions.any { it is LibraryAction.SearchTextChanged && it.text == "akira" })
    }

    @Test
    fun `search clear emits empty text`() {
        val actions = mutableListOf<LibraryAction>()
        composeTestRule.setContent {
            MoriTheme(expressiveMotion = false) {
                LibraryScreen(
                    uiState = LibraryUiState.Success(
                        comics = listOf(FakeComicsRepository.comic("1", title = "Akira")),
                        query = LibraryQuery(text = "akira"),
                        refreshing = false,
                        filterOpen = false,
                        linked = true,
                    ),
                    onAction = actions::add,
                    onReadClick = { _, _ -> },
                    onComicLongClick = {},
                )
            }
        }
        composeTestRule.onNodeWithTag(LibraryTestTags.SearchClear)
            .assertIsDisplayed()
            .performClick()
        assertTrue(actions.any { it is LibraryAction.SearchTextChanged && it.text == "" })
    }

    // --- Quick filters ---

    @Test
    fun `quick filters cover the required segments and report selection`() {
        var selected = LibraryFilter.ALL
        composeTestRule.setContent {
            MoriTheme(expressiveMotion = false) {
                var current by remember { mutableStateOf(LibraryFilter.ALL) }
                LibraryQuickFilters(
                    selectedFilter = current,
                    onFilterSelect = {
                        current = it
                        selected = it
                    },
                )
            }
        }
        composeTestRule.onNodeWithTag(LibraryTestTags.QuickFilterCapsule).assertIsDisplayed()
        composeTestRule.onNodeWithText("All").assertIsDisplayed()
        composeTestRule.onNodeWithText("In progress").assertIsDisplayed()
        composeTestRule.onNodeWithText("Unread").assertIsDisplayed()
        composeTestRule.onNodeWithText("Favorites").assertIsDisplayed()
        composeTestRule.onNodeWithText("Unread").performClick()
        assertEquals(LibraryFilter.UNREAD, selected)
    }
}
