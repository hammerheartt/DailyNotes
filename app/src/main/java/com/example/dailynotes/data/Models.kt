package com.example.dailynotes.data

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import java.time.LocalDate

const val MAX_BLOCK_TITLE_LENGTH = 30
const val MAX_ITEM_TEXT_LENGTH = 100
const val MAX_NOTE_LENGTH = 5000

/** label is the name on the screen. The database stores DAILY and GENERAL, so don't rename those. */
enum class BlockTab(val label: String) { DAILY("Daily"), GENERAL("General") }

/** A block is a list with items, or a text note (only in General). note is null for a list. */
@Entity
data class Block(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val tab: BlockTab = BlockTab.DAILY,
    val isActive: Boolean = true,
    val note: String? = null,
    /** When it was last changed, in milliseconds. The newest one is first on the screen. */
    val updatedAt: Long = System.currentTimeMillis()
) {
    val isNote: Boolean get() = note != null

    /** Daily ticks count only for one day. General ticks stay until they are removed. */
    fun isDone(item: Item, today: LocalDate): Boolean = when (tab) {
        BlockTab.DAILY -> item.lastDone == today
        BlockTab.GENERAL -> item.lastDone != null
    }

    /** Done tasks and all tasks, like "2/5". items are the items of this block. */
    fun counter(items: List<Item>, today: LocalDate): String =
        "${items.count { isDone(it, today) }}/${items.size}"
}

@Entity(
    foreignKeys = [
        ForeignKey(
            entity = Block::class,
            parentColumns = ["id"],
            childColumns = ["blockId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("blockId")]
)
data class Item(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val blockId: Int,
    val text: String,
    val lastDone: LocalDate? = null
)

/** Block names are unique inside a tab. When renaming, exceptId is the block that gets the new name. */
fun List<Block>.hasTitle(title: String, tab: BlockTab, exceptId: Int? = null): Boolean =
    any { it.tab == tab && it.id != exceptId && it.title.equals(title, ignoreCase = true) }
