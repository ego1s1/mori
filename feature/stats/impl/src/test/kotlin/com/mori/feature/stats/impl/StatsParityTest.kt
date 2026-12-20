package com.mori.feature.stats.impl

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import app.cash.turbine.test
import com.mori.core.designsystem.MoriTheme
import com.mori.core.model.DailyReadingStat
import com.mori.core.model.ReadingStats
import com.mori.core.model.dayStartMillis
import com.mori.core.model.previousDayStartMillis
import com.mori.core.testing.FakeComicsRepository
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

/**
 * Second-wave stats parity: UI rendering of loading, empty, bento totals,
 * range selector, streak, clickable top books, calm motion, and streak/bucket
 * edge cases.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class StatsParityTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @get:Rule
    val dispatcherRule = TestDispatcherRule()

    private val dayMs = 86_400_000L

    private fun setScreen(
        uiState: StatsUiState,
        expressiveMotion: Boolean = false,
        onAction: (StatsAction) -> Unit = {},
        onReadClick: ((String) -> Unit)? = null,
    ) {
        composeTestRule.setContent {
            MoriTheme(expressiveMotion = expressiveMotion) {
                StatsScreen(
                    uiState = uiState,
                    onAction = onAction,
                    onReadClick = onReadClick,
                )
            }
        }
    }

    private fun sampleSuccess(
        totalSessions: Int = 4,
        topBooks: List<TopBook> = listOf(
            TopBook(
                comic = FakeComicsRepository.comic(id = "42", title = "Dune"),
                durationMs = 3_600_000L,
                pagesTurned = 45,
            ),
        ),
    ): StatsUiState.Success {
        val today = dayStartMillis(System.currentTimeMillis())
        return StatsUiState.Success(
            totals = ReadingStats(
                totalSessions = totalSessions,
                totalDurationMs = 5_400_000L,
                totalPagesTurned = 90,
                booksFinished = 1,
            ),
            buckets = (6 downTo 0).map { offset ->
                DailyReadingStat(
                    dayStartMillis = today - offset * dayMs,
                    durationMs = if (offset == 0) 3_600_000L else 300_000L,
                    pagesTurned = if (offset == 0) 45 else 5,
                    sessions = if (offset == 0) 2 else 1,
                )
            },
            range = StatsRange.WEEK,
            streak = StreakInfo(current = 2, longest = 5),
            topBooks = topBooks,
        )
    }

    @Test
    fun `loading state shows loading indicator`() {
        setScreen(StatsUiState.Loading)
        composeTestRule.onNodeWithTag(StatsTestTags.Loading).assertIsDisplayed()
    }

    @Test
    fun `zero sessions shows empty state`() {
        setScreen(sampleSuccess(totalSessions = 0, topBooks = emptyList()))
        composeTestRule.onNodeWithTag(StatsTestTags.EmptyState).assertIsDisplayed()
    }

    @Test
    fun `success state renders bento totals, chart, streak, and top books`() {
        setScreen(sampleSuccess())
        composeTestRule.onNodeWithTag(StatsTestTags.Content).assertIsDisplayed()
        composeTestRule.onNodeWithTag(StatsTestTags.Content)
            .performScrollToNode(hasTestTag(StatsTestTags.Chart))
        composeTestRule.onNodeWithTag(StatsTestTags.Chart).assertIsDisplayed()
        composeTestRule.onNodeWithTag(StatsTestTags.Content)
            .performScrollToNode(hasTestTag(StatsTestTags.Streak))
        composeTestRule.onNodeWithTag(StatsTestTags.Streak).assertIsDisplayed()
        composeTestRule.onNodeWithTag(StatsTestTags.Content)
            .performScrollToNode(hasTestTag(StatsTestTags.TopBooks))
        composeTestRule.onNodeWithTag(StatsTestTags.TopBooks).assertIsDisplayed()
        composeTestRule.onNodeWithTag(StatsTestTags.Content)
            .performScrollToNode(hasText("Dune"))
        composeTestRule.onNodeWithText("Dune").assertIsDisplayed()
    }

    @Test
    fun `range selector dispatches selected range`() {
        val actions = mutableListOf<StatsAction>()
        setScreen(sampleSuccess(), onAction = actions::add)
        composeTestRule.onNodeWithTag(StatsTestTags.Content)
            .performScrollToNode(hasTestTag(StatsTestTags.Chart))
        composeTestRule.onNodeWithTag(StatsTestTags.rangeFor(StatsRange.MONTH)).performClick()
        assertTrue(actions.any { it == StatsAction.SelectRange(StatsRange.MONTH) })
    }

    @Test
    fun `top book row dispatches onReadClick when wired`() {
        val clicked = mutableListOf<String>()
        setScreen(sampleSuccess(), onReadClick = clicked::add)
        composeTestRule.onNodeWithTag(StatsTestTags.Content)
            .performScrollToNode(hasText("Dune"))
        composeTestRule.onNodeWithText("Dune").performClick()
        assertEquals(listOf("42"), clicked)
    }

    @Test
    fun `stale reads count in totals but leave week chart idle`() = runTest {
        val repository = FakeComicsRepository(listOf(FakeComicsRepository.comic("old")))
        val today = dayStartMillis(System.currentTimeMillis())
        val staleStart = today - 100 * dayMs + 1_000L
        repository.recordSession("old", staleStart, staleStart + 60_000L, pagesTurned = 5)

        StatsViewModel(repository).uiState.test {
            val state = awaitWhere { it is StatsUiState.Success } as StatsUiState.Success
            assertEquals(1, state.totals.totalSessions)
            assertTrue(state.buckets.all { it.sessions == 0 })
        }
    }

    @Test
    fun `yesterday-only read keeps a one-day current streak`() = runTest {
        val repository = FakeComicsRepository(listOf(FakeComicsRepository.comic("y")))
        val today = dayStartMillis(System.currentTimeMillis())
        val yesterday = previousDayStartMillis(today)
        repository.recordSession("y", yesterday + 1_000L, yesterday + 61_000L, pagesTurned = 4)

        StatsViewModel(repository).uiState.test {
            val state = awaitWhere { it is StatsUiState.Success } as StatsUiState.Success
            assertEquals(StreakInfo(current = 1, longest = 1), state.streak)
        }
    }

    @Test
    fun `day start is idempotent and never after its input`() {
        val now = System.currentTimeMillis()
        val start = dayStartMillis(now)
        assertTrue(start <= now)
        assertEquals(start, dayStartMillis(start))
        assertEquals(start, dayStartMillis(start + 3_600_000L))
    }
}
