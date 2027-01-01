package com.example.dailynotes.ui

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.dailynotes.data.AppDatabase
import com.example.dailynotes.data.Backup
import com.example.dailynotes.data.Block
import com.example.dailynotes.data.BlockOrder
import com.example.dailynotes.data.Item
import com.example.dailynotes.widget.redrawWidgets
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate

private const val IS_WIDE = "isWide"
private const val ORDER = "order"

/**
 * The data of the app and everything that changes it. MainScreen only shows it.
 * Android keeps this object when the phone rotates, so the lists are not loaded again.
 */
class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = AppDatabase.get(app).blockDao()

    val blocks: StateFlow<List<Block>> = dao.getAllBlocks().keepLatest()
    val items: StateFlow<List<Item>> = dao.getItems().keepLatest()

    // Small settings are saved in a key-value file, not in the database.
    private val settings = app.getSharedPreferences("settings", Context.MODE_PRIVATE)

    /** Blocks with the full width instead of squares. Only switchView changes it. */
    var isWide by mutableStateOf(settings.getBoolean(IS_WIDE, false))
        private set

    fun switchView() {
        isWide = !isWide
        settings.edit { putBoolean(IS_WIDE, isWide) }
    }

    /** The order of the blocks in both tabs. Only changeOrder changes it. */
    var order by mutableStateOf(
        BlockOrder.entries.find { it.name == settings.getString(ORDER, null) } ?: BlockOrder.CHANGED
    )
        private set

    fun changeOrder(newOrder: BlockOrder) {
        order = newOrder
        settings.edit { putString(ORDER, newOrder.name) }
    }

    fun addBlock(block: Block) = save { dao.addBlock(block) }

    fun editBlock(block: Block, title: String, days: Set<DayOfWeek>) = save {
        dao.editBlock(block.id, title, days)
    }

    fun setActive(block: Block, isActive: Boolean) = save { dao.setActive(block.id, isActive) }

    fun deleteBlock(block: Block) = save { dao.deleteBlock(block) }

    // Widgets don't show notes, so there is nothing to redraw.
    fun saveNote(block: Block, text: String) = save(redraw = false) { dao.setNote(block.id, text) }

    fun addItem(item: Item) = save { dao.addItem(item) }

    fun renameItem(item: Item, text: String) = save { dao.renameItem(item, text) }

    fun setDone(item: Item, isDone: Boolean) = save {
        dao.setLastDone(item.id, if (isDone) LocalDate.now() else null)
    }

    fun untickAll(block: Block) = save { dao.untickAll(block.id) }

    fun deleteItem(item: Item) = save { dao.deleteItem(item) }

    fun saveOrder(block: Block, itemIds: List<Int>) = save { dao.saveOrder(block.id, itemIds) }

    fun importBackup(backup: Backup) = save { dao.replaceEverything(backup.blocks, backup.items) }

    fun deleteEverything() = save { dao.deleteEverything() }

    /** Every change of the data goes through here, so no change can forget the widgets. */
    private fun save(redraw: Boolean = true, change: suspend () -> Unit) {
        viewModelScope.launch {
            // NonCancellable: a save that has started is finished, even if the app is being closed.
            withContext(NonCancellable) {
                change()
                if (redraw) redrawWidgets(getApplication())
            }
        }
    }

    /**
     * Remembers the newest data for the screen. It stops watching the database 5 seconds after
     * the screen is gone. A rotation is faster than that, so then it just goes on.
     */
    private fun <T> Flow<List<T>>.keepLatest(): StateFlow<List<T>> =
        stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}
