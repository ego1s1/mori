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
     * Pins the sheet to this fraction of the screen height and hands dragging
     * to the content instead of the sheet. Without it the sheet can be dragged
     * to full screen, which turns a settings list into a page-sized panel and
     * competes with the list for the same gesture.
     */
    pinnedHeightFraction: Float? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val pinned = pinnedHeightFraction != null
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        // A pinned sheet has no expanded state to move to, so partial expansion
        // is irrelevant; skipping it avoids a hidden intermediate stop.
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = skipPartiallyExpanded || pinned),
        // With sheet dragging off, every drag inside the sheet belongs to the
        // scroller underneath, so the whole surface is a scroll target.
        sheetGesturesEnabled = !pinned,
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
