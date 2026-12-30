package com.mori.feature.settings.impl

import android.net.Uri
import androidx.compose.runtime.Immutable
import com.mori.core.model.PageFit
import com.mori.core.model.ReaderNavMode
import com.mori.core.model.ReaderPreferences
import com.mori.core.model.ReadingDirection
import com.mori.core.model.TapInvertMode
import com.mori.core.model.UserCollection
import com.mori.core.model.FilterBlendMode
import com.mori.core.model.FilterColorTone
import com.mori.core.model.ColorSchemeChoice
import com.mori.core.model.MotionStyle
import com.mori.core.model.StorageUsage
import com.mori.core.model.ThemeMode
import com.mori.core.model.ThemePreferences

data class SourceFolder(
    val uri: String,
    val bookCount: Int,
)

/** A newer release found by the update check; shown as a dialog. */
data class UpdatePrompt(
    val version: String,
    val htmlUrl: String,
    val apkUrl: String?,
    val currentVersion: String,
)

sealed interface SettingsUiState {
    data object Loading : SettingsUiState

    @Immutable
    data class Ready(
        val theme: ThemePreferences,
        val reader: ReaderPreferences,
        val motion: MotionStyle,
        val storage: StorageUsage?,
        val appLock: Boolean = false,
        val groups: List<UserCollection> = emptyList(),
        val groupDialog: GroupDialog? = null,
        val sourceFolders: List<SourceFolder> = emptyList(),
        val removeFolderUri: String? = null,
        val checkForUpdatesOnLaunch: Boolean = true,
        val updateChecking: Boolean = false,
        val updateAvailable: UpdatePrompt? = null,
    ) : SettingsUiState
}

sealed interface SettingsAction {
    data class SetThemeMode(val mode: ThemeMode) : SettingsAction

    data class SetDynamicColor(val enabled: Boolean) : SettingsAction

    data class SetAmoled(val enabled: Boolean) : SettingsAction

    data class SetHapticsEnabled(val enabled: Boolean) : SettingsAction

    data class SetMotionStyle(val style: MotionStyle) : SettingsAction

    data class SetColorScheme(val scheme: ColorSchemeChoice) : SettingsAction

    data class SetDirection(val direction: ReadingDirection) : SettingsAction

    data class SetPageFit(val fit: PageFit) : SettingsAction

    data class SetReaderNavMode(val navMode: ReaderNavMode) : SettingsAction

    data class SetTapInvertMode(val invertMode: TapInvertMode) : SettingsAction

    data object ToggleVolumeKeys : SettingsAction

    data object ToggleVolumeKeysInverted : SettingsAction

    data object ToggleKeepScreenOn : SettingsAction

    /** Pause progress, history, and stats recording while on. */
    data object ToggleIncognito : SettingsAction

    data object ToggleAppLock : SettingsAction

    data object ToggleCropMargins : SettingsAction

    data object TogglePageCounter : SettingsAction

    data object ToggleSwipeToTurn : SettingsAction

    data object ToggleDisplayFilterEnabled : SettingsAction

    data class SetDisplayBrightness(val brightness: Float) : SettingsAction

    data class SetDisplayContrast(val contrast: Float) : SettingsAction

    data class SetDisplayNightTint(val nightTint: Float) : SettingsAction

    data class SetDisplayColorTone(val colorTone: FilterColorTone) : SettingsAction

    data class SetDisplayBlendMode(val blendMode: FilterBlendMode) : SettingsAction

    data object ToggleDisplayGrayscale : SettingsAction

    data object ToggleDisplayInvert : SettingsAction

    data object ResetDisplayFilter : SettingsAction

    data object ClearThumbnailCache : SettingsAction

    @Immutable
    data class AddSourceTree(val uri: Uri) : SettingsAction

    data class AskRemoveSource(val uri: String) : SettingsAction

    data object ConfirmRemoveSource : SettingsAction

    data object DismissRemoveSource : SettingsAction

    @Immutable
    data class RelinkSource(val oldUri: String, val newUri: Uri) : SettingsAction

    data object OpenCreateGroup : SettingsAction

    data object CloseGroupDialog : SettingsAction

    data class CreateGroup(val name: String) : SettingsAction

    data object CheckForUpdates : SettingsAction

    data class SetCheckForUpdatesOnLaunch(val enabled: Boolean) : SettingsAction

    data object DismissUpdatePrompt : SettingsAction

    data class OpenRenameGroup(val groupId: Long, val name: String) : SettingsAction

    data class RenameGroup(val groupId: Long, val name: String) : SettingsAction

    data class OpenDeleteGroup(val groupId: Long, val name: String) : SettingsAction

    data class ConfirmDeleteGroup(val groupId: Long) : SettingsAction
}

/** Group management dialog: create, rename (with current name), or delete-confirm. */
sealed interface GroupDialog {
    data object Create : GroupDialog

    data class Rename(val groupId: Long, val name: String) : GroupDialog

    data class Delete(val groupId: Long, val name: String) : GroupDialog
}

/** One-shot settings events (snackbar feedback, not state). */
sealed interface SettingsEvent {
    data object CacheCleared : SettingsEvent

    data object CacheClearFailed : SettingsEvent

    data object UpdateUpToDate : SettingsEvent

    data object UpdateCheckFailed : SettingsEvent
}
