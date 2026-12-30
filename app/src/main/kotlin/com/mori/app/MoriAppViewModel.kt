package com.mori.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mori.core.data.UpdateCheckResult
import com.mori.core.data.UpdateChecker
import com.mori.core.datastore.MoriPreferencesDataSource
import com.mori.core.model.MotionStyle
import com.mori.core.model.ThemePreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** A newer release found on launch; shown once per version. */
data class LaunchUpdatePrompt(
    val version: String,
    val htmlUrl: String,
    val apkUrl: String?,
    val currentVersion: String,
)

/**
 * Owns top-level app state: the onboarding gate and the persisted theme.
 */
@HiltViewModel
class MoriAppViewModel @Inject constructor(
    private val preferences: MoriPreferencesDataSource,
    private val updateChecker: UpdateChecker,
) : ViewModel() {

    private val _updatePrompt = MutableStateFlow<LaunchUpdatePrompt?>(null)
    val updatePrompt: StateFlow<LaunchUpdatePrompt?> = _updatePrompt.asStateFlow()

    init {
        // Check-on-launch: silent, once per process, only when the user has
        // not opted out and onboarding is already done. Failures are silent.
        viewModelScope.launch {
            if (!preferences.checkForUpdatesOnLaunch.first()) return@launch
            if (!preferences.onboardingCompleted.first()) return@launch
            when (val result = updateChecker.check(BuildConfig.VERSION_NAME)) {
                is UpdateCheckResult.Available -> {
                    val release = result.release
                    val alreadyPrompted =
                        preferences.lastPromptedUpdateVersion.first() == release.version
                    if (!alreadyPrompted) {
                        _updatePrompt.value = LaunchUpdatePrompt(
                            version = release.version,
                            htmlUrl = release.htmlUrl,
                            apkUrl = release.apkUrl,
                            currentVersion = BuildConfig.VERSION_NAME,
                        )
                    }
                }
                UpdateCheckResult.UpToDate, UpdateCheckResult.Failed -> Unit
            }
        }
    }

    /** Dismiss (Later or external tap): remember so it does not re-nag. */
    fun dismissUpdatePrompt() {
        val version = _updatePrompt.value?.version ?: return
        _updatePrompt.value = null
        viewModelScope.launch {
            preferences.setLastPromptedUpdateVersion(version)
        }
    }

    val onboardingCompleted: StateFlow<Boolean?> = preferences.onboardingCompleted
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null,
        )

    val themePreferences: StateFlow<ThemePreferences?> = preferences.themePreferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null,
        )

    val motionStyle: StateFlow<MotionStyle?> = preferences.motionStyle
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null,
        )

    val appLockEnabled: StateFlow<Boolean?> = preferences.appLockEnabled
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null,
        )

    fun setAppLockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setAppLockEnabled(enabled)
        }
    }
}
