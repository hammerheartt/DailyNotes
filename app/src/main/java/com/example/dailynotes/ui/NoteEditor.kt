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
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.example.dailynotes.data.MAX_NOTE_LENGTH
import kotlinx.coroutines.flow.drop

/** One big text field. There is no save button, every change is saved right away. */
@Composable
fun NoteEditor(note: String, onSave: suspend (String) -> Unit) {
    val field = rememberTextFieldState(note)

    // snapshotFlow turns the text into a flow, collect saves one version after the other.
    // If you type faster than it saves, it skips to the newest text.
    // drop(1): the first one is the text we just opened. Saving it would move the note to the top.
    LaunchedEffect(Unit) {
        snapshotFlow { field.text.toString() }.drop(1).collect { onSave(it) }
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
