package com.kingzcheung.xime.ui.menubar

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback

/** The same whole-card reorder gesture is used in settings and on the keyboard. */
@Composable
internal fun Modifier.reorderOnLongPress(
    onStart: (Offset) -> Unit,
    onDrag: (Float) -> Unit,
    onEnd: () -> Unit,
    onCancel: () -> Unit,
): Modifier {
    val start by rememberUpdatedState(onStart)
    val drag by rememberUpdatedState(onDrag)
    val end by rememberUpdatedState(onEnd)
    val cancel by rememberUpdatedState(onCancel)
    val haptic = LocalHapticFeedback.current
    return pointerInput(Unit) {
        detectDragGesturesAfterLongPress(
            onDragStart = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); start(it) },
            onDrag = { change, amount -> change.consume(); drag(amount.y) },
            onDragEnd = { end() },
            onDragCancel = { cancel() },
        )
    }
}

/** Grabbing an explicit drag handle icon starts vertical reordering immediately without waiting for long press. */
@Composable
internal fun Modifier.reorderOnDragHandle(
    state: DragOrderState,
    id: String,
    enabled: Boolean = true,
): Modifier {
    if (!enabled) return this
    val latestState by rememberUpdatedState(state)
    val haptic = LocalHapticFeedback.current
    return pointerInput(id) {
        detectVerticalDragGestures(
            onDragStart = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                latestState.start(id)
            },
            onVerticalDrag = { change, dragAmount ->
                change.consume()
                latestState.drag(dragAmount)
            },
            onDragEnd = {
                if (latestState.dragging == id) latestState.finish()
            },
            onDragCancel = {
                if (latestState.dragging == id) latestState.cancel()
            },
        )
    }
}
