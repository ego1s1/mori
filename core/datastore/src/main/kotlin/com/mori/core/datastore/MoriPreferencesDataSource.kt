package com.mori.core.datastore

import com.mori.core.model.LibraryQuery
import com.mori.core.model.ReaderPreferences
import com.mori.core.model.MotionStyle
import com.mori.core.model.ThemePreferences
import kotlinx.coroutines.flow.Flow

/**
 * Persisted user preferences. Implemented by DataStore; faked in tests.
 */
interface MoriPreferencesDataSource {
    /** True once the user completes onboarding (folder selected/imported). */
    val onboardingCompleted: Flow<Boolean>

    /** The user-granted SAF source tree URIs for rescans. */
    val sourceTreeUris: Flow<Set<String>>

    /** Reader preferences (direction, fit, toggles). */
    val readerPreferences: Flow<ReaderPreferences>

    /** App theme preferences (mode, dynamic color, AMOLED black). */
    val themePreferences: Flow<ThemePreferences>

    /** Motion personality (spring physics vs calm fades). */
    val motionStyle: Flow<MotionStyle>

    /** Persisted library display options (sort, filter, error visibility). */
    val libraryQuery: Flow<LibraryQuery>

    /** True once the reader's first-launch overview has faded (chrome shown 2s). */
    val readerOverviewSeen: Flow<Boolean>

    /** App lock (biometric/device credential gate) enabled. */
    val appLockEnabled: Flow<Boolean>

    /** Check for a newer release on launch (default on; manual check ignores it). */
    val checkForUpdatesOnLaunch: Flow<Boolean>

    /** Version the update prompt was last shown for; prompts re-arm only for a newer one. */
    val lastPromptedUpdateVersion: Flow<String?>

    suspend fun setOnboardingCompleted(completed: Boolean)

    suspend fun setAppLockEnabled(enabled: Boolean)

    suspend fun setCheckForUpdatesOnLaunch(enabled: Boolean)

    suspend fun setLastPromptedUpdateVersion(version: String?)

    suspend fun addSourceTreeUri(uri: String)

    suspend fun removeSourceTreeUri(uri: String)

    suspend fun updateReaderPreferences(transform: (ReaderPreferences) -> ReaderPreferences)

    suspend fun updateThemePreferences(transform: (ThemePreferences) -> ThemePreferences)

    suspend fun updateMotionStyle(style: MotionStyle)

    suspend fun updateLibraryQuery(transform: (LibraryQuery) -> LibraryQuery)

    suspend fun setReaderOverviewSeen()
}
