package com.example.dailynotes

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.example.dailynotes.ui.theme.DailyNotesTheme
import kotlinx.coroutines.launch

/** Small window that the settings icon in the widget opens. */
class WidgetSettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val blockId = intent.getIntExtra(BLOCK_ID.name, 0)
        val dao = AppDatabase.get(this).blockDao()

        setContent {
            val allBlocks by remember { dao.getAllBlocks() }.collectAsState(initial = emptyList())
            val allItems by remember { dao.getItems() }.collectAsState(initial = emptyList())
            val block = allBlocks.find { it.id == blockId }

            if (block != null) {
                DailyNotesTheme {
                    Surface(shape = MaterialTheme.shapes.large) {
                        WidgetSettings(
                            block = block,
                            blockItems = allItems.filter { it.blockId == blockId },
                            isTitleTaken = { allBlocks.hasTitle(it, block.tab, exceptId = blockId) },
                            onRenameBlock = { newTitle ->
                                save { dao.renameBlock(blockId, newTitle) }
                            },
                            onRenameItem = { item, newText ->
                                save { dao.renameItem(item.id, newText) }
                            },
                            onClose = { finish() }
                        )
                    }
                }
            }
        }
    }

    private fun save(change: suspend () -> Unit) {
        lifecycleScope.launch {
            change()
            redrawWidgets(this@WidgetSettingsActivity)
        }
    }
}

@Composable
fun WidgetSettings(
    block: Block,
    blockItems: List<Item>,
    isTitleTaken: (String) -> Boolean,
    onRenameBlock: (String) -> Unit,
    onRenameItem: (Item, String) -> Unit,
    onClose: () -> Unit
) {
    var renameBlock by remember { mutableStateOf(false) }
    var editedItem by remember { mutableStateOf<Item?>(null) }

    Column(modifier = Modifier.padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = block.title,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = { renameBlock = true }) {
                Text("Rename")
            }
        }

        // fill = false: a short list keeps the window small, a long one scrolls.
        LazyColumn(modifier = Modifier.weight(1f, fill = false)) {
            items(blockItems, key = { it.id }) { item ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = item.text, modifier = Modifier.weight(1f))
                    TextButton(onClick = { editedItem = item }) {
                        Text("Edit")
                    }
                }
            }
        }

        TextButton(onClick = onClose, modifier = Modifier.align(Alignment.End)) {
            Text("Close")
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
}
