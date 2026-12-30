package com.mori.feature.stats.impl

import com.mori.core.model.ReadingSession
import com.mori.core.model.dayStartMillis
import com.mori.core.model.previousDayStartMillis
import com.mori.core.testing.FakeComicsRepository
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class StatsAggregationEdgeCasesTest {

    private fun session(comicId: String, startedAt: Long, durationMs: Long, pages: Int) =
        ReadingSession(comicId, startedAt, startedAt + durationMs, pages)

    private fun daysAgo(todayStart: Long, days: Int): Long {
        var day = todayStart
        repeat(days) { day = previousDayStartMillis(day) }
        return day
    }

    @Test
    fun topBooksBreaksDurationTiesByPagesTurned() {
        val comics = listOf(
            FakeComicsRepository.comic("a"),
            FakeComicsRepository.comic("b"),
        )
        val sessions = listOf(
            session("a", 1_000L, 60_000L, 3),
            session("b", 2_000L, 60_000L, 12),
        )

        assertEquals(listOf("b", "a"), topBooks(sessions, comics).map { it.comic.id })
    }

    @Test
    fun topBooksLimitsToFiveInDescendingDurationOrder() {
        val comics = (1..7).map { FakeComicsRepository.comic("c$it") }
        val sessions = (1..7).map { n -> session("c$n", n * 1_000L, n * 10_000L, n) }

        val top = topBooks(sessions, comics)

        assertEquals(listOf("c7", "c6", "c5", "c4", "c3"), top.map { it.comic.id })
    }

    @Test
    fun topBooksIncludesZeroDurationSessionRankedLast() {
        val comics = listOf(
            FakeComicsRepository.comic("a"),
            FakeComicsRepository.comic("b"),
        )
        val sessions = listOf(
            session("a", 1_000L, 30_000L, 2),
            session("b", 2_000L, 0L, 0),
        )

        val top = topBooks(sessions, comics)

        assertEquals(listOf("a", "b"), top.map { it.comic.id })
        assertEquals(0L, top[1].durationMs)
    }

    @Test
    fun staleStreakHasZeroCurrentButKeepsLongest() {
        val today = dayStartMillis(System.currentTimeMillis())
        val sessions = listOf(
            session("a", daysAgo(today, 3) + 1_000L, 60_000L, 1),
            session("a", daysAgo(today, 2) + 1_000L, 60_000L, 1),
        )

        assertEquals(StreakInfo(current = 0, longest = 2), readingStreak(sessions, System.currentTimeMillis()))
    }

    @Test
    fun multipleSessionsOnOneDayCountOnceForStreak() {
        val today = dayStartMillis(System.currentTimeMillis())
        val sessions = listOf(
            session("a", today + 1_000L, 60_000L, 1),
            session("a", today + 120_000L, 60_000L, 1),
            session("b", today + 240_000L, 60_000L, 1),
        )

        assertEquals(StreakInfo(current = 1, longest = 1), readingStreak(sessions, System.currentTimeMillis()))
    }

    @Test
    fun singleSessionTodayStartsOneDayStreak() {
        val today = dayStartMillis(System.currentTimeMillis())

        val streak = readingStreak(
            listOf(session("a", today + 1_000L, 60_000L, 1)),
            System.currentTimeMillis(),
        )

        assertEquals(StreakInfo(current = 1, longest = 1), streak)
    }
}
