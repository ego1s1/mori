package com.mori.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.mori.core.model.ColorSchemeChoice
import com.mori.core.model.DisplayFilter
import com.mori.core.model.FilterBlendMode
import com.mori.core.model.FilterColorTone
import com.mori.core.model.LibraryDisplayMode
import com.mori.core.model.LibraryFilter
import com.mori.core.model.LibrarySortOrder
import com.mori.core.model.MotionStyle
import com.mori.core.model.PageFit
import com.mori.core.model.ReaderNavMode
import com.mori.core.model.ReadingDirection
import com.mori.core.model.TapInvertMode
import com.mori.core.model.ThemeMode
import com.mori.core.testing.TestDispatcherRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DataStoreUpdateAndFallbackTest {

    @get:Rule
    val dispatcherRule = TestDispatcherRule()

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private fun TestScope.newStore(name: String): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { temporaryFolder.newFile("$name.preferences_pb") },
        )

    private fun TestScope.dataSource(): DataStorePreferencesDataSource =
        DataStorePreferencesDataSource(newStore("prefs"))

    @Test
    fun checkForUpdatesDefaultsOnThenPersists() = runTest {
        val dataSource = dataSource()

        assertEquals(true, dataSource.checkForUpdatesOnLaunch.first())

        dataSource.setCheckForUpdatesOnLaunch(false)
        assertEquals(false, dataSource.checkForUpdatesOnLaunch.first())

        dataSource.setCheckForUpdatesOnLaunch(true)
        assertEquals(true, dataSource.checkForUpdatesOnLaunch.first())
    }

    @Test
    fun lastPromptedUpdateVersionRoundTripsAndClears() = runTest {
        val dataSource = dataSource()

        assertNull(dataSource.lastPromptedUpdateVersion.first())

        dataSource.setLastPromptedUpdateVersion("1.4.0")
        assertEquals("1.4.0", dataSource.lastPromptedUpdateVersion.first())

        dataSource.setLastPromptedUpdateVersion("1.5.0")
        assertEquals("1.5.0", dataSource.lastPromptedUpdateVersion.first())

        // Clearing removes the key rather than storing an empty version.
        dataSource.setLastPromptedUpdateVersion(null)
        assertNull(dataSource.lastPromptedUpdateVersion.first())
    }

    @Test
    fun motionStyleDefaultsToExpressiveAndPersists() = runTest {
        val dataSource = dataSource()

        assertEquals(MotionStyle.EXPRESSIVE, dataSource.motionStyle.first())

        dataSource.updateMotionStyle(MotionStyle.CALM)
        assertEquals(MotionStyle.CALM, dataSource.motionStyle.first())

        dataSource.updateMotionStyle(MotionStyle.EXPRESSIVE)
        assertEquals(MotionStyle.EXPRESSIVE, dataSource.motionStyle.first())
    }

    @Test
    fun corruptedEnumNamesFallBackToDefaults() = runTest {
        val store = newStore("corrupted")
        store.edit { prefs ->
            prefs[stringPreferencesKey("reading_direction")] = "SIDEWAYS"
            prefs[stringPreferencesKey("page_fit")] = "HUGE"
            prefs[stringPreferencesKey("reader_nav_mode")] = "??? "
            prefs[stringPreferencesKey("reader_invert_taps")] = "EVERYWHERE"
            prefs[stringPreferencesKey("display_filter_color_tone")] = "NEON"
            prefs[stringPreferencesKey("display_filter_blend_mode")] = "GLOW"
            prefs[stringPreferencesKey("theme_mode")] = "MIDNIGHT"
            prefs[stringPreferencesKey("color_scheme")] = "RAINBOW"
            prefs[stringPreferencesKey("motion_style")] = "BOUNCY"
            prefs[stringPreferencesKey("library_sort")] = "CHAOS"
            prefs[stringPreferencesKey("library_filter")] = "SOME"
            prefs[stringPreferencesKey("library_display_mode")] = "WALL"
        }
        val dataSource = DataStorePreferencesDataSource(store)

        val reader = dataSource.readerPreferences.first()
        assertEquals(ReadingDirection.LEFT_TO_RIGHT, reader.direction)
        assertEquals(PageFit.WIDTH, reader.pageFit)
        assertEquals(ReaderNavMode.DEFAULT, reader.navMode)
        assertEquals(TapInvertMode.NONE, reader.invertTaps)
        assertEquals(FilterColorTone.WARM_AMBER, reader.displayFilter.colorTone)
        assertEquals(FilterBlendMode.DEFAULT, reader.displayFilter.blendMode)

        val theme = dataSource.themePreferences.first()
        assertEquals(ThemeMode.SYSTEM, theme.mode)
        assertEquals(ColorSchemeChoice.MORI, theme.colorScheme)

        assertEquals(MotionStyle.EXPRESSIVE, dataSource.motionStyle.first())

        val query = dataSource.libraryQuery.first()
        assertEquals(LibrarySortOrder.RECENTLY_ADDED, query.sortOrder)
        assertEquals(LibraryFilter.ALL, query.filter)
        assertEquals(LibraryDisplayMode.COMPACT_GRID, query.displayMode)
    }

    @Test
    fun libraryQueryRoundTripsDisplayAndCollapsedShelves() = runTest {
        val dataSource = dataSource()

        dataSource.updateLibraryQuery {
            it.copy(
                displayMode = LibraryDisplayMode.LIST,
                gridColumns = 4,
                collapsedShelfIds = setOf(3L, 9L),
            )
        }

        val query = dataSource.libraryQuery.first()
        assertEquals(LibraryDisplayMode.LIST, query.displayMode)
        assertEquals(4, query.gridColumns)
        assertEquals(setOf(3L, 9L), query.collapsedShelfIds)
    }

    @Test
    fun nonNumericCollapsedShelfIdsAreDroppedOnRead() = runTest {
        val store = newStore("collapsed")
        store.edit {
            it[stringSetPreferencesKey("library_collapsed_shelves")] =
                setOf("12", "abc", "", "1.5", "7")
        }
        val dataSource = DataStorePreferencesDataSource(store)

        assertEquals(setOf(12L, 7L), dataSource.libraryQuery.first().collapsedShelfIds)
    }

    @Test
    fun addSourceTreeUriMergesLegacyKeyWithoutNeedingFlowCollection() = runTest {
        val store = newStore("legacy-add")
        store.edit {
            it[stringPreferencesKey("source_tree_uri")] = "content://tree/legacy"
            it[stringSetPreferencesKey("source_tree_uris")] = setOf("content://tree/existing")
        }
        val dataSource = DataStorePreferencesDataSource(store)

        // No flow collected yet: the write itself must merge and clear legacy.
        dataSource.addSourceTreeUri("content://tree/new")

        assertEquals(
            setOf("content://tree/legacy", "content://tree/existing", "content://tree/new"),
            dataSource.sourceTreeUris.first(),
        )
        assertNull(store.data.first()[stringPreferencesKey("source_tree_uri")])
    }

    @Test
    fun removeSourceTreeUriMergesLegacyKeyWithoutNeedingFlowCollection() = runTest {
        val store = newStore("legacy-remove")
        store.edit {
            it[stringPreferencesKey("source_tree_uri")] = "content://tree/legacy"
        }
        val dataSource = DataStorePreferencesDataSource(store)

        dataSource.removeSourceTreeUri("content://tree/other")

        assertEquals(setOf("content://tree/legacy"), dataSource.sourceTreeUris.first())
        assertNull(store.data.first()[stringPreferencesKey("source_tree_uri")])

        // Removing the migrated legacy uri afterwards empties the set.
        dataSource.removeSourceTreeUri("content://tree/legacy")
        assertEquals(emptySet<String>(), dataSource.sourceTreeUris.first())
    }

    @Test
    fun readerFilterChannelValuesRoundTripIndividually() = runTest {
        val dataSource = dataSource()
        val filter = DisplayFilter(
            enabled = false,
            brightness = 0.75f,
            contrast = -0.3f,
            grayscale = true,
            invert = false,
            nightTint = 0.25f,
            colorTone = FilterColorTone.COOL_SLATE,
            blendMode = FilterBlendMode.MULTIPLY,
        )

        dataSource.updateReaderPreferences { it.copy(displayFilter = filter) }

        assertEquals(filter, dataSource.readerPreferences.first().displayFilter)
    }
}
