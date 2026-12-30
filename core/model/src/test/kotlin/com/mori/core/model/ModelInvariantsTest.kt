package com.mori.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelInvariantsTest {

    private fun comic(
        id: String = "a",
        pageCount: Int = 10,
        lastPageIndex: Int = 0,
        error: ComicError? = null,
        updatedAt: Long = 0L,
    ) = Comic(
        id = id,
        title = "Title $id",
        series = null,
        number = null,
        format = ComicFormat.CBZ,
        pageCount = pageCount,
        sourcePath = "/lib/$id.cbz",
        coverPath = null,
        lastPageIndex = lastPageIndex,
        sourceDisplayName = "$id.cbz",
        createdAt = 0L,
        updatedAt = updatedAt,
        error = error,
    )

    @Test
    fun singlePageBookIsBornFinishedAndOpensAtZero() {
        val single = comic(pageCount = 1, lastPageIndex = 0)

        assertTrue(single.isFinished)
        assertFalse(single.isInProgress)
        assertEquals(1f, single.progress)
        assertEquals(0, single.pagesLeft)
        assertEquals(0, single.resumeIndex)
    }

    @Test
    fun progressNeverLeavesZeroToOneForCorruptIndices() {
        assertEquals(0f, comic(pageCount = 10, lastPageIndex = -1).progress)
        assertEquals(1f, comic(pageCount = 10, lastPageIndex = 99).progress)
        assertFalse(comic(pageCount = 10, lastPageIndex = -1).isInProgress)
        assertFalse(comic(pageCount = 10, lastPageIndex = -1).isFinished)
    }

    @Test
    fun resumeTargetIsNullWhenNothingIsResumable() {
        assertNull(emptyList<Comic>().resumeTarget())
        assertNull(
            listOf(
                comic(id = "fresh", lastPageIndex = 0, updatedAt = 100L),
                comic(id = "broken", lastPageIndex = 5, error = ComicError.CORRUPT, updatedAt = 200L),
            ).resumeTarget(),
        )
    }

    @Test
    fun sessionDurationClampsBackwardsClockToZero() {
        val session = ReadingSession(comicId = "a", startedAt = 500L, endedAt = 100L, pagesTurned = 2)

        assertEquals(0L, session.durationMs)
    }

    @Test
    fun dailyBucketsRejectNonPositiveDayCounts() {
        val sessions = listOf(ReadingSession("a", startedAt = 0L, endedAt = 10L, pagesTurned = 1))

        assertEquals(emptyList<DailyReadingStat>(), sessions.dailyReadingStats(nowMillis = 0L, days = 0))
        assertEquals(emptyList<DailyReadingStat>(), sessions.dailyReadingStats(nowMillis = 0L, days = -3))
    }

    @Test
    fun displayFilterCoerceClampsEveryChannelIntoRange() {
        val coerced = DisplayFilter(
            brightness = 2f,
            contrast = -2f,
            nightTint = 5f,
        ).coerce()

        assertEquals(1f, coerced.brightness)
        assertEquals(-1f, coerced.contrast)
        assertEquals(1f, coerced.nightTint)

        val negative = DisplayFilter(brightness = -7f, contrast = 7f, nightTint = -1f).coerce()
        assertEquals(-1f, negative.brightness)
        assertEquals(1f, negative.contrast)
        assertEquals(0f, negative.nightTint)
    }

    @Test
    fun displayFilterCoercePreservesNonNumericChannels() {
        val filter = DisplayFilter(
            enabled = false,
            brightness = 0.25f,
            contrast = 0.1f,
            grayscale = true,
            invert = true,
            nightTint = 0.3f,
            colorTone = FilterColorTone.SEPIA_PAPER,
            blendMode = FilterBlendMode.MULTIPLY,
        )

        assertEquals(filter, filter.coerce())
    }

    @Test
    fun displayFilterNeutralIgnoresToneBlendAndEnabled() {
        assertTrue(DisplayFilter.Neutral.isNeutral)
        assertTrue(DisplayFilter().isNeutral)
        // Tone and blend only modulate the overlay channels; with every
        // channel at zero the render pipeline is skipped either way.
        assertTrue(DisplayFilter(colorTone = FilterColorTone.SEPIA_PAPER).isNeutral)
        assertTrue(DisplayFilter(blendMode = FilterBlendMode.SCREEN).isNeutral)
        assertTrue(DisplayFilter(enabled = false).isNeutral)
    }

    @Test
    fun displayFilterNonNeutralWhenAnyChannelEngaged() {
        assertFalse(DisplayFilter(brightness = 0.01f).isNeutral)
        assertFalse(DisplayFilter(contrast = -0.01f).isNeutral)
        assertFalse(DisplayFilter(grayscale = true).isNeutral)
        assertFalse(DisplayFilter(invert = true).isNeutral)
        assertFalse(DisplayFilter(nightTint = 0.01f).isNeutral)
    }

    @Test
    fun libraryQueryActiveFiltersIgnoreViewState() {
        assertFalse(LibraryQuery().hasActiveFilters())
        assertFalse(LibraryQuery(text = "saga").hasActiveFilters())
        assertFalse(LibraryQuery(displayMode = LibraryDisplayMode.LIST).hasActiveFilters())
        assertFalse(LibraryQuery(gridColumns = 3).hasActiveFilters())
        assertFalse(LibraryQuery(collapsedShelfIds = setOf(1L, 2L)).hasActiveFilters())
    }

    @Test
    fun libraryQueryActiveFiltersFlagSortFilterAndHideErrors() {
        assertTrue(LibraryQuery(sortOrder = LibrarySortOrder.TITLE).hasActiveFilters())
        assertTrue(LibraryQuery(filter = LibraryFilter.FAVORITES).hasActiveFilters())
        assertTrue(LibraryQuery(hideErrors = true).hasActiveFilters())
    }
}
