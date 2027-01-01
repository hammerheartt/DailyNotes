package com.example.dailynotes.ui

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.example.dailynotes.data.Block
import com.example.dailynotes.data.BlockTab
import com.example.dailynotes.data.Item
import com.example.dailynotes.data.hasTitle
import com.example.dailynotes.data.search
import com.example.dailynotes.data.sortedFor
import com.example.dailynotes.widget.redrawWidgets
import kotlinx.coroutines.delay
import java.time.LocalDate
import kotlin.time.Duration.Companion.minutes

/** Picks the tab and the screen. The data and all changes are in MainViewModel. */
@Composable
fun MainScreen(viewModel: MainViewModel) {
    val context = LocalContext.current

    // WithLifecycle: stops listening while the app is in the background.
    val allBlocks by viewModel.blocks.collectAsStateWithLifecycle()
    val allItems by viewModel.items.collectAsStateWithLifecycle()

    var tab by rememberSaveable { mutableStateOf(BlockTab.DAILY) }
    var openBlockId by rememberSaveable { mutableStateOf<Int?>(null) }
    var showPaused by rememberSaveable { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showSearch by rememberSaveable { mutableStateOf(false) }
    // Lives here, so it is still there when you come back from a result.
    var searchText by rememberSaveable { mutableStateOf("") }
    // "New list" and "New note", after a tap on the "+" in General.
    var showAddChoices by remember { mutableStateOf(false) }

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

    fun setDone(item: Item, isChecked: Boolean) {
        today = LocalDate.now()
        viewModel.setDone(item, isChecked)
    }

    val openBlock = allBlocks.find { it.id == openBlockId }
    val messageBar = remember { SnackbarHostState() }
    val savedTabs = rememberSaveableStateHolder()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        // Scaffold puts it above the bottom bar.
        snackbarHost = {
            SnackbarHost(messageBar) { message -> Snackbar(message, shape = MaterialTheme.shapes.small) }
        },
        bottomBar = {
            BottomBar(
                // Search belongs to no tab, so then nothing is highlighted.
                selectedTab = when {
                    showSettings -> null
                    openBlock != null -> openBlock.tab
                    showSearch -> null
                    else -> tab
                },
                isSettingsOpen = showSettings,
                onSelectTab = {
                    tab = it
                    openBlockId = null
                    showSettings = false
                    showSearch = false
                },
                onOpenSettings = {
                    openBlockId = null
                    showSettings = true
                    showSearch = false
                },
                modifier = Modifier
                    .closeKeyboardOnTouch()
                    .onAnyTouch { showAddChoices = false }
            )
        }
    ) { innerPadding ->
        // consumeWindowInsets: the note's imePadding must not count the bottom bar a second time.
        // popIn: a different screen gets a different key, and a new key starts the animation.
        val modifier = Modifier
            .padding(innerPadding)
            .consumeWindowInsets(innerPadding)
            .popIn(
                key = when {
                    showSettings -> "settings"
                    openBlock != null -> openBlock.id
                    showSearch -> "search"
                    else -> tab
                }
            )
        // The cards scroll down to the bottom bar, the other screens end a bit above it.
        val modifierWithSpace = modifier.padding(bottom = 12.dp)

        if (showSettings) {
            SettingsScreen(
                onBack = { showSettings = false },
                onImport = { backup -> viewModel.importBackup(backup) },
                onDeleteEverything = { viewModel.deleteEverything() },
                modifier = modifierWithSpace
            )
        } else if (openBlock == null && showSearch) {
            // remember: searches again only when the text or the data changes.
            val results = remember(searchText, allBlocks, allItems) {
                search(searchText, allBlocks, allItems)
            }
            SearchScreen(
                query = searchText,
                onQueryChange = { searchText = it },
                results = results,
                onOpenBlock = { block -> openBlockId = block.id },
                onBack = { showSearch = false },
                modifier = modifierWithSpace
            )
        } else if (openBlock == null) {
            savedTabs.KeepTab(tab) {
                BlocksScreen(
                    tab = tab,
                    blocks = remember(allBlocks, viewModel.order) {
                        allBlocks.filter { it.tab == tab }.sortedFor(viewModel.order)
                    },
                    allItems = allItems,
                    today = today,
                    showPaused = showPaused,
                    onShowPausedChange = { showPaused = it },
                    order = viewModel.order,
                    onOrderChange = { viewModel.changeOrder(it) },
                    isWide = viewModel.isWide,
                    onSwitchView = { viewModel.switchView() },
                    onOpenSearch = {
                        showSearch = true
                        searchText = ""
                    },
                    showAddChoices = showAddChoices,
                    onShowAddChoicesChange = { showAddChoices = it },
                    onAddBlock = { title, isNote ->
                        val note = if (isNote) "" else null
                        viewModel.addBlock(Block(title = title, tab = tab, note = note))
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
                onAddItem = { text -> viewModel.addItem(Item(blockId = openBlock.id, text = text)) },
                onDoneChange = { item, isChecked -> setDone(item, isChecked) },
                onUntickAll = { viewModel.untickAll(openBlock) },
                onRenameItem = { item, newText -> viewModel.renameItem(item, newText) },
                onDeleteItem = { item -> viewModel.deleteItem(item) },
                // The task still has its old id, so it goes back to its old place.
                onRestoreItem = { item -> viewModel.addItem(item) },
                onNewOrder = { itemIds -> viewModel.saveOrder(openBlock, itemIds) },
                onSaveNote = { text -> viewModel.saveNote(openBlock, text) },
                isTitleTaken = { allBlocks.hasTitle(it, openBlock.tab, exceptId = openBlock.id) },
                onEditBlock = { title, days -> viewModel.editBlock(openBlock, title, days) },
                onActiveChange = { isActive -> viewModel.setActive(openBlock, isActive) },
                onDeleteBlock = {
                    viewModel.deleteBlock(openBlock)
                    openBlockId = null
                },
                messageBar = messageBar,
                modifier = modifierWithSpace
            )
        }
    }
}

/** Keeps the scroll position of each tab while something else is on the screen. */
@Composable
fun SaveableStateHolder.KeepTab(tab: BlockTab, content: @Composable () -> Unit) {
    // key: without it Compose reuses the screen of the other tab, and the position gets lost.
    key(tab) {
        SaveableStateProvider(tab, content)
    }
}
