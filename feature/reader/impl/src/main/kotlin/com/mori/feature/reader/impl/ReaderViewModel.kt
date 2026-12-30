package com.mori.feature.reader.impl

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.mori.core.data.ComicsRepository
import com.mori.core.datastore.MoriPreferencesDataSource
import com.mori.core.model.Comic
import com.mori.core.model.ComicError
import com.mori.core.model.DisplayFilter
import com.mori.core.model.ReaderPreferences
import com.mori.core.model.ReadingDirection
import com.mori.feature.reader.api.ReaderRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.io.IOException
import javax.inject.Inject

/**
 * Reader state holder backed by the real repository and persisted preferences.
 *
 * Navigation position lives in [navigation] (route argument first, then user movement)
 * so repository re-emissions — including our own progress saves — never yank the pager
 * back. Progress saves debounce 500ms after the page settles.
 *
 * On the very first reader open the chrome (top bar, controls) stays up for a brief
 * overview beat before fading, then the moment is persisted so later opens fall back
 * to the stillness auto-hide in [ReaderContent].
 */
@HiltViewModel
internal class ReaderViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val repository: ComicsRepository,
    private val preferences: MoriPreferencesDataSource,
) : ViewModel() {

    private val args: ReaderRoute = savedStateHandle.toRoute<ReaderRoute>()

    /** Ephemeral chrome state; resets are harmless, so it is not persisted. */
    private val chrome = MutableStateFlow(ChromeState())

    /**
     * User-driven position, restored from [SavedStateHandle] before the
     * repository emits so process death never rewinds the page. Written
     * synchronously on every move, so rapid turns accumulate instead of
     * racing the combined [uiState].
     */
    private val navigation = MutableStateFlow<Int?>(
        savedStateHandle.get<Int>(SAVED_PAGE_INDEX),
    )

    /** Last programmatic move style; drives pager glide-vs-jump in the UI. */
    private val turnAnimated = MutableStateFlow(true)

    /**
     * Wide-page scan results per comic, for the dual-page split. Absent means
     * "not scanned yet"; present-but-empty means "scanned, no wide pages" and
     * renders whole pages. Failures are never cached, so a later toggle
     * retries instead of disabling the split for the session.
     */
    private val wideCache = MutableStateFlow<Map<String, Set<Int>>>(emptyMap())

    /**
     * Comics with a scan currently in flight. The cache guard alone is
     * check-then-suspend: rapid split toggles while a bounds decode runs
     * would otherwise launch duplicate full-book decodes.
     */
    private val wideInFlight = MutableStateFlow<Set<String>>(emptySet())

    /**
     * Declared before [init] on purpose: the init collectors can run eagerly
     * (Unconfined dispatchers execute them mid-construction), and they read
     * [uiState] — a later declaration would still hold null there.
     */
    val uiState: StateFlow<ReaderUiState> = combine(
        combine(
            repository.observeComic(args.comicId),
            preferences.readerPreferences,
            chrome,
            navigation,
            turnAnimated,
        ) { comic, prefs, chromeState, nav, animated ->
            ReaderInputs(comic, prefs, chromeState, nav, animated)
        },
        wideCache,
        repository.observeDisplayFilter(args.comicId),
    ) { inputs, wide, filterOverride ->
        toUiState(
            inputs.comic,
            inputs.prefs,
            inputs.chrome,
            inputs.navigation,
            inputs.turnAnimated,
            wide,
            filterOverride,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ReaderUiState.Loading,
    )

    private var saveJob: Job? = null
    private var pendingSave: Int? = null
    // Incognito captured when the turn lands: a flush is suppressed when
    // incognito was on at the turn *or* at the flush, so rapid toggles in
    // either order cannot leak a private page into history.
    private var pendingIncognito: Boolean = false

    private data class ViewerLayoutKey(
        val archivePageCount: Int,
        val wide: Set<Int>,
        val direction: ReadingDirection,
        val dualPageInvert: Boolean,
    )

    private data class ViewerLayout(
        val key: ViewerLayoutKey,
        val viewerPages: List<ReaderViewerPage>,
        val expandedForArchive: List<Int>,
    )

    @Volatile
    private var cachedViewerLayout: ViewerLayout? = null

    /** Session tracking: opened once, closed once in [onCleared]. */
    private val sessionStartedAt = System.currentTimeMillis()
    private var sessionPagesTurned = 0

    /**
     * Last page the pager actually settled on, in the expanded domain
     * [ReaderAction.PageChanged] reports. Null until the first settle, so
     * the opening page never counts as a turn. Programmatic moves
     * ([moveBy]/[moveTo], volume keys, seeks) write [navigation]
     * synchronously but must NOT touch this: counting against navigation
     * would compare the settled page to its own target and never fire,
     * which kept Stats "Pages turned" pinned at 0.
     */
    private var lastSettledPage: Int? = null

    /**
     * Flushes the last progress write even as the scope dies. The job is
     * cancelled once the flush lands (or immediately when nothing is
     * pending) so closing the reader never leaks a scope per session.
     */
    private val flushScope = CoroutineScope(SupervisorJob() + Dispatchers.IO + NonCancellable)

    override fun onCleared() {
        saveJob?.cancel()
        recordSession()
        val index = pendingSave
        // Incognito closes leave no trace: no progress flush either. The
        // schedule-time flag covers toggles in either order (see above).
        if (index != null && !pendingIncognito && !isIncognito()) {
            flushScope.launch {
                try {
                    // Bounded: a hung database must not pin an IO thread and
                    // a scope per reader-close for an unbounded session.
                    withTimeout(FLUSH_TIMEOUT_MS) {
                        repository.saveProgress(args.comicId, index)
                    }
                } catch (e: TimeoutCancellationException) {
                    // The debounced save already landed the last settled page
                    // in the common path; a failed flush only loses an
                    // in-flight settle, never corrupts.
                    Log.w(TAG, "Progress flush timed out", e)
                } catch (e: IOException) {
                    Log.w(TAG, "Progress flush failed", e)
                } catch (e: IllegalStateException) {
                    Log.w(TAG, "Progress flush failed", e)
                } finally {
                    flushScope.cancel()
                }
            }
        } else {
            flushScope.cancel()
        }
    }

    init {
        viewModelScope.launch {
            if (!preferences.readerOverviewSeen.first()) {
                delay(READER_OVERVIEW_MS)
                // Never yank chrome out from under open sheets.
                if (!chrome.value.settingsOpen && !chrome.value.overviewOpen) {
                    chrome.value = chrome.value.copy(visible = false)
                }
                preferences.setReaderOverviewSeen()
            }
        }
        // Dual-page split scan: bounds-decodes the book once per session when
        // the split is enabled. Failures yield empty (whole pages), never an
        // error state — reading must not break over a display preference.
        // The id flow is de-duplicated so progress saves (which re-emit the
        // comic) never retrigger a decode; the pair distinct guards toggles.
        viewModelScope.launch {
            combine(
                repository.observeComic(args.comicId).map { it?.id }.distinctUntilChanged(),
                preferences.readerPreferences.map { it.dualPageSplit }.distinctUntilChanged(),
            ) { id, split -> id to split }
                .distinctUntilChanged()
                .collect { (id, split) ->
                    if (id != null && split &&
                        !wideCache.value.containsKey(id) &&
                        !wideInFlight.value.contains(id)
                    ) {
                        wideInFlight.update { it + id }
                        try {
                            // Generation guard: a turn landing mid-decode must
                            // win over this anchor — re-anchoring the stale
                            // archive would yank the pager back over it.
                            val navBefore = navigation.value
                            val wide = repository.widePageIndices(id)
                            // Wide first, anchor second: the intermediate state
                            // keeps a valid index under the longer count (the
                            // pager never moves, so no phantom save fires), and
                            // the anchor write then settles the right archive
                            // with a correct save. Reversed order would strand an
                            // expanded index under the short count instead.
                            wideCache.value = wideCache.value + (id to wide)
                            // The pager just gained positions; re-anchor on the
                            // archive page being read instead of stranding it.
                            // The scan is async: bail if the split was turned
                            // back off mid-decode, and build from fresh prefs
                            // so a mid-scan flip can't strand a stale layout.
                            val prefs = preferences.readerPreferences.first()
                            if (!prefs.dualPageSplit) return@collect
                            if (navigation.value != navBefore) return@collect
                            val ready = uiState.value as? ReaderUiState.Ready
                            if (ready != null && ready.comicId == id) {
                                val pages = buildViewerPages(
                                    ready.archivePageCount, wide, prefs.direction, prefs.dualPageInvert,
                                )
                                val archive = ready.currentArchiveIndex
                                    .coerceIn(0, ready.archivePageCount - 1)
                                setNavigation(
                                    archiveToExpandedPositions(pages, ready.archivePageCount)[archive],
                                )
                            }
                        } catch (e: IOException) {
                            // Never cache failures: the next toggle retries.
                            // The collector itself must survive any impl.
                            Log.w(TAG, "Wide page scan failed", e)
                        } catch (e: IllegalStateException) {
                            Log.w(TAG, "Wide page scan failed", e)
                        } finally {
                            wideInFlight.update { it - id }
                        }
                    }
                }
        }
    }

    private fun toUiState(
        comic: Comic?,
        prefs: ReaderPreferences,
        chrome: ChromeState,
        navigation: Int?,
        turnAnimated: Boolean,
        wideByComic: Map<String, Set<Int>>,
        filterOverride: DisplayFilter?,
    ): ReaderUiState {
        if (comic == null) {
            return ReaderUiState.Error(ReaderErrorCause.Removed)
        }
        val error = comic.error
        if (error != null) {
            return ReaderUiState.Error(ReaderErrorCause.Failed(error))
        }
        if (comic.pageCount <= 0) {
            // An empty row with no error stamping is still unreadable: show
            // the typed empty card instead of fabricating a phantom page.
            return ReaderUiState.Error(ReaderErrorCause.Failed(ComicError.EMPTY))
        }
        val archivePageCount = comic.pageCount.coerceAtLeast(1)
        // Expanded pager positions (insert model): wide pages
        // become two halves when the split is on, identity otherwise. The
        // scan arrives asynchronously; until then whole pages render.
        val wide = if (prefs.dualPageSplit) wideByComic[comic.id].orEmpty() else emptySet()
        val layoutKey = ViewerLayoutKey(archivePageCount, wide, prefs.direction, prefs.dualPageInvert)
        val layout = cachedViewerLayout?.takeIf { it.key == layoutKey } ?: run {
            val pages = buildViewerPages(archivePageCount, wide, prefs.direction, prefs.dualPageInvert)
            val expanded = archiveToExpandedPositions(pages, archivePageCount)
            ViewerLayout(layoutKey, pages, expanded).also { cachedViewerLayout = it }
        }
        val viewerPages = layout.viewerPages
        val expandedForArchive = layout.expandedForArchive
        val pageCount = viewerPages.size.coerceAtLeast(1)
        // Fresh opens seed from the route's archive index (the library speaks
        // archive pages); restored navigation is already expanded. Either way
        // the position survives list rebuilds via clamping + retargeting.
        val pageIndex = if (navigation != null) {
            navigation.coerceIn(0, pageCount - 1)
        } else {
            expandedForArchive[args.pageIndex.coerceIn(0, archivePageCount - 1)]
        }
        return ReaderUiState.Ready(
            comicId = comic.id,
            title = comic.title,
            subtitle = listOfNotNull(comic.series, comic.number).joinToString(" • "),
            bookmarked = comic.bookmarked,
            pageIndex = pageIndex,
            pageCount = pageCount,
            chromeVisible = chrome.visible,
            direction = prefs.direction,
            pageFit = prefs.pageFit,
            cropMargins = prefs.cropMargins,
            settingsOpen = chrome.settingsOpen,
            overviewOpen = chrome.overviewOpen,
            volumeKeys = prefs.volumeKeys,
            volumeKeysInverted = prefs.volumeKeysInverted,
            keepScreenOn = prefs.keepScreenOn,
            showTapZones = prefs.showTapZones,
            navMode = prefs.navMode,
            invertTaps = prefs.invertTaps,
            showPageCounter = prefs.showPageCounter,
            swipeToTurn = prefs.swipeToTurn,
            turnAnimated = turnAnimated,
            viewerPages = viewerPages,
            archivePageCount = archivePageCount,
            expandedForArchive = expandedForArchive,
            dualPageSplit = prefs.dualPageSplit,
            dualPageInvert = prefs.dualPageInvert,
            displayFilter = filterOverride ?: prefs.displayFilter,
            hasFilterOverride = filterOverride != null,
            incognito = prefs.incognito,
        )
    }

    fun onAction(action: ReaderAction) {
        when (action) {
            ReaderAction.ToggleChrome -> chrome.value = chrome.value.copy(
                visible = !chrome.value.visible,
            )
            ReaderAction.HideChrome -> chrome.value = chrome.value.copy(visible = false)
            ReaderAction.NextPage -> moveBy(1)
            ReaderAction.PrevPage -> moveBy(-1)
            is ReaderAction.SeekPage -> moveTo(action.index, hideChrome = false, animated = action.animated)
            is ReaderAction.PageChanged -> {
                // Stale or out-of-range pager events (split rebuilds,
                // removed-comic Error states) never write navigation or
                // enqueue saves for books the reader has rejected.
                val ready = uiState.value as? ReaderUiState.Ready ?: return
                val clamped = action.index.coerceIn(0, ready.pageCount - 1)
                // Count settled turns against the last settled page, never
                // the programmatic target: taps/seeks already wrote
                // navigation, so comparing here would never fire. The
                // initial settle (null lastSettledPage) counts 0, and a
                // repeat settle on the same page counts 0.
                if (lastSettledPage != null && clamped != lastSettledPage) {
                    sessionPagesTurned++
                }
                lastSettledPage = clamped
                setNavigation(clamped)
                // Swiping to a new page dismisses chrome, like a page turn —
                // but never from under an open sheet.
                if (!chrome.value.settingsOpen && !chrome.value.overviewOpen) {
                    chrome.value = chrome.value.copy(visible = false)
                }
                scheduleProgressSave(archiveIndexFor(clamped))
            }
            ReaderAction.ToggleBookmark -> {
                viewModelScope.launch { repository.toggleBookmark(args.comicId) }
            }
            ReaderAction.OpenSettings -> chrome.value = chrome.value.copy(
                settingsOpen = true,
                visible = true,
            )
            ReaderAction.CloseSettings -> chrome.value = chrome.value.copy(settingsOpen = false)
            ReaderAction.OpenOverview -> chrome.value = chrome.value.copy(
                overviewOpen = true,
                visible = true,
            )
            ReaderAction.CloseOverview -> chrome.value = chrome.value.copy(overviewOpen = false)
            is ReaderAction.SetDirection -> {
                // Halves read in direction order, so a flip reorders split
                // positions — stay on the same archive page. Anchor AFTER the
                // prefs land (same pattern as ToggleDualSplit): navigation
                // must index into the list the new prefs build.
                val ready = uiState.value as? ReaderUiState.Ready
                val archive = ready?.currentArchiveIndex
                val navBefore = navigation.value
                updatePrefs { it.copy(direction = action.direction) }
                if (ready != null && archive != null && ready.dualPageSplit) {
                    viewModelScope.launch {
                        val prefs = preferences.readerPreferences.first { it.direction == action.direction }
                        // A turn landing mid-flip wins: re-anchoring the stale
                        // archive would yank the pager back over it.
                        if (navigation.value != navBefore) return@launch
                        retarget(
                            ready, archive, prefs.direction,
                            split = true,
                            wide = wideCache.value[ready.comicId].orEmpty(),
                            invert = prefs.dualPageInvert,
                        )
                    }
                }
            }
            is ReaderAction.SetPageFit -> updatePrefs { it.copy(pageFit = action.fit) }
            ReaderAction.ToggleDualSplit -> {
                val ready = uiState.value as? ReaderUiState.Ready
                val archive = ready?.currentArchiveIndex
                val split = !(ready?.dualPageSplit ?: false)
                val navBefore = navigation.value
                updatePrefs { it.copy(dualPageSplit = split) }
                if (ready != null && archive != null) {
                    // Anchor AFTER the prefs land: navigation must index into
                    // the list the new prefs build. Writing it first would
                    // strand a stale expanded index under the new count and
                    // save the wrong archive. The transient in between stays
                    // coercible, and the scan (split-on) re-anchors on arrival.
                    // A turn landing mid-toggle wins over the stale anchor.
                    viewModelScope.launch {
                        val prefs = preferences.readerPreferences.first { it.dualPageSplit == split }
                        if (navigation.value != navBefore) return@launch
                        val wide = if (split) wideCache.value[ready.comicId].orEmpty() else emptySet()
                        retarget(ready, archive, prefs.direction, split, wide, prefs.dualPageInvert)
                    }
                }
            }
            ReaderAction.ToggleDualInvert -> {
                val ready = uiState.value as? ReaderUiState.Ready
                val archive = ready?.currentArchiveIndex
                val invert = !(ready?.dualPageInvert ?: false)
                val navBefore = navigation.value
                updatePrefs { it.copy(dualPageInvert = invert) }
                if (ready != null && archive != null && ready.dualPageSplit) {
                    // Anchor AFTER the prefs land: same race as the split
                    // toggle — a stale synchronous retarget would index into
                    // the pre-flip list. A mid-toggle turn wins.
                    viewModelScope.launch {
                        val prefs = preferences.readerPreferences.first { it.dualPageInvert == invert }
                        if (navigation.value != navBefore) return@launch
                        retarget(
                            ready, archive, prefs.direction,
                            split = true,
                            wide = wideCache.value[ready.comicId].orEmpty(),
                            invert = prefs.dualPageInvert,
                        )
                    }
                }
            }
            ReaderAction.ToggleCrop -> updatePrefs { it.copy(cropMargins = !it.cropMargins) }
            ReaderAction.ToggleVolumeKeys -> updatePrefs { it.copy(volumeKeys = !it.volumeKeys) }
            ReaderAction.ToggleVolumeKeysInverted -> updatePrefs { it.copy(volumeKeysInverted = !it.volumeKeysInverted) }
            ReaderAction.ToggleFilterEnabled -> writeFilter { it.copy(enabled = !it.enabled) }
            is ReaderAction.SetFilterBrightness -> writeFilter { it.copy(brightness = action.brightness) }
            is ReaderAction.SetFilterContrast -> writeFilter { it.copy(contrast = action.contrast) }
            is ReaderAction.SetFilterNightTint -> writeFilter { it.copy(nightTint = action.nightTint) }
            is ReaderAction.SetFilterColorTone -> writeFilter { it.copy(colorTone = action.colorTone) }
            is ReaderAction.SetFilterBlendMode -> writeFilter { it.copy(blendMode = action.blendMode) }
            ReaderAction.ToggleFilterGrayscale -> writeFilter { it.copy(grayscale = !it.grayscale) }
            ReaderAction.ToggleFilterInvert -> writeFilter { it.copy(invert = !it.invert) }
            ReaderAction.ResetDisplayFilter -> clearFilter()
            ReaderAction.ToggleKeepScreenOn -> updatePrefs { it.copy(keepScreenOn = !it.keepScreenOn) }
            ReaderAction.ToggleIncognito -> updatePrefs { it.copy(incognito = !it.incognito) }
            ReaderAction.TogglePageCounter -> updatePrefs { it.copy(showPageCounter = !it.showPageCounter) }
            ReaderAction.ToggleSwipeToTurn -> updatePrefs { it.copy(swipeToTurn = !it.swipeToTurn) }
            ReaderAction.ToggleTapZones -> updatePrefs { it.copy(showTapZones = !it.showTapZones) }
            is ReaderAction.SetNavMode -> updatePrefs { it.copy(navMode = action.navMode) }
            is ReaderAction.SetInvertTaps -> updatePrefs { it.copy(invertTaps = action.invertMode) }
        }
    }

    private fun moveBy(delta: Int) {
        val ready = uiState.value as? ReaderUiState.Ready ?: return
        // Atomically advance from the synchronously-written navigation, so
        // back-to-back turns never read a stale index.
        var bumped = false
        navigation.update { current ->
            val base = current ?: ready.pageIndex
            val clamped = (base + delta).coerceIn(0, ready.pageCount - 1)
            bumped = clamped == base
            clamped
        }
        if (bumped) {
            // Bump into the end of the book: surface chrome as orientation
            // feedback instead of silently swallowing the turn.
            chrome.value = chrome.value.copy(visible = true)
            return
        }
        // navigation.value was just written above; moveTo clamps identically.
        moveTo(navigation.value ?: ready.pageIndex, hideChrome = true)
    }

    private fun moveTo(index: Int, hideChrome: Boolean, animated: Boolean = true) {
        val ready = uiState.value as? ReaderUiState.Ready ?: return
        val clamped = index.coerceIn(0, ready.pageCount - 1)
        turnAnimated.value = animated
        setNavigation(clamped)
        // Buttons and zone taps dismiss chrome like a page turn; the slider keeps
        // chrome up so scrubbing stays visible (auto-hide resumes afterwards).
        chrome.value = chrome.value.copy(visible = !hideChrome)
        scheduleProgressSave(archiveIndexFor(clamped))
    }

    private fun setNavigation(index: Int) {
        navigation.value = index
        savedStateHandle[SAVED_PAGE_INDEX] = index
    }

    /**
     * Translates an expanded pager position into its archive page.
     *
     * Progress is persisted in the archive domain — the library resumes by
     * archive page and knows nothing of splits — so every save path maps
     * through here. Without the split this is the identity.
     */
    private fun archiveIndexFor(expanded: Int): Int {
        val ready = uiState.value as? ReaderUiState.Ready ?: return expanded
        return ready.viewerPages.getOrNull(expanded)?.archiveIndex
            ?: expanded.coerceIn(0, ready.archivePageCount - 1)
    }

    /**
     * Re-anchors [navigation] on [archiveIndex]'s first position after the
     * pager list is rebuilt (split toggled, halves inverted, direction
     * flipped). Every input is passed explicitly — callers await the prefs
     * write that triggered the rebuild and forward the fresh values, so no
     * stale read can race the preference update.
     */
    private fun retarget(
        ready: ReaderUiState.Ready,
        archiveIndex: Int,
        direction: ReadingDirection,
        split: Boolean = ready.dualPageSplit,
        wide: Set<Int> = wideCache.value[ready.comicId].orEmpty(),
        invert: Boolean = ready.dualPageInvert,
    ) {
        val pages = buildViewerPages(ready.archivePageCount, if (split) wide else emptySet(), direction, invert)
        val clamped = archiveIndex.coerceIn(0, ready.archivePageCount - 1)
        setNavigation(archiveToExpandedPositions(pages, ready.archivePageCount)[clamped])
    }

    private fun scheduleProgressSave(index: Int) {
        pendingSave = index
        pendingIncognito = isIncognito()
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(PROGRESS_SAVE_DEBOUNCE_MS)
            pendingSave = null
            if (!pendingIncognito && !isIncognito()) {
                repository.saveProgress(args.comicId, index)
            }
        }
    }

    /**
     * Closes the reading session: wall time plus settled turns, skipped
     * wholesale in incognito. Runs on the IO flush scope (not the VM scope,
     * which is already cancelled) beside the progress flush.
     */
    private fun recordSession() {
        if (isIncognito()) return
        val id = args.comicId
        val started = sessionStartedAt
        val turns = sessionPagesTurned
        flushScope.launch {
            try {
                withTimeout(FLUSH_TIMEOUT_MS) {
                    repository.recordSession(id, started, System.currentTimeMillis(), turns)
                }
            } catch (e: TimeoutCancellationException) {
                // Stats are best-effort: losing one visit never corrupts.
                Log.w(TAG, "Session record timed out", e)
            } catch (e: IOException) {
                Log.w(TAG, "Session record failed", e)
            } catch (e: IllegalStateException) {
                Log.w(TAG, "Session record failed", e)
            }
        }
    }

    private fun isIncognito(): Boolean =
        (uiState.value as? ReaderUiState.Ready)?.incognito == true

    private fun updatePrefs(transform: (ReaderPreferences) -> ReaderPreferences) {
        viewModelScope.launch {
            preferences.updateReaderPreferences(transform)
        }
    }

    private var filterJob: Job? = null

    /**
     * Display-filter edits land on this book's override (never the global
     * default): read the effective filter synchronously so rapid slider
     * ticks accumulate instead of racing the override flow.
     */
    private fun writeFilter(transform: (DisplayFilter) -> DisplayFilter) {
        val ready = uiState.value as? ReaderUiState.Ready ?: return
        val id = ready.comicId
        val next = transform(ready.displayFilter)
        filterJob?.cancel()
        filterJob = viewModelScope.launch {
            repository.setDisplayFilter(id, next)
        }
    }

    private fun clearFilter() {
        val ready = uiState.value as? ReaderUiState.Ready ?: return
        val id = ready.comicId
        viewModelScope.launch {
            repository.clearDisplayFilter(id)
        }
    }

    private data class ChromeState(
        val visible: Boolean = true,
        val settingsOpen: Boolean = false,
        val overviewOpen: Boolean = false,
    )

    /** Five-flow combine carrier (coroutines caps fixed-arity combine at five). */
    private data class ReaderInputs(
        val comic: Comic?,
        val prefs: ReaderPreferences,
        val chrome: ChromeState,
        val navigation: Int?,
        val turnAnimated: Boolean,
    )

    companion object {
        private const val TAG = "ReaderViewModel"
        private const val PROGRESS_SAVE_DEBOUNCE_MS = 500L

        /** Upper bound for the close-time progress flush (see onCleared). */
        private const val FLUSH_TIMEOUT_MS = 5_000L

        private const val SAVED_PAGE_INDEX = "mori_saved_page_index"

        /** First-launch overview beat: chrome stays up this long, then fades. */
        internal const val READER_OVERVIEW_MS = 2000L
    }
}
