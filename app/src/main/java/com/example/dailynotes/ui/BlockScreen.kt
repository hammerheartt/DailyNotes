package com.example.dailynotes.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.dailynotes.R
import com.example.dailynotes.data.Block
import com.example.dailynotes.data.BlockTab
import com.example.dailynotes.data.Item
import com.example.dailynotes.data.MAX_BLOCK_TITLE_LENGTH
import com.example.dailynotes.data.MAX_ITEM_TEXT_LENGTH
import com.example.dailynotes.data.NOTHING_TODAY
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate

@Composable
fun BlockScreen(
    block: Block,
    blockItems: List<Item>,
    today: LocalDate,
    onBack: () -> Unit,
    onAddItem: (String) -> Unit,
    onDoneChange: (Item, Boolean) -> Unit,
    onUntickAll: () -> Unit,
    onRenameItem: (Item, String) -> Unit,
    onDeleteItem: (Item) -> Unit,
    onRestoreItem: (Item) -> Unit,
    onNewOrder: (itemIds: List<Int>) -> Unit,
    onSaveNote: (String) -> Unit,
    isTitleTaken: (String) -> Boolean,
    onEditBlock: (title: String, days: Set<DayOfWeek>) -> Unit,
    onActiveChange: (Boolean) -> Unit,
    onDeleteBlock: () -> Unit,
    messageBar: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    val kind = if (block.isNote) "note" else "list"
    var askDelete by remember { mutableStateOf(false) }
    var askUntick by remember { mutableStateOf(false) }
    var editBlock by remember { mutableStateOf(false) }
    var editedItem by remember { mutableStateOf<Item?>(null) }

    // This scope ends when the list is closed. The message then disappears too,
    // so Undo can't bring back a task of a deleted list.
    val scope = rememberCoroutineScope()

    fun deleteWithUndo(item: Item) {
        onDeleteItem(item)
        scope.launch {
            // Don't wait for the message of the task that was deleted before.
            messageBar.currentSnackbarData?.dismiss()
            val result = messageBar.showSnackbar(
                message = "Task deleted",
                actionLabel = "Undo",
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) onRestoreItem(item)
        }
    }

    BackHandler { onBack() }

    Column(modifier = modifier) {
        ScreenHeader(
            title = block.title,
            onBack = onBack,
            modifier = Modifier.closeKeyboardOnTouch()
        ) {
            IconAction(R.drawable.ic_edit, "Edit $kind") { editBlock = true }
            if (block.tab == BlockTab.DAILY) {
                if (block.isActive) {
                    IconAction(R.drawable.ic_pause, "Pause") { onActiveChange(false) }
                } else {
                    IconAction(R.drawable.ic_play, "Resume") { onActiveChange(true) }
                }
            }
            // Daily lists untick themselves every day.
            if (block.tab == BlockTab.GENERAL && blockItems.any { it.lastDone != null }) {
                IconAction(R.drawable.ic_restart, "Untick all") { askUntick = true }
            }
            IconAction(R.drawable.ic_delete, "Delete $kind") { askDelete = true }
        }

        if (block.note != null) {
            // imePadding: the panel ends above the keyboard, so you see what you type.
            Panel(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .imePadding()
                    .padding(start = 12.dp, top = 12.dp, end = 12.dp)
            ) {
                NoteEditor(note = block.note, onSave = onSaveNote)
            }
        } else {
            if (block.isFreeDay(today)) {
                Text(
                    text = NOTHING_TODAY,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 16.dp, top = 4.dp)
                )
            }

            Panel(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(start = 12.dp, top = 12.dp, end = 12.dp)
            ) {
                // Not part of the scrolling list, so it always stays at the top.
                AddRow(
                    hint = "New task",
                    maxLength = MAX_ITEM_TEXT_LENGTH,
                    onAdd = onAddItem,
                    modifier = Modifier.padding(start = 8.dp, top = 8.dp, end = 8.dp)
                )
                if (blockItems.isNotEmpty()) {
                    RowLine(Modifier.padding(horizontal = 20.dp))
                }
                // All the space under the row, also where there are no tasks.
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .closeKeyboardOnTouch()
                ) {
                    TaskList(
                        block = block,
                        blockItems = blockItems,
                        today = today,
                        onDoneChange = onDoneChange,
                        onEdit = { item -> editedItem = item },
                        onDelete = { item -> deleteWithUndo(item) },
                        onNewOrder = onNewOrder
                    )
                }
            }
        }
    }

    if (editBlock && block.tab == BlockTab.DAILY) {
        EditListDialog(
            block = block,
            isTaken = isTitleTaken,
            onSave = onEditBlock,
            onClose = { editBlock = false }
        )
    } else if (editBlock) {
        // Only Daily lists have weekdays, so here there is only the name.
        NameDialog(
            title = "Rename $kind",
            currentName = block.title,
            maxLength = MAX_BLOCK_TITLE_LENGTH,
            onSave = { title -> onEditBlock(title, block.days) },
            onClose = { editBlock = false },
            isTaken = isTitleTaken
        )
    }

    editedItem?.let { item ->
        NameDialog(
            title = "Edit task",
            currentName = item.text,
            maxLength = MAX_ITEM_TEXT_LENGTH,
            onSave = { newText -> onRenameItem(item, newText) },
            onClose = { editedItem = null }
        )
    }

    if (askUntick) {
        ConfirmDialog(
            title = "Are you sure?",
            text = "This unticks all tasks in \"${block.title}\".",
            action = "Untick",
            onConfirm = onUntickAll,
            onClose = { askUntick = false }
        )
    }

    if (askDelete) {
        ConfirmDialog(
            title = "Are you sure?",
            text = "This deletes \"${block.title}\"" + if (block.isNote) "." else " and all its tasks.",
            action = "Delete",
            onConfirm = onDeleteBlock,
            onClose = { askDelete = false }
        )
    }
}
