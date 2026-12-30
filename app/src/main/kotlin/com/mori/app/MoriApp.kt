package com.mori.app

import android.app.Activity
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.core.view.WindowCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import com.mori.core.designsystem.wizardEnter
import com.mori.core.designsystem.wizardExit
import com.mori.core.designsystem.LocalExpressiveMotionEnabled
import com.mori.core.designsystem.screenEnter
import com.mori.core.designsystem.screenExit
import com.mori.core.designsystem.screenPopEnter
import com.mori.core.designsystem.screenPopExit
import com.mori.core.designsystem.LocalSharedTransitionScope
import com.mori.core.designsystem.MoriLoading
import com.mori.core.designsystem.MoriTheme
import com.mori.core.designsystem.rememberSystemReduceMotion
import com.mori.core.designsystem.resolveExpressiveMotionEnabled
import com.mori.core.model.ColorSchemeChoice
import com.mori.core.model.MotionStyle
import com.mori.core.model.ThemeMode
import com.mori.feature.detail.api.navigateToDetail
import com.mori.feature.detail.impl.detailScreen
import com.mori.feature.onboarding.api.OnboardingRoute
import com.mori.feature.onboarding.impl.onboardingScreen
import com.mori.feature.reader.api.navigateToReader
import com.mori.feature.reader.impl.readerScreen

/**
 * App entry point: theme + top-level navigation.
 *
 * Library taps open the reader directly at the saved page; long-press opens details.
 * Theme follows persisted preferences (system/light/dark + dynamic color + AMOLED).
 */
@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalComposeUiApi::class)
@Composable
fun MoriApp(
    modifier: Modifier = Modifier,
    viewModel: MoriAppViewModel = hiltViewModel(),
) {
    val theme = viewModel.themePreferences.collectAsStateWithLifecycle().value
    val motionStyle by viewModel.motionStyle.collectAsStateWithLifecycle()
    val darkTheme = when (theme?.mode ?: ThemeMode.SYSTEM) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val expressiveMotion = resolveExpressiveMotionEnabled(
        style = motionStyle ?: MotionStyle.EXPRESSIVE,
        systemReduceMotion = rememberSystemReduceMotion(),
    )
    MoriTheme(
        darkTheme = darkTheme,
        dynamicColor = theme?.dynamicColor ?: true,
        colorScheme = theme?.colorScheme ?: ColorSchemeChoice.MORI,
        amoled = theme?.amoled ?: false,
        hapticsEnabled = theme?.hapticsEnabled ?: true,
        expressiveMotion = expressiveMotion,
    ) {
        // System-bar glyphs follow the Compose theme, not the system night
        // mode: forcing dark while the system is light left dark glyphs on a
        // near-black backdrop (invisible status icons).
        SystemBarGlyphs(darkTheme = darkTheme)
        Surface(
            modifier = modifier
                .fillMaxSize()
                .semantics { testTagsAsResourceId = true },
        ) {
            val completed by viewModel.onboardingCompleted.collectAsStateWithLifecycle()
            val activity = LocalContext.current as? Activity
            LaunchedEffect(completed) {
                if (completed != null) {
                    activity?.reportFullyDrawn()
                }
            }

            if (completed == null) {
                MoriLoading()
                return@Surface
            }

            // App lock gates everything (including onboarding): unauthenticated
            // eyes never reach content. Unlock is process-scoped.
            val appLockEnabled by viewModel.appLockEnabled.collectAsStateWithLifecycle()
            AppLockGate(
                appLockEnabled = appLockEnabled == true,
                onDisableLock = { viewModel.setAppLockEnabled(false) },
            ) {
            val navController = rememberNavController()

            // Single entry path: onboarding completion navigates explicitly via
            // onOnboardingComplete. No auto-redirect effect here — a second
            // navigation source stacked duplicate Main destinations and
            // raced the enter transition.

            // Screen transitions ride the shared emphasized curves so every
            // destination enters/exits with the same motion personality.
            // Covers additionally morph between shelf and detail (shared
            // element) inside this layout.
            SharedTransitionLayout {
                CompositionLocalProvider(
                    LocalSharedTransitionScope provides this,
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = if (completed == true) MainRoute else OnboardingRoute,
                        enterTransition = {
                            // Wizard completion arrives with a fade; every
                            // other push slides laterally.
                            if (initialState.destination.isOnboarding()) {
                                wizardEnter(expressiveMotion)
                            } else {
                                screenEnter(expressiveMotion)
                            }
                        },
                        exitTransition = {
                            if (targetState.destination.isMain()) {
                                wizardExit(expressiveMotion)
                            } else {
                                screenExit(expressiveMotion)
                            }
                        },
                        popEnterTransition = { screenPopEnter(expressiveMotion) },
                        popExitTransition = { screenPopExit(expressiveMotion) },
                    ) {
                        onboardingScreen(
                            onOnboardingComplete = { navController.navigateToMain() },
                        )
                        mainScreen(
                            onReadClick = { comicId, pageIndex ->
                                navController.navigateToReader(comicId, pageIndex)
                            },
                            onComicLongClick = { navController.navigateToDetail(it) },
                            onLicensesClick = { navController.navigateToLicenses() },
                        )
                        detailScreen(
                            onBackClick = { navController.popBackStack() },
                            onReadClick = { comicId, pageIndex ->
                                navController.navigateToReader(comicId, pageIndex)
                            },
                        )
                        readerScreen(
                            onBackClick = { navController.popBackStack() },
                            expressive = expressiveMotion,
                        )
                        licensesScreen(
                            onBackClick = { navController.popBackStack() },
                        )
                    }
                }
            }
            // Launch update prompt lives inside the gate: while locked the
            // gate swaps this content for the lock screen, so the dialog can
            // never compose over the biometric prompt.
            UpdatePromptHost(viewModel = viewModel)
            } // AppLockGate
        }
    }
}

/**
 * Type-safe route matching without the hasRoute API: destinations carry the
 * simple class name as their route suffix.
 */
private fun androidx.navigation.NavDestination.isOnboarding(): Boolean =
    route?.substringAfterLast('.') == "OnboardingRoute"

private fun androidx.navigation.NavDestination.isMain(): Boolean =
    route?.substringAfterLast('.') == "MainRoute"

/**
 * System-bar glyphs follow the Compose theme: light glyphs on dark theme and
 * vice versa, regardless of the system night mode (which can disagree when
 * the user forces a theme).
 */
@Composable
private fun SystemBarGlyphs(darkTheme: Boolean) {
    val context = LocalContext.current
    SideEffect {
        val window = (context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !darkTheme
            isAppearanceLightNavigationBars = !darkTheme
        }
    }
}
