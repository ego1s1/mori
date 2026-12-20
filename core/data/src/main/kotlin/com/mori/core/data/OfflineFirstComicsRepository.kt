package com.mori.core.data

import com.mori.comic.ArchiveFormat
import com.mori.comic.CorruptArchiveException
import com.mori.comic.EmptyArchiveException
import com.mori.comic.PasswordRequiredException
import com.mori.comic.SourceNotFoundException
import com.mori.comic.UnsupportedFormatException
import com.mori.core.database.ComicDao
import com.mori.core.database.ComicEntity
import com.mori.core.database.CollectionDao
import com.mori.core.database.CollectionMemberEntity
import com.mori.core.database.DisplayFilterDao
import com.mori.core.database.DisplayFilterOverrideEntity
import com.mori.core.database.ReadingSessionDao
import com.mori.core.database.ReadingSessionEntity
import com.mori.core.model.Comic
import com.mori.core.model.ComicError
import com.mori.core.model.ComicFormat
import com.mori.core.model.DisplayFilter
import com.mori.core.model.FilterBlendMode
import com.mori.core.model.FilterColorTone
import com.mori.core.model.ImportReport
import com.mori.core.model.LibraryQuery
import com.mori.core.model.MAX_COLLECTION_NAME
import com.mori.core.model.ReadingSession
import com.mori.core.model.ReadingStats
import com.mori.core.model.StorageUsage
import com.mori.core.model.UserCollection
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import android.content.Context
import android.net.Uri

@Singleton
internal class OfflineFirstComicsRepository @Inject constructor(
    private val dao: ComicDao,
    private val filterDao: DisplayFilterDao,
    private val sessionDao: ReadingSessionDao,
    private val collectionDao: CollectionDao,
    private val backend: ComicBackendDataSource,
    private val covers: CoverGenerator,
    private val linkedCache: LinkedArchiveCache,
    private val treeLister: LinkedTreeLister,
    @ApplicationContext private val context: Context,
) : ComicsRepository {

    /**
     * Library rows, mapped/filtered/sorted off the main thread. Room re-emits
     * on every table write (each page turn, each indexed file), so the
     * transform rides [Dispatchers.Default] and [distinctUntilChanged] drops
     * equal lists before they can recompose the grid.
     */
    override fun observeLibrary(query: LibraryQuery): Flow<List<Comic>> =
        dao.observeAll()
            .map { entities -> entities.map { it.toModel() }.applyQuery(query) }
            .distinctUntilChanged()
            .flowOn(Dispatchers.Default)

    override fun observeComic(id: String): Flow<Comic?> =
        dao.observeById(id)
            .map { it?.toModel() }
            .distinctUntilChanged()
            .flowOn(Dispatchers.Default)

    override suspend fun getComic(id: String): Comic? = withContext(Dispatchers.IO) {
        dao.getById(id)?.toModel()
    }

    override suspend fun indexLinkedTree(
        treeUri: Uri,
        onProgress: (done: Int, total: Int) -> Unit,
    ): ImportReport = indexLinkedTrees(listOf(treeUri), onProgress)

    override suspend fun indexLinkedTrees(
        treeUris: List<Uri>,
        onProgress: (done: Int, total: Int) -> Unit,
    ): ImportReport = withContext(Dispatchers.IO) {
        if (treeUris.isEmpty()) {
            return@withContext ImportReport(0, 0, 0)
        }
        val allDocs = mutableListOf<LinkedDocument>()
        var walkFailed = false
        for (treeUri in treeUris) {
            val result = treeLister.listArchives(treeUri)
            if (result.walkFailed) {
                walkFailed = true
            }
            allDocs += result.documents
        }
        val docs = allDocs.distinctBy { it.uri.toString() }
        // Batch like refreshLibrary: one fetch, one upsert, one emission.
        val knownById = dao.getAll().associateBy { it.id }
        val rows = mutableListOf<ComicEntity>()
        var failed = 0
        docs.forEachIndexed { index, doc ->
            val uri = doc.uri.toString()
            val name = doc.name
            runCatching {
                val known = knownById[uri]
                if (known != null && known.sourceModified == doc.modified &&
                    known.coverPath?.let { File(it).isFile } == true
                ) {
                    known
                } else {
                    val temp = linkedCache.materialize(doc.uri, name)
                    // Titles fall back to the document name; ids/paths stay
                    // URI-addressed so rescans refresh rows instead of dupes.
                    indexFile(temp, existing = known, coverId = linkedCoverId(uri), fallbackTitle = name)
                        .copy(
                            id = uri,
                            sourcePath = uri,
                            sourceDisplayName = name,
                            sourceModified = doc.modified,
                        )
                }
            }.fold(
                onSuccess = { row ->
                    rows += row
                    // indexFile converts backend failures into error rows rather
                    // than throwing: count them as failed, like refresh indexing.
                    if (row.error != null) {
                        failed += 1
                    }
                },
                onFailure = { e ->
                    // Cancellations must propagate so indexing stays abortable.
                    if (e is CancellationException) throw e
                    failed += 1
                },
            )
            onProgress(index + 1, docs.size)
        }
        if (rows.isNotEmpty()) {
            dao.upsertAll(rows)
        }
        // Prune books deleted from the tree out from under us — but never on
        // a failed walk, which would read as an empty folder and wipe rows
        // the user still owns. Pruned covers go with their rows.
        if (!walkFailed) {
            val foundIds = rows.map { it.id }.toSet()
            val pruned = knownById.values.filter { row ->
                isLinkedSourcePath(row.sourcePath) && row.id !in foundIds
            }
            if (rows.isEmpty() && pruned.isNotEmpty()) {
                dao.deleteAllLinked()
            } else if (pruned.isNotEmpty() && foundIds.isNotEmpty()) {
                // foundIds is rows' ids (non-empty here); the guard keeps an
                // empty NOT IN list — which SQLite reads as "delete all" —
                // from ever reaching the DAO.
                dao.deleteMissingLinked(foundIds.toList())
            }
            pruned.forEach { deleteCover(it.coverPath) }
        }
        ImportReport(docs.size, docs.size - failed, failed)
    }

    override suspend fun refreshComic(id: String): Comic? = withContext(Dispatchers.IO) {
        val row = dao.getById(id) ?: return@withContext null
        // Rows address user documents by URI; re-materialize transiently. The
        // user original is never touched; progress/bookmarks carry over via
        // `existing`. A vanished document unlinks the row.
        val doc = treeLister.resolve(Uri.parse(row.sourcePath)) ?: return@withContext null
        return@withContext runCatching {
            val temp = linkedCache.materialize(doc.uri, doc.name)
            val updated = indexFile(
                temp,
                existing = row,
                coverId = linkedCoverId(row.id),
                fallbackTitle = doc.name,
            ).copy(
                id = row.id,
                sourcePath = row.sourcePath,
                sourceDisplayName = doc.name,
                sourceModified = doc.modified,
            )
            dao.upsert(updated)
            updated.toModel()
        }.getOrElse { e ->
            // Typed failure, not silence: stamp the row with the mapped
            // error (progress/bookmarks preserved) so detail/reader show
            // the specific Failed(error) card. Null stays reserved for a
            // vanished document (no row / unresolvable URI above).
            if (e is CancellationException) throw e
            if (e !is Exception) throw e
            val errored = row.copy(
                error = mapError(e).name,
                updatedAt = System.currentTimeMillis(),
            )
            dao.upsert(errored)
            errored.toModel()
        }
    }

    override suspend fun removeComic(id: String) = withContext(Dispatchers.IO) {
        // Unlink only: user originals must survive removal. Memberships die
        // with the row so shelf counts never inflate on ghosts.
        val row = dao.getById(id)
        if (row != null) {
            deleteCover(row.coverPath)
            dao.deleteById(id)
            collectionDao.deleteMembersByComic(id)
        }
        Unit
    }

    override suspend fun removeSourceTree(treeUri: String) = withContext(Dispatchers.IO) {
        // Unlink only: user originals must survive removal.
        val rows = dao.getAll().filter { it.sourcePath.startsWith(treeUri) }
        rows.forEach { deleteCover(it.coverPath) }
        dao.deleteLinkedByPrefix(escapeLikePrefix(treeUri))
        Unit
    }

    override suspend fun saveProgress(id: String, pageIndex: Int) = withContext(Dispatchers.IO) {
        val row = dao.getById(id) ?: return@withContext
        val clamped = pageIndex.coerceIn(0, (row.pageCount - 1).coerceAtLeast(0))
        dao.updateProgress(id, clamped, System.currentTimeMillis())
    }

    override suspend fun toggleBookmark(id: String) = withContext(Dispatchers.IO) {
        // Single-statement toggle: a missing row is a no-op, same as the
        // previous read-then-write, without the extra round trip.
        dao.toggleBookmark(id, System.currentTimeMillis())
    }

    override fun observeDisplayFilter(id: String): Flow<DisplayFilter?> =
        filterDao.observeByComic(id)
            .map { it?.toModel() }
            .distinctUntilChanged()
            .flowOn(Dispatchers.Default)

    override suspend fun getDisplayFilter(id: String): DisplayFilter? =
        withContext(Dispatchers.IO) { filterDao.getByComic(id)?.toModel() }

    override suspend fun setDisplayFilter(id: String, filter: DisplayFilter) =
        withContext(Dispatchers.IO) {
            val coerced = filter.coerce()
            if (coerced.isNeutral) {
                filterDao.deleteByComic(id)
            } else {
                filterDao.upsert(
                    DisplayFilterOverrideEntity(
                        comicId = id,
                        enabled = coerced.enabled,
                        brightness = coerced.brightness,
                        contrast = coerced.contrast,
                        grayscale = coerced.grayscale,
                        invert = coerced.invert,
                        nightTint = coerced.nightTint,
                        colorTone = coerced.colorTone.name,
                        blendMode = coerced.blendMode.name,
                        updatedAt = System.currentTimeMillis(),
                    ),
                )
            }
        }

    override suspend fun clearDisplayFilter(id: String) =
        withContext(Dispatchers.IO) { filterDao.deleteByComic(id) }

    override suspend fun recordSession(
        comicId: String,
        startedAt: Long,
        endedAt: Long,
        pagesTurned: Int,
    ) = withContext(Dispatchers.IO) {
        // Zero-length visits (opened and closed without settling) still
        // count as sessions; negative clocks clamp to zero duration.
        sessionDao.insert(
            ReadingSessionEntity(
                comicId = comicId,
                startedAt = startedAt,
                endedAt = maxOf(endedAt, startedAt),
                pagesTurned = pagesTurned.coerceAtLeast(0),
            ),
        )
    }

    override fun observeReadingStats(): Flow<ReadingStats> =
        combine(
            sessionDao.observeAll(),
            sessionDao.observeFinishedCount(),
        ) { sessions, finished ->
            ReadingStats(
                totalSessions = sessions.size,
                totalDurationMs = sessions.sumOf { it.endedAt - it.startedAt },
                totalPagesTurned = sessions.sumOf { it.pagesTurned },
                booksFinished = finished,
            )
        }.distinctUntilChanged()
            .flowOn(Dispatchers.Default)

    override fun observeReadingSessions(): Flow<List<ReadingSession>> =
        sessionDao.observeAll()
            .map { rows ->
                rows.map { row ->
                    ReadingSession(
                        comicId = row.comicId,
                        startedAt = row.startedAt,
                        endedAt = row.endedAt,
                        pagesTurned = row.pagesTurned,
                    )
                }.sortedByDescending { it.startedAt }
            }
            .distinctUntilChanged()
            .flowOn(Dispatchers.Default)

    override fun observeCollections(): Flow<List<UserCollection>> =
        collectionDao.observeAll()
            .map { rows ->
                rows.map { row ->
                    UserCollection(
                        id = row.id,
                        name = row.name,
                        bookCount = row.bookCount,
                        createdAt = row.createdAt,
                    )
                }
            }
            .distinctUntilChanged()
            .flowOn(Dispatchers.Default)

    override fun observeCollectionMembers(collectionId: Long): Flow<Set<String>> =
        collectionDao.observeMembers(collectionId)
            .map { it.toSet() }
            .distinctUntilChanged()
            .flowOn(Dispatchers.Default)

    override fun observeComicCollections(comicId: String): Flow<Set<Long>> =
        collectionDao.observeCollectionsForComic(comicId)
            .map { it.toSet() }
            .distinctUntilChanged()
            .flowOn(Dispatchers.Default)

    override fun observeMemberships(): Flow<Map<Long, Set<String>>> =
        collectionDao.observeAllMembers()
            .map { rows ->
                rows.groupBy({ it.collectionId }, { it.comicId })
                    .mapValues { (_, ids) -> ids.toSet() }
            }
            .distinctUntilChanged()
            .flowOn(Dispatchers.Default)

    override suspend fun createCollection(name: String): Long =
        withContext(Dispatchers.IO) {
            val trimmed = name.trim()
            require(trimmed.isNotEmpty()) { "Collection name must not be blank" }
            require(trimmed.length <= MAX_COLLECTION_NAME) {
                "Collection name must be at most $MAX_COLLECTION_NAME characters"
            }
            if (collectionDao.findByName(trimmed) != null) {
                throw DuplicateCollectionNameException(trimmed)
            }
            collectionDao.insertCollection(
                com.mori.core.database.CollectionEntity(
                    name = trimmed,
                    createdAt = System.currentTimeMillis(),
                ),
            )
        }

    override suspend fun renameCollection(id: Long, name: String) =
        withContext(Dispatchers.IO) {
            val trimmed = name.trim()
            require(trimmed.isNotEmpty()) { "Collection name must not be blank" }
            require(trimmed.length <= MAX_COLLECTION_NAME) {
                "Collection name must be at most $MAX_COLLECTION_NAME characters"
            }
            val clash = collectionDao.findByName(trimmed)
            if (clash != null && clash.id != id) {
                throw DuplicateCollectionNameException(trimmed)
            }
            collectionDao.renameCollection(id, trimmed)
        }

    override suspend fun deleteCollection(id: Long) =
        withContext(Dispatchers.IO) {
            collectionDao.deleteCollectionWithMembers(id)
        }

    override suspend fun addToCollection(collectionId: Long, comicId: String) =
        withContext(Dispatchers.IO) {
            collectionDao.addMember(
                CollectionMemberEntity(
                    collectionId = collectionId,
                    comicId = comicId,
                    addedAt = System.currentTimeMillis(),
                ),
            )
            Unit
        }

    override suspend fun removeFromCollection(collectionId: Long, comicId: String) =
        withContext(Dispatchers.IO) {
            collectionDao.removeMember(collectionId, comicId)
        }

    private fun DisplayFilterOverrideEntity.toModel(): DisplayFilter = DisplayFilter(
        enabled = enabled,
        brightness = brightness,
        contrast = contrast,
        grayscale = grayscale,
        invert = invert,
        nightTint = nightTint,
        colorTone = runCatching { FilterColorTone.valueOf(colorTone) }.getOrDefault(FilterColorTone.WARM_AMBER),
        blendMode = runCatching { FilterBlendMode.valueOf(blendMode) }.getOrDefault(FilterBlendMode.DEFAULT),
    )

    /**
     * Wide-page scan for the dual-page split (wide-image gate).
     *
     * One inspect plus one bounds decode per page, all on IO. Encrypted or
     * unreadable archives yield empty — the reader then shows whole pages,
     * the same fallback as split-off.
     */
    override suspend fun widePageIndices(id: String): Set<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val comic = dao.getById(id)?.toModel() ?: return@runCatching emptySet()
            val file = linkedCache.fileFor(comic)
            val inspected = backend.inspect(file)
            buildSet {
                inspected.pages.forEachIndexed { index, page ->
                    // Cooperative cancellation: leaving the reader mid-scan
                    // stops the remaining bounds decodes instead of blocking
                    // the split toggle behind a large book.
                    ensureActive()
                    // Per-page failures skip the page instead of voiding the
                    // whole scan — one torn entry must not disable the split.
                    runCatching {
                        val bytes = backend.readPageBytes(file, page)
                        val dimensions = backend.readDimensions(bytes, page.mediaType)
                        if (dimensions.width > dimensions.height) add(index)
                    }
                }
            }
        }.getOrDefault(emptySet())
    }

    override suspend fun clearThumbnailCache() = withContext(Dispatchers.IO) {
        val coversDir = File(context.filesDir, CoverGenerator.COVERS_DIR)
        runCatching {
            coversDir.listFiles()?.forEach { it.delete() }
        }
        runCatching {
            File(context.cacheDir, LinkedArchiveCache.LINKED_DIR).listFiles()?.forEach { it.delete() }
        }
        dao.clearCovers()
        Unit
    }

    override suspend fun storageUsage(): StorageUsage = withContext(Dispatchers.IO) {
        // No app-private library exists anymore: comic bytes live in the
        // user's folders; only covers and the transient read cache count.
        val coversDir = File(context.filesDir, CoverGenerator.COVERS_DIR)
        val linkedDir = File(context.cacheDir, LinkedArchiveCache.LINKED_DIR)
        // Coil disk cache dir, mirroring MoriImageLoaderFactory ("coil").
        val coilDir = File(context.cacheDir, "coil")
        fun dirBytes(dir: File): Long =
            if (dir.isDirectory) {
                dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
            } else {
                0L
            }
        StorageUsage(
            comicCount = dao.count().toInt(),
            libraryBytes = 0L,
            coversBytes = dirBytes(coversDir) + dirBytes(coilDir),
            cacheBytes = dirBytes(linkedDir),
        )
    }

    /**
     * Inspects one file and builds its row WITHOUT writing: callers batch
     * the write ([refreshLibrary] collects every row into one [ComicDao.upsertAll],
     * [refreshComic] upserts its single row) so observers emit once per
     * refresh instead of once per file.
     *
     * Linked rows reuse this with the materialized temp file: [coverId] pins
     * the stable cover name and [fallbackTitle] the document name, since temp
     * file names are cache keys, not titles.
     */
    private suspend fun indexFile(
        file: File,
        existing: ComicEntity? = null,
        coverId: String = file.name,
        fallbackTitle: String? = null,
    ): ComicEntity {
        val now = System.currentTimeMillis()
        // Callers pass the row from the single getAll() snapshot (indexLinkedTree)
        // or the just-fetched row (refreshComic); no inner lookup needed. A null
        // `existing` means "not in the snapshot", i.e. a genuinely new file.
        val known = existing
        if (known != null && known.sourceModified == file.lastModified() &&
            known.coverPath?.let { File(it).isFile } == true
        ) {
            return known
        }
        return runCatching {
            val inspected = backend.inspect(file)
            val format = comicFormatFor(file.name)
            val title = inspected.metadata.title?.takeIf { it.isNotBlank() }
                ?: fallbackTitle ?: file.nameWithoutExtension
            val coverPath = covers.generateCover(file, coverId, inspected.pages)
                ?: known?.coverPath?.takeIf { File(it).isFile }
            ComicEntity(
                id = file.name,
                title = title,
                series = inspected.metadata.series,
                number = inspected.metadata.number,
                format = format.name,
                pageCount = inspected.pages.size,
                sourcePath = file.absolutePath,
                coverPath = coverPath,
                lastPageIndex = known?.lastPageIndex ?: 0,
                sourceDisplayName = file.name,
                sourceModified = file.lastModified(),
                error = null,
                createdAt = known?.createdAt ?: now,
                updatedAt = known?.updatedAt ?: now,
            )
        }.getOrElse { e ->
            if (e is CancellationException) throw e
            if (e !is Exception) throw e
            val error = mapError(e)
            (known ?: emptyRow(file, now, fallbackTitle)).copy(
                pageCount = 0,
                coverPath = known?.coverPath,
                sourceModified = file.lastModified(),
                error = error.name,
                updatedAt = now,
            )
        }
    }

    private fun emptyRow(file: File, now: Long, fallbackTitle: String? = null): ComicEntity = ComicEntity(
        id = file.name,
        title = fallbackTitle ?: file.nameWithoutExtension,
        series = null,
        number = null,
        format = comicFormatFor(file.name).name,
        pageCount = 0,
        sourcePath = file.absolutePath,
        coverPath = null,
        lastPageIndex = 0,
        sourceDisplayName = file.name,
        sourceModified = file.lastModified(),
        error = ComicError.CORRUPT.name,
        createdAt = now,
        updatedAt = now,
    )

    /**
     * Extension mapping is single-sourced in comic-core's ArchiveFormat;
     * variant names align 1:1 with ComicFormat, with CBZ as the legacy
     * fallback for unknown extensions (see the pre-existing default above).
     */
    private fun comicFormatFor(fileName: String): ComicFormat {
        val archive = ArchiveFormat.fromExtension(fileName) ?: return ComicFormat.CBZ
        return runCatching { ComicFormat.valueOf(archive.name) }.getOrDefault(ComicFormat.CBZ)
    }

    private fun mapError(e: Exception): ComicError = when (e) {
        is PasswordRequiredException -> ComicError.PASSWORD_REQUIRED
        is EmptyArchiveException -> ComicError.EMPTY
        is UnsupportedFormatException -> ComicError.UNSUPPORTED
        is SourceNotFoundException -> ComicError.NOT_FOUND
        is CorruptArchiveException, is IOException -> ComicError.CORRUPT
        else -> ComicError.CORRUPT
    }

    private fun deleteCover(coverPath: String?) {
        if (coverPath != null) {
            runCatching { File(coverPath).delete() }
        }
    }

    /** Stable cover file key for a linked document URI. */
    private fun linkedCoverId(documentUri: String): String =
        "$LINKED_COVER_PREFIX${sha256Hex(documentUri).take(24)}"

    private fun escapeLikePrefix(prefix: String): String =
        prefix.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")

    companion object {
        /** Cover filename prefix for linked documents (see [linkedCoverId]). */
        const val LINKED_COVER_PREFIX = "linked-"
    }
}
