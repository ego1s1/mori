# Feature Audit & Implementation Roadmap: Reader & Library Opportunities

## Executive Summary

Following a deep audit of the local reference codebase (`reference/mihon`), we cross-referenced its architecture, reader pipeline, data schemas, and user experience with **Mori**. 

While Mori excels in modern Jetpack Compose ergonomics, Material 3 Expressive motion, sub-millisecond library indexing, and typography, the audit reveals **eight high-impact feature opportunities** that can significantly expand Mori's capabilities as a premier offline comic and manga reader.

---

## 1. High-Value Feature Opportunities Matrix

| Feature Domain | Feature Description | User Impact | Architecture & Module Scope |
| :--- | :--- | :--- | :--- |
| **Reader Pipeline** | **Webtoon / Continuous Vertical Reading Mode** | 🔥 High | `comic-core`, `core:model`, `feature:reader` |
| **Reader Utilities** | **In-Reader Page Actions (Set as Cover, Save Page, Share Panel)** | 🔥 High | `core:data`, `core:database`, `feature:reader` |
| **Reading Annotations** | **Page Bookmarks & Bookmarked Overview Gallery** | 💡 Medium-High | `core:database`, `feature:reader` |
| **Personal Journal** | **Comic Notes & Reading Journal** | 💡 Medium | `core:database`, `feature:detail` |
| **Library Management**| **Multi-Select Batch Operations (Move, Mark Read, Shelf)** | 🔥 High | `feature:library`, `core:data` |
| **Data Safety** | **Full Library Backup & Restore (JSON / Archive)** | 🔥 High | `core:data`, `core:database`, `feature:settings` |
| **Hardware E-Ink** | **E-Ink Ghosting Refresh Flash** | ⚡ Niche/High | `core:model`, `feature:reader` |
| **Reader Display** | **Dual-Page Spread Join in Landscape / Tablets** | 💡 Medium | `feature:reader` |
| **Per-Book Settings** | **Per-Comic Reading Direction & Page Fit Overrides** | 💡 Medium | `core:database`, `feature:reader` |

---

## 2. Detailed Feature Breakdown

### A. Webtoon / Continuous Vertical Reading Mode
- **Reference Pattern**: The reference reader features a dedicated `WebtoonViewer` and `WebtoonAdapter` designed for vertical strips (manhwa, webtoons, 4-koma) where horizontal page splits break panels in half. It provides continuous vertical scrolling, configurable side padding (`webtoonSidePadding`), and seamless image boundaries.
- **Mori Current State**: Reader only supports horizontal paged swiping (`LEFT_TO_RIGHT` and `RIGHT_TO_LEFT`).
- **Implementation in Mori**:
  - Add `ReadingMode.WEBTOON` / `ReadingDirection.CONTINUOUS_VERTICAL` to `core:model`.
  - In `feature:reader`, create `WebtoonReaderContent` using Compose `LazyColumn` or a high-performance custom vertical scroll layout with seamless page seams, memory-efficient bitmap recycling, side padding slider, and reading progress mapped to scroll offset.

### B. In-Reader Page Actions (Set as Cover, Save Page, Share Page)
- **Reference Pattern**: In `ReaderActivity.kt`, long-pressing or tapping a page menu allows:
  1. `Set as cover`: Replaces the comic's library thumbnail with the current page.
  2. `Save image`: Exports the high-res decoded page image to the device's `Pictures/Mori` folder.
  3. `Share image`: Copies the decoded page to cache and dispatches an Android system share sheet (`Intent.ACTION_SEND` with `FileProvider` URI) to share panels with friends.
- **Mori Current State**: Currently, covers are strictly auto-generated from the first page/name; pages cannot be saved or shared directly from the reader.
- **Implementation in Mori**:
  - Add `CoverManager.setCustomCover(comicId, pageIndex)`.
  - Add `PageExporter.savePageToGallery(comicId, pageIndex, context)` with `MediaStore` integration.
  - Add `PageExporter.sharePage(comicId, pageIndex, context)` with `FileProvider`.
  - Expose these actions in reader overflow menu or page long-press bottom sheet.

### C. Page Bookmarks & Bookmarks Gallery
- **Reference Pattern**: Readers can bookmark specific memorable pages or double spreads. In the reader overview sheet, a dedicated "Bookmarks" filter allows instant navigation to all saved panels.
- **Mori Current State**: Only whole-comic progress (`currentPage`) is stored.
- **Implementation in Mori**:
  - Add `ComicBookmarkEntity(comicId, pageIndex, createdAt, note)` in `core:database`.
  - In `ReaderOverviewSheet`, add a "Bookmarks" tab alongside the page grid slider.
  - Single-tap bookmark icon in top reader bar to toggle bookmark on current page with haptic feedback.

### D. Comic Notes & Reading Journal
- **Reference Pattern**: `MangaNotesScreen` (`manga/notes`) provides a personal markdown/plain-text notebook tied to each manga (reading notes, volume tracker, review comments).
- **Mori Current State**: `DetailScreen` shows ComicInfo metadata, reading progress, and shelf dropdown, but lacks user-editable notes.
- **Implementation in Mori**:
  - Add `notes: String?` column to `ComicEntity` or a dedicated `ComicNotesEntity`.
  - Add a "Personal Notes" card on `DetailScreen` with an expressive modal editor for jotting thoughts, volume logs, or favorite quotes.

### E. Multi-Select Batch Operations in Library
- **Reference Pattern**: In `LibraryTab.kt`, long-pressing an item enters multi-select mode with a contextual action bar displaying selected count and batch operations.
- **Mori Current State**: Library long-press displays a single-item bottom sheet menu (`LibraryMenuSheet`). Batch organizing 20 comics into a shelf requires 20 separate operations.
- **Implementation in Mori**:
  - Add selection state (`selectedComicIds: Set<String>`) in `LibraryUiState`.
  - Long-press to activate multi-selection with expressive count badge in top bar.
  - Floating bottom batch bar: "Add to Shelf", "Mark Read", "Mark Unread", "Favorite", "Remove".

### F. Full Library Backup & Restore (JSON / Zip Archive)
- **Reference Pattern**: Full backup engine exporting all categories, read history, progress, track data, and custom settings into an archive for device migrations or disaster recovery.
- **Mori Current State**: Data lives purely in local SQLite (`mori.db`) and DataStore files. If a user uninstalls or changes phones, all shelves, reading stats, and history are wiped.
- **Implementation in Mori**:
  - In `SettingsScreen` -> `Storage`, add "Backup & Restore".
  - Backup writes a portable JSON file (`mori_backup_YYYY-MM-DD.json`) containing:
    - Shelves & comic-shelf mappings
    - Reading progress & read history timestamps
    - Stats sessions & daily buckets
    - Display filter overrides & comic bookmarks/notes
    - App preferences
  - Restore parses and imports the JSON, re-attaching metadata to matching file paths/hashes.

### G. E-Ink Ghosting Refresh Flash
- **Reference Pattern**: E-ink displays suffer from ink ghosting. The reference provides `flashOnPageChange`, `flashDurationMillis`, `flashPageInterval` (e.g. flash every 5 pages), and `flashColor` (`BLACK`, `WHITE`, `WHITE_BLACK`).
- **Mori Current State**: Grayscale and High Contrast filters exist, but no display refresh flash.
- **Implementation in Mori**:
  - Add `flashOnPageChange` preference with interval and color options.
  - In `ReaderScreen`, trigger a transient composable scrim overlay that quickly transitions to black/white for 100ms when page modulo interval equals 0.

### H. Dual-Page Spread Join in Landscape (Two-Page View)
- **Reference Pattern**: Join two consecutive portrait pages side-by-side to read like a real book when held in landscape or on a foldable/tablet.
- **Mori Current State**: Mori splits wide pages (`dualPageSplit`), but does not merge portrait pages into dual spreads.
- **Implementation in Mori**:
  - Add `DualPageView: OFF, LANDSCAPE_ONLY, ALWAYS`.
  - When active and orientation is landscape, render pairs `(N, N+1)` in the pager respecting LTR/RTL order.

---

## 3. Recommended Phased Roadmap

```mermaid
graph TD
    A[Phase 1: Reader Essentials] -->|Set as Cover, Share/Save Page, Page Bookmarks| B[Phase 2: Library Power Tools]
    B -->|Batch Multi-Select, Personal Notes| C[Phase 3: Webtoon & Advanced Viewing]
    C -->|Continuous Vertical Scroll, Dual-Page Landscape| D[Phase 4: Data Portability & E-Ink]
    D -->|Full Backup & Restore, E-Ink Screen Flash| E[Complete Parity & Beyond]
```
