package com.mori.app

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.mori.core.designsystem.MoriCollapsingTopBar
import com.mori.core.designsystem.MoriIconButton
import com.mori.core.designsystem.MoriIcons
import com.mori.core.designsystem.MoriTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Collapsing top bar: the caller-supplied back action in the navigation
 * slot and any action buttons dispatch through their own callbacks, and
 * the title renders with no slots at all.
 */
@OptIn(ExperimentalMaterial3Api::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MoriTopBarBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun titleRendersWithoutNavigationOrActions() {
        composeTestRule.setContent {
            MoriTheme(expressiveMotion = false) {
                MoriCollapsingTopBar(title = "Settings")
            }
        }

        composeTestRule.onNodeWithText("Settings").assertIsDisplayed()
    }

    @Test
    fun backActionInNavigationSlotDispatches() {
        var backs = 0
        composeTestRule.setContent {
            MoriTheme(expressiveMotion = false) {
                MoriCollapsingTopBar(
                    title = "Detail",
                    navigationIcon = {
                        MoriIconButton(
                            onClick = { backs++ },
                            modifier = Modifier.testTag("top-bar-back"),
                        ) {
                            Icon(
                                imageVector = MoriIcons.Back,
                                contentDescription = "Back",
                            )
                        }
                    },
                )
            }
        }

        composeTestRule.onNodeWithText("Detail").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Back").assertIsDisplayed()
        composeTestRule.onNodeWithTag("top-bar-back").performClick()

        assertEquals(1, backs)
    }

    @Test
    fun actionSlotButtonDispatchesItsOwnCallback() {
        var actions = 0
        var backs = 0
        composeTestRule.setContent {
            MoriTheme(expressiveMotion = false) {
                MoriCollapsingTopBar(
                    title = "Library",
                    navigationIcon = {
                        MoriIconButton(
                            onClick = { backs++ },
                            modifier = Modifier.testTag("top-bar-back"),
                        ) {
                            Icon(
                                imageVector = MoriIcons.Back,
                                contentDescription = "Back",
                            )
                        }
                    },
                    actions = {
                        MoriIconButton(
                            onClick = { actions++ },
                            modifier = Modifier.testTag("top-bar-action"),
                        ) {
                            Icon(
                                imageVector = MoriIcons.MoreVert,
                                contentDescription = "More",
                            )
                        }
                    },
                )
            }
        }

        composeTestRule.onNodeWithTag("top-bar-action").performClick()

        assertEquals(1, actions)
        assertEquals(0, backs)
    }
}
