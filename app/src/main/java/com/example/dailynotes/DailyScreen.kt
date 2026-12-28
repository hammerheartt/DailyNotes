package com.example.dailynotes

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import java.time.LocalDate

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
