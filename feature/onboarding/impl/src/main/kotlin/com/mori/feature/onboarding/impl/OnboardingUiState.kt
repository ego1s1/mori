package com.mori.feature.onboarding.impl

import android.net.Uri
import androidx.compose.runtime.Immutable
import com.mori.core.model.ColorSchemeChoice
import com.mori.core.model.ThemeMode
import com.mori.core.model.ThemePreferences

/**
 * Link-only wizard: Welcome → Folder → Appearance. The wizard asks exactly
 * one question (where the comics live) and copies nothing; picking a folder
 * persists its tree URI and advances, and the library indexes it lazily on
 * arrival with a smooth handoff and no intermediate screens.
 */
@Immutable
sealed interface OnboardingUiState {
    @Immutable
    data object Welcome : OnboardingUiState

    /**
     * Folder step: [pickerHintVisible] turns on after a dismissed picker or
     * denied grant, so the step explains itself instead of sitting silent.
     */
    @Immutable
    data class Folder(
        val pickerHintVisible: Boolean = false,
    ) : OnboardingUiState

    @Immutable
    data class Appearance(
        val theme: ThemePreferences,
    ) : OnboardingUiState
}

@Immutable
sealed interface OnboardingAction {
    /** Welcome CTA. */
    data object GetStarted : OnboardingAction

    /** Leave the wizard (empty library is a valid start). */
    data object Skip : OnboardingAction

    /** Back one step. */
    data object BackStep : OnboardingAction

    /** The user picked the folder to read from. */
    @Immutable
    data class FolderSelected(val uri: Uri) : OnboardingAction

    /** The folder picker was dismissed or its grant denied: explain, don't stall. */
    data object FolderPickerDismissed : OnboardingAction

    data class SetThemeMode(val mode: ThemeMode) : OnboardingAction

    data class SetDynamicColor(val enabled: Boolean) : OnboardingAction

    data class SetColorScheme(val scheme: ColorSchemeChoice) : OnboardingAction

    data class SetAmoled(val enabled: Boolean) : OnboardingAction

    /** Mark onboarding complete and continue to the library. */
    data object Finish : OnboardingAction
}
