package com.mori.feature.reader.impl

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import com.mori.core.testing.FakeComicsRepository
import com.mori.core.testing.FakePreferencesDataSource
import com.mori.core.testing.TestDispatcherRule
import com.mori.core.testing.awaitWhere
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Navigation edges not covered by ReaderViewModelTest: clamping below the
 * first page, bumping into the start of the book, out-of-range pager
 * settles, and chrome toggling.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ReaderEdgeNavigationTest {

    @get:Rule
    val dispatcherRule = TestDispatcherRule()

    private fun viewModel(
        pageIndex: Int = 0,
        repository: FakeComicsRepository = FakeComicsRepository(
            mapOf("c" to FakeComicsRepository.comic("c")),
        ),
        preferences: FakePreferencesDataSource = FakePreferencesDataSource(),
    ) = ReaderViewModel(
        savedStateHandle = SavedStateHandle(mapOf("comicId" to "c", "pageIndex" to pageIndex)),
        repository = repository,
        preferences = preferences,
    )

    @Test
    fun seekBelowFirstPageClampsToZeroAndRevealsChrome() = runTest {
        val viewModel = viewModel(pageIndex = 3)
        viewModel.uiState.test {
            assertEquals(3, awaitReady().pageIndex)
            // A settled swipe hides the chrome; a seek must bring it back.
            viewModel.onAction(ReaderAction.PageChanged(3))
            assertEquals(false, awaitReadyWhere { it.pageIndex == 3 && !it.chromeVisible }.chromeVisible)

            viewModel.onAction(ReaderAction.SeekPage(-10))
            val clamped = awaitReadyWhere { it.pageIndex == 0 && it.chromeVisible }
            assertEquals(0, clamped.pageIndex)
            assertEquals(true, clamped.chromeVisible)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun prevPageOnFirstPageStaysPutAndRevealsChrome() = runTest {
        val viewModel = viewModel(pageIndex = 0)
        viewModel.uiState.test {
            assertEquals(0, awaitReady().pageIndex)
            viewModel.onAction(ReaderAction.PageChanged(0))
            assertEquals(false, awaitReadyWhere { it.pageIndex == 0 && !it.chromeVisible }.chromeVisible)

            viewModel.onAction(ReaderAction.PrevPage)
            val bumped = awaitReadyWhere { it.chromeVisible }
            assertEquals(0, bumped.pageIndex)
            assertEquals(true, bumped.chromeVisible)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun toggleChromeHidesAndShowsAgain() = runTest {
        val viewModel = viewModel()
        viewModel.uiState.test {
            assertEquals(true, awaitReady().chromeVisible)
            viewModel.onAction(ReaderAction.ToggleChrome)
            assertEquals(false, awaitReadyWhere { !it.chromeVisible }.chromeVisible)
            viewModel.onAction(ReaderAction.ToggleChrome)
            assertEquals(true, awaitReadyWhere { it.chromeVisible }.chromeVisible)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun pageChangedBeyondLastPageClampsAndSavesLastPage() = runTest {
        val repository = FakeComicsRepository(mapOf("c" to FakeComicsRepository.comic("c")))
        val viewModel = viewModel(repository = repository)
        viewModel.uiState.test {
            awaitReady()
            viewModel.onAction(ReaderAction.PageChanged(999))
            assertEquals(9, awaitReadyWhere { it.pageIndex == 9 }.pageIndex)
            dispatcherRule.testDispatcher.scheduler.advanceTimeBy(600)
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(listOf("c" to 9), repository.progressSaves)
    }

    @Test
    fun pageChangedBeforeFirstPageClampsToZero() = runTest {
        val viewModel = viewModel(pageIndex = 4)
        viewModel.uiState.test {
            assertEquals(4, awaitReady().pageIndex)
            viewModel.onAction(ReaderAction.PageChanged(-7))
            assertEquals(0, awaitReadyWhere { it.pageIndex == 0 }.pageIndex)
            cancelAndIgnoreRemainingEvents()
        }
    }

    private suspend fun ReceiveTurbine<ReaderUiState>.awaitReady(): ReaderUiState.Ready =
        awaitWhere { it is ReaderUiState.Ready } as ReaderUiState.Ready

    private suspend fun ReceiveTurbine<ReaderUiState>.awaitReadyWhere(
        predicate: (ReaderUiState.Ready) -> Boolean,
    ): ReaderUiState.Ready =
        awaitWhere { it is ReaderUiState.Ready && predicate(it) } as ReaderUiState.Ready
}
