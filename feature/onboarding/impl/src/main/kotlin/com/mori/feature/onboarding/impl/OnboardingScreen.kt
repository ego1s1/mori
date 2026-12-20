package com.mori.feature.onboarding.impl

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mori.core.designsystem.LocalAppFonts
import com.mori.core.designsystem.LocalExpressiveMotionEnabled
import com.mori.core.designsystem.MoriEmphasized
import com.mori.core.designsystem.MoriEnterKind
import com.mori.core.designsystem.MoriChoiceGroup
import com.mori.core.designsystem.MoriChoiceOption
import com.mori.core.designsystem.MoriIcons
import com.mori.core.designsystem.MoriProgressBar
import com.mori.core.designsystem.MoriMotion
import com.mori.core.designsystem.MoriSectionCard
import com.mori.core.designsystem.MoriSettingSwitch
import com.mori.core.designsystem.SchemePickerRow
import com.mori.core.designsystem.enter
import com.mori.core.designsystem.exit
import com.mori.core.designsystem.topSheet
import com.mori.core.designsystem.MoriPrimaryButton
import com.mori.core.designsystem.MoriTextButton
import com.mori.core.designsystem.MoriTonalButton
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.mori.core.model.ThemeMode
import com.mori.core.model.ThemePreferences
import com.mori.core.designsystem.MoriTheme
import com.mori.core.designsystem.ThemePreviews
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

@Composable
internal fun OnboardingRoute(
    onOnboardingComplete: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val folderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri == null) {
            viewModel.onAction(OnboardingAction.FolderPickerDismissed)
        } else {
            val granted = runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }.isSuccess
            if (granted) {
                viewModel.onAction(OnboardingAction.FolderSelected(uri))
            } else {
                viewModel.onAction(OnboardingAction.FolderPickerDismissed)
            }
        }
    }
    OnboardingScreen(
        uiState = uiState,
        onPickFolder = { folderLauncher.launch(null) },
        onAction = viewModel::onAction,
        onOnboardingComplete = onOnboardingComplete,
        modifier = modifier,
        finished = viewModel.finished,
    )
}

@Composable
// The step transition keys on the step alone while rendering live state,
// so progress ticks recompose in place without restarting the animation.
@Suppress("UnusedContentLambdaTargetStateParameter")
internal fun OnboardingScreen(
    uiState: OnboardingUiState,
    onPickFolder: () -> Unit,
    onAction: (OnboardingAction) -> Unit,
    onOnboardingComplete: () -> Unit,
    modifier: Modifier = Modifier,
    finished: Flow<Unit> = emptyFlow(),
) {
    // Navigation fires only after the completion flag commits (the ViewModel
    // emits finished post-write, so a relaunch can never replay onboarding).
    LaunchedEffect(finished) {
        finished.collect { onOnboardingComplete() }
    }
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        // Gated transitions hoisted out: transitionSpec is not a composable
        // context, so the expressive-aware specs resolve here.
        val stepEnter = MoriMotion.enter(MoriEnterKind.FADE_THROUGH)
        val stepExit = MoriMotion.exit(MoriEnterKind.FADE_THROUGH)
        // Step changes fade through so the wizard never hard-cuts.
        val stepKey = when (uiState) {
            OnboardingUiState.Welcome -> 0
            is OnboardingUiState.Folder -> 1
            is OnboardingUiState.Appearance -> 2
        }
        AnimatedContent(
            targetState = stepKey,
            transitionSpec = {
                stepEnter togetherWith stepExit
            },
            label = "onboardingStep",
        ) {
        // Renders the live state (not the step key) so theme ticks
        // recompose in place without restarting the transition.
        when (uiState) {
            OnboardingUiState.Welcome -> WelcomeContent(
                onGetStarted = { onAction(OnboardingAction.GetStarted) },
                onSkip = { onAction(OnboardingAction.Skip) },
            )
            is OnboardingUiState.Folder -> WizardStep(
                modifier = Modifier.testTag(OnboardingTestTags.FolderStep),
                stepIndex = 0,
                totalSteps = 2,
                title = stringResource(R.string.onboarding_folder_title),
                body = stringResource(R.string.onboarding_folder_body),
                onBack = { onAction(OnboardingAction.BackStep) },
                onSkip = { onAction(OnboardingAction.Skip) },
                primaryLabel = stringResource(R.string.onboarding_pick_folder),
                onPrimary = onPickFolder,
                primaryTestTag = OnboardingTestTags.PickFolder,
                // An in-composition way forward that never depends on the
                // system picker returning: linking stays optional.
                secondaryLabel = stringResource(R.string.onboarding_continue_without_linking),
                onSecondary = { onAction(OnboardingAction.Skip) },
                secondaryTestTag = OnboardingTestTags.StepContinue,
                actionCaption = "",
            ) {
                FolderOptions(
                    pickerHintVisible = uiState.pickerHintVisible,
                )
            }
            is OnboardingUiState.Appearance -> WizardStep(
                modifier = Modifier.testTag(OnboardingTestTags.AppearanceStep),
                stepIndex = 1,
                totalSteps = 2,
                title = stringResource(R.string.onboarding_appearance_title),
                body = stringResource(R.string.onboarding_appearance_body),
                onBack = { onAction(OnboardingAction.BackStep) },
                onSkip = { onAction(OnboardingAction.Skip) },
                primaryLabel = stringResource(R.string.onboarding_continue),
                onPrimary = { onAction(OnboardingAction.Finish) },
                primaryTestTag = OnboardingTestTags.StepContinue,
                actionCaption = stringResource(R.string.onboarding_appearance_caption),
            ) {
                AppearanceOptions(theme = uiState.theme, onAction = onAction)
            }
        }
        }
    }
}

/** Step changes ride the shared fade-through; theme ticks stay in place. */

@Composable
private fun WelcomeContent(
    onGetStarted: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Staggered entrance: hero, then actions cascade in. Delays only run
    // when expressive: calm users get everything immediately, never a pause
    // followed by a snap.
    var step by remember { mutableIntStateOf(0) }
    val staggerMotion = LocalExpressiveMotionEnabled.current
    LaunchedEffect(staggerMotion) {
        if (!staggerMotion) {
            step = WELCOME_STEPS
        } else {
            repeat(WELCOME_STEPS) {
                delay(110)
                step++
            }
        }
    }
    fun visibleAt(index: Int) = step > index
    Column(modifier = modifier.fillMaxSize()) {
        // Status-bar clearance: minimal informational brand header.
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 8.dp),
        ) {
            Text(
                text = stringResource(R.string.onboarding_brand),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 16.dp),
            )
        }
        Column(
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
        ) {
            AnimatedVisibility(
                visible = visibleAt(0),
                enter = MoriMotion.enter(MoriEnterKind.FAB),
                exit = MoriMotion.exit(MoriEnterKind.FAB),
            ) {
                // Playful tonal collage (banner-style): accent tiles peek from
                // behind the morphing hero.
                Box(contentAlignment = Alignment.Center) {
                    Surface(
                        shape = MaterialTheme.shapes.extraLarge,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .size(88.dp)
                            .offset((-58).dp, 44.dp)
                            .graphicsLayer { rotationZ = -14f },
                    ) {}
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .size(56.dp)
                            .offset(66.dp, (-52).dp),
                    ) {}
                    MorphingHero(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        icon = MoriIcons.MenuBook,
                    )
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
            AnimatedVisibility(
                visible = visibleAt(1),
                enter = MoriMotion.enter(MoriEnterKind.RISE),
                exit = MoriMotion.exit(MoriEnterKind.RISE),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.onboarding_eyebrow),
                        style = MoriEmphasized.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    // Breathing room before the display headline: tight tracking
                    // above huge type otherwise reads as a collision.
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = buildAnnotatedString {
                            append(stringResource(R.string.onboarding_hero_prefix))
                            withStyle(
                                SpanStyle(
                                    color = MaterialTheme.colorScheme.onSurface,
                                ),
                            ) {
                                append(stringResource(R.string.onboarding_hero_accent))
                            }
                            append(stringResource(R.string.onboarding_hero_suffix))
                        },
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = LocalAppFonts.current.displaySoft,
                            fontWeight = FontWeight.Black,
                        ),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        // Bottom-anchored thumb-reachable action bar.
        Surface(
            shape = MaterialTheme.shapes.topSheet,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
        ) {
            AnimatedVisibility(
                visible = visibleAt(2),
                enter = MoriMotion.enter(MoriEnterKind.RISE),
                exit = MoriMotion.exit(MoriEnterKind.RISE),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 16.dp)
                        .windowInsetsPadding(WindowInsets.navigationBars),
                ) {
                    MoriPrimaryButton(
                        onClick = onGetStarted,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(OnboardingTestTags.GetStarted),
                    ) {
                        Text(stringResource(R.string.onboarding_get_started))
                    }
                    MoriTextButton(
                        onClick = onSkip,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.onboarding_skip))
                    }
                    Text(
                        text = stringResource(R.string.onboarding_get_started_caption),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

private const val WELCOME_STEPS = 3

/** Folder step: the single question. The surrounding card explains nothing is
 * copied; a dismiss/deny surfaces an inline hint instead of stalling the step. */
@Composable
private fun FolderOptions(
    pickerHintVisible: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        AnimatedVisibility(
            visible = pickerHintVisible,
            enter = MoriMotion.enter(MoriEnterKind.FADE),
            exit = MoriMotion.exit(MoriEnterKind.FADE),
        ) {
            Text(
                text = stringResource(R.string.onboarding_folder_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(OnboardingTestTags.PickerHint),
            )
        }
        Text(
            text = stringResource(R.string.onboarding_folder_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * Wizard step shell: minimal informational STEP x OF n header + segmented
 * progress, display title + body, grouped option card, and a bottom-anchored
 * thumb-reachable action bar with primary/secondary CTAs and Back/Skip.
 */
@Composable
private fun WizardStep(
    stepIndex: Int,
    totalSteps: Int,
    title: String,
    body: String,
    onBack: () -> Unit,
    onSkip: () -> Unit,
    primaryLabel: String,
    onPrimary: () -> Unit,
    primaryTestTag: String,
    actionCaption: String,
    modifier: Modifier = Modifier,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null,
    secondaryTestTag: String? = null,
    content: @Composable () -> Unit,
) {
    Column(modifier = modifier.fillMaxSize()) {
        // Minimal informational header; actions live in the bottom thumb zone.
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 24.dp, vertical = 14.dp),
        ) {
            Text(
                text = stringResource(R.string.onboarding_step, stepIndex + 1, totalSteps),
                style = MoriEmphasized.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(20.dp)
                .padding(horizontal = 24.dp, vertical = 8.dp),
        ) {
            repeat(totalSteps) { index ->
                key(index) {
                    // M3 expressive segments keep their stop-indicator dots;
                    // equal weights, one height, one gap, centered row keeps
                    // every dot and cap on the same baseline. Done and current
                    // steps read full — a partial fill parks mid-segment and
                    // looks stalled; the sweep between steps is the motion.
                    val target = if (index <= stepIndex) 1f else 0f
                    // Progress fills on a quiet tween, never a spring: springs
                    // overshoot, and a bar bouncing past 1.0 reads as broken.
                    val fill by animateFloatAsState(
                        targetValue = target,
                        animationSpec = MoriMotion.calmFade(),
                        label = "stepSegment",
                    )
                    MoriProgressBar(
                        progress = { fill },
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp),
                    )
                }
            }
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
        ) {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = title,
                style = MoriEmphasized.headlineMedium.copy(
                    fontFamily = LocalAppFonts.current.displaySoft,
                    fontWeight = FontWeight.Black,
                ),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(16.dp))
            MoriSectionCard {
                content()
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
        // Bottom-anchored thumb-reachable action bar.
        Surface(
            shape = MaterialTheme.shapes.topSheet,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .padding(horizontal = 24.dp, vertical = 16.dp)
                    .windowInsetsPadding(WindowInsets.navigationBars),
            ) {
                MoriPrimaryButton(
                    onClick = onPrimary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(primaryTestTag),
                ) {
                    Text(primaryLabel)
                }
                if (secondaryLabel != null && onSecondary != null) {
                    val secondaryModifier = if (secondaryTestTag != null) {
                        Modifier
                            .fillMaxWidth()
                            .testTag(secondaryTestTag)
                    } else {
                        Modifier.fillMaxWidth()
                    }
                    MoriTonalButton(
                        onClick = onSecondary,
                        modifier = secondaryModifier,
                    ) {
                        Text(secondaryLabel)
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    MoriTextButton(onClick = onBack) {
                        Icon(
                            imageVector = MoriIcons.Back,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.onboarding_back))
                    }
                    MoriTextButton(onClick = onSkip) {
                        Text(stringResource(R.string.onboarding_skip))
                    }
                }
                if (actionCaption.isNotBlank()) {
                    Text(
                        text = actionCaption,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun AppearanceOptions(
    theme: ThemePreferences,
    onAction: (OnboardingAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(
            text = stringResource(R.string.onboarding_theme),
            style = MaterialTheme.typography.titleMedium,
        )
        MoriChoiceGroup(
            options = listOf(
                MoriChoiceOption(
                    label = stringResource(R.string.onboarding_theme_system),
                    icon = MoriIcons.Contrast,
                ),
                MoriChoiceOption(
                    label = stringResource(R.string.onboarding_theme_light),
                    icon = MoriIcons.LightMode,
                ),
                MoriChoiceOption(
                    label = stringResource(R.string.onboarding_theme_dark),
                    icon = MoriIcons.DarkMode,
                ),
            ),
            selectedIndex = when (theme.mode) {
                ThemeMode.SYSTEM -> 0
                ThemeMode.LIGHT -> 1
                ThemeMode.DARK -> 2
            },
            onSelect = {
                onAction(
                    OnboardingAction.SetThemeMode(
                        when (it) {
                            1 -> ThemeMode.LIGHT
                            2 -> ThemeMode.DARK
                            else -> ThemeMode.SYSTEM
                        },
                    ),
                )
            },
        )
        Text(
            text = stringResource(R.string.onboarding_colors),
            style = MaterialTheme.typography.titleMedium,
        )
        SchemePickerRow(
            theme = theme,
            onDynamic = { onAction(OnboardingAction.SetDynamicColor(true)) },
            onScheme = { onAction(OnboardingAction.SetColorScheme(it)) },
        )
        MoriSettingSwitch(
            title = stringResource(R.string.onboarding_amoled_title),
            subtitle = stringResource(R.string.onboarding_amoled_subtitle),
            checked = theme.amoled,
            onCheckedChange = { onAction(OnboardingAction.SetAmoled(it)) },
        )
    }
}

@Composable
private fun MorphingHero(
    containerColor: Color,
    contentColor: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    var morphed by remember { mutableStateOf(false) }
    val expressiveMotion = LocalExpressiveMotionEnabled.current
    LaunchedEffect(expressiveMotion) {
        // Calm users skip the staged beat: the hero simply appears.
        if (!expressiveMotion) {
            morphed = true
        } else {
            delay(HERO_MORPH_DELAY_MS)
            morphed = true
        }
    }
    // Shape morph endpoints: extraLarge resting state to full-round hero.
    // Absolute Dp (not tokens) because the animation interpolates radius.
    val corner by animateDpAsState(
        targetValue = if (morphed) 64.dp else 28.dp,
        animationSpec = if (expressiveMotion) {
            MoriMotion.heroSpring()
        } else {
            MoriMotion.calmFade()
        },
        label = "heroMorph",
    )
    Surface(
        shape = RoundedCornerShape(corner),
        color = containerColor,
        modifier = modifier.size(128.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(64.dp),
            )
        }
    }
}

private const val HERO_MORPH_DELAY_MS = 350L

@ThemePreviews
@Composable
private fun OnboardingWelcomePreview() {
    MoriTheme {
            OnboardingScreen(
                uiState = OnboardingUiState.Welcome,
                onPickFolder = {},
                onAction = {},
                onOnboardingComplete = {},
            )
    }
}
