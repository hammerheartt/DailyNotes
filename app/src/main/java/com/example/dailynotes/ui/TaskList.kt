package com.example.dailynotes.ui

import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.dailynotes.data.Block
import com.example.dailynotes.data.Item
import java.time.LocalDate

/** The tasks of an open list. Hold a task to drag it, the logic for that is in DragState.kt. */
@Composable
fun TaskList(
    block: Block,
    blockItems: List<Item>,
    today: LocalDate,
    onDoneChange: (Item, Boolean) -> Unit,
    onEdit: (Item) -> Unit,
    onDelete: (Item) -> Unit,
    onNewOrder: (List<Int>) -> Unit
) {
    val listState = rememberLazyListState()
    val drag = remember(listState) { DragState(listState) }
    val shownItems = drag.sort(blockItems)

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(8.dp),
        // While dragging, the finger moves the task and not the list.
        userScrollEnabled = drag.draggedId == null,
        modifier = Modifier.dragToReorder(drag, blockItems, onNewOrder)
    ) {
        items(shownItems, key = { it.id }) { item ->
            val isMoving = item.id == drag.draggedId || item.id == drag.droppedId

            Column(
                modifier = when {
                    // The moving task is drawn above the others.
                    isMoving -> Modifier.zIndex(1f)
                    // The others slide out of the way. Only while dragging, no fading.
                    drag.isActive -> Modifier.animateItem(
                        fadeInSpec = null,
                        placementSpec = tween(SLIDE_TIME),
                        fadeOutSpec = null
                    )
                    else -> Modifier
                }
            ) {
                if (item != shownItems.first()) {
                    RowLine(Modifier.padding(horizontal = 12.dp))
                }
                // The outer box stays in the list as an empty slot, the inner one follows the finger.
                Box(modifier = if (isMoving) Modifier.slotLook() else Modifier) {
                    Box(
                        modifier = if (isMoving) {
                            Modifier.heldLook(offset = { drag.offsetOf(item.id) })
                        } else {
                            Modifier
                        }
                    ) {
                        ItemRow(
                            item = item,
                            isDone = block.isDone(item, today),
                            // Lifting the finger after dragging must not tick the task.
                            onDoneChange = { isChecked ->
                                if (drag.draggedId == null) onDoneChange(item, isChecked)
                            },
                            onEdit = { onEdit(item) },
                            onDelete = { onDelete(item) }
                        )
                    }
                }
            }
        }
    }
}

private val DragShape = RoundedCornerShape(12.dp)

/** The place where the task will land: a dark hole in the list. */
@Composable
private fun Modifier.slotLook(): Modifier =
    background(MaterialTheme.colorScheme.background, DragShape)

/** The task under the finger: lighter, a bit bigger and with a shadow. */
@Composable
private fun Modifier.heldLook(offset: () -> Float): Modifier =
    graphicsLayer {
        translationY = offset()
        scaleX = 1.03f
        scaleY = 1.03f
        shadowElevation = 8.dp.toPx()
        shape = DragShape
    }.background(MaterialTheme.colorScheme.secondaryContainer, DragShape)
