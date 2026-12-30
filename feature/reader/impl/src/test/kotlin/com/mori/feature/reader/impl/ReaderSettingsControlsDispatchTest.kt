package com.mori.feature.reader.impl

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasAnyChild
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import com.mori.core.designsystem.MoriTheme
import com.mori.core.model.DisplayFilter
import com.mori.core.model.FilterBlendMode
import com.mori.core.model.FilterColorTone
import com.mori.core.model.PageFit
import com.mori.core.model.ReadingDirection
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Settings-sheet control dispatch beyond the tap-zone/inversion coverage in
 * ReaderSettingsSheetTest: direction and fit choices, the remaining switch
 * rows, conditional sub-switches, and display-filter controls.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ReaderSettingsControlsDispatchTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun setSheet(
        direction: ReadingDirection = ReadingDirection.LEFT_TO_RIGHT,
        pageFit: PageFit = PageFit.WIDTH,
        cropMargins: Boolean = false,
        volumeKeys: Boolean = false,
        volumeKeysInverted: Boolean = false,
        incognito: Boolean = false,
        keepScreenOn: Boolean = true,
        showTapZones: Boolean = false,
        dualPageSplit: Boolean = false,
        dualPageInvert: Boolean = false,
        displayFilter: DisplayFilter = DisplayFilter(),
        onAction: (ReaderAction) -> Unit = {},
    ) {
        composeTestRule.setContent {
            MoriTheme(expressiveMotion = false) {
                ReaderSettingsSheetContent(
                    direction = direction,
                    pageFit = pageFit,
                    cropMargins = cropMargins,
                    volumeKeys = volumeKeys,
                    volumeKeysInverted = volumeKeysInverted,
                    incognito = incognito,
                    keepScreenOn = keepScreenOn,
                    showTapZones = showTapZones,
                    showPageCounter = true,
                    swipeToTurn = true,
                    dualPageSplit = dualPageSplit,
                    dualPageInvert = dualPageInvert,
                    displayFilter = displayFilter,
                    hasFilterOverride = false,
                    onAction = onAction,
                )
            }
        }
    }

    @Test
    fun directionAndFitChoicesDispatchSelection() {
        val actions = mutableListOf<ReaderAction>()
        setSheet(onAction = actions::add)

        composeTestRule.onNodeWithText("Right to left").performClick()
        composeTestRule.onNodeWithText("Height").performClick()
        composeTestRule.onNodeWithText("Original").performClick()

        assertEquals(
            listOf(
                ReaderAction.SetDirection(ReadingDirection.RIGHT_TO_LEFT),
                ReaderAction.SetPageFit(PageFit.HEIGHT),
                ReaderAction.SetPageFit(PageFit.ORIGINAL),
            ),
            actions,
        )
    }

    @Test
    fun cropKeepScreenIncognitoAndTapZoneSwitchesReflectStateAndDispatch() {
        val actions = mutableListOf<ReaderAction>()
        setSheet(
            cropMargins = false,
            keepScreenOn = true,
            incognito = false,
            showTapZones = false,
            onAction = actions::add,
        )

        composeTestRule.onNodeWithText("Crop margins").performScrollTo().assertIsOff()
        composeTestRule.onNodeWithText("Crop margins").performClick()
        composeTestRule.onNodeWithText("Keep screen on").performScrollTo().assertIsOn()
        composeTestRule.onNodeWithText("Keep screen on").performClick()
        composeTestRule.onNodeWithText("Incognito").performScrollTo().assertIsOff()
        composeTestRule.onNodeWithText("Incognito").performClick()
        composeTestRule.onNodeWithText("Preview tap zones").performScrollTo().assertIsOff()
        composeTestRule.onNodeWithText("Preview tap zones").performClick()

        assertEquals(
            listOf(
                ReaderAction.ToggleCrop,
                ReaderAction.ToggleKeepScreenOn,
                ReaderAction.ToggleIncognito,
                ReaderAction.ToggleTapZones,
            ),
            actions,
        )
    }

    @Test
    fun volumeInvertSwitchHiddenWhenVolumeKeysOff() {
        setSheet(volumeKeys = false)

        composeTestRule.onNodeWithText("Invert volume keys").assertDoesNotExist()
        composeTestRule.onNodeWithText("Volume keys turn pages").performScrollTo().assertIsOff()
    }

    @Test
    fun volumeInvertSwitchShownAndDispatchesWhenVolumeKeysOn() {
        val actions = mutableListOf<ReaderAction>()
        setSheet(volumeKeys = true, volumeKeysInverted = true, onAction = actions::add)

        composeTestRule.onNodeWithText("Invert volume keys").performScrollTo().assertIsOn()
        composeTestRule.onNodeWithText("Invert volume keys").performClick()
        composeTestRule.onNodeWithText("Volume keys turn pages").performScrollTo().assertIsOn()
        composeTestRule.onNodeWithText("Volume keys turn pages").performClick()

        assertEquals(
            listOf(
                ReaderAction.ToggleVolumeKeysInverted,
                ReaderAction.ToggleVolumeKeys,
            ),
            actions,
        )
    }

    @Test
    fun splitAndInvertSwitchesDispatchWhenSplitOn() {
        val actions = mutableListOf<ReaderAction>()
        setSheet(dualPageSplit = true, dualPageInvert = false, onAction = actions::add)

        composeTestRule.onNodeWithText("Invert split halves").performScrollTo().assertIsOff()
        composeTestRule.onNodeWithText("Invert split halves").performClick()
        composeTestRule.onNodeWithText("Split wide pages").performScrollTo().assertIsOn()
        composeTestRule.onNodeWithText("Split wide pages").performClick()

        assertEquals(
            listOf(
                ReaderAction.ToggleDualInvert,
                ReaderAction.ToggleDualSplit,
            ),
            actions,
        )
    }

    @Test
    fun filterMasterGrayscaleAndInvertSwitchesDispatch() {
        val actions = mutableListOf<ReaderAction>()
        setSheet(
            displayFilter = DisplayFilter(enabled = true, grayscale = false, invert = true),
            onAction = actions::add,
        )

        composeTestRule.onNodeWithText("Enable filters").performScrollTo().assertIsOn()
        composeTestRule.onNodeWithText("Enable filters").performClick()
        composeTestRule.onNodeWithText("Grayscale").performScrollTo().assertIsOff()
        composeTestRule.onNodeWithText("Grayscale").performClick()
        composeTestRule.onNodeWithText("Invert colors").performScrollTo().assertIsOn()
        composeTestRule.onNodeWithText("Invert colors").performClick()

        assertEquals(
            listOf(
                ReaderAction.ToggleFilterEnabled,
                ReaderAction.ToggleFilterGrayscale,
                ReaderAction.ToggleFilterInvert,
            ),
            actions,
        )
    }

    @Test
    fun filterToneAndBlendPillsDispatchSelection() {
        val actions = mutableListOf<ReaderAction>()
        setSheet(
            displayFilter = DisplayFilter(enabled = true),
            onAction = actions::add,
        )

        // The pills live in a horizontally scrolling row, so invoke the
        // pill's click action directly instead of touching off-screen pixels.
        composeTestRule.onNodeWithText("Sepia Paper").performScrollTo()
        composeTestRule.onNode(
            hasAnyChild(hasText("Sepia Paper")) and hasClickAction(),
            useUnmergedTree = true,
        ).performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.onNodeWithText("Multiply").performScrollTo()
        composeTestRule.onNode(
            hasAnyChild(hasText("Multiply")) and hasClickAction(),
            useUnmergedTree = true,
        ).performSemanticsAction(SemanticsActions.OnClick)

        assertEquals(
            listOf(
                ReaderAction.SetFilterColorTone(FilterColorTone.SEPIA_PAPER),
                ReaderAction.SetFilterBlendMode(FilterBlendMode.MULTIPLY),
            ),
            actions,
        )
    }

    @Test
    fun filterSlidersDispatchOnFinishAndPreviewWhileDragging() {
        val actions = mutableListOf<ReaderAction>()
        setSheet(
            displayFilter = DisplayFilter(enabled = true),
            onAction = actions::add,
        )

        val isSlider = SemanticsMatcher("hasProgressBarRangeInfo") { node ->
            node.config.contains(SemanticsProperties.ProgressBarRangeInfo)
        }
        val sliders = composeTestRule.onAllNodes(isSlider)
        assertEquals(3, sliders.fetchSemanticsNodes().size)

        sliders[0].performScrollTo()
            .performSemanticsAction(SemanticsActions.SetProgress) { it(0.5f) }
        sliders[1].performScrollTo()
            .performSemanticsAction(SemanticsActions.SetProgress) { it(-0.25f) }
        sliders[2].performScrollTo()
            .performSemanticsAction(SemanticsActions.SetProgress) { it(0.75f) }

        // Preview readouts follow the drag before any write lands.
        composeTestRule.onNodeWithText("50%").assertExists()
        composeTestRule.onNodeWithText("-25%").assertExists()
        composeTestRule.onNodeWithText("75%").assertExists()

        assertEquals(
            listOf(
                ReaderAction.SetFilterBrightness(0.5f),
                ReaderAction.SetFilterContrast(-0.25f),
                ReaderAction.SetFilterNightTint(0.75f),
            ),
            actions,
        )
    }
}
