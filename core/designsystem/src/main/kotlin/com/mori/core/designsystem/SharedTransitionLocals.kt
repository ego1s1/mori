package com.mori.core.designsystem

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale

/**
 * Shared-element transition scopes for the cover launch (library card to
 * detail hero). Provided once around the NavHost; destinations expose the
 * animated-visibility scope per destination. Null outside navigation (tests,
 * previews) where shared elements degrade to plain layouts.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

val LocalNavAnimatedVisibilityScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

/** Stable shared key for a comic's cover across library and detail. */
fun comicCoverSharedKey(comicId: String): String = "cover-$comicId"

/**
 * Shared-element modifier morphing a comic cover between shelf and detail.
 * Degrades to a plain modifier outside navigation (tests, previews).
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun sharedCoverModifier(comicId: String): Modifier {
    if (!LocalExpressiveMotionEnabled.current) return Modifier
    val sharedScope = LocalSharedTransitionScope.current
    val animatedScope = LocalNavAnimatedVisibilityScope.current
    if (sharedScope == null || animatedScope == null) return Modifier
    return with(sharedScope) {
        Modifier.sharedElement(
            rememberSharedContentState(comicCoverSharedKey(comicId)),
            animatedScope,
            boundsTransform = MoriMotion.coverMorphTransform(),
        )
    }
}

/**
 * Registers the full-screen reader root as the destination of a shared book/comic
 * container for [bookId], expanding into the reader and reversing on exit.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedBookContainer(bookId: String): Modifier {
    if (!LocalExpressiveMotionEnabled.current) return this
    val scope = LocalSharedTransitionScope.current ?: return this
    val animatedScope = LocalNavAnimatedVisibilityScope.current ?: return this
    return with(scope) {
        sharedBounds(
            rememberSharedContentState(key = comicCoverSharedKey(bookId)),
            animatedScope,
            enter = fadeIn(MoriMotion.screenEnterSpec()),
            exit = fadeOut(MoriMotion.screenExitSpec()),
            boundsTransform = MoriMotion.coverMorphTransform(),
            resizeMode = SharedTransitionScope.ResizeMode.ScaleToBounds(
                contentScale = ContentScale.Crop,
                alignment = Alignment.Center,
            ),
        )
    }
}
