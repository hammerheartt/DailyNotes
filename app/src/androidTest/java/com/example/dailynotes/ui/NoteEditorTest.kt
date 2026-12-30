package com.example.dailynotes.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performTextInput
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** The test moves the clock by hand (mainClock), so it does not depend on how fast the phone is. */
class NoteEditorTest {
    @get:Rule
    val compose = createComposeRule()

    private val saved = mutableListOf<String>()
    private var isOpen by mutableStateOf(true)

    private fun openNote() {
        compose.setContent {
            if (isOpen) NoteEditor(note = "Old", onSave = { saved.add(it) })
        }
        compose.mainClock.advanceTimeBy(NOTE_SAVE_DELAY * 2)
        compose.mainClock.autoAdvance = false
    }

    private fun type(text: String) {
        compose.onNode(hasSetTextAction()).performTextInput(text)
        compose.mainClock.advanceTimeBy(NOTE_SAVE_DELAY / 3)
    }

    @Test
    fun savesOnceWhenTypingStops() {
        openNote()
        type(" a")
        type("b")
        type("c")
        assertEquals(emptyList<String>(), saved)

        compose.mainClock.advanceTimeBy(NOTE_SAVE_DELAY * 2)
        assertEquals(listOf("Old abc"), saved)
    }

    @Test
    fun leavingSavesRightAway() {
        openNote()
        type(" text")
        isOpen = false
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()

        assertEquals(listOf("Old text"), saved)
    }

    @Test
    fun onlyOpeningSavesNothing() {
        openNote()
        isOpen = false
        compose.mainClock.advanceTimeBy(NOTE_SAVE_DELAY * 2)

        assertEquals(emptyList<String>(), saved)
    }
}
