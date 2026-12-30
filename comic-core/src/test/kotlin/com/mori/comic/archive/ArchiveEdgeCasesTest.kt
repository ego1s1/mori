package com.mori.comic.archive

import com.mori.comic.ComicFactory
import com.mori.comic.ComicSource
import com.mori.comic.CorruptArchiveException
import com.mori.comic.PageNotFoundException
import com.mori.comic.model.ComicMetadata
import com.mori.comic.model.ComicPage
import com.mori.comic.model.MediaType
import com.mori.comic.testutil.Archives
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.File

class ArchiveEdgeCasesTest {

    private fun unknownPage() = ComicPage(
        index = 99,
        name = "nope.jpg",
        mediaType = MediaType.JPEG,
        sizeBytes = 0L,
    )

    @Test
    fun readingUnknownPageFromCbzThrowsPageNotFound() {
        val dir = Archives.newTempDir()
        val file = Archives.writeCbz(dir, "comic.cbz", mapOf("1.jpg" to Archives.PNG_1X1))
        ComicFactory.open(ComicSource.File(file)).use { archive ->
            assertThrows(PageNotFoundException::class.java) {
                runBlocking { archive.readPage(unknownPage()) }
            }
        }
    }

    @Test
    fun readingUnknownPageFromCb7ThrowsPageNotFound() {
        val dir = Archives.newTempDir()
        val file = Archives.writeCb7(dir, "comic.cb7", mapOf("1.jpg" to Archives.PNG_1X1))
        ComicFactory.open(ComicSource.File(file)).use { archive ->
            assertThrows(PageNotFoundException::class.java) {
                runBlocking { archive.readPage(unknownPage()) }
            }
        }
    }

    @Test
    fun readingUnknownPageFromCbtThrowsPageNotFound() {
        val dir = Archives.newTempDir()
        val file = Archives.writeCbt(dir, "comic.cbt", mapOf("1.jpg" to Archives.PNG_1X1))
        ComicFactory.open(ComicSource.File(file)).use { archive ->
            assertThrows(PageNotFoundException::class.java) {
                runBlocking { archive.readPage(unknownPage()) }
            }
        }
    }

    @Test
    fun readingUnknownPageFromFolderThrowsPageNotFound() {
        val dir = Archives.newTempDir()
        Archives.writeFile(dir, "1.jpg", Archives.PNG_1X1)
        ComicFactory.open(ComicSource.Directory(dir)).use { archive ->
            assertThrows(PageNotFoundException::class.java) {
                runBlocking { archive.readPage(unknownPage()) }
            }
        }
    }

    @Test
    fun corruptRarThrowsCorruptArchive() {
        val dir = Archives.newTempDir()
        val file = File(dir, "corrupt.cbr").apply { writeText("this is not a rar archive") }
        assertThrows(CorruptArchiveException::class.java) {
            ComicFactory.open(ComicSource.File(file))
        }
    }

    @Test
    fun cbzFindsComicInfoInSubdirectoryWithAnyCase() {
        val dir = Archives.newTempDir()
        val file = Archives.writeCbz(
            dir,
            "comic.cbz",
            mapOf(
                "sub/comicinfo.XML" to Archives.sampleComicInfo,
                "1.jpg" to Archives.PNG_1X1,
            ),
        )
        ComicFactory.open(ComicSource.File(file)).use { archive ->
            assertEquals("Test Comic", archive.metadata.title)
        }
    }

    @Test
    fun folderIgnoresNestedComicInfo() {
        val dir = Archives.newTempDir()
        Archives.writeFile(dir, "1.jpg", Archives.PNG_1X1)
        Archives.writeFile(dir, "sub/ComicInfo.xml", Archives.sampleComicInfo)
        ComicFactory.open(ComicSource.Directory(dir)).use { archive ->
            assertEquals(ComicMetadata(), archive.metadata)
            assertEquals(1, archive.pageCount)
        }
    }

    @Test
    fun malformedComicInfoYieldsEmptyMetadataButListsPages() {
        val dir = Archives.newTempDir()
        val file = Archives.writeCbz(
            dir,
            "comic.cbz",
            mapOf(
                "ComicInfo.xml" to "<ComicInfo><Title>unclosed".toByteArray(),
                "1.jpg" to Archives.PNG_1X1,
            ),
        )
        ComicFactory.open(ComicSource.File(file)).use { archive ->
            assertEquals(ComicMetadata(), archive.metadata)
            assertEquals(1, archive.pageCount)
        }
    }

    @Test
    fun folderPageDeletedAfterOpenThrowsCorrupt() {
        val dir = Archives.newTempDir()
        val pageFile = Archives.writeFile(dir, "1.jpg", Archives.PNG_1X1)
        ComicFactory.open(ComicSource.Directory(dir)).use { archive ->
            pageFile.delete()
            assertThrows(CorruptArchiveException::class.java) {
                runBlocking { archive.readPage(archive.pages.single()) }
            }
        }
    }
}
