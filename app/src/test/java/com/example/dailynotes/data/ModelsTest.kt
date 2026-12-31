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
}
