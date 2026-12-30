package com.mori.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.mori.core.designsystem.MoriChoiceGroup
import com.mori.core.designsystem.MoriChoiceOption
import com.mori.core.designsystem.MoriFilterPills
import com.mori.core.designsystem.MoriIcons
import com.mori.core.designsystem.MoriTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Shared choice pills: every option renders, exactly the selected index
 * carries selected semantics, and tapping a pill reports its index back.
 * Emphasis on the selected label is a text-style choice with no semantics
 * surface, so selection is asserted through semantics, not pixels.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MoriChoiceGroupBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val options = listOf(
        MoriChoiceOption(label = "System"),
        MoriChoiceOption(label = "Light", icon = MoriIcons.Check),
        MoriChoiceOption(label = "Dark"),
    )

    private fun setGroup(
        selectedIndex: Int = 0,
        onSelect: (Int) -> Unit = {},
    ) {
        composeTestRule.setContent {
            MoriTheme(expressiveMotion = false) {
                MoriChoiceGroup(
                    options = options,
                    selectedIndex = selectedIndex,
                    onSelect = onSelect,
                    testTagFor = { "choice:$it" },
                )
            }
        }
    }

    @Test
    fun rendersEveryOptionLabel() {
        setGroup()

        composeTestRule.onNodeWithText("System").assertIsDisplayed()
        composeTestRule.onNodeWithText("Light").assertIsDisplayed()
        composeTestRule.onNodeWithText("Dark").assertIsDisplayed()
    }

    @Test
    fun onlySelectedOptionCarriesSelectedSemantics() {
        setGroup(selectedIndex = 1)

        composeTestRule.onNodeWithTag("choice:System").assertIsNotSelected()
        composeTestRule.onNodeWithTag("choice:Light").assertIsSelected()
        composeTestRule.onNodeWithTag("choice:Dark").assertIsNotSelected()
    }

    @Test
    fun tappingUnselectedPillReportsItsIndex() {
        val selected = mutableListOf<Int>()
        setGroup(selectedIndex = 0, onSelect = selected::add)

        composeTestRule.onNodeWithTag("choice:Dark").performClick()

        assertEquals(listOf(2), selected)
    }

    @Test
    fun tappingSelectedPillReportsItsIndexAgain() {
        val selected = mutableListOf<Int>()
        setGroup(selectedIndex = 2, onSelect = selected::add)

        composeTestRule.onNodeWithTag("choice:Dark").performClick()

        assertEquals(listOf(2), selected)
    }

    @Test
    fun selectionFollowsStateUpdates() {
        composeTestRule.setContent {
            MoriTheme(expressiveMotion = false) {
                var current by remember { mutableStateOf(0) }
                MoriChoiceGroup(
                    options = options,
                    selectedIndex = current,
                    onSelect = { current = it },
                    testTagFor = { "choice:$it" },
                )
            }
        }

        composeTestRule.onNodeWithTag("choice:System").assertIsSelected()
        composeTestRule.onNodeWithTag("choice:Light").performClick()
        composeTestRule.onNodeWithTag("choice:Light").assertIsSelected()
        composeTestRule.onNodeWithTag("choice:System").assertIsNotSelected()
    }

    @Test
    fun emptyOptionsRenderNothingAndStayQuiet() {
        composeTestRule.setContent {
            MoriTheme(expressiveMotion = false) {
                MoriChoiceGroup(
                    options = emptyList(),
                    selectedIndex = 0,
                    onSelect = {},
                    testTagFor = { "choice:$it" },
                )
            }
        }

        composeTestRule.onNodeWithText("System").assertDoesNotExist()
    }

    @Test
    fun filterPillsReportSelectionAndSelectedSemantics() {
        val selected = mutableListOf<Int>()
        composeTestRule.setContent {
            MoriTheme(expressiveMotion = false) {
                MoriFilterPills(
                    options = options,
                    selectedIndex = 0,
                    onSelect = selected::add,
                    testTagFor = { "filter-pill:$it" },
                )
            }
        }

        composeTestRule.onNodeWithTag("filter-pill:0").assertIsSelected()
        composeTestRule.onNodeWithTag("filter-pill:2").assertIsNotSelected()
        composeTestRule.onNodeWithTag("filter-pill:2").performClick()

        assertEquals(listOf(2), selected)
    }
}
