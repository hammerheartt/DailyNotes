package com.example.dailynotes.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.dailynotes.R
import com.example.dailynotes.data.AppDatabase
import com.example.dailynotes.data.Block
import com.example.dailynotes.data.BlockTab
import com.example.dailynotes.data.Item
import com.example.dailynotes.data.hasTitle
import com.example.dailynotes.widget.redrawWidgets
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.time.Duration.Companion.minutes

@Composable
fun MainScreen() {
    val context = LocalContext.current
    val dao = remember { AppDatabase.get(context).blockDao() }
    val scope = rememberCoroutineScope()

    val allBlocks by remember { dao.getAllBlocks() }.collectAsState(initial = emptyList())
    val allItems by remember { dao.getItems() }.collectAsState(initial = emptyList())

    var tab by rememberSaveable { mutableStateOf(BlockTab.DAILY) }
    var openBlockId by rememberSaveable { mutableStateOf<Int?>(null) }
    var showPaused by rememberSaveable { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }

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

    // Runs when the app starts and every time the day changes.
    LaunchedEffect(today) {
        redrawWidgets(context)
    }

    fun save(change: suspend () -> Unit) {
        scope.launch {
            change()
            redrawWidgets(context)
        }
    }

    fun setDone(item: Item, isChecked: Boolean) {
        today = LocalDate.now()
        val newLastDone = if (isChecked) today else null
        save { dao.setLastDone(item.id, newLastDone) }
    }

    val openBlock = allBlocks.find { it.id == openBlockId }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            BottomBar(
                selected = tab,
                onSelect = {
                    tab = it
                    openBlockId = null
                    showSettings = false
                },
                onOpenSettings = {
                    openBlockId = null
                    showSettings = true
                },
                // navigationBarsPadding: stay above Android's own buttons.
                modifier = Modifier
                    .closeKeyboardOnTouch()
                    .navigationBarsPadding()
                    .padding(12.dp)
            )
        }
    ) { innerPadding ->
        // consumeWindowInsets: the note's imePadding must not count the bottom bar a second time.
        val modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding)

        if (showSettings) {
            SettingsScreen(
                onBack = { showSettings = false },
                onImport = { backup ->
                    save { dao.replaceEverything(backup.blocks, backup.items) }
                },
                onDeleteEverything = {
                    save { dao.deleteEverything() }
                },
                modifier = modifier
            )
        } else if (openBlock == null) {
            // key: each tab gets its own text field and scroll position.
            key(tab) {
                BlocksScreen(
                    tab = tab,
                    blocks = allBlocks.filter { it.tab == tab },
                    allItems = allItems,
                    today = today,
                    showPaused = showPaused,
                    onShowPausedChange = { showPaused = it },
                    onAddBlock = { title, isNote ->
                        val note = if (isNote) "" else null
                        save { dao.addBlock(Block(title = title, tab = tab, note = note)) }
                    },
                    onOpenBlock = { block -> openBlockId = block.id },
                    onDoneChange = { item, isChecked -> setDone(item, isChecked) },
                    modifier = modifier
                )
            }
        } else {
            BlockScreen(
                block = openBlock,
                blockItems = allItems.filter { it.blockId == openBlock.id },
                today = today,
                onBack = { openBlockId = null },
                onAddItem = { text ->
                    save { dao.addItem(Item(blockId = openBlock.id, text = text)) }
                },
                onDoneChange = { item, isChecked -> setDone(item, isChecked) },
                onRenameItem = { item, newText ->
                    save { dao.renameItem(item, newText) }
                },
                onDeleteItem = { item ->
                    save { dao.deleteItem(item) }
                },
                // Not through save: it runs on every key press, and widgets don't show notes.
                onSaveNote = { text -> dao.setNote(openBlock.id, text) },
                isTitleTaken = { allBlocks.hasTitle(it, openBlock.tab, exceptId = openBlock.id) },
                onRenameBlock = { newTitle ->
                    save { dao.renameBlock(openBlock.id, newTitle) }
                },
                onActiveChange = { isActive ->
                    save { dao.setActive(openBlock.id, isActive) }
                },
                onDeleteBlock = {
                    save { dao.deleteBlock(openBlock) }
                    openBlockId = null
                },
                modifier = modifier
            )
        }
    }
}

/** The tabs in the middle and the settings gear in the free space on the right. */
@Composable
fun BottomBar(
    selected: BlockTab,
    onSelect: (BlockTab) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        // The same free space on both sides keeps the tabs in the center.
        Spacer(modifier = Modifier.weight(1f))
        TabBar(selected = selected, onSelect = onSelect, modifier = Modifier.weight(4f))
        Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f)) {
            IconAction(R.drawable.ic_settings, "Settings", onOpenSettings)
        }
    }
}

/** One pill, split into a half for each tab. */
@Composable
fun TabBar(selected: BlockTab, onSelect: (BlockTab) -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme

    Surface(
        shape = CircleShape,
        color = colors.surfaceVariant,
        modifier = modifier
    ) {
        Row(modifier = Modifier.height(52.dp)) {
            for (tab in BlockTab.entries) {
                val isSelected = tab == selected
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(if (isSelected) colors.secondaryContainer else colors.surfaceVariant)
                        .selectable(
                            selected = isSelected,
                            role = Role.Tab,
                            onClick = { onSelect(tab) }
                        )
                ) {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isSelected) colors.onSecondaryContainer else colors.onSurfaceVariant
                    )
                }
            }
        }
    }
}
