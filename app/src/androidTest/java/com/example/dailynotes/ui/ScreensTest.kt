package com.example.dailynotes.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.example.dailynotes.data.ALL_DAYS
import com.example.dailynotes.data.Block
import com.example.dailynotes.data.BlockOrder
import com.example.dailynotes.data.BlockTab
import com.example.dailynotes.data.Item
import com.example.dailynotes.data.search
import com.example.dailynotes.data.sortedFor
import com.example.dailynotes.ui.theme.DailyNotesTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.DayOfWeek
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
    private var opened: Block? = null
    private var isDeleted = false
    private var edited: Pair<String, Set<DayOfWeek>>? = null
    private var isSearchOpen = false
    private var isWide by mutableStateOf(false)
    private var showAddChoices by mutableStateOf(false)
    private var order by mutableStateOf(BlockOrder.CHANGED)
    private val messageBar = SnackbarHostState()

    private fun setDone(item: Item, isDone: Boolean) {
        val newItem = item.copy(lastDone = if (isDone) today else null)
        items = items.map { if (it.id == item.id) newItem else it }
    }

    private fun showGrid(tab: BlockTab = BlockTab.DAILY, days: Set<DayOfWeek> = ALL_DAYS) = compose.setContent {
        DailyNotesTheme {
            BlocksScreen(
                tab = tab,
                blocks = listOf(morning.copy(tab = tab, days = days)),
                allItems = items,
                today = today,
                showPaused = false,
                onShowPausedChange = {},
                order = order,
                onOrderChange = { order = it },
                isWide = isWide,
                onSwitchView = { isWide = !isWide },
                onOpenSearch = { isSearchOpen = true },
                showAddChoices = showAddChoices,
                onShowAddChoicesChange = { showAddChoices = it },
                onAddBlock = { title, isNote -> addedNames.add(if (isNote) "note $title" else title) },
                onOpenBlock = { opened = it },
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
                    onAddItem = { addedNames.add(it) },
                    onDoneChange = ::setDone,
                    onUntickAll = { items = items.map { it.copy(lastDone = null) } },
                    onRenameItem = { _, _ -> },
                    onDeleteItem = { item -> items = items - item },
                    onRestoreItem = { item -> items = (items + item).sortedBy { it.id } },
                    onNewOrder = { ids -> items = items.sortedBy { ids.indexOf(it.id) } },
                    onSaveNote = {},
                    isTitleTaken = { false },
                    onEditBlock = { title, days -> edited = title to days },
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

        compose.onNodeWithContentDescription("One").performClick()
        compose.onNodeWithText("1/4").assertIsDisplayed()
    }

    @Test
    fun onACardOnlyTheCheckboxTicksAndTheTextOpensTheList() {
        showGrid()
        val checkbox = compose.onNodeWithContentDescription("Two")
        val box = checkbox.fetchSemanticsNode().boundsInRoot

        checkbox.performClick().assertIsOn()
        assertEquals(null, opened)

        // On the name of the task, right of its checkbox.
        compose.onRoot().performTouchInput { click(Offset(box.right + box.width, box.center.y)) }
        checkbox.assertIsOn()
        assertEquals(morning, opened)
    }

    @Test
    fun takenNameCanNotBeAdded() {
        showGrid()

        compose.onNodeWithContentDescription("New list").performClick()
        compose.onNode(hasSetTextAction()).performTextInput("morning")
        compose.onNodeWithText("This name already exists").assertIsDisplayed()
        compose.onNodeWithText("Add").assertIsNotEnabled()

        compose.onNode(hasSetTextAction()).performTextInput(" 2")
        compose.onNodeWithText("Add").performClick()
        assertEquals(listOf("morning 2"), addedNames)
        compose.onNode(hasSetTextAction()).assertDoesNotExist()
    }

    @Test
    fun plusInGeneralAsksForListOrNote() {
        showGrid(BlockTab.GENERAL)
        val plus = compose.onNodeWithContentDescription("New list or note")

        plus.performClick()
        plus.assertDoesNotExist()
        compose.onNodeWithContentDescription("New note").performClick()
        compose.onNode(hasSetTextAction()).performTextInput("Ideas")
        // The Done key works like the Add button.
        compose.onNode(hasSetTextAction()).performImeAction()

        plus.performClick()
        compose.onNodeWithContentDescription("New list").performClick()
        compose.onNode(hasSetTextAction()).performTextInput("Shopping")
        compose.onNodeWithText("Add").performClick()

        assertEquals(listOf("note Ideas", "Shopping"), addedNames)
    }

    @Test
    fun tapNextToTheChoicesOnlyClosesThem() {
        showGrid(BlockTab.GENERAL)

        compose.onNodeWithContentDescription("New list or note").performClick()
        val newNote = compose.onNodeWithContentDescription("New note").assertIsDisplayed()
        // On top of a task, which must not be ticked.
        val task = compose.onNodeWithContentDescription("One").fetchSemanticsNode().boundsInRoot.center
        compose.onRoot().performTouchInput { click(task) }

        newNote.assertDoesNotExist()
        assertTrue(items.all { it.lastDone == null })
    }

    @Test
    fun toolsAboveTheGridCloseTheChoicesToo() {
        showGrid(BlockTab.GENERAL)

        compose.onNodeWithContentDescription("New list or note").performClick()
        compose.onNodeWithContentDescription("New note").assertIsDisplayed()
        compose.onNodeWithContentDescription("Sort").performClick()

        compose.onNodeWithContentDescription("New note").assertDoesNotExist()
        // The touch still does its normal job.
        compose.onNodeWithText("Last changed").assertIsDisplayed()
    }

    @Test
    fun newTaskIsAddedInTheFirstRowOfTheList() {
        showList()
        val field = compose.onNode(hasSetTextAction())
        // Add is there only when there is something to add.
        compose.onNodeWithText("Add").assertDoesNotExist()
        field.performTextInput("  ")
        compose.onNodeWithText("Add").assertDoesNotExist()

        field.performTextInput("Five")
        compose.onNodeWithText("Add").performClick()
        // The field is empty again and ready for the next one.
        compose.onNodeWithText("New task").assertIsDisplayed()
        field.assertIsFocused()

        field.performTextInput("Six")
        field.performImeAction()
        assertEquals(listOf("Five", "Six"), addedNames)
    }

    @Test
    fun tapOnATaskClosesTheKeyboard() {
        showList()
        val field = compose.onNode(hasSetTextAction())

        // On the "+", left of the text.
        field.performTouchInput { click(Offset(height / 2f, centerY)) }
        field.assertIsFocused()
        compose.onNodeWithText("Two").performClick()
        field.assertIsNotFocused()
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

    /** In a short list there is free space under the last task. The dragged one must not go there. */
    @Test
    fun draggedTaskStaysBetweenTheFirstAndTheLast() {
        showList()
        val first = placeOf("One").y
        val last = placeOf("Four").y
        // While a task is held, every frame asks for the next one, so the test must not wait for the end.
        compose.mainClock.autoAdvance = false

        fun holdAt(distance: Float) {
            compose.onRoot().performTouchInput { moveBy(Offset(0f, distance)) }
            compose.mainClock.advanceTimeBy(1000)
        }

        compose.onRoot().performTouchInput {
            down(Offset(centerX, first + 20))
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
            move()
        }
        holdAt(5000f)
        // Not exactly the same, because the held task is a bit bigger.
        assertEquals(last, placeOf("One").y, 10f)

        holdAt(-9000f)
        assertEquals(first, placeOf("One").y, 10f)

        compose.onRoot().performTouchInput { up() }
        finishAnimation()
        assertEquals(listOf("One", "Two", "Three", "Four"), items.map { it.text })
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
    fun weekdaysAreChosenInTheEditWindow() {
        showList()
        compose.onNodeWithContentDescription("Edit list").performClick()

        compose.onNodeWithContentDescription("Tuesday").assertIsOn().performClick().assertIsOff()
        compose.onNodeWithContentDescription("Sunday").performClick()
        compose.onNodeWithContentDescription("Sunday").performClick().assertIsOn()
        compose.onNodeWithText("Save").performClick()

        assertEquals("Morning" to ALL_DAYS - DayOfWeek.TUESDAY, edited)
    }

    @Test
    fun oneWeekdayAlwaysStaysOn() {
        showList(morning.copy(days = setOf(DayOfWeek.FRIDAY)))
        compose.onNodeWithContentDescription("Edit list").performClick()

        compose.onNodeWithContentDescription("Monday").assertIsOff()
        compose.onNodeWithContentDescription("Friday").performClick().assertIsOn()
    }

    @Test
    fun cardOnAFreeDayCanOnlyBeOpened() {
        // today is a Sunday.
        showGrid(days = setOf(DayOfWeek.FRIDAY))
        compose.onNodeWithText("Nothing today").assertIsDisplayed()

        // On the grey checkbox, which is left of the name of the task.
        val name = compose.onNodeWithText("One", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val toCheckbox = with(compose.density) { 16.dp.toPx() }
        compose.onRoot().performTouchInput { click(Offset(name.left - toCheckbox, name.center.y)) }

        assertTrue(items.all { it.lastDone == null })
        assertEquals(morning.id, opened?.id)
    }

    @Test
    fun openListOnAFreeDayCanBeChangedButNotTicked() {
        showList(morning.copy(days = setOf(DayOfWeek.FRIDAY)))
        compose.onNodeWithText("Nothing today").assertIsDisplayed()

        compose.onNodeWithText("One").assertIsNotEnabled().performClick()
        assertTrue(items.all { it.lastDone == null })

        drag("One", rows = 2f)
        compose.waitForIdle()
        assertEquals(listOf("Two", "Three", "One", "Four"), items.map { it.text })

        compose.onAllNodesWithContentDescription("Delete task")[0].performClick()
        compose.onNodeWithText("Two").assertDoesNotExist()
    }

    @Test
    fun generalListHasNoWeekdays() {
        showList(morning.copy(tab = BlockTab.GENERAL))
        compose.onNodeWithContentDescription("Edit list").performClick()

        compose.onNodeWithText("Rename list").assertIsDisplayed()
        compose.onNodeWithContentDescription("Monday").assertDoesNotExist()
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
    fun gridKeepsItsPlaceUntilAnotherCardIsFirst() {
        var blocks by mutableStateOf((1..30).map { Block(id = it, title = "List $it") })
        var tab by mutableStateOf(BlockTab.DAILY)
        var isGridShown by mutableStateOf(true)
        compose.setContent {
            val saved = rememberSaveableStateHolder()
            DailyNotesTheme {
                if (isGridShown) {
                    saved.KeepTab(tab) {
                        BlocksScreen(
                            tab = tab,
                            blocks = blocks,
                            allItems = emptyList(),
                            today = today,
                            showPaused = false,
                            onShowPausedChange = {},
                            order = order,
                            onOrderChange = {},
                            isWide = false,
                            onSwitchView = {},
                            onOpenSearch = {},
                            showAddChoices = false,
                            onShowAddChoicesChange = {},
                            onAddBlock = { _, _ -> },
                            onOpenBlock = {},
                            onDoneChange = { _, _ -> }
                        )
                    }
                }
            }
        }
        // Switching the tab first matters: Compose must not reuse the screen of the other tab.
        compose.waitForIdle()
        tab = BlockTab.GENERAL
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(20)

        // Like opening a list and going back.
        isGridShown = false
        compose.onNodeWithText("List 21").assertDoesNotExist()
        isGridShown = true
        compose.onNodeWithText("List 21").assertIsDisplayed()

        // Each tab has its own place.
        tab = BlockTab.DAILY
        compose.onNodeWithText("List 1").assertIsDisplayed()
        tab = BlockTab.GENERAL
        compose.onNodeWithText("List 21").assertIsDisplayed()

        blocks = listOf(Block(id = 31, title = "New")) + blocks
        compose.onNodeWithText("New").assertIsDisplayed()

        // Another order goes to the top, even if the first card stays the same.
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(20)
        order = BlockOrder.NAME
        compose.onNodeWithText("New").assertIsDisplayed()
    }

    private fun placeOf(text: String) =
        compose.onNodeWithText(text).fetchSemanticsNode().positionInRoot

    /** Makes the change and stops the clock in the middle of the animation. */
    private fun stopInTheMiddleOf(change: () -> Unit) {
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        compose.runOnUiThread(change)
        compose.mainClock.advanceTimeBy(ANIMATION_MILLIS / 2L)
    }

    private fun finishAnimation() {
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun tasksSlideWhenOneIsDeleted() {
        showList()
        val start = placeOf("Two").y

        stopInTheMiddleOf { items = items.drop(1) }
        val middle = placeOf("Two").y
        finishAnimation()
        val end = placeOf("Two").y

        assertTrue("$start, $middle, $end", middle < start && middle > end)
        compose.onNodeWithText("One").assertDoesNotExist()
    }

    @Test
    fun cardsSlideWhenOneIsAddedButNotWhenSorted() {
        var blocks by mutableStateOf(listOf(Block(id = 1, title = "Work"), Block(id = 2, title = "Food")))
        compose.setContent {
            DailyNotesTheme {
                BlockGrid(blocks, emptyMap(), today, order, isWide = false, onOpenBlock = {}, onDoneChange = { _, _ -> })
            }
        }
        val start = placeOf("Work").x

        stopInTheMiddleOf { blocks = listOf(Block(id = 3, title = "New")) + blocks }
        val middle = placeOf("Work").x
        finishAnimation()
        val end = placeOf("Work").x
        assertTrue("$start, $middle, $end", middle > start && middle < end)

        // Food goes from the second row to the first place. It must be there at once.
        stopInTheMiddleOf {
            order = BlockOrder.NAME
            blocks = blocks.sortedFor(order)
        }
        val sorting = placeOf("Food").y
        finishAnimation()
        // Not exactly the same, because of the tiny zoom.
        assertEquals(placeOf("Food").y, sorting, 60f)
    }

    @Test
    fun sortMenuMarksTheOrderAndChangesIt() {
        showGrid()
        val sort = compose.onNodeWithContentDescription("Sort")

        sort.performClick()
        compose.onNode(hasText("Last changed") and hasContentDescription("Selected")).assertIsDisplayed()
        compose.onNodeWithText("Name").performClick()
        compose.onNodeWithText("Name").assertDoesNotExist()
        assertEquals(BlockOrder.NAME, order)

        sort.performClick()
        compose.onNode(hasText("Name") and hasContentDescription("Selected")).assertIsDisplayed()
    }

    @Test
    fun viewButtonSwitchesBetweenSquaresAndFullWidth() {
        showGrid()
        // The texts of a card belong to the card.
        fun cardWidth() = compose.onNodeWithText("One").fetchSemanticsNode().size.width
        val inSquare = cardWidth()

        compose.onNodeWithContentDescription("Show full width").performClick()
        compose.waitForIdle()
        assertTrue(cardWidth() > inSquare * 1.5)
        compose.onNodeWithText("Four").assertDoesNotExist()
        compose.onNodeWithContentDescription("One").performClick().assertIsOn()

        compose.onNodeWithContentDescription("Show squares").performClick()
        compose.waitForIdle()
        assertEquals(inSquare, cardWidth())
    }

    @Test
    fun searchButtonAboveTheGridOpensSearch() {
        showGrid()

        compose.onNodeWithContentDescription("Search").performClick()
        assertTrue(isSearchOpen)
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
