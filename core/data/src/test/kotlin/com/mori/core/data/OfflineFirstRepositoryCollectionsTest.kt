package com.mori.core.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.mori.core.database.ComicDao
import com.mori.core.database.ComicEntity
import com.mori.core.database.MoriDatabase
import com.mori.core.model.ImportReport
import com.mori.core.model.MAX_COLLECTION_NAME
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
class OfflineFirstRepositoryCollectionsTest {

    private lateinit var database: MoriDatabase
    private lateinit var dao: ComicDao

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    @Before
    fun setup() {
        database = Room.inMemoryDatabaseBuilder(context, MoriDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = database.comicDao()
    }

    @After
    fun teardown() {
        database.close()
    }

    private fun repository() = OfflineFirstComicsRepository(
        dao = dao,
        filterDao = database.displayFilterDao(),
        sessionDao = database.readingSessionDao(),
        collectionDao = database.collectionDao(),
        backend = FakeComicBackendDataSource(),
        covers = CoverGenerator(context, FakeComicBackendDataSource()),
        linkedCache = LinkedArchiveCache(context),
        treeLister = FakeLinkedTreeLister(),
        context = context,
    )

    private fun entity(
        id: String,
        sourcePath: String = id,
        pageCount: Int = 10,
        lastPageIndex: Int = 0,
    ) = ComicEntity(
        id = id,
        title = "Title $id",
        series = null,
        number = null,
        format = "CBZ",
        pageCount = pageCount,
        sourcePath = sourcePath,
        coverPath = null,
        lastPageIndex = lastPageIndex,
        sourceDisplayName = "$id.cbz",
        sourceModified = 1000L,
        error = null,
        createdAt = 1L,
        updatedAt = 2L,
    )

    private suspend fun capture(block: suspend () -> Unit): Throwable? = try {
        block()
        null
    } catch (e: Throwable) {
        e
    }

    @Test
    fun createCollectionTrimsNameAndReturnsUsableId() = runTest {
        val repository = repository()

        val id = repository.createCollection("  Favourites  ")

        val shelves = repository.observeCollections().first()
        assertEquals(1, shelves.size)
        assertEquals(id, shelves.single().id)
        assertEquals("Favourites", shelves.single().name)
        assertEquals(0, shelves.single().bookCount)
        assertTrue(id > 0)
    }

    @Test
    fun createCollectionRejectsBlankAndOverlongNames() = runTest {
        val repository = repository()

        assertTrue(capture { repository.createCollection("   ") } is IllegalArgumentException)
        assertTrue(
            capture { repository.createCollection("x".repeat(MAX_COLLECTION_NAME + 1)) }
                is IllegalArgumentException,
        )
        // Exactly at the cap is accepted.
        val id = repository.createCollection("x".repeat(MAX_COLLECTION_NAME))
        assertTrue(id > 0)
        assertEquals(1, repository.observeCollections().first().size)
    }

    @Test
    fun createCollectionRejectsDuplicateNameIgnoringCase() = runTest {
        val repository = repository()
        repository.createCollection("Shelf")

        val error = capture { repository.createCollection("sHELF") }

        assertTrue(error is DuplicateCollectionNameException)
        assertEquals("sHELF", (error as DuplicateCollectionNameException).name)
        assertEquals(1, repository.observeCollections().first().size)
    }

    @Test
    fun renameCollectionAllowsOwnNameButRejectsClashesAndBlank() = runTest {
        val repository = repository()
        val mine = repository.createCollection("Mine")
        repository.createCollection("Other")

        // Renaming to its own name in another case is not a clash.
        repository.renameCollection(mine, "MINE")
        assertEquals("MINE", repository.observeCollections().first().first { it.id == mine }.name)

        assertTrue(
            capture { repository.renameCollection(mine, "other") }
                is DuplicateCollectionNameException,
        )
        assertTrue(capture { repository.renameCollection(mine, " ") } is IllegalArgumentException)
        assertTrue(
            capture { repository.renameCollection(mine, "y".repeat(MAX_COLLECTION_NAME + 1)) }
                is IllegalArgumentException,
        )
        // Failed renames leave the stored name untouched.
        assertEquals("MINE", repository.observeCollections().first().first { it.id == mine }.name)
    }

    @Test
    fun membershipRoundTripsThroughAllObservers() = runTest {
        val repository = repository()
        dao.upsertAll(listOf(entity("a"), entity("b")))
        val shelf = repository.createCollection("Shelf")

        repository.addToCollection(shelf, "a")
        repository.addToCollection(shelf, "b")
        // Adding the same comic twice keeps a single membership.
        repository.addToCollection(shelf, "a")

        assertEquals(2, repository.observeCollections().first().single().bookCount)
        assertEquals(setOf("a", "b"), repository.observeCollectionMembers(shelf).first())
        assertEquals(setOf(shelf), repository.observeComicCollections("a").first())
        assertEquals(emptySet<Long>(), repository.observeComicCollections("missing").first())
        assertEquals(
            mapOf(shelf to setOf("a", "b")),
            repository.observeMemberships().first(),
        )

        repository.removeFromCollection(shelf, "a")

        assertEquals(setOf("b"), repository.observeCollectionMembers(shelf).first())
        assertEquals(1, repository.observeCollections().first().single().bookCount)
    }

    @Test
    fun deleteCollectionRemovesShelfAndMemberships() = runTest {
        val repository = repository()
        dao.upsert(entity("a"))
        val shelf = repository.createCollection("Shelf")
        repository.addToCollection(shelf, "a")

        repository.deleteCollection(shelf)

        assertEquals(emptyList<Any>(), repository.observeCollections().first())
        assertEquals(emptySet<String>(), repository.observeCollectionMembers(shelf).first())
        assertEquals(emptySet<Long>(), repository.observeComicCollections("a").first())
        assertEquals(emptyMap<Long, Set<String>>(), repository.observeMemberships().first())
    }

    @Test
    fun removeComicDropsItsMemberships() = runTest {
        val repository = repository()
        dao.upsert(entity("a"))
        val shelf = repository.createCollection("Shelf")
        repository.addToCollection(shelf, "a")

        repository.removeComic("a")

        assertEquals(0, repository.observeCollections().first().single().bookCount)
        assertEquals(emptySet<String>(), repository.observeCollectionMembers(shelf).first())
        assertNull(repository.getComic("a"))
    }

    @Test
    fun recordSessionClampsBackwardsClockAndNegativePages() = runTest {
        val repository = repository()

        repository.recordSession("a", startedAt = 5_000L, endedAt = 1_000L, pagesTurned = -4)

        val sessions = repository.observeReadingSessions().first()
        assertEquals(1, sessions.size)
        assertEquals(5_000L, sessions.single().startedAt)
        assertEquals(5_000L, sessions.single().endedAt)
        assertEquals(0, sessions.single().pagesTurned)
        assertEquals(0L, sessions.single().durationMs)

        val stats = repository.observeReadingStats().first()
        assertEquals(1, stats.totalSessions)
        assertEquals(0L, stats.totalDurationMs)
        assertEquals(0, stats.totalPagesTurned)
    }

    @Test
    fun readingSessionsAreNewestFirstAndStatsCountFinishedBooks() = runTest {
        val repository = repository()
        dao.upsertAll(
            listOf(
                entity("finished", pageCount = 10, lastPageIndex = 9),
                entity("single", pageCount = 1, lastPageIndex = 0),
                entity("open", pageCount = 10, lastPageIndex = 3),
            ),
        )
        repository.recordSession("open", startedAt = 100L, endedAt = 200L, pagesTurned = 3)
        repository.recordSession("finished", startedAt = 300L, endedAt = 900L, pagesTurned = 9)

        assertEquals(
            listOf("finished", "open"),
            repository.observeReadingSessions().first().map { it.comicId },
        )

        val stats = repository.observeReadingStats().first()
        assertEquals(2, stats.totalSessions)
        assertEquals(700L, stats.totalDurationMs)
        assertEquals(12, stats.totalPagesTurned)
        // Only the multi-page book read to its last page counts.
        assertEquals(1, stats.booksFinished)
    }

    @Test
    fun saveProgressClampsBothEndsAndIgnoresUnknownIds() = runTest {
        val repository = repository()
        dao.upsertAll(
            listOf(
                entity("a", pageCount = 10),
                entity("empty", pageCount = 0),
            ),
        )

        repository.saveProgress("a", -3)
        assertEquals(0, repository.getComic("a")?.lastPageIndex)

        repository.saveProgress("a", 99)
        assertEquals(9, repository.getComic("a")?.lastPageIndex)

        repository.saveProgress("a", 4)
        assertEquals(4, repository.getComic("a")?.lastPageIndex)

        repository.saveProgress("empty", 5)
        assertEquals(0, repository.getComic("empty")?.lastPageIndex)

        repository.saveProgress("missing", 5)
        assertNull(repository.getComic("missing"))
        assertEquals(2L, dao.count())
    }

    @Test
    fun toggleBookmarkAndGetComicOnMissingId() = runTest {
        val repository = repository()

        assertNull(repository.getComic("missing"))
        assertNull(repository.observeComic("missing").first())

        repository.toggleBookmark("missing")

        assertNull(repository.getComic("missing"))
        assertEquals(0L, dao.count())
    }

    @Test
    fun observeComicReflectsPersistedRow() = runTest {
        val repository = repository()
        dao.upsert(entity("a").copy(lastPageIndex = 2, bookmarked = true))

        val comic = repository.observeComic("a").first()

        assertEquals("a", comic?.id)
        assertEquals(2, comic?.lastPageIndex)
        assertEquals(true, comic?.bookmarked)
    }

    @Test
    fun removeSourceTreeTreatsPrefixUnderscoreLiterally() = runTest {
        val repository = repository()
        dao.upsertAll(
            listOf(
                entity("u1", sourcePath = "content://tree/a_b/one.cbz"),
                entity("u2", sourcePath = "content://tree/a_b/deep/two.cbz"),
                entity("x1", sourcePath = "content://tree/aXb/three.cbz"),
                entity("local", sourcePath = "/files/a_b/four.cbz"),
            ),
        )

        repository.removeSourceTree("content://tree/a_b")

        assertEquals(setOf("x1", "local"), dao.getAll().map { it.id }.toSet())
    }

    @Test
    fun indexLinkedTreesWithNoTreesIsEmptyNoOp() = runTest {
        val repository = repository()
        dao.upsert(entity("keep", sourcePath = "content://tree/keep.cbz"))
        var progressCalls = 0

        val report = repository.indexLinkedTrees(emptyList()) { _, _ -> progressCalls += 1 }

        assertEquals(ImportReport(0, 0, 0), report)
        assertEquals(0, progressCalls)
        // An empty pass must not prune existing linked rows.
        assertEquals(listOf("keep"), dao.getAll().map { it.id })
    }
}
