package com.mori.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import com.mori.core.designsystem.MoriSheet
import com.mori.core.designsystem.MoriTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * App sheet seam: content renders inside the modal sheet, a pinned sheet
 * occupies the requested fraction of the window height (not its intrinsic
 * content height and not the full window), and a downward swipe on a
 * pinned sheet dismisses it through the caller's callback.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MoriSheetBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun sheetShowsItsContent() {
        composeTestRule.setContent {
            MoriTheme(expressiveMotion = false) {
                MoriSheet(onDismissRequest = {}) {
                    Text("Sheet body copy", modifier = Modifier.testTag("sheet-body"))
                }
            }
        }

        composeTestRule.onNodeWithText("Sheet body copy").assertIsDisplayed()
    }

    @Test
    fun pinnedSheetOccupiesRequestedFractionOfWindowHeight() {
        var windowHeightPx = 0
        composeTestRule.setContent {
            windowHeightPx = LocalWindowInfo.current.containerSize.height
            MoriTheme(expressiveMotion = false) {
                MoriSheet(
                    onDismissRequest = {},
                    pinnedHeightFraction = 0.5f,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight()
                            .testTag("pinned-body"),
                    ) {
                        Text("Pinned body copy")
                    }
                }
            }
        }

        composeTestRule.onNodeWithText("Pinned body copy").assertIsDisplayed()

        val bodyHeight = composeTestRule
            .onNodeWithTag("pinned-body")
            .fetchSemanticsNode()
            .boundsInRoot
            .height
        val ratio = bodyHeight / windowHeightPx

        assertTrue(
            "pinned body height ${bodyHeight}px should be about half of window height ${windowHeightPx}px, ratio=$ratio",
            ratio in 0.35f..0.65f,
        )
    }

    @Test
    fun downwardSwipeOnPinnedSheetDismissesThroughCallback() {
        val dismissals = mutableListOf<Unit>()
        composeTestRule.setContent {
            MoriTheme(expressiveMotion = false) {
                MoriSheet(
                    onDismissRequest = { dismissals += Unit },
                    pinnedHeightFraction = 0.5f,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight()
                            .testTag("pinned-body"),
                    ) {
                        Text("Swipe me away")
                    }
                }
            }
        }

        composeTestRule.onNodeWithTag("pinned-body").performTouchInput { swipeDown() }
        composeTestRule.waitForIdle()

        assertEquals(1, dismissals.size)
    }
}
