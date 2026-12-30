package com.mori.core.database

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SessionAndFilterDaoTest {

    private lateinit var database: MoriDatabase

    @Before
    fun setup() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            MoriDatabase::class.java,
        ).allowMainThreadQueries().build()
    }

    @After
    fun teardown() {
        database.close()
    }

    private fun comic(id: String, pageCount: Int, lastPageIndex: Int) = ComicEntity(
        id = id,
        title = "Title $id",
        series = null,
        number = null,
        format = "CBZ",
        pageCount = pageCount,
        sourcePath = "/lib/$id.cbz",
        coverPath = null,
        lastPageIndex = lastPageIndex,
        sourceDisplayName = "$id.cbz",
        sourceModified = 1L,
        error = null,
        createdAt = 1L,
        updatedAt = 1L,
    )

    private fun filter(comicId: String, brightness: Float) = DisplayFilterOverrideEntity(
        comicId = comicId,
        brightness = brightness,
        grayscale = false,
        invert = false,
        nightTint = 0f,
        updatedAt = 1L,
    )

    @Test
    fun sessionsRoundTripThroughObserveAll() = runTest {
        val dao = database.readingSessionDao()
        dao.insert(ReadingSessionEntity(comicId = "a", startedAt = 100L, endedAt = 160L, pagesTurned = 3))
        dao.insert(ReadingSessionEntity(comicId = "b", startedAt = 200L, endedAt = 200L, pagesTurned = 0))

        val sessions = dao.observeAll().first()

        assertEquals(listOf("a", "b"), sessions.map { it.comicId })
        assertEquals(60L, sessions[0].endedAt - sessions[0].startedAt)
        assertEquals(3, sessions[0].pagesTurned)
        assertEquals(0, sessions[1].pagesTurned)
    }

    @Test
    fun finishedCountExcludesSinglePageAndUnfinishedBooks() = runTest {
        database.comicDao().upsertAll(
            listOf(
                comic("finished", pageCount = 10, lastPageIndex = 9),
                comic("overshot", pageCount = 10, lastPageIndex = 15),
                comic("midway", pageCount = 10, lastPageIndex = 5),
                comic("untouched", pageCount = 10, lastPageIndex = 0),
                // Born finished without ever opening: must not count.
                comic("single", pageCount = 1, lastPageIndex = 0),
                comic("empty", pageCount = 0, lastPageIndex = 0),
            ),
        )

        assertEquals(2, database.readingSessionDao().observeFinishedCount().first())
    }

    @Test
    fun finishedCountFollowsProgressUpdates() = runTest {
        val comicDao = database.comicDao()
        comicDao.upsert(comic("a", pageCount = 4, lastPageIndex = 0))
        val finished = database.readingSessionDao().observeFinishedCount()

        assertEquals(0, finished.first())

        comicDao.updateProgress("a", 3, updatedAt = 10L)

        assertEquals(1, finished.first())
    }

    @Test
    fun displayFilterUpsertReplacesAndDeleteClears() = runTest {
        val dao = database.displayFilterDao()

        assertNull(dao.getByComic("a"))
        assertNull(dao.observeByComic("a").first())

        dao.upsert(filter("a", brightness = 0.5f))
        assertEquals(0.5f, dao.getByComic("a")?.brightness)
        assertEquals(0.5f, dao.observeByComic("a").first()?.brightness)

        dao.upsert(filter("a", brightness = -0.25f))
        assertEquals(-0.25f, dao.getByComic("a")?.brightness)

        // Other comics' rows are untouched by an upsert or delete on "a".
        dao.upsert(filter("b", brightness = 0.9f))
        dao.deleteByComic("a")
        assertNull(dao.getByComic("a"))
        assertEquals(0.9f, dao.getByComic("b")?.brightness)
        assertTrue(dao.observeByComic("b").first() != null)
    }
}
