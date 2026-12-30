package com.example.dailynotes

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.time.LocalDate

@Composable
fun BlockScreen(
    block: Block,
    blockItems: List<Item>,
    today: LocalDate,
    onBack: () -> Unit,
    onAddItem: (String) -> Unit,
    onDoneChange: (Item, Boolean) -> Unit,
    onRenameItem: (Item, String) -> Unit,
    onDeleteItem: (Item) -> Unit,
    onSaveNote: suspend (String) -> Unit,
    isTitleTaken: (String) -> Boolean,
    onRenameBlock: (String) -> Unit,
    onActiveChange: (Boolean) -> Unit,
    onDeleteBlock: () -> Unit,
    modifier: Modifier = Modifier
) {
    val kind = if (block.isNote) "note" else "list"
    var askDelete by remember { mutableStateOf(false) }
    var renameBlock by remember { mutableStateOf(false) }
    var editedItem by remember { mutableStateOf<Item?>(null) }

    BackHandler { onBack() }

    Column(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .closeKeyboardOnTouch()
                .padding(start = 8.dp, top = 8.dp, end = 8.dp)
        ) {
            IconAction(R.drawable.ic_back, "Back", onBack)
            Text(
                text = block.title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(horizontal = 4.dp)
            )
            IconAction(R.drawable.ic_edit, "Rename $kind") { renameBlock = true }
            if (block.tab == BlockTab.DAILY) {
                if (block.isActive) {
                    IconAction(R.drawable.ic_pause, "Pause") { onActiveChange(false) }
                } else {
                    IconAction(R.drawable.ic_play, "Resume") { onActiveChange(true) }
                }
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
            AddRow(
                hint = "New task",
                maxLength = MAX_ITEM_TEXT_LENGTH,
                onAdd = onAddItem,
                modifier = Modifier.padding(12.dp)
            )

            Panel(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .closeKeyboardOnTouch()
                    .padding(horizontal = 12.dp)
            ) {
                LazyColumn(contentPadding = PaddingValues(8.dp)) {
                    items(blockItems, key = { it.id }) { item ->
                        if (item != blockItems.first()) {
                            RowLine(Modifier.padding(horizontal = 12.dp))
                        }
                        ItemRow(
                            item = item,
                            isDone = block.isDone(item, today),
                            onDoneChange = { isChecked -> onDoneChange(item, isChecked) },
                            onEdit = { editedItem = item },
                            onDelete = { onDeleteItem(item) }
                        )
                    }
                }
            }
        }
    }

    if (renameBlock) {
        RenameDialog(
            title = "Rename $kind",
            currentName = block.title,
            maxLength = MAX_BLOCK_TITLE_LENGTH,
            onRename = onRenameBlock,
            onClose = { renameBlock = false },
            isTaken = isTitleTaken
        )
    }

    editedItem?.let { item ->
        RenameDialog(
            title = "Edit task",
            currentName = item.text,
            maxLength = MAX_ITEM_TEXT_LENGTH,
            onRename = { newText -> onRenameItem(item, newText) },
            onClose = { editedItem = null }
        )
    }

    if (askDelete) {
        AlertDialog(
            onDismissRequest = { askDelete = false },
            title = { Text("Are you sure?") },
            text = {
                Text("This deletes \"${block.title}\"" + if (block.isNote) "." else " and all its tasks.")
            },
            confirmButton = {
                TextButton(onClick = onDeleteBlock) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { askDelete = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
