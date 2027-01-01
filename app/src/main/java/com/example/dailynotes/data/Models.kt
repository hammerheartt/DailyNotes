package com.example.dailynotes.data

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import java.text.Collator
import java.time.DayOfWeek
import java.time.LocalDate

const val MAX_BLOCK_TITLE_LENGTH = 30
const val MAX_ITEM_TEXT_LENGTH = 100
const val MAX_NOTE_LENGTH = 5000

val ALL_DAYS: Set<DayOfWeek> = DayOfWeek.entries.toSet()

/** Stands in place of the counter on a free day. */
const val NOTHING_TODAY = "Nothing today"

/** For the database and the backup file: Monday is 1, Sunday is 7, so "135" is Mon, Wed and Fri. */
fun Set<DayOfWeek>.toText(): String = sorted().joinToString("") { it.value.toString() }

/** Throws an exception if the text has something else than 1 to 7. */
fun daysFromText(text: String): Set<DayOfWeek> = text.map { DayOfWeek.of(it.digitToInt()) }.toSet()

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
    val updatedAt: Long = System.currentTimeMillis(),
    /** The weekdays on which a Daily list has to be done. General lists don't use it. */
    val days: Set<DayOfWeek> = ALL_DAYS
) {
    val isNote: Boolean get() = note != null

    /** Daily ticks count only for one day. General ticks stay until they are removed. */
    fun isDone(item: Item, today: LocalDate): Boolean = when (tab) {
        BlockTab.DAILY -> item.lastDone == today
        BlockTab.GENERAL -> item.lastDone != null
    }

    /** True if a Daily list has nothing to do today. Then its tasks are grey and can't be ticked. */
    fun isFreeDay(today: LocalDate): Boolean = tab == BlockTab.DAILY && today.dayOfWeek !in days

    /** Done tasks and all tasks, like "2/5". items are the items of this block. */
    fun counter(items: List<Item>, today: LocalDate): String =
        if (isFreeDay(today)) NOTHING_TODAY else "${items.count { isDone(it, today) }}/${items.size}"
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
    val lastDone: LocalDate? = null,
    /** Place in the list. New items get the highest number, so they come last, sorted by id. */
    val position: Int = Int.MAX_VALUE
)

/** Block names are unique inside a tab. When renaming, exceptId is the block that gets the new name. */
fun List<Block>.hasTitle(title: String, tab: BlockTab, exceptId: Int? = null): Boolean =
    any { it.tab == tab && it.id != exceptId && it.title.equals(title, ignoreCase = true) }

/** label is the name on the screen. The settings store the other name, so don't rename those. */
enum class BlockOrder(val label: String) {
    CHANGED("Last changed"), NAME("Name"), ADDED("Date added")
}

fun List<Block>.sortedFor(order: BlockOrder): List<Block> = when (order) {
    // The database already gives them in this order.
    BlockOrder.CHANGED -> this
    // Collator knows the alphabet of the phone's language: upper/lower case and letters like é.
    BlockOrder.NAME -> sortedWith(compareBy(Collator.getInstance()) { it.title })
    // A newer block always has a higher id.
    BlockOrder.ADDED -> sortedByDescending { it.id }
}

/** A list or note that was found. lines are its tasks, or the lines of the note, that have the text. */
data class SearchResult(val block: Block, val lines: List<String>)

/** Looks in titles, tasks and notes. The results have the same order as blocks. */
fun search(query: String, blocks: List<Block>, items: List<Item>): List<SearchResult> {
    val text = query.trim()
    if (text.isEmpty()) return emptyList()
    val itemsByBlock = items.groupBy { it.blockId }

    return blocks.mapNotNull { block ->
        val allLines = block.note?.lines() ?: itemsByBlock[block.id].orEmpty().map { it.text }
        val lines = allLines
            .filter { it.contains(text, ignoreCase = true) }
            .map { it.trim().startNear(text) }
        val isFound = lines.isNotEmpty() || block.title.contains(text, ignoreCase = true)
        if (isFound) SearchResult(block, lines) else null
    }
}

/** Cuts the start of a line if the found text is far to the right, where it would not be visible. */
private fun String.startNear(text: String): String {
    val position = indexOf(text, ignoreCase = true)
    return if (position <= 30) this else "…" + drop(position - 20)
}
