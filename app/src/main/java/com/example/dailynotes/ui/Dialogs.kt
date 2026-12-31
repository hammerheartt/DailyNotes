package com.example.dailynotes.ui

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization

/** Asks before something is deleted. action is the text of the button that does it. */
@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    action: String,
    onConfirm: () -> Unit,
    onClose: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm()
                    onClose()
                }
            ) {
                Text(action)
            }
        },
        dismissButton = {
            TextButton(onClick = onClose) {
                Text("Cancel")
            }
        }
    )
}

/** Asks for a name, for something new or to rename something. action is the text of the save button. */
@Composable
fun NameDialog(
    title: String,
    maxLength: Int,
    onSave: (String) -> Unit,
    onClose: () -> Unit,
    currentName: String = "",
    action: String = "Save",
    isTaken: (String) -> Boolean = { false }
) {
    val field = rememberTextFieldState(currentName)
    val newName = field.text.toString().trim()
    val showTaken = isTaken(newName)
    val canSave = newName.isNotEmpty() && !showTaken
    val focusRequester = remember { FocusRequester() }

    fun save() {
        onSave(newName)
        onClose()
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(title) },
        text = {
            TextField(
                state = field,
                inputTransformation = InputTransformation.maxLength(maxLength),
                lineLimits = TextFieldLineLimits.SingleLine,
                // The Done key on the keyboard does the same as the save button.
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done
                ),
                onKeyboardAction = { if (canSave) save() },
                isError = showTaken,
                supportingText = if (showTaken) {
                    { Text("This name already exists") }
                } else {
                    null
                },
                shape = CircleShape,
                colors = pillFieldColors(),
                modifier = Modifier.focusRequester(focusRequester)
            )
        },
        confirmButton = {
            TextButton(enabled = canSave, onClick = { save() }) {
                Text(action)
            }
        },
        dismissButton = {
            TextButton(onClick = onClose) {
                Text("Cancel")
            }
        }
    )
}
