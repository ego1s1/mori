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
class ComicDaoPruningTest {

    private lateinit var database: MoriDatabase
    private lateinit var dao: ComicDao

    @Before
    fun setup() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            MoriDatabase::class.java,
        ).allowMainThreadQueries().build()
        dao = database.comicDao()
    }

    @After
    fun teardown() {
        database.close()
    }

    private fun entity(id: String, sourcePath: String? = null, coverPath: String? = null) = ComicEntity(
        id = id,
        title = "Title $id",
        series = null,
        number = null,
        format = "CBZ",
        pageCount = 10,
        sourcePath = sourcePath ?: "/lib/$id.cbz",
        coverPath = coverPath,
        lastPageIndex = 0,
        sourceDisplayName = "$id.cbz",
        sourceModified = 1L,
        error = null,
        createdAt = 1L,
        updatedAt = 1L,
    )

    @Test
    fun getAllGetIdsAndCountStayConsistent() = runTest {
        dao.upsertAll(listOf(entity("a"), entity("b")))

        assertEquals(setOf("a", "b"), dao.getAll().map { it.id }.toSet())
        assertEquals(setOf("a", "b"), dao.getIds().toSet())
        assertEquals(2L, dao.count())

        dao.deleteById("a")

        assertEquals(1L, dao.count())
        assertEquals(listOf("b"), dao.getIds())
    }

    @Test
    fun clearCoversNullsPathsButKeepsRows() = runTest {
        dao.upsertAll(
            listOf(
                entity("a", coverPath = "/covers/a.jpg"),
                entity("b", coverPath = "/covers/b.jpg"),
                entity("c"),
            ),
        )

        dao.clearCovers()

        val rows = dao.observeAll().first()
        assertEquals(3, rows.size)
        assertTrue(rows.all { it.coverPath == null })
    }

    @Test
    fun toggleBookmarkFlipsAndMissingIdIsNoOp() = runTest {
        dao.upsert(entity("a"))

        dao.toggleBookmark("a", updatedAt = 42L)
        assertEquals(true, dao.getById("a")?.bookmarked)
        assertEquals(42L, dao.getById("a")?.updatedAt)

        dao.toggleBookmark("a", updatedAt = 43L)
        assertEquals(false, dao.getById("a")?.bookmarked)

        // Missing rows must not be created by a stray toggle.
        dao.toggleBookmark("missing", updatedAt = 44L)
        assertNull(dao.getById("missing"))
        assertEquals(1L, dao.count())
    }

    @Test
    fun progressAndBookmarkUpdatesOnMissingIdAreNoOps() = runTest {
        dao.updateProgress("missing", index = 5, updatedAt = 1L)
        dao.updateBookmark("missing", bookmarked = true, updatedAt = 1L)

        assertNull(dao.getById("missing"))
        assertEquals(0L, dao.count())
    }

    @Test
    fun deleteLinkedByPrefixTreatsUnderscoreAsLiteral() = runTest {
        dao.upsertAll(
            listOf(
                entity("u1", sourcePath = "content://tree/a_b/one.cbz"),
                entity("u2", sourcePath = "content://tree/a_b/two.cbz"),
                // "_" in LIKE matches any single char when unescaped.
                entity("x1", sourcePath = "content://tree/aXb/three.cbz"),
                entity("local", sourcePath = "/data/a_b/four.cbz"),
            ),
        )

        dao.deleteLinkedByPrefix("content://tree/a\\_b")

        assertEquals(setOf("x1", "local"), dao.getAll().map { it.id }.toSet())
    }

    @Test
    fun deleteLinkedByPrefixTreatsPercentAsLiteral() = runTest {
        dao.upsertAll(
            listOf(
                entity("p1", sourcePath = "content://tree/a%b/one.cbz"),
                // "%" in LIKE matches any run when unescaped.
                entity("p2", sourcePath = "content://tree/aZZZb/two.cbz"),
            ),
        )

        dao.deleteLinkedByPrefix("content://tree/a\\%b")

        assertEquals(listOf("p2"), dao.getAll().map { it.id })
    }

    @Test
    fun deleteLinkedByPrefixWithNoMatchKeepsEverything() = runTest {
        dao.upsertAll(listOf(entity("a", sourcePath = "content://tree/keep.cbz")))

        dao.deleteLinkedByPrefix("content://other/")

        assertEquals(listOf("a"), dao.getAll().map { it.id })
    }
}
