package de.paulrennecke.klimaaachen

import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Velocity

/**
 * Dismisses a panel when the user swipes down anywhere inside it: either on non-scrolling
 * areas (header, filters) or when a nested scrollable is already at its top edge.
 */
@Composable
internal fun Modifier.swipeDownToDismiss(thresholdPx: Float = 140f, onDismiss: () -> Unit): Modifier {
    val latestDismiss by rememberUpdatedState(onDismiss)
    val connection = remember(thresholdPx) {
        object : NestedScrollConnection {
            private var overscroll = 0f

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < 0f) overscroll = 0f
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y > 0f) overscroll += available.y
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                val shouldDismiss = overscroll > thresholdPx
                overscroll = 0f
                if (shouldDismiss) latestDismiss()
                return Velocity.Zero
            }
        }
    }
    return this
        .nestedScroll(connection)
        .pointerInput(thresholdPx) {
            var dragSum = 0f
            detectVerticalDragGestures(
                onDragStart = { dragSum = 0f },
                onDragEnd = {
                    if (dragSum > thresholdPx) latestDismiss()
                    dragSum = 0f
                },
                onDragCancel = { dragSum = 0f },
                onVerticalDrag = { _, dragAmount -> dragSum += dragAmount }
            )
        }
}
