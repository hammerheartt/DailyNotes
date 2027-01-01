package com.example.dailynotes.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog

/** The box of all small windows: title, content, and under it Cancel and the action button. */
@Composable
private fun SmallWindow(
    title: String,
    action: String,
    onAction: () -> Unit,
    onClose: () -> Unit,
    isActionEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    Dialog(onDismissRequest = onClose) {
        Surface(shape = MaterialTheme.shapes.large, modifier = Modifier.widthIn(max = 400.dp)) {
            Column(modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 8.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                content()
                Row(modifier = Modifier.align(Alignment.End).padding(top = 8.dp)) {
                    TextButton(onClick = onClose, shape = MaterialTheme.shapes.small) {
                        Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(
                        onClick = onAction,
                        enabled = isActionEnabled,
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(action)
                    }
                }
            }
        }
    }
}

/** Asks before something is deleted. action is the text of the button that does it. */
@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    action: String,
    onConfirm: () -> Unit,
    onClose: () -> Unit
) {
    SmallWindow(
        title = title,
        action = action,
        onAction = {
            onConfirm()
            onClose()
        },
        onClose = onClose
    ) {
        Text(
            text = text,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            // As wide as the window with a text field.
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * Asks for a name, for something new or to rename something. action is the text of the save button.
 * content is for more things to choose, under the text field.
 */
@Composable
fun NameDialog(
    title: String,
    maxLength: Int,
    onSave: (String) -> Unit,
    onClose: () -> Unit,
    currentName: String = "",
    action: String = "Save",
    isTaken: (String) -> Boolean = { false },
    autoFocus: Boolean = true,
    content: @Composable () -> Unit = {}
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
        if (autoFocus) focusRequester.requestFocus()
    }

    SmallWindow(
        title = title,
        action = action,
        onAction = { save() },
        onClose = onClose,
        isActionEnabled = canSave
    ) {
        TextField(
            state = field,
            placeholder = { Text("Name") },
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
            shape = MaterialTheme.shapes.small,
            colors = fieldColors(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
            // heightIn: lower than the 56dp that Material uses by default.
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 46.dp)
                .focusRequester(focusRequester)
        )
        content()
    }
}
