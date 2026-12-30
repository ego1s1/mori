package com.mori.feature.settings.impl

import app.cash.turbine.test
import com.mori.core.data.UpdateChecker
import com.mori.core.model.FilterBlendMode
import com.mori.core.model.FilterColorTone
import com.mori.core.model.ReaderNavMode
import com.mori.core.model.TapInvertMode
import com.mori.core.testing.FakeComicsRepository
import com.mori.core.testing.FakePreferencesDataSource
import com.mori.core.testing.TestDispatcherRule
import com.mori.core.testing.awaitAs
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
class SettingsViewModelEdgeCasesTest {

    @get:Rule
    val dispatcherRule = TestDispatcherRule()

    private fun viewModel(
        preferences: FakePreferencesDataSource = FakePreferencesDataSource(),
        repository: FakeComicsRepository = FakeComicsRepository(),
    ) = SettingsViewModel(preferences, repository, UpdateChecker())

    @Test
    fun readerNavModeAndTapInvertPersist() = runTest {
        val viewModel = viewModel()
        viewModel.uiState.test {
            awaitAs<SettingsUiState.Ready>()
            viewModel.onAction(SettingsAction.SetReaderNavMode(ReaderNavMode.KINDLISH))
            viewModel.onAction(SettingsAction.SetTapInvertMode(TapInvertMode.HORIZONTAL))
            val settled = awaitAs<SettingsUiState.Ready> {
                it.reader.navMode == ReaderNavMode.KINDLISH &&
                    it.reader.invertTaps == TapInvertMode.HORIZONTAL
            }
            assertEquals(ReaderNavMode.KINDLISH, settled.reader.navMode)
            assertEquals(TapInvertMode.HORIZONTAL, settled.reader.invertTaps)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun hapticsTogglePersists() = runTest {
        val viewModel = viewModel()
        viewModel.uiState.test {
            val initial = awaitAs<SettingsUiState.Ready>()
            assertEquals(true, initial.theme.hapticsEnabled)
            viewModel.onAction(SettingsAction.SetHapticsEnabled(false))
            val settled = awaitAs<SettingsUiState.Ready> { !it.theme.hapticsEnabled }
            assertEquals(false, settled.theme.hapticsEnabled)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun incognitoTogglesBackOff() = runTest {
        val viewModel = viewModel()
        viewModel.uiState.test {
            awaitAs<SettingsUiState.Ready> { !it.reader.incognito }
            viewModel.onAction(SettingsAction.ToggleIncognito)
            awaitAs<SettingsUiState.Ready> { it.reader.incognito }
            viewModel.onAction(SettingsAction.ToggleIncognito)
            val settled = awaitAs<SettingsUiState.Ready> { !it.reader.incognito }
            assertEquals(false, settled.reader.incognito)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun displayFilterContrastToneBlendAndEnablePersistWithClamping() = runTest {
        val viewModel = viewModel()
        viewModel.uiState.test {
            awaitAs<SettingsUiState.Ready>()
            viewModel.onAction(SettingsAction.SetDisplayContrast(2.5f))
            viewModel.onAction(SettingsAction.SetDisplayBrightness(-5f))
            viewModel.onAction(SettingsAction.SetDisplayColorTone(FilterColorTone.COOL_SLATE))
            viewModel.onAction(SettingsAction.SetDisplayBlendMode(FilterBlendMode.MULTIPLY))
            viewModel.onAction(SettingsAction.ToggleDisplayFilterEnabled)
            val settled = awaitAs<SettingsUiState.Ready> {
                !it.reader.displayFilter.enabled &&
                    it.reader.displayFilter.brightness == -1f &&
                    it.reader.displayFilter.contrast == 1f &&
                    it.reader.displayFilter.colorTone == FilterColorTone.COOL_SLATE &&
                    it.reader.displayFilter.blendMode == FilterBlendMode.MULTIPLY
            }
            assertEquals(false, settled.reader.displayFilter.enabled)
            assertEquals(-1f, settled.reader.displayFilter.brightness)
            assertEquals(1f, settled.reader.displayFilter.contrast)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun blankGroupCreateIsDroppedAndDialogStaysOpen() = runTest {
        val viewModel = viewModel()
        viewModel.uiState.test {
            awaitAs<SettingsUiState.Ready> { it.groups.isEmpty() }
            viewModel.onAction(SettingsAction.OpenCreateGroup)
            awaitAs<SettingsUiState.Ready> { it.groupDialog == GroupDialog.Create }
            viewModel.onAction(SettingsAction.CreateGroup("   "))
            val state = viewModel.uiState.value as SettingsUiState.Ready
            assertTrue(state.groups.isEmpty())
            assertEquals(GroupDialog.Create, state.groupDialog)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun blankGroupRenameIsDroppedAndDialogStaysOpen() = runTest {
        val viewModel = viewModel()
        viewModel.uiState.test {
            awaitAs<SettingsUiState.Ready>()
            viewModel.onAction(SettingsAction.CreateGroup("Favorites"))
            val created = awaitAs<SettingsUiState.Ready> { it.groups.size == 1 }
            val id = created.groups.single().id
            viewModel.onAction(SettingsAction.OpenRenameGroup(id, "Favorites"))
            awaitAs<SettingsUiState.Ready> { it.groupDialog == GroupDialog.Rename(id, "Favorites") }
            viewModel.onAction(SettingsAction.RenameGroup(id, "  "))
            val state = viewModel.uiState.value as SettingsUiState.Ready
            assertEquals("Favorites", state.groups.single().name)
            assertEquals(GroupDialog.Rename(id, "Favorites"), state.groupDialog)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun checkForUpdatesOnLaunchTogglePersistsToState() = runTest {
        val viewModel = viewModel()
        viewModel.uiState.test {
            val initial = awaitAs<SettingsUiState.Ready>()
            assertEquals(true, initial.checkForUpdatesOnLaunch)
            viewModel.onAction(SettingsAction.SetCheckForUpdatesOnLaunch(false))
            val settled = awaitAs<SettingsUiState.Ready> { !it.checkForUpdatesOnLaunch }
            assertEquals(false, settled.checkForUpdatesOnLaunch)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun confirmRemoveSourceWithNothingPendingIsNoOp() = runTest {
        val preferences = FakePreferencesDataSource()
        preferences.addSourceTreeUri("content://tree/comics")
        val viewModel = viewModel(preferences = preferences)
        viewModel.uiState.test {
            awaitAs<SettingsUiState.Ready> { it.sourceFolders.isNotEmpty() }
            viewModel.onAction(SettingsAction.ConfirmRemoveSource)
            val state = viewModel.uiState.value as SettingsUiState.Ready
            assertEquals(1, state.sourceFolders.size)
            assertEquals(null, state.removeFolderUri)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
