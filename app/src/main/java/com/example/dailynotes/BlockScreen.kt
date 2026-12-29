package com.example.dailynotes

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
    isTitleTaken: (String) -> Boolean,
    onRenameBlock: (String) -> Unit,
    onActiveChange: (Boolean) -> Unit,
    onDeleteBlock: () -> Unit,
    modifier: Modifier = Modifier
) {
    var askDelete by remember { mutableStateOf(false) }
    var renameBlock by remember { mutableStateOf(false) }
    var editedItem by remember { mutableStateOf<Item?>(null) }

    BackHandler { onBack() }

    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) {
                Text("Back")
            }
            Text(text = block.title, modifier = Modifier.weight(1f))
        }

        Row {
            TextButton(onClick = { renameBlock = true }) {
                Text("Rename")
            }
            if (block.tab == BlockTab.DAILY) {
                TextButton(onClick = { onActiveChange(!block.isActive) }) {
                    Text(if (block.isActive) "Pause" else "Resume")
                }
            }
            TextButton(onClick = { askDelete = true }) {
                Text("Delete list")
            }
        }

        AddRow(label = "New task", maxLength = MAX_ITEM_TEXT_LENGTH, onAdd = onAddItem)

        LazyColumn {
            items(blockItems, key = { it.id }) { item ->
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

    if (renameBlock) {
        RenameDialog(
            title = "Rename list",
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
            text = { Text("This deletes \"${block.title}\" and all its tasks.") },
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
