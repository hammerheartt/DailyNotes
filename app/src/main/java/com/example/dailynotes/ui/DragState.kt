package com.example.dailynotes.ui

import androidx.compose.animation.core.animate
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.example.dailynotes.data.Item

/** The list scrolls at most this far per second while a row is held at its edge. */
private val MAX_SCROLL_SPEED = 570.dp

/**
 * Changes the order of a list by dragging. It knows nothing about how the rows look.
 * The LazyColumn must use the item id as key.
 */
class DragState(val listState: LazyListState) {
    /** The row under the finger, or null. */
    var draggedId by mutableStateOf<Int?>(null)
        private set

    /** The row that slides into its place after the finger is lifted, or null. */
    var droppedId by mutableStateOf<Int?>(null)
        private set

    /** How far the dropped row still is from its place. */
    private var dropOffset by mutableFloatStateOf(0f)

    val isActive: Boolean get() = draggedId != null || droppedId != null

    /** The ids in their new order, until the database has it too. Then null. */
    private var newOrder by mutableStateOf<List<Int>?>(null)

    /** Where the finger wants the top of the dragged row. */
    private var wantedTop by mutableFloatStateOf(0f)

    fun sort(items: List<Item>): List<Item> {
        val order = newOrder ?: return items
        val places = order.withIndex().associate { (place, id) -> id to place }
        // A task that was added meanwhile has no place yet, so it comes last.
        return items.sortedBy { places[it.id] ?: Int.MAX_VALUE }
    }

    /** How far to draw a row from its normal place. */
    fun offsetOf(id: Int): Float = when (id) {
        draggedId -> findRow(id)?.let { topOf(it) - it.offset } ?: 0f
        droppedId -> dropOffset
        else -> 0f
    }

    /** y is measured from the top of the list. Returns false if there is no row. */
    fun start(y: Float, items: List<Item>): Boolean {
        val layout = listState.layoutInfo
        val rowY = y.toInt() + layout.viewportStartOffset
        val row = layout.visibleItemsInfo.find { rowY in it.offset until it.offset + it.size }
            ?: return false
        newOrder = sort(items).map { it.id }
        wantedTop = row.offset.toFloat()
        draggedId = row.key as Int
        droppedId = null
        return true
    }

    fun move(distance: Float) {
        wantedTop += distance
    }

    /**
     * Runs once per frame while dragging: scrolls at the edges and swaps rows.
     * seconds is the time since the last frame, so the speed is the same on every screen.
     */
    fun update(seconds: Float, maxSpeed: Float) {
        val id = draggedId ?: return
        val edgeRow = findRow(id) ?: return

        // Not 0 only if the finger is above or below the rows. Further outside is faster.
        val outside = wantedTop - topOf(edgeRow)
        if (outside != 0f) {
            listState.dispatchRawDelta((outside * 60).coerceIn(-maxSpeed, maxSpeed) * seconds)
        }

        val row = findRow(id) ?: return
        val order = newOrder ?: return
        val index = order.indexOf(id)
        val above = findRow(order.getOrNull(index - 1))
        val below = findRow(order.getOrNull(index + 1))
        val top = topOf(row)

        // Swap when the dragged row covers the middle of the next one, but only if its new place
        // is on the screen. LazyColumn removes rows that are not, and the dragging would get stuck.
        // This matters for tall rows: their middle can be visible while the new place is not.
        val newIndex = when {
            above != null && top < above.offset + above.size / 2 &&
                above.offset + row.size > 0 -> index - 1

            below != null && top + row.size > below.offset + below.size / 2 &&
                row.offset + below.size < listState.layoutInfo.viewportEndOffset -> index + 1

            else -> return
        }
        newOrder = order.toMutableList().apply { add(newIndex, removeAt(index)) }
        // Otherwise the list follows its first row when that one is swapped, and jumps.
        listState.requestScrollToItem(
            listState.firstVisibleItemIndex,
            listState.firstVisibleItemScrollOffset
        )
    }

    /** Returns the new order, or null if nothing has changed. */
    fun end(items: List<Item>): List<Int>? {
        draggedId?.let { dropOffset = offsetOf(it) }
        droppedId = draggedId
        draggedId = null
        if (newOrder == items.map { it.id }) newOrder = null
        return newOrder
    }

    suspend fun slideIntoPlace() {
        animate(dropOffset, 0f, animationSpec = fastAnimation()) { offset, _ -> dropOffset = offset }
        droppedId = null
    }

    /** Call it when the database has new data. */
    fun onNewData() {
        if (draggedId == null) newOrder = null
    }

    private fun findRow(id: Int?): LazyListItemInfo? =
        listState.layoutInfo.visibleItemsInfo.find { it.key == id }

    /** wantedTop, but the row stays between the first and the last row, and on the screen. */
    private fun topOf(row: LazyListItemInfo): Float {
        val layout = listState.layoutInfo
        val firstRow = layout.visibleItemsInfo.first()
        val lastRow = layout.visibleItemsInfo.last()
        // The viewport is the free space for the list. A short list ends before it does.
        val start = maxOf(firstRow.offset, layout.viewportStartOffset)
        val end = minOf(lastRow.offset + lastRow.size, layout.viewportEndOffset)
        return wantedTop
            .coerceAtMost((end - row.size).toFloat())
            .coerceAtLeast(start.toFloat())
    }
}

/** Put it on the LazyColumn: hold a row, then drag it. onNewOrder gets the ids when the finger is lifted. */
@Composable
fun Modifier.dragToReorder(
    state: DragState,
    items: List<Item>,
    onNewOrder: (List<Int>) -> Unit
): Modifier {
    val haptics = LocalHapticFeedback.current
    // pointerInput keeps running, so without this it would only know the first items.
    val currentItems by rememberUpdatedState(items)
    val currentOnNewOrder by rememberUpdatedState(onNewOrder)

    LaunchedEffect(items) {
        state.onNewData()
    }

    val maxSpeed = with(LocalDensity.current) { MAX_SCROLL_SPEED.toPx() }
    LaunchedEffect(state.draggedId) {
        var lastFrame = withFrameNanos { it }
        while (state.draggedId != null) {
            // The update must be inside withFrameNanos: there it runs before Compose redraws the rows.
            // After it, the scroll position would change one frame before the order, and the list jumps.
            withFrameNanos { frame ->
                state.update(seconds = (frame - lastFrame) / 1_000_000_000f, maxSpeed)
                lastFrame = frame
            }
        }
    }

    LaunchedEffect(state.droppedId) {
        if (state.droppedId != null) state.slideIntoPlace()
    }

    return pointerInput(state) {
        fun drop() {
            state.end(currentItems)?.let { currentOnNewOrder(it) }
        }
        detectDragGesturesAfterLongPress(
            onDragStart = { position ->
                if (state.start(position.y, currentItems)) {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                }
            },
            onDrag = { change, distance ->
                change.consume()
                state.move(distance.y)
            },
            onDragEnd = ::drop,
            onDragCancel = ::drop
        )
    }
}
