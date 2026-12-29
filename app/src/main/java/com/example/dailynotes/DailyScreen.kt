package com.example.dailynotes

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.time.Duration.Companion.minutes

@Composable
fun DailyScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val dao = remember { AppDatabase.get(context).blockDao() }
    val scope = rememberCoroutineScope()

    val blocks by remember { dao.getBlocks(BlockTab.DAILY) }.collectAsState(initial = emptyList())
    val allItems by remember { dao.getItems() }.collectAsState(initial = emptyList())

    var openBlockId by rememberSaveable { mutableStateOf<Int?>(null) }
    var showInactive by rememberSaveable { mutableStateOf(false) }

    var today by remember { mutableStateOf(LocalDate.now()) }
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                today = LocalDate.now()
                delay(1.minutes)
            }
        }
    }

    fun setDone(item: Item, isChecked: Boolean) {
        today = LocalDate.now()
        val newLastDone = if (isChecked) today else null
        scope.launch { dao.updateItem(item.copy(lastDone = newLastDone)) }
    }

    val openBlock = blocks.find { it.id == openBlockId }

    if (openBlock == null) {
        BlocksScreen(
            blocks = blocks,
            allItems = allItems,
            today = today,
            showInactive = showInactive,
            onShowInactiveChange = { showInactive = it },
            onAddBlock = { title ->
                scope.launch { dao.addBlock(Block(title = title)) }
            },
            onOpenBlock = { block -> openBlockId = block.id },
            onDoneChange = { item, isChecked -> setDone(item, isChecked) },
            modifier = modifier
        )
    } else {
        BlockScreen(
            block = openBlock,
            blockItems = allItems.filter { it.blockId == openBlock.id },
            today = today,
            onBack = { openBlockId = null },
            onAddItem = { text ->
                scope.launch { dao.addItem(Item(blockId = openBlock.id, text = text)) }
            },
            onDoneChange = { item, isChecked -> setDone(item, isChecked) },
            onDeleteItem = { item ->
                scope.launch { dao.deleteItem(item) }
            },
            onActiveChange = { isActive ->
                scope.launch { dao.updateBlock(openBlock.copy(isActive = isActive)) }
            },
            onDeleteBlock = {
                scope.launch { dao.deleteBlock(openBlock) }
                openBlockId = null
            },
            modifier = modifier
        )
    }
}
