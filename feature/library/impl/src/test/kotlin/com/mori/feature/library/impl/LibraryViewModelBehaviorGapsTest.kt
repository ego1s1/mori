package com.mori.feature.library.impl

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.mori.core.testing.FakeComicsRepository
import com.mori.core.testing.FakePreferencesDataSource
import com.mori.core.testing.TestDispatcherRule
import com.mori.core.testing.awaitAs
import com.mori.core.testing.awaitWhere
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * ViewModel behaviors not pinned by [LibraryViewModelTest]: clearing a
 * search restores the grid, an empty selected shelf stays selected,
 * menu actions without an open menu are no-ops, reopening the menu
 * clears a pending delete confirmation, a shelf toggles twice, rescan
 * progress and refreshing clear when the run finishes, and typed
 * search text round-trips through saved state.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LibraryViewModelBehaviorGapsTest {

    @get:Rule
    val dispatcherRule = TestDispatcherRule()

    private fun viewModel(
        repository: FakeComicsRepository = FakeComicsRepository(),
        savedStateHandle: SavedStateHandle = SavedStateHandle(),
        preferences: FakePreferencesDataSource = FakePreferencesDataSource(),
    ) = LibraryViewModel(savedStateHandle, repository, preferences)

    @Test
    fun clearingSearchRestoresAllComics() = runTest {
        val repository = FakeComicsRepository(
            listOf(
                FakeComicsRepository.comic("a", title = "Apple"),
                FakeComicsRepository.comic("b", title = "Banana"),
            ),
        )
        val viewModel = viewModel(repository)
        viewModel.uiState.test {
            assertEquals(2, awaitAs<LibraryUiState.Success>().comics.size)

            viewModel.onAction(LibraryAction.SearchTextChanged("app"))
            assertEquals(
                listOf("a"),
                awaitAs<LibraryUiState.Success> { it.comics.map { c -> c.id } == listOf("a") }
                    .comics.map { it.id },
            )

            viewModel.onAction(LibraryAction.SearchTextChanged(""))
            val restored = awaitAs<LibraryUiState.Success> { it.comics.size == 2 && it.query.text.isEmpty() }
            assertEquals(2, restored.comics.size)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun selectedEmptyShelfShowsEmptyGridAndKeepsSelection() = runTest {
        val repository = FakeComicsRepository(
            listOf(FakeComicsRepository.comic("a", title = "Apple")),
        )
        val shelfId = repository.createCollection("Empty shelf")
        val viewModel = viewModel(repository)
        viewModel.uiState.test {
            awaitAs<LibraryUiState.Success>()
            viewModel.onAction(LibraryAction.SelectCollection(shelfId))
            val selected = awaitAs<LibraryUiState.Success> { it.selectedCollectionId == shelfId }
            // A selected shelf with no members is an empty grid, distinct
            // from "no shelf selected" (which would show every comic).
            assertTrue(selected.comics.isEmpty())
            assertTrue(selected.sections.isEmpty())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun menuActionsWithoutOpenMenuAreNoOps() = runTest {
        val repository = FakeComicsRepository(
            listOf(FakeComicsRepository.comic("a", title = "Apple")),
        )
        val viewModel = viewModel(repository)
        viewModel.observeMenu().test {
            assertEquals(null, awaitItem().comicId)

            viewModel.onAction(LibraryAction.ToggleMenuBookmark)
            viewModel.onAction(LibraryAction.ConfirmMenuDelete)
            dispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
            expectNoEvents()
            assertTrue(repository.bookmarkToggles.isEmpty())
            assertTrue(repository.removedIds.isEmpty())

            // Paired positive: with a menu open the same actions act.
            viewModel.onAction(LibraryAction.OpenMenu("a"))
            awaitAs<LibraryViewModel.MenuState> { it.comicId == "a" }
            viewModel.onAction(LibraryAction.ToggleMenuBookmark)
            assertEquals(listOf("a"), repository.bookmarkToggles)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun openingAnotherMenuClearsPendingDeleteConfirm() = runTest {
        val repository = FakeComicsRepository(
            listOf(
                FakeComicsRepository.comic("a", title = "Apple"),
                FakeComicsRepository.comic("b", title = "Banana"),
            ),
        )
        val viewModel = viewModel(repository)
        viewModel.observeMenu().test {
            awaitItem()
            viewModel.onAction(LibraryAction.OpenMenu("a"))
            awaitAs<LibraryViewModel.MenuState> { it.comicId == "a" }
            viewModel.onAction(LibraryAction.OpenMenuDelete)
            assertTrue(awaitAs<LibraryViewModel.MenuState> { it.deleteConfirm }.deleteConfirm)

            viewModel.onAction(LibraryAction.OpenMenu("b"))
            val reopened = awaitWhere<LibraryViewModel.MenuState> {
                it.comicId == "b" && !it.deleteConfirm
            }
            assertEquals(false, reopened.deleteConfirm)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun togglingShelfCollapsedTwiceRestoresExpanded() = runTest {
        val repository = FakeComicsRepository(
            listOf(FakeComicsRepository.comic("a", title = "Apple")),
        )
        val shelfId = repository.createCollection("Favorites")
        repository.addToCollection(shelfId, "a")
        val viewModel = viewModel(repository)
        viewModel.uiState.test {
            awaitAs<LibraryUiState.Success> { it.sections.size == 1 }

            viewModel.onAction(LibraryAction.ToggleShelfCollapsed(shelfId))
            val collapsed = awaitAs<LibraryUiState.Success> {
                it.sections.firstOrNull { s -> s.id == shelfId }?.collapsed == true
            }
            assertTrue(collapsed.sections[0].collapsed)

            viewModel.onAction(LibraryAction.ToggleShelfCollapsed(shelfId))
            val expanded = awaitAs<LibraryUiState.Success> {
                it.sections.firstOrNull { s -> s.id == shelfId }?.collapsed == false
            }
            assertEquals(false, expanded.sections[0].collapsed)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun rescanProgressAndRefreshingClearWhenRunFinishes() = runTest {
        val repository = FakeComicsRepository().apply {
            linkReport = com.mori.core.model.ImportReport(2, 2, 0)
            indexGate = CompletableDeferred()
        }
        val preferences = FakePreferencesDataSource(initialTrees = setOf("content://tree/old"))
        val viewModel = viewModel(repository, preferences = preferences)
        viewModel.uiState.test {
            val running = awaitAs<LibraryUiState.Success> { it.indexProgress != null }
            assertEquals(0, running.indexProgress?.done)
            assertEquals(2, running.indexProgress?.total)
            assertTrue(running.refreshing)

            repository.indexGate?.complete(Unit)
            val settled = awaitAs<LibraryUiState.Success> {
                it.indexProgress == null && !it.refreshing
            }
            assertEquals(null, settled.indexProgress)
            assertEquals(false, settled.refreshing)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun typedSearchTextRestoresIntoFreshViewModelFromSameSavedState() = runTest {
        val handle = SavedStateHandle()
        val repository = FakeComicsRepository(
            listOf(
                FakeComicsRepository.comic("a", title = "Apple"),
                FakeComicsRepository.comic("b", title = "Banana"),
            ),
        )
        val first = viewModel(repository, savedStateHandle = handle)
        first.uiState.test {
            awaitAs<LibraryUiState.Success>()
            first.onAction(LibraryAction.SearchTextChanged("ban"))
            awaitAs<LibraryUiState.Success> { it.query.text == "ban" }
            cancelAndIgnoreRemainingEvents()
        }

        val second = viewModel(repository, savedStateHandle = handle)
        second.uiState.test {
            val restored = awaitAs<LibraryUiState.Success> { it.query.text == "ban" }
            assertEquals("ban", restored.query.text)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
