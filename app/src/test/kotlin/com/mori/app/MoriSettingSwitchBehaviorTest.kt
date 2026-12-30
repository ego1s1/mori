package com.mori.app

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.mori.core.designsystem.MoriSettingSwitch
import com.mori.core.designsystem.MoriTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Settings switch row: title and subtitle render, the row carries on/off
 * switch semantics matching its state, tapping the row flips the reported
 * value, and a disabled row reports itself not enabled.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MoriSettingSwitchBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun checkedRowReportsOnAndUncheckedReportsOff() {
        composeTestRule.setContent {
            MoriTheme(expressiveMotion = false) {
                Column {
                    MoriSettingSwitch(
                        title = "Wi-Fi only",
                        subtitle = "Sync on metered links",
                        checked = true,
                        onCheckedChange = {},
                    )
                    MoriSettingSwitch(
                        title = "Autoplay",
                        checked = false,
                        onCheckedChange = {},
                    )
                }
            }
        }

        composeTestRule.onNodeWithText("Wi-Fi only").assertIsDisplayed().assertIsOn()
        composeTestRule.onNodeWithText("Sync on metered links").assertIsDisplayed()
        composeTestRule.onNodeWithText("Autoplay").assertIsDisplayed().assertIsOff()
    }

    @Test
    fun tappingRowReportsNegatedValue() {
        val changes = mutableListOf<Boolean>()
        composeTestRule.setContent {
            MoriTheme(expressiveMotion = false) {
                var checked by remember { mutableStateOf(true) }
                MoriSettingSwitch(
                    title = "Wi-Fi only",
                    checked = checked,
                    onCheckedChange = {
                        checked = it
                        changes += it
                    },
                )
            }
        }

        composeTestRule.onNodeWithText("Wi-Fi only").assertIsOn().performClick()

        assertEquals(listOf(false), changes)
        composeTestRule.onNodeWithText("Wi-Fi only").assertIsOff()
    }

    @Test
    fun disabledRowIsNotEnabledAndEnabledRowIs() {
        composeTestRule.setContent {
            MoriTheme(expressiveMotion = false) {
                Column {
                    MoriSettingSwitch(
                        title = "Locked setting",
                        checked = true,
                        onCheckedChange = {},
                        enabled = false,
                        modifier = Modifier.testTag("locked-row"),
                    )
                    MoriSettingSwitch(
                        title = "Open setting",
                        checked = false,
                        onCheckedChange = {},
                        modifier = Modifier.testTag("open-row"),
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("locked-row").assertIsNotEnabled()
        composeTestRule.onNodeWithTag("open-row").assertIsEnabled()
    }
}
