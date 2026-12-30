package com.mori.core.data

import com.mori.core.database.ComicEntity
import com.mori.core.model.Comic
import com.mori.core.model.ComicError
import com.mori.core.model.ComicFormat
import com.mori.core.model.LibraryFilter
import com.mori.core.model.LibraryQuery
import com.mori.core.model.LibrarySortOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ComicMappingAndQueryEdgeTest {

    private fun entity(
        format: String = "CBZ",
        error: String? = null,
        bookmarked: Boolean = false,
    ) = ComicEntity(
        id = "a",
        title = "Alpha",
        series = "Saga",
        number = "12",
        format = format,
        pageCount = 10,
        sourcePath = "content://tree/a.cbz",
        coverPath = "/covers/a.jpg",
        lastPageIndex = 3,
        sourceDisplayName = "a.cbz",
        sourceModified = 1000L,
        error = error,
        createdAt = 10L,
        updatedAt = 20L,
        bookmarked = bookmarked,
    )

    private fun comic(
        id: String,
        title: String = id,
        series: String? = null,
        number: String? = null,
        pageCount: Int = 10,
        lastPageIndex: Int = 0,
        createdAt: Long = 0L,
        updatedAt: Long = 0L,
        error: ComicError? = null,
        bookmarked: Boolean = false,
    ) = Comic(
        id = id,
        title = title,
        series = series,
        number = number,
        format = ComicFormat.CBZ,
        pageCount = pageCount,
        sourcePath = "/lib/$id.cbz",
        coverPath = null,
        lastPageIndex = lastPageIndex,
        sourceDisplayName = "$id.cbz",
        createdAt = createdAt,
        updatedAt = updatedAt,
        error = error,
        bookmarked = bookmarked,
    )

    @Test
    fun entityMapsEveryKnownFormatAndPreservesFields() {
        assertEquals(ComicFormat.CBR, entity(format = "CBR").toModel().format)
        assertEquals(ComicFormat.CB7, entity(format = "CB7").toModel().format)
        assertEquals(ComicFormat.CBT, entity(format = "CBT").toModel().format)

        val model = entity(bookmarked = true).toModel()
        assertEquals("Alpha", model.title)
        assertEquals("Saga", model.series)
        assertEquals("12", model.number)
        assertEquals(10, model.pageCount)
        assertEquals(3, model.lastPageIndex)
        assertEquals("/covers/a.jpg", model.coverPath)
        assertEquals(10L, model.createdAt)
        assertEquals(20L, model.updatedAt)
        assertEquals(true, model.bookmarked)
    }

    @Test
    fun unknownStoredFormatFallsBackToCbz() {
        assertEquals(ComicFormat.CBZ, entity(format = "EPUB").toModel().format)
        assertEquals(ComicFormat.CBZ, entity(format = "").toModel().format)
        assertEquals(ComicFormat.CBZ, entity(format = "cbz").toModel().format)
    }

    @Test
    fun unknownStoredErrorMapsToNullInsteadOfThrowing() {
        assertEquals(ComicError.EMPTY, entity(error = "EMPTY").toModel().error)
        assertEquals(ComicError.PASSWORD_REQUIRED, entity(error = "PASSWORD_REQUIRED").toModel().error)
        assertNull(entity(error = null).toModel().error)
        assertNull(entity(error = "WHATEVER").toModel().error)
        assertNull(entity(error = "").toModel().error)
    }

    @Test
    fun whitespaceOnlyTextQueryDoesNotFilter() {
        val comics = listOf(comic("a"), comic("b"))

        assertEquals(
            listOf("a", "b"),
            comics.applyQuery(LibraryQuery(text = "   ")).map { it.id },
        )
        assertEquals(
            listOf("a"),
            comics.applyQuery(LibraryQuery(text = "  a  ")).map { it.id },
        )
    }

    @Test
    fun textQueryCanMatchIssueNumberAlone() {
        val comics = listOf(
            comic("a", title = "Alpha", number = "12"),
            comic("b", title = "Beta", number = "3"),
        )

        assertEquals(
            listOf("a"),
            comics.applyQuery(LibraryQuery(text = "12")).map { it.id },
        )
    }

    @Test
    fun titleSortBreaksTiesBySeriesCaseInsensitively() {
        val comics = listOf(
            comic("zulu", title = "Same", series = "Zulu"),
            comic("none", title = "same", series = null),
            comic("alpha", title = "SAME", series = "alpha"),
        )

        assertEquals(
            listOf("none", "alpha", "zulu"),
            comics.applyQuery(LibraryQuery(sortOrder = LibrarySortOrder.TITLE)).map { it.id },
        )
    }

    @Test
    fun unfinishedFirstOrdersWithinGroupsByRecency() {
        val comics = listOf(
            comic("finishedOld", pageCount = 10, lastPageIndex = 9, updatedAt = 100L),
            comic("openNew", pageCount = 10, lastPageIndex = 5, updatedAt = 300L),
            comic("finishedNew", pageCount = 10, lastPageIndex = 9, updatedAt = 400L),
            comic("openOld", pageCount = 10, lastPageIndex = 2, updatedAt = 200L),
            comic("untouched", pageCount = 10, lastPageIndex = 0, updatedAt = 500L),
        )

        assertEquals(
            listOf("untouched", "openNew", "openOld", "finishedNew", "finishedOld"),
            comics.applyQuery(LibraryQuery(sortOrder = LibrarySortOrder.UNFINISHED_FIRST)).map { it.id },
        )
    }

    @Test
    fun unreadExcludesBornFinishedSinglePageBooks() {
        val comics = listOf(
            comic("single", pageCount = 1, lastPageIndex = 0),
            comic("fresh", pageCount = 10, lastPageIndex = 0),
            comic("started", pageCount = 10, lastPageIndex = 4),
        )

        assertEquals(
            listOf("fresh"),
            comics.applyQuery(LibraryQuery(filter = LibraryFilter.UNREAD)).map { it.id },
        )
        assertEquals(
            listOf("single"),
            comics.applyQuery(LibraryQuery(filter = LibraryFilter.FINISHED)).map { it.id },
        )
    }

    @Test
    fun hideErrorsCombinesWithFavoritesFilter() {
        val comics = listOf(
            comic("okFav", bookmarked = true),
            comic("errFav", bookmarked = true, error = ComicError.CORRUPT),
            comic("okPlain"),
        )

        assertEquals(
            listOf("okFav"),
            comics.applyQuery(
                LibraryQuery(filter = LibraryFilter.FAVORITES, hideErrors = true),
            ).map { it.id },
        )
    }
}
