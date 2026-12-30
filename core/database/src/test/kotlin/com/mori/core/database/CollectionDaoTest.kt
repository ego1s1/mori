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
class CollectionDaoTest {

    private lateinit var database: MoriDatabase
    private lateinit var dao: CollectionDao
    private lateinit var comicDao: ComicDao

    @Before
    fun setup() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            MoriDatabase::class.java,
        ).allowMainThreadQueries().build()
        dao = database.collectionDao()
        comicDao = database.comicDao()
    }

    @After
    fun teardown() {
        database.close()
    }

    private fun comic(id: String) = ComicEntity(
        id = id,
        title = "Title $id",
        series = null,
        number = null,
        format = "CBZ",
        pageCount = 10,
        sourcePath = "/lib/$id.cbz",
        coverPath = null,
        lastPageIndex = 0,
        sourceDisplayName = "$id.cbz",
        sourceModified = 1L,
        error = null,
        createdAt = 1L,
        updatedAt = 1L,
    )

    private suspend fun shelf(name: String, createdAt: Long): Long =
        dao.insertCollection(CollectionEntity(name = name, createdAt = createdAt))

    @Test
    fun observeAllIsOrderedByCreationWithLiveBookCounts() = runTest {
        comicDao.upsertAll(listOf(comic("a"), comic("b")))
        val later = shelf("Later", createdAt = 200L)
        val earlier = shelf("Earlier", createdAt = 100L)
        val empty = shelf("Empty", createdAt = 300L)
        dao.addMember(CollectionMemberEntity(later, "a", addedAt = 1L))
        dao.addMember(CollectionMemberEntity(later, "b", addedAt = 2L))
        // A membership pointing at a deleted comic must not inflate the count.
        dao.addMember(CollectionMemberEntity(earlier, "ghost", addedAt = 1L))

        val shelves = dao.observeAll().first()

        assertEquals(listOf("Earlier", "Later", "Empty"), shelves.map { it.name })
        assertEquals(listOf(0, 2, 0), shelves.map { it.bookCount })
        assertEquals(listOf(earlier, later, empty), shelves.map { it.id })
    }

    @Test
    fun findByNameMatchesCaseInsensitively() = runTest {
        val id = shelf("Favourites", createdAt = 1L)

        assertEquals(id, dao.findByName("favourites")?.id)
        assertEquals(id, dao.findByName("FAVOURITES")?.id)
        assertNull(dao.findByName("missing"))
    }

    @Test
    fun renameCollectionPersistsNewName() = runTest {
        val id = shelf("Old", createdAt = 1L)

        dao.renameCollection(id, "New")

        assertEquals("New", dao.observeAll().first().single().name)
        assertNull(dao.findByName("Old"))
    }

    @Test
    fun deleteCollectionWithMembersLeavesNoOrphanMemberships() = runTest {
        comicDao.upsert(comic("a"))
        val doomed = shelf("Doomed", createdAt = 1L)
        val spared = shelf("Spared", createdAt = 2L)
        dao.addMember(CollectionMemberEntity(doomed, "a", addedAt = 1L))
        dao.addMember(CollectionMemberEntity(spared, "a", addedAt = 1L))

        dao.deleteCollectionWithMembers(doomed)

        assertEquals(listOf("Spared"), dao.observeAll().first().map { it.name })
        assertEquals(listOf(spared), dao.observeAllMembers().first().map { it.collectionId })
        assertEquals(emptyList<String>(), dao.observeMembers(doomed).first())
    }

    @Test
    fun addMemberIgnoresDuplicateMembership() = runTest {
        val id = shelf("Shelf", createdAt = 1L)

        val first = dao.addMember(CollectionMemberEntity(id, "a", addedAt = 5L))
        val second = dao.addMember(CollectionMemberEntity(id, "a", addedAt = 9L))

        assertTrue(first > 0)
        assertEquals(-1L, second)
        // The original row (earlier addedAt) survives the ignored insert.
        assertEquals(listOf("a"), dao.observeMembers(id).first())
        assertEquals(5L, dao.observeAllMembers().first().single().addedAt)
    }

    @Test
    fun observeMembersFollowsAddedAtOrder() = runTest {
        val id = shelf("Shelf", createdAt = 1L)
        dao.addMember(CollectionMemberEntity(id, "third", addedAt = 30L))
        dao.addMember(CollectionMemberEntity(id, "first", addedAt = 10L))
        dao.addMember(CollectionMemberEntity(id, "second", addedAt = 20L))

        assertEquals(listOf("first", "second", "third"), dao.observeMembers(id).first())
    }

    @Test
    fun membershipLookupsByComicAndPruneOnComicRemoval() = runTest {
        val one = shelf("One", createdAt = 1L)
        val two = shelf("Two", createdAt = 2L)
        dao.addMember(CollectionMemberEntity(one, "a", addedAt = 1L))
        dao.addMember(CollectionMemberEntity(two, "a", addedAt = 1L))
        dao.addMember(CollectionMemberEntity(one, "b", addedAt = 2L))

        assertEquals(setOf(one, two), dao.observeCollectionsForComic("a").first().toSet())
        assertEquals(emptyList<Long>(), dao.observeCollectionsForComic("missing").first())

        dao.deleteMembersByComic("a")

        assertEquals(emptyList<Long>(), dao.observeCollectionsForComic("a").first())
        assertEquals(listOf("b"), dao.observeMembers(one).first())
        assertEquals(emptyList<String>(), dao.observeMembers(two).first())
    }

    @Test
    fun removeMemberOnlyRemovesThatPair() = runTest {
        val id = shelf("Shelf", createdAt = 1L)
        dao.addMember(CollectionMemberEntity(id, "a", addedAt = 1L))
        dao.addMember(CollectionMemberEntity(id, "b", addedAt = 2L))

        dao.removeMember(id, "a")

        assertEquals(listOf("b"), dao.observeMembers(id).first())
        // Removing again is a harmless no-op.
        dao.removeMember(id, "a")
        assertEquals(listOf("b"), dao.observeMembers(id).first())
    }
}
