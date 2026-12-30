package com.mori.feature.detail.impl

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.mori.core.testing.FakeComicsRepository
import com.mori.core.testing.TestDispatcherRule
import com.mori.core.testing.awaitAs
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Detail ViewModel behaviors not pinned by [DetailViewModelTest]: a
 * failed removal keeps the comic and clears the confirmation, a
 * duplicate shelf name surfaces ShelfNameTaken, blank shelf names
 * create nothing (while padded valid names are trimmed), toggling a
 * member off removes it, and sharing a missing comic emits nothing.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DetailViewModelBehaviorGapsTest {

    @get:Rule
    val dispatcherRule = TestDispatcherRule()

    private fun viewModel(
        comicId: String = "a",
        repository: FakeComicsRepository = FakeComicsRepository(
            mapOf("a" to FakeComicsRepository.comic("a")),
        ),
    ) = DetailViewModel(
        savedStateHandle = SavedStateHandle(mapOf("comicId" to comicId)),
        repository = repository,
    )

    @Test
    fun removeFailureKeepsComicAndClearsConfirmation() = runTest {
        val repository = FakeComicsRepository(mapOf("a" to FakeComicsRepository.comic("a")))
        repository.failRefreshWith = IllegalStateException("disk gone")
        val viewModel = viewModel(repository = repository)

        viewModel.uiState.test {
            awaitAs<DetailUiState.Ready>()
            viewModel.onAction(DetailAction.AskRemove)
            assertTrue((awaitItem() as DetailUiState.Ready).confirmRemove)
            cancelAndIgnoreRemainingEvents()
        }

        viewModel.messages.test {
            viewModel.onAction(DetailAction.ConfirmRemove)
            assertEquals(DetailMessage.RemoveFailed, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }

        viewModel.uiState.test {
            val state = awaitAs<DetailUiState.Ready>()
            assertEquals("a", state.comic.id)
            assertFalse(state.confirmRemove)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun duplicateShelfNameSendsShelfNameTakenAndAddsNothing() = runTest {
        val repository = FakeComicsRepository(mapOf("a" to FakeComicsRepository.comic("a")))
        repository.createCollection("Picks")
        val viewModel = viewModel(repository = repository)

        viewModel.uiState.test {
            awaitAs<DetailUiState.Ready>()
            viewModel.onAction(DetailAction.OpenShelves)
            awaitAs<DetailUiState.Ready> { it.shelves != null }
            cancelAndIgnoreRemainingEvents()
        }

        viewModel.messages.test {
            viewModel.onAction(DetailAction.CreateShelf("picks"))
            assertEquals(DetailMessage.ShelfNameTaken, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }

        viewModel.uiState.test {
            val state = awaitAs<DetailUiState.Ready> { it.shelves != null }
            assertEquals(1, state.shelves!!.collections.size)
            assertTrue(state.shelves!!.memberIds.isEmpty())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun blankShelfNameCreatesNothingButPaddedNameIsTrimmed() = runTest {
        val repository = FakeComicsRepository(mapOf("a" to FakeComicsRepository.comic("a")))
        val viewModel = viewModel(repository = repository)
        viewModel.uiState.test {
            awaitAs<DetailUiState.Ready>()
            viewModel.onAction(DetailAction.OpenShelves)
            awaitAs<DetailUiState.Ready> { it.shelves != null }

            viewModel.onAction(DetailAction.CreateShelf("   "))
            dispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
            val afterBlank = viewModel.uiState.value
            assertTrue(afterBlank is DetailUiState.Ready)
            assertTrue((afterBlank as DetailUiState.Ready).shelves!!.collections.isEmpty())

            viewModel.onAction(DetailAction.CreateShelf("  Picks  "))
            val created = awaitAs<DetailUiState.Ready> {
                it.shelves?.collections?.any { c -> c.name == "Picks" } == true &&
                    it.shelves?.memberIds?.size == 1
            }
            assertEquals(1, created.shelves!!.collections.size)
            assertEquals(1, created.shelves!!.memberIds.size)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun togglingMemberOffRemovesComicFromShelf() = runTest {
        val repository = FakeComicsRepository(mapOf("a" to FakeComicsRepository.comic("a")))
        val shelfId = repository.createCollection("Picks")
        repository.addToCollection(shelfId, "a")
        val viewModel = viewModel(repository = repository)
        viewModel.uiState.test {
            awaitAs<DetailUiState.Ready>()
            viewModel.onAction(DetailAction.OpenShelves)
            val open = awaitAs<DetailUiState.Ready> { it.shelves != null }
            assertTrue(shelfId in open.shelves!!.memberIds)

            viewModel.onAction(DetailAction.ToggleShelfMember(shelfId))
            val removed = awaitAs<DetailUiState.Ready> {
                it.shelves != null && shelfId !in it.shelves!!.memberIds
            }
            assertTrue(removed.shelves!!.memberIds.isEmpty())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun shareWhenComicMissingEmitsNothing() = runTest {
        val viewModel = viewModel(
            comicId = "ghost",
            repository = FakeComicsRepository(emptyMap()),
        )
        viewModel.uiState.test {
            assertTrue(awaitItem() is DetailUiState.Missing)
            cancelAndIgnoreRemainingEvents()
        }

        viewModel.messages.test {
            viewModel.onAction(DetailAction.Share)
            dispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
            expectNoEvents()
            cancelAndIgnoreRemainingEvents()
        }
    }
}
