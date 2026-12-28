package com.example.dailynotes

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.dailynotes.ui.theme.DailyNotesTheme
import java.time.LocalDate

const val PREVIEW_ITEM_COUNT = 3
const val MAX_BLOCK_TITLE_LENGTH = 30
const val MAX_ITEM_TEXT_LENGTH = 100

data class Block(val id: Int, val title: String, val isActive: Boolean = true)

data class Item(val id: Int, val blockId: Int, val text: String, val lastDone: LocalDate?) {
    val isDone: Boolean
        get() = lastDone == LocalDate.now()
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DailyNotesTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    DailyScreen(modifier = Modifier.padding(innerPadding))
                }
            }
        }
    }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier = modifier
    )
}

@Composable
fun DailyScreen(modifier: Modifier = Modifier) {
    var blocks by remember {
        mutableStateOf(
            listOf(
                Block(id = 1, title = "Morning"),
                Block(id = 2, title = "Evening")
            )
        )
    }
    var allItems by remember {
        mutableStateOf(
            listOf(
                Item(id = 1, blockId = 1, text = "Drink water", lastDone = LocalDate.now()),
                Item(id = 2, blockId = 1, text = "Touch grass", lastDone = null),
                Item(id = 3, blockId = 2, text = "Read a book", lastDone = null)
            )
        )
    }
    var openBlockId by remember { mutableStateOf<Int?>(null) }
    var showInactive by remember { mutableStateOf(false) }

    fun setDone(item: Item, isChecked: Boolean) {
        val newLastDone = if (isChecked) LocalDate.now() else null
        allItems = allItems.map {
            if (it.id == item.id) it.copy(lastDone = newLastDone) else it
        }
    }

    val openBlock = blocks.find { it.id == openBlockId }

    if (openBlock == null) {
        BlocksScreen(
            blocks = blocks,
            allItems = allItems,
            showInactive = showInactive,
            onShowInactiveChange = { showInactive = it },
            onAddBlock = { title ->
                val newId = (blocks.maxOfOrNull { it.id } ?: 0) + 1
                blocks = blocks + Block(id = newId, title = title)
            },
            onOpenBlock = { block -> openBlockId = block.id },
            onDoneChange = { item, isChecked -> setDone(item, isChecked) },
            modifier = modifier
        )
    } else {
        BlockScreen(
            block = openBlock,
            blockItems = allItems.filter { it.blockId == openBlock.id },
            onBack = { openBlockId = null },
            onAddItem = { text ->
                val newId = (allItems.maxOfOrNull { it.id } ?: 0) + 1
                allItems = allItems + Item(
                    id = newId,
                    blockId = openBlock.id,
                    text = text,
                    lastDone = null
                )
            },
            onDoneChange = { item, isChecked -> setDone(item, isChecked) },
            onDeleteItem = { item -> allItems = allItems.filter { it.id != item.id } },
            onActiveChange = { isActive ->
                blocks = blocks.map {
                    if (it.id == openBlock.id) it.copy(isActive = isActive) else it
                }
            },
            onDeleteBlock = {
                allItems = allItems.filter { it.blockId != openBlock.id }
                blocks = blocks.filter { it.id != openBlock.id }
                openBlockId = null
            },
            modifier = modifier
        )
    }
}

@Composable
fun BlocksScreen(
    blocks: List<Block>,
    allItems: List<Item>,
    showInactive: Boolean,
    onShowInactiveChange: (Boolean) -> Unit,
    onAddBlock: (String) -> Unit,
    onOpenBlock: (Block) -> Unit,
    onDoneChange: (Item, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val (activeBlocks, inactiveBlocks) = blocks.partition { it.isActive }

    Column(modifier = modifier) {
        AddRow(label = "New block", maxLength = MAX_BLOCK_TITLE_LENGTH, onAdd = onAddBlock)

        BlockGrid(
            blocks = activeBlocks,
            allItems = allItems,
            onOpenBlock = onOpenBlock,
            onDoneChange = onDoneChange,
            modifier = Modifier.weight(1f)
        )

        InactiveBar(
            count = inactiveBlocks.size,
            isOpen = showInactive,
            onClick = { onShowInactiveChange(!showInactive) }
        )

        if (showInactive) {
            BlockGrid(
                blocks = inactiveBlocks,
                allItems = allItems,
                onOpenBlock = onOpenBlock,
                onDoneChange = onDoneChange,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun InactiveBar(count: Int, isOpen: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.padding(4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text(text = "Not active ($count)", modifier = Modifier.weight(1f))
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surface) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_down),
                    contentDescription = if (isOpen) "Hide" else "Show",
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .rotate(if (isOpen) 180f else 0f)
                )
            }
        }
    }
}

@Composable
fun BlockGrid(
    blocks: List<Block>,
    allItems: List<Item>,
    onOpenBlock: (Block) -> Unit,
    onDoneChange: (Item, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyVerticalGrid(columns = GridCells.Fixed(2), modifier = modifier) {
        items(blocks, key = { it.id }) { block ->
            val blockItems = allItems.filter { it.blockId == block.id }
            val hiddenCount = blockItems.size - PREVIEW_ITEM_COUNT

            Card(
                onClick = { onOpenBlock(block) },
                modifier = Modifier.padding(4.dp).height(240.dp)
            ) {
                Text(
                    text = block.title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(12.dp)
                )
                for (item in blockItems.take(PREVIEW_ITEM_COUNT)) {
                    ItemRow(
                        item = item,
                        onDoneChange = { isChecked -> onDoneChange(item, isChecked) },
                        maxLines = 1
                    )
                }
                if (hiddenCount > 0) {
                    Text(text = "+$hiddenCount more", modifier = Modifier.padding(12.dp))
                }
            }
        }
    }
}

@Composable
fun BlockScreen(
    block: Block,
    blockItems: List<Item>,
    onBack: () -> Unit,
    onAddItem: (String) -> Unit,
    onDoneChange: (Item, Boolean) -> Unit,
    onDeleteItem: (Item) -> Unit,
    onActiveChange: (Boolean) -> Unit,
    onDeleteBlock: () -> Unit,
    modifier: Modifier = Modifier
) {
    var askDelete by remember { mutableStateOf(false) }

    BackHandler { onBack() }

    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) {
                Text("Back")
            }
            Text(text = block.title, modifier = Modifier.weight(1f))
        }

        Row {
            TextButton(onClick = { onActiveChange(!block.isActive) }) {
                Text(if (block.isActive) "Make inactive" else "Make active")
            }
            TextButton(onClick = { askDelete = true }) {
                Text("Delete block")
            }
        }

        AddRow(label = "New item", maxLength = MAX_ITEM_TEXT_LENGTH, onAdd = onAddItem)

        LazyColumn {
            items(blockItems, key = { it.id }) { item ->
                ItemRow(
                    item = item,
                    onDoneChange = { isChecked -> onDoneChange(item, isChecked) },
                    onDelete = { onDeleteItem(item) }
                )
            }
        }
    }

    if (askDelete) {
        AlertDialog(
            onDismissRequest = { askDelete = false },
            title = { Text("Are you sure?") },
            text = { Text("This deletes \"${block.title}\" and all its items.") },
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

@Composable
fun AddRow(label: String, maxLength: Int, onAdd: (String) -> Unit) {
    var newText by remember { mutableStateOf("") }

    Row(verticalAlignment = Alignment.CenterVertically) {
        TextField(
            value = newText,
            onValueChange = { newText = it.take(maxLength) },
            label = { Text(label) },
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        Button(
            onClick = {
                val text = newText.trim()
                if (text.isNotEmpty()) {
                    onAdd(text)
                    newText = ""
                }
            }
        ) {
            Text("Add")
        }
    }
}

@Composable
fun ItemRow(
    item: Item,
    onDoneChange: (Boolean) -> Unit,
    onDelete: (() -> Unit)? = null,
    maxLines: Int = Int.MAX_VALUE
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.clickable { onDoneChange(!item.isDone) }
    ) {
        Checkbox(
            checked = item.isDone,
            onCheckedChange = onDoneChange
        )
        Text(
            text = item.text,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (onDelete != null) {
            TextButton(onClick = onDelete) {
                Text("Delete")
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    DailyNotesTheme {
        Greeting("Android")
    }
}
