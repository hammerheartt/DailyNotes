package com.example.dailynotes

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import java.time.LocalDate

const val MAX_BLOCK_TITLE_LENGTH = 30
const val MAX_ITEM_TEXT_LENGTH = 100

enum class BlockTab { DAILY, GENERAL }

@Entity
data class Block(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val tab: BlockTab = BlockTab.DAILY,
    val isActive: Boolean = true
) {
    /** Daily ticks count only for one day. General ticks stay until they are removed. */
    fun isDone(item: Item, today: LocalDate): Boolean = when (tab) {
        BlockTab.DAILY -> item.isDoneOn(today)
        BlockTab.GENERAL -> item.lastDone != null
    }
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
) {
    fun isDoneOn(today: LocalDate): Boolean = lastDone == today
}
