package com.example.dailynotes.data

import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.DayOfWeek
import java.time.LocalDate

/** Uses a database in memory, so it never touches the real lists on the phone. */
@RunWith(AndroidJUnit4::class)
class BlockDaoTest {
    private lateinit var database: AppDatabase
    private lateinit var dao: BlockDao

    private val first = Block(id = 1, title = "First", updatedAt = 20)
    private val second = Block(id = 2, title = "Second", updatedAt = 10)
    private val task = Item(id = 1, blockId = 2, text = "Task")

    // Before and After run around every single test, so each one starts with the same data.
    @Before
    fun openDatabase() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder<AppDatabase>(context)
            .setDriver(AndroidSQLiteDriver())
            .build()
        dao = database.blockDao()
        dao.replaceEverything(listOf(first, second), listOf(task))
    }

    @After
    fun closeDatabase() = database.close()

    private suspend fun titles() = dao.getAllBlocks().first().map { it.title }

    @Test
    fun everyChangeMovesTheListToTheTop() = runBlocking {
        val changes = listOf<suspend () -> Unit>(
            { dao.renameBlock(2, "Second") },
            { dao.editBlock(2, "Second", setOf(DayOfWeek.MONDAY)) },
            { dao.setActive(2, false) },
            { dao.setNote(2, "Text") },
            { dao.addItem(Item(blockId = 2, text = "New")) },
            { dao.renameItem(task, "Renamed") },
            { dao.deleteItem(task) },
            { dao.saveOrder(2, listOf(task.id)) }
        )
        for (change in changes) {
            dao.replaceEverything(listOf(first, second), listOf(task))
            assertEquals(listOf("First", "Second"), titles())
            change()
            assertEquals(listOf("Second", "First"), titles())
        }
    }

    @Test
    fun tickingSavesTheDateAndDoesNotMoveTheList() = runBlocking {
        val today = LocalDate.of(2026, 3, 1)
        dao.setLastDone(task.id, today)

        assertEquals(today, dao.getItems().first().single().lastDone)
        assertEquals(listOf("First", "Second"), titles())
    }

    @Test
    fun untickAllChangesOnlyThisListAndDoesNotMoveIt() = runBlocking {
        val today = LocalDate.of(2026, 3, 1)
        val otherTask = Item(id = 2, blockId = 1, text = "Other", lastDone = today)
        dao.addItems(listOf(otherTask, Item(id = 3, blockId = 2, text = "Done", lastDone = today)))
        dao.setLastDone(task.id, today)

        dao.untickAll(second.id)

        val tickedTasks = dao.getItems().first().filter { it.lastDone != null }
        assertEquals(listOf(otherTask), tickedTasks)
        assertEquals(listOf("First", "Second"), titles())
    }

    @Test
    fun newOrderIsSavedAndNewTasksComeLast() = runBlocking {
        dao.addItem(Item(id = 2, blockId = 2, text = "B"))
        dao.addItem(Item(id = 3, blockId = 2, text = "C"))
        suspend fun ids() = dao.getItems().first().map { it.id }
        assertEquals(listOf(1, 2, 3), ids())

        dao.saveOrder(second.id, listOf(3, 1, 2))
        assertEquals(listOf(3, 1, 2), ids())

        dao.addItem(Item(id = 4, blockId = 2, text = "D"))
        dao.addItem(Item(id = 5, blockId = 2, text = "E"))
        assertEquals(listOf(3, 1, 2, 4, 5), ids())
    }

    @Test
    fun undoPutsATaskBackInItsPlace() = runBlocking {
        dao.addItems(listOf(Item(id = 2, blockId = 2, text = "B"), Item(id = 3, blockId = 2, text = "C")))
        dao.saveOrder(second.id, listOf(3, 1, 2))
        val before = dao.getItems().first()

        dao.deleteItem(before[1])
        dao.addItem(before[1])

        assertEquals(before, dao.getItems().first())
    }

    @Test
    fun weekdaysAreSaved() = runBlocking {
        val days = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)
        dao.addBlock(Block(id = 3, title = "New"))
        dao.editBlock(3, "Workout", days)

        val saved = dao.getAllBlocks().first().associate { it.title to it.days }
        assertEquals(mapOf("First" to ALL_DAYS, "Second" to ALL_DAYS, "Workout" to days), saved)
    }

    @Test
    fun deletingAListDeletesItsTasks() = runBlocking {
        dao.deleteBlock(second)

        assertEquals(listOf("First"), titles())
        assertTrue(dao.getItems().first().isEmpty())
    }

    @Test
    fun failedImportChangesNothing() = runBlocking {
        val taskWithoutList = Item(id = 5, blockId = 99, text = "Lost")

        assertThrows(Exception::class.java) {
            runBlocking { dao.replaceEverything(emptyList(), listOf(taskWithoutList)) }
        }
        assertEquals(listOf("First", "Second"), titles())
        assertEquals(listOf(task), dao.getItems().first())
    }
}
