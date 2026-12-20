package com.mori.feature.reader.impl

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.mori.core.designsystem.MoriTheme
import com.mori.core.model.ComicError
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Covers the reader error dead-end ([ReaderUiState.Error]): removed and failed
 * comics render their message and an explicit Back to library action that never
 * auto-pops.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ReaderOpenFailedTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun removedComicRendersRemovedCopyAndExplicitBackButton() {
        var backs = 0
        composeTestRule.setContent {
            MoriTheme(expressiveMotion = false) {
                ReaderScreen(
                    uiState = ReaderUiState.Error(ReaderErrorCause.Removed),
                    onAction = {},
                    onBackClick = { backs++ },
                )
            }
        }

        composeTestRule.onNodeWithText("This comic was removed from your library.").assertIsDisplayed()
        composeTestRule.onNodeWithText("Back to library").assertIsDisplayed()
        assertEquals(0, backs)

        composeTestRule.onNodeWithText("Back to library").performClick()
        assertEquals(1, backs)
    }

    @Test
    fun corruptComicRendersErrorCardAndExplicitBackButton() {
        var backs = 0
        composeTestRule.setContent {
            MoriTheme(expressiveMotion = false) {
                ReaderScreen(
                    uiState = ReaderUiState.Error(ReaderErrorCause.Failed(ComicError.CORRUPT)),
                    onAction = {},
                    onBackClick = { backs++ },
                )
            }
        }

        composeTestRule.onNodeWithText("Back to library").assertIsDisplayed()
        assertEquals(0, backs)

        composeTestRule.onNodeWithText("Back to library").performClick()
        assertEquals(1, backs)
    }

    @Test
    fun notFoundComicRendersErrorCardAndExplicitBackButton() {
        var backs = 0
        composeTestRule.setContent {
            MoriTheme(expressiveMotion = false) {
                ReaderScreen(
                    uiState = ReaderUiState.Error(ReaderErrorCause.Failed(ComicError.NOT_FOUND)),
                    onAction = {},
                    onBackClick = { backs++ },
                )
            }
        }

        composeTestRule.onNodeWithText("Back to library").assertIsDisplayed()
        composeTestRule.onNodeWithText("Back to library").performClick()
        assertEquals(1, backs)
    }
}
