package com.example.dailynotes.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import com.example.dailynotes.data.Block
import com.example.dailynotes.data.BlockTab
import com.example.dailynotes.data.Item
import com.example.dailynotes.data.search
import com.example.dailynotes.ui.theme.DailyNotesTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

/** Shows one screen with made-up data and taps on it. No database. */
class ScreensTest {
    @get:Rule
    val compose = createComposeRule()

    private val today = LocalDate.of(2026, 3, 1)
    private val morning = Block(id = 1, title = "Morning")
    private var items by mutableStateOf(
        listOf("One", "Two", "Three", "Four").mapIndexed { i, text ->
            Item(id = i + 1, blockId = 1, text = text)
        }
    )
    private val addedNames = mutableListOf<String>()
    private var isDeleted = false
    private val messageBar = SnackbarHostState()

    private fun setDone(item: Item, isDone: Boolean) {
        val newItem = item.copy(lastDone = if (isDone) today else null)
        items = items.map { if (it.id == item.id) newItem else it }
    }

    private fun showGrid() = compose.setContent {
        DailyNotesTheme {
            BlocksScreen(
                tab = morning.tab,
                blocks = listOf(morning),
                allItems = items,
                today = today,
                showPaused = false,
                onShowPausedChange = {},
                onAddBlock = { title, _ -> addedNames.add(title) },
                onOpenBlock = {},
                onDoneChange = ::setDone
            )
        }
    }

    private fun showList(block: Block = morning) = compose.setContent {
        DailyNotesTheme {
            Column {
                BlockScreen(
                    block = block,
                    blockItems = items,
                    today = today,
                    onBack = {},
                    onAddItem = {},
                    onDoneChange = ::setDone,
                    onUntickAll = { items = items.map { it.copy(lastDone = null) } },
                    onRenameItem = { _, _ -> },
                    onDeleteItem = { item -> items = items - item },
                    onRestoreItem = { item -> items = (items + item).sortedBy { it.id } },
                    onNewOrder = { ids -> items = items.sortedBy { ids.indexOf(it.id) } },
                    onSaveNote = {},
                    isTitleTaken = { false },
                    onRenameBlock = {},
                    onActiveChange = {},
                    onDeleteBlock = { isDeleted = true },
                    messageBar = messageBar,
                    modifier = Modifier.weight(1f)
                )
                SnackbarHost(messageBar)
            }
        }
    }

    @Test
    fun cardShowsOnlyThreeTasks() {
        showGrid()

        compose.onNodeWithText("Three").assertIsDisplayed()
        compose.onNodeWithText("Four").assertDoesNotExist()
    }

    @Test
    fun counterCountsAllTasksAndChangesWithATick() {
        showGrid()
        compose.onNodeWithText("0/4").assertIsDisplayed()

        compose.onNodeWithText("One").performClick()
        compose.onNodeWithText("1/4").assertIsDisplayed()
    }

    @Test
    fun takenNameCanNotBeAdded() {
        showGrid()

        compose.onNode(hasSetTextAction()).performTextInput("morning")
        compose.onNodeWithText("This name already exists").assertIsDisplayed()
        compose.onNodeWithText("Add").assertIsNotEnabled()

        compose.onNode(hasSetTextAction()).performTextInput(" 2")
        compose.onNodeWithText("Add").performClick()
        assertEquals(listOf("morning 2"), addedNames)
    }

    @Test
    fun tapOnTheTextTicksTheTask() {
        showList()

        compose.onNodeWithText("Two").assertIsOff().performClick()
        compose.onNodeWithText("Two").assertIsOn().performClick()
        compose.onNodeWithText("Two").assertIsOff()
    }

    @Test
    fun undoBringsTheTaskBackWithItsTick() {
        showList()
        compose.onNodeWithText("Two").performClick()
        val before = items

        compose.onAllNodesWithContentDescription("Delete task")[1].performClick()
        compose.onNodeWithText("Two").assertDoesNotExist()

        compose.onNodeWithText("Undo").performClick()
        compose.onNodeWithText("Two").assertIsOn()
        assertEquals(before, items)
    }

    @Test
    fun undoIsForTheLastDeletedTask() {
        showList()

        compose.onAllNodesWithContentDescription("Delete task")[0].performClick()
        compose.onAllNodesWithContentDescription("Delete task")[0].performClick()
        compose.onNodeWithText("Undo").performClick()

        compose.onNodeWithText("One").assertDoesNotExist()
        compose.onNodeWithText("Two").assertIsDisplayed()
    }

    @Test
    fun untickAllIsShownOnlyWhenSomethingIsTicked() {
        showList(morning.copy(tab = BlockTab.GENERAL))
        val untickAll = compose.onNodeWithContentDescription("Untick all")
        untickAll.assertDoesNotExist()

        compose.onNodeWithText("One").performClick()
        compose.onNodeWithText("Two").performClick()
        untickAll.performClick()
        compose.onNodeWithText("Untick").performClick()

        compose.onNodeWithText("One").assertIsOff()
        compose.onNodeWithText("Two").assertIsOff()
        untickAll.assertDoesNotExist()
    }

    @Test
    fun dailyListHasNoUntickAll() {
        showList()
        compose.onNodeWithText("One").performClick()

        compose.onNodeWithText("One").assertIsOn()
        compose.onNodeWithContentDescription("Untick all").assertDoesNotExist()
    }

    /** Holds the task and drags it by this many rows. Negative is up. */
    private fun drag(text: String, rows: Float) = compose.onNodeWithText(text).performTouchInput {
        down(center)
        advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
        repeat(20) { moveBy(Offset(0f, height * rows / 20)) }
        // Time for the list to scroll and to swap the last rows.
        repeat(20) { move() }
        up()
    }

    @Test
    fun draggingChangesTheOrderAndTicksNothing() {
        showList()

        drag("One", rows = 2f)
        compose.waitForIdle()
        assertEquals(listOf("Two", "Three", "One", "Four"), items.map { it.text })

        drag("Four", rows = -10f)
        compose.waitForIdle()
        assertEquals(listOf("Four", "Two", "Three", "One"), items.map { it.text })
        assertTrue(items.all { it.lastDone == null })
    }

    @Test
    fun holdingWithoutMovingChangesNothing() {
        showList()
        val before = items

        drag("Two", rows = 0f)
        compose.waitForIdle()

        assertEquals(before, items)
    }

    @Test
    fun deleteAsksFirst() {
        showList()

        compose.onNodeWithContentDescription("Delete list").performClick()
        compose.onNodeWithText("Cancel").performClick()
        assertFalse(isDeleted)

        compose.onNodeWithContentDescription("Delete list").performClick()
        compose.onNodeWithText("Delete").performClick()
        assertTrue(isDeleted)
    }

    @Test
    fun searchShowsResultsWhileTypingAndOpensThem() {
        var query by mutableStateOf("")
        var opened: Block? = null
        compose.setContent {
            DailyNotesTheme {
                SearchScreen(
                    query = query,
                    onQueryChange = { query = it },
                    results = search(query, listOf(morning), items),
                    onOpenBlock = { opened = it },
                    onBack = {}
                )
            }
        }
        compose.onNodeWithText("Nothing found.").assertDoesNotExist()

        compose.onNode(hasSetTextAction()).performTextInput("thr")
        compose.onNodeWithText("Three", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Morning", substring = true).performClick()
        assertEquals(morning, opened)

        compose.onNode(hasSetTextAction()).performTextReplacement("xyz")
        compose.onNodeWithText("Morning", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Nothing found.").assertIsDisplayed()
    }
}
