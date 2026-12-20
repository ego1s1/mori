package com.mori.feature.library.impl

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.mori.core.designsystem.MoriTheme
import com.mori.core.model.Comic
import com.mori.core.testing.FakeComicsRepository
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Bookmark row copy on the quick-actions menu is state-aware: "Bookmark" when
 * unbookmarked, "Remove bookmark" once bookmarked.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LibraryMenuSheetTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun setMenu(comic: Comic) {
        composeTestRule.setContent {
            MoriTheme(expressiveMotion = false) {
                LibraryMenuContent(
                    comic = comic,
                    deleteConfirm = false,
                    onAction = {},
                    onReadClick = { _, _ -> },
                    onDetailsClick = {},
                )
            }
        }
    }

    @Test
    fun `unbookmarked comic shows Bookmark action`() {
        setMenu(FakeComicsRepository.comic("1", title = "Akira").copy(bookmarked = false))
        composeTestRule.onNodeWithText("Bookmark").assertIsDisplayed()
        composeTestRule.onNodeWithText("Remove bookmark").assertDoesNotExist()
    }

    @Test
    fun `bookmarked comic shows Remove bookmark action`() {
        setMenu(FakeComicsRepository.comic("1", title = "Akira").copy(bookmarked = true))
        composeTestRule.onNodeWithText("Remove bookmark").assertIsDisplayed()
        composeTestRule.onNodeWithText("Bookmark").assertDoesNotExist()
    }
}
