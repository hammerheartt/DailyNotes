package com.example.dailynotes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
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
    var showInactive by rememberSaveable { mutableStateOf(false) }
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
            TabBar(
                selected = if (showSettings) null else tab,
                onSelect = {
                    tab = it
                    openBlockId = null
                    showSettings = false
                },
                // navigationBarsPadding: stay above Android's own buttons.
                modifier = Modifier
                    .closeKeyboardOnTouch()
                    .navigationBarsPadding()
                    .padding(12.dp),
                onOpenSettings = {
                    openBlockId = null
                    showSettings = true
                }
            )
        }
    ) { innerPadding ->
        val modifier = Modifier.padding(innerPadding)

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
                    showInactive = showInactive,
                    onShowInactiveChange = { showInactive = it },
                    onAddBlock = { title ->
                        save { dao.addBlock(Block(title = title, tab = tab)) }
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
                    save { dao.renameItem(item.id, newText) }
                },
                onDeleteItem = { item ->
                    save { dao.deleteItem(item) }
                },
                isTitleTaken = { allBlocks.hasTitle(it, openBlock.tab, exceptId = openBlock.id) },
                onRenameBlock = { newTitle ->
                    save { dao.renameBlock(openBlock.id, newTitle) }
                },
                onActiveChange = { isActive ->
                    save { dao.updateBlock(openBlock.copy(isActive = isActive)) }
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

/**
 * One pill, split into a half for each tab. With onOpenSettings it also gets a small gear part,
 * which is the selected one when selected is null.
 */
@Composable
fun TabBar(
    selected: BlockTab?,
    onSelect: (BlockTab) -> Unit,
    modifier: Modifier = Modifier,
    onOpenSettings: (() -> Unit)? = null
) {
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
            if (onOpenSettings != null) {
                val isSelected = selected == null
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .width(64.dp)
                        .fillMaxHeight()
                        .background(if (isSelected) colors.secondaryContainer else colors.surfaceVariant)
                        .selectable(
                            selected = isSelected,
                            role = Role.Tab,
                            onClick = onOpenSettings
                        )
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_settings),
                        contentDescription = "Settings",
                        tint = if (isSelected) colors.onSecondaryContainer else colors.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
