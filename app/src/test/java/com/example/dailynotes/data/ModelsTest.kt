package com.example.dailynotes.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Runs on the PC, without a phone. */
class ModelsTest {
    private val today = LocalDate.of(2026, 3, 1)
    private val yesterday = today.minusDays(1)

    private val daily = Block(id = 1, title = "Morning", tab = BlockTab.DAILY)
    private val general = Block(id = 2, title = "Shopping", tab = BlockTab.GENERAL)

    private fun itemDone(date: LocalDate?) = Item(id = 1, blockId = 1, text = "Task", lastDone = date)

    @Test
    fun dailyTaskIsDoneOnlyOnTheSameDay() {
        assertTrue(daily.isDone(itemDone(today), today))
        assertFalse(daily.isDone(itemDone(yesterday), today))
        assertFalse(daily.isDone(itemDone(null), today))
    }

    @Test
    fun generalTaskStaysDone() {
        assertTrue(general.isDone(itemDone(today), today))
        assertTrue(general.isDone(itemDone(yesterday), today))
        assertFalse(general.isDone(itemDone(null), today))
    }

    @Test
    fun counterUsesTheRuleOfItsTab() {
        val items = listOf(itemDone(today), itemDone(yesterday), itemDone(null))

        assertEquals("1/3", daily.counter(items, today))
        assertEquals("2/3", general.counter(items, today))
    }

    @Test
    fun nameIsTakenOnlyInTheSameTab() {
        val blocks = listOf(daily, general)

        assertTrue(blocks.hasTitle("MORNING", BlockTab.DAILY))
        assertFalse(blocks.hasTitle("Morning", BlockTab.GENERAL))
    }

    @Test
    fun pausedListStillTakesItsName() {
        val blocks = listOf(daily.copy(isActive = false))

        assertTrue(blocks.hasTitle("Morning", BlockTab.DAILY))
    }

    @Test
    fun listCanKeepItsOwnNameWhenRenamed() {
        assertFalse(listOf(daily).hasTitle("morning", BlockTab.DAILY, exceptId = daily.id))
    }

    @Test
    fun blocksCanBeSortedInThreeOrders() {
        // As they come from the database: the last changed one is first.
        val blocks = listOf(
            Block(id = 2, title = "work"),
            Block(id = 4, title = "Évening"),
            Block(id = 1, title = "Food"),
            Block(id = 3, title = "apples")
        )
        fun ids(order: BlockOrder) = blocks.sortedFor(order).map { it.id }

        assertEquals(listOf(2, 4, 1, 3), ids(BlockOrder.CHANGED))
        assertEquals(listOf(3, 4, 1, 2), ids(BlockOrder.NAME))
        assertEquals(listOf(4, 3, 2, 1), ids(BlockOrder.ADDED))
    }

    @Test
    fun searchLooksInTitlesTasksAndNotes() {
        val note = Block(id = 3, title = "Ideas", tab = BlockTab.GENERAL, note = "Bread\nmilk shake")
        val milk = Block(id = 4, title = "Milk", isActive = false)
        val items = listOf(
            Item(id = 1, blockId = daily.id, text = "Make the bed"),
            Item(id = 2, blockId = general.id, text = "Oat MILK"),
            Item(id = 3, blockId = general.id, text = "Eggs")
        )

        assertEquals(
            listOf(
                SearchResult(general, listOf("Oat MILK")),
                SearchResult(note, listOf("milk shake")),
                SearchResult(milk, emptyList())
            ),
            search(" milk ", listOf(daily, general, note, milk), items)
        )
    }

    @Test
    fun emptySearchFindsNothing() {
        assertTrue(search("  ", listOf(daily, general), emptyList()).isEmpty())
    }

    @Test
    fun searchShowsTheFoundTextOfALongLine() {
        val shortLine = "a".repeat(30) + "milk"
        val longLine = "a".repeat(200) + "milk"
        val note = general.copy(note = shortLine + "\n" + longLine)

        val lines = search("milk", listOf(note), emptyList()).single().lines
        assertEquals(listOf(shortLine, "…" + "a".repeat(20) + "milk"), lines)
    }
}
