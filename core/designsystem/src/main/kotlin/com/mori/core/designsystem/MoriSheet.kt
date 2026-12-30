package com.mori.core.designsystem

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.height
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo

/**
 * App bottom sheet: single seam for sheet presentation (dismiss, docking).
 * Callers keep their own test tags on [modifier]; [skipPartiallyExpanded]
 * docks tall content (licenses) instead of stopping at half height. The
 * experimental sheet APIs stay behind this opt-in — callers need none.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoriSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    skipPartiallyExpanded: Boolean = false,
    /**
     * Pins the sheet to this fraction of the screen height while keeping
     * swipe-to-dismiss active. Skipping partial expansion ensures only Hidden
     * and the pinned height exist, so upward drags scroll the content and
     * downward drags at scroll position 0 dismiss the sheet via nested scroll.
     */
    pinnedHeightFraction: Float? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val pinned = pinnedHeightFraction != null
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        // A pinned sheet has no taller expanded state to move to; skipping
        // partial expansion leaves only Hidden and the pinned height.
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = skipPartiallyExpanded || pinned),
        // Keep sheet gestures enabled so Material 3's nested scroll lets the
        // inner list scroll first and dismisses on downward drag at the top.
        sheetGesturesEnabled = true,
        modifier = modifier,
        shape = MaterialTheme.shapes.topSheet,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        if (pinnedHeightFraction != null) {
            val containerHeightPx = LocalWindowInfo.current.containerSize.height
            val screenHeight = with(LocalDensity.current) { containerHeightPx.toDp() }
            Column(Modifier.height(screenHeight * pinnedHeightFraction)) { content() }
        } else {
            content()
        }
    }
}
