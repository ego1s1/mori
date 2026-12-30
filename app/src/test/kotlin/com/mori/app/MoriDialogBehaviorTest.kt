package com.mori.app

import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.mori.core.designsystem.MoriAlertDialog
import com.mori.core.designsystem.MoriConfirmDialog
import com.mori.core.designsystem.MoriTextButton
import com.mori.core.designsystem.MoriTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Confirm dialog: title, message, and both actions render, and each
 * action fires only its own callback.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MoriDialogBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun setConfirmDialog(
        confirms: MutableList<Unit>,
        dismisses: MutableList<Unit>,
        dismissLabel: String? = "Cancel",
        destructive: Boolean = false,
    ) {
        composeTestRule.setContent {
            MoriTheme(expressiveMotion = false) {
                MoriConfirmDialog(
                    title = "Remove comic",
                    message = "This cannot be undone.",
                    confirmLabel = "Remove",
                    onConfirm = { confirms += Unit },
                    onDismiss = { dismisses += Unit },
                    dismissLabel = dismissLabel,
                    destructive = destructive,
                    confirmTestTag = "confirm-remove",
                    dismissTestTag = "cancel-remove",
                )
            }
        }
    }

    @Test
    fun confirmDialogShowsTitleMessageAndActions() {
        setConfirmDialog(mutableListOf(), mutableListOf())

        composeTestRule.onNodeWithText("Remove comic").assertIsDisplayed()
        composeTestRule.onNodeWithText("This cannot be undone.").assertIsDisplayed()
        composeTestRule.onNodeWithText("Remove").assertIsDisplayed()
        composeTestRule.onNodeWithText("Cancel").assertIsDisplayed()
    }

    @Test
    fun confirmButtonFiresOnlyConfirm() {
        val confirms = mutableListOf<Unit>()
        val dismisses = mutableListOf<Unit>()
        setConfirmDialog(confirms, dismisses)

        composeTestRule.onNodeWithTag("confirm-remove").performClick()

        assertEquals(1, confirms.size)
        assertEquals(0, dismisses.size)
    }

    @Test
    fun dismissButtonFiresOnlyDismiss() {
        val confirms = mutableListOf<Unit>()
        val dismisses = mutableListOf<Unit>()
        setConfirmDialog(confirms, dismisses)

        composeTestRule.onNodeWithTag("cancel-remove").performClick()

        assertEquals(0, confirms.size)
        assertEquals(1, dismisses.size)
    }

    @Test
    fun dialogWithoutDismissLabelShowsNoDismissButton() {
        val confirms = mutableListOf<Unit>()
        setConfirmDialog(confirms, mutableListOf(), dismissLabel = null)

        composeTestRule.onNodeWithText("Cancel").assertDoesNotExist()
        composeTestRule.onNodeWithText("Remove").performClick()
        assertEquals(1, confirms.size)
    }

    @Test
    fun destructiveConfirmStillDispatches() {
        val confirms = mutableListOf<Unit>()
        setConfirmDialog(confirms, mutableListOf(), destructive = true)

        composeTestRule.onNodeWithTag("confirm-remove").performClick()

        assertEquals(1, confirms.size)
    }

    @Test
    fun alertDialogRendersSlotsAndWiresButtons() {
        val confirms = mutableListOf<Unit>()
        val dismisses = mutableListOf<Unit>()
        composeTestRule.setContent {
            MoriTheme(expressiveMotion = false) {
                MoriAlertDialog(
                    onDismissRequest = { dismisses += Unit },
                    title = { Text("Custom title") },
                    text = { Text("Custom body") },
                    confirmButton = {
                        MoriTextButton(onClick = { confirms += Unit }) {
                            Text("Sure")
                        }
                    },
                    dismissButton = {
                        MoriTextButton(onClick = { dismisses += Unit }) {
                            Text("Nope")
                        }
                    },
                )
            }
        }

        composeTestRule.onNodeWithText("Custom title").assertIsDisplayed()
        composeTestRule.onNodeWithText("Custom body").assertIsDisplayed()

        composeTestRule.onNodeWithText("Sure").performClick()
        composeTestRule.onNodeWithText("Nope").performClick()

        assertEquals(1, confirms.size)
        assertEquals(1, dismisses.size)
    }
}
