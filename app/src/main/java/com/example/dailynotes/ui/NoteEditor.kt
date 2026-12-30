package com.example.dailynotes.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.lifecycle.compose.LifecycleStartEffect
import com.example.dailynotes.data.MAX_NOTE_LENGTH
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

/** The note is saved when you stop typing for this long, in milliseconds. */
const val NOTE_SAVE_DELAY = 300L

/** One big text field. There is no save button, the text is saved by itself. */
@Composable
fun NoteEditor(note: String, onSave: (String) -> Unit) {
    val field = rememberTextFieldState(note)
    var savedText by remember { mutableStateOf(note) }

    // Only if it changed: a save moves the note to the top, and just opening it must not do that.
    fun saveIfChanged() {
        val text = field.text.toString()
        if (text != savedText) {
            onSave(text)
            savedText = text
        }
    }

    // snapshotFlow turns the text into a flow. collectLatest starts again at every key press
    // and drops the old wait, so only a real pause gets to the save.
    LaunchedEffect(Unit) {
        snapshotFlow { field.text.toString() }.collectLatest {
            delay(NOTE_SAVE_DELAY)
            saveIfChanged()
        }
    }

    // Leaving the note or the app: save now, don't wait for the pause.
    LifecycleStartEffect(Unit) {
        onStopOrDispose { saveIfChanged() }
    }

    TextField(
        state = field,
        placeholder = { Text("Write here") },
        inputTransformation = InputTransformation.maxLength(MAX_NOTE_LENGTH),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        // The panel around it is already the box, so the field itself is invisible.
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent
        ),
        modifier = Modifier.fillMaxSize()
    )
}
