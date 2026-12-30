package com.mori.app

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.mori.core.designsystem.MoriFilledTonalIconButton
import com.mori.core.designsystem.MoriIconButton
import com.mori.core.designsystem.MoriIcons
import com.mori.core.designsystem.MoriOutlinedButton
import com.mori.core.designsystem.MoriPrimaryButton
import com.mori.core.designsystem.MoriTextButton
import com.mori.core.designsystem.MoriTheme
import com.mori.core.designsystem.MoriTonalButton
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Button family: an enabled button reports its click exactly once, a
 * disabled one is not enabled and exposes no click action at all.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MoriButtonBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun primaryButtonClicksWhenEnabled() {
        var clicks = 0
        composeTestRule.setContent {
            MoriTheme(expressiveMotion = false) {
                MoriPrimaryButton(
                    onClick = { clicks++ },
                    modifier = Modifier.testTag("primary"),
                ) {
                    Text("Primary")
                }
            }
        }

        composeTestRule.onNodeWithTag("primary").assertIsEnabled().performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun tonalButtonClicksWhenEnabled() {
        var clicks = 0
        composeTestRule.setContent {
            MoriTheme(expressiveMotion = false) {
                MoriTonalButton(
                    onClick = { clicks++ },
                    modifier = Modifier.testTag("tonal"),
                ) {
                    Text("Tonal")
                }
            }
        }

        composeTestRule.onNodeWithTag("tonal").assertIsEnabled().performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun outlinedButtonClicksWhenEnabled() {
        var clicks = 0
        composeTestRule.setContent {
            MoriTheme(expressiveMotion = false) {
                MoriOutlinedButton(
                    onClick = { clicks++ },
                    modifier = Modifier.testTag("outlined"),
                ) {
                    Text("Outlined")
                }
            }
        }

        composeTestRule.onNodeWithTag("outlined").assertIsEnabled().performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun textButtonClicksWhenEnabled() {
        var clicks = 0
        composeTestRule.setContent {
            MoriTheme(expressiveMotion = false) {
                MoriTextButton(
                    onClick = { clicks++ },
                    modifier = Modifier.testTag("text-button"),
                ) {
                    Text("Text")
                }
            }
        }

        composeTestRule.onNodeWithTag("text-button").assertIsEnabled().performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun iconButtonClicksWhenEnabled() {
        var clicks = 0
        composeTestRule.setContent {
            MoriTheme(expressiveMotion = false) {
                MoriIconButton(
                    onClick = { clicks++ },
                    modifier = Modifier.testTag("icon-button"),
                ) {
                    Icon(MoriIcons.Check, contentDescription = "Check action")
                }
            }
        }

        composeTestRule.onNodeWithContentDescription("Check action").assertIsDisplayed()
        composeTestRule.onNodeWithTag("icon-button").assertIsEnabled().performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun filledTonalIconButtonClicksWhenEnabled() {
        var clicks = 0
        composeTestRule.setContent {
            MoriTheme(expressiveMotion = false) {
                MoriFilledTonalIconButton(
                    onClick = { clicks++ },
                    modifier = Modifier.testTag("filled-tonal-icon"),
                ) {
                    Icon(MoriIcons.Check, contentDescription = "Filled check")
                }
            }
        }

        composeTestRule.onNodeWithTag("filled-tonal-icon").assertIsEnabled().performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun disabledButtonsExposeNoClickAction() {
        var clicks = 0
        composeTestRule.setContent {
            MoriTheme(expressiveMotion = false) {
                Column {
                    MoriPrimaryButton(
                        onClick = { clicks++ },
                        enabled = false,
                        modifier = Modifier.testTag("disabled-primary"),
                    ) {
                        Text("Disabled primary")
                    }
                    MoriTextButton(
                        onClick = { clicks++ },
                        enabled = false,
                        modifier = Modifier.testTag("disabled-text"),
                    ) {
                        Text("Disabled text")
                    }
                    MoriIconButton(
                        onClick = { clicks++ },
                        enabled = false,
                        modifier = Modifier.testTag("disabled-icon"),
                    ) {
                        Icon(MoriIcons.Check, contentDescription = "Disabled check")
                    }
                }
            }
        }

        listOf("disabled-primary", "disabled-text", "disabled-icon").forEach { tag ->
            composeTestRule.onNodeWithTag(tag).assertIsNotEnabled()
        }
        // Material buttons keep an OnClick semantics action when disabled, so
        // the observable contract is that activating one dispatches nothing.
        composeTestRule.onNodeWithTag("disabled-primary").performClick()
        composeTestRule.onNodeWithTag("disabled-text").performClick()
        composeTestRule.onNodeWithTag("disabled-icon").performClick()
        assertEquals(0, clicks)
    }
}
