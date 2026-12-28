package com.example.dailynotes

import java.time.LocalDate

const val MAX_BLOCK_TITLE_LENGTH = 30
const val MAX_ITEM_TEXT_LENGTH = 100

data class Block(val id: Int, val title: String, val isActive: Boolean = true)

data class Item(val id: Int, val blockId: Int, val text: String, val lastDone: LocalDate?) {
    val isDone: Boolean
        get() = lastDone == LocalDate.now()
}
