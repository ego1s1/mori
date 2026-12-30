package com.mori.feature.onboarding.impl

import android.net.Uri
import app.cash.turbine.test
import com.mori.core.testing.FakePreferencesDataSource
import com.mori.core.testing.TestDispatcherRule
import com.mori.core.testing.awaitWhere
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class OnboardingCompletionTest {

    @get:Rule
    val dispatcherRule = TestDispatcherRule()

    private fun viewModel(
        preferences: FakePreferencesDataSource = FakePreferencesDataSource(),
    ) = Pair(OnboardingViewModel(preferences), preferences)

    private fun treeUri(): Uri = Uri.parse("content://com.example/tree/1")

    @Test
    fun skipEmitsFinishedAndMarksOnboardingComplete() = runTest {
        val (viewModel, preferences) = viewModel()
        viewModel.finished.test {
            viewModel.onAction(OnboardingAction.Skip)
            awaitItem()
            cancelAndIgnoreRemainingEvents()
        }
        preferences.onboardingCompleted.test {
            assertEquals(true, awaitItem())
        }
    }

    @Test
    fun finishFromAppearanceEmitsFinished() = runTest {
        val (viewModel, preferences) = viewModel()
        viewModel.uiState.test {
            assertEquals(OnboardingUiState.Welcome, awaitItem())
            viewModel.onAction(OnboardingAction.GetStarted)
            assertEquals(OnboardingUiState.Folder(), awaitItem())
            viewModel.onAction(OnboardingAction.FolderSelected(treeUri()))
            assertTrue(awaitItem() is OnboardingUiState.Appearance)
            cancelAndIgnoreRemainingEvents()
        }
        viewModel.finished.test {
            viewModel.onAction(OnboardingAction.Finish)
            awaitItem()
            cancelAndIgnoreRemainingEvents()
        }
        preferences.onboardingCompleted.test {
            assertEquals(true, awaitItem())
        }
    }

    @Test
    fun backAtWelcomeStaysAtWelcome() = runTest {
        val (viewModel, _) = viewModel()
        viewModel.uiState.test {
            assertEquals(OnboardingUiState.Welcome, awaitItem())
            viewModel.onAction(OnboardingAction.BackStep)
            // No step change produces no new state; the current state is still Welcome.
            assertEquals(OnboardingUiState.Welcome, viewModel.uiState.value)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun folderSelectionAfterDismissalClearsHintWhenReturning() = runTest {
        val (viewModel, _) = viewModel()
        viewModel.uiState.test {
            assertEquals(OnboardingUiState.Welcome, awaitItem())
            viewModel.onAction(OnboardingAction.GetStarted)
            assertEquals(OnboardingUiState.Folder(), awaitItem())
            viewModel.onAction(OnboardingAction.FolderPickerDismissed)
            assertEquals(OnboardingUiState.Folder(pickerHintVisible = true), awaitItem())
            viewModel.onAction(OnboardingAction.FolderSelected(treeUri()))
            awaitWhere { it is OnboardingUiState.Appearance }
            viewModel.onAction(OnboardingAction.BackStep)
            assertEquals(
                OnboardingUiState.Folder(pickerHintVisible = false),
                awaitWhere { it == OnboardingUiState.Folder(pickerHintVisible = false) },
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun dynamicColorAndAmoledChoicesPersist() = runTest {
        val (viewModel, preferences) = viewModel()
        viewModel.uiState.test {
            assertEquals(OnboardingUiState.Welcome, awaitItem())
            viewModel.onAction(OnboardingAction.GetStarted)
            assertEquals(OnboardingUiState.Folder(), awaitItem())
            viewModel.onAction(OnboardingAction.FolderSelected(treeUri()))
            assertTrue(awaitItem() is OnboardingUiState.Appearance)
            viewModel.onAction(OnboardingAction.SetDynamicColor(false))
            viewModel.onAction(OnboardingAction.SetAmoled(true))
            val appearance = awaitItem()
            assertTrue(appearance is OnboardingUiState.Appearance)
            cancelAndIgnoreRemainingEvents()
        }
        preferences.themePreferences.test {
            val theme = awaitItem()
            assertEquals(false, theme.dynamicColor)
            assertEquals(true, theme.amoled)
        }
    }
}
