package com.example.dailynotes

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable
fun AddRow(
    label: String,
    maxLength: Int,
    onAdd: (String) -> Unit,
    modifier: Modifier = Modifier,
    autoFocus: Boolean = false,
    isTaken: (String) -> Boolean = { false }
) {
    var newText by remember { mutableStateOf("") }
    val showTaken = isTaken(newText.trim())
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        if (autoFocus) focusRequester.requestFocus()
    }

    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        TextField(
            value = newText,
            onValueChange = { newText = it.take(maxLength) },
            label = { Text(label) },
            singleLine = true,
            isError = showTaken,
            supportingText = if (showTaken) {
                { Text("This name already exists") }
            } else {
                null
            },
            modifier = Modifier.weight(1f).focusRequester(focusRequester)
        )
        Button(
            enabled = !showTaken,
            onClick = {
                val text = newText.trim()
                if (text.isNotEmpty()) {
                    onAdd(text)
                    newText = ""
                }
            }
        ) {
            Text("Add")
        }
    }
}

@Composable
fun RenameDialog(
    title: String,
    currentName: String,
    maxLength: Int,
    onRename: (String) -> Unit,
    onClose: () -> Unit,
    isTaken: (String) -> Boolean = { false }
) {
    val field = rememberTextFieldState(currentName)
    val newName = field.text.toString().trim()
    val showTaken = isTaken(newName)
    val focusRequester = remember { FocusRequester() }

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
                isError = showTaken,
                supportingText = if (showTaken) {
                    { Text("This name already exists") }
                } else {
                    null
                },
                modifier = Modifier.focusRequester(focusRequester)
            )
        },
        confirmButton = {
            TextButton(
                enabled = newName.isNotEmpty() && !showTaken,
                onClick = {
                    onRename(newName)
                    onClose()
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onClose) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun ItemRow(
    item: Item,
    isDone: Boolean,
    onDoneChange: (Boolean) -> Unit,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    maxLines: Int = Int.MAX_VALUE
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        // No ripple, and a plain icon instead of Checkbox, because Checkbox always animates.
        modifier = Modifier.toggleable(
            value = isDone,
            interactionSource = null,
            indication = null,
            role = Role.Checkbox,
            onValueChange = onDoneChange
        )
    ) {
        Icon(
            painter = painterResource(if (isDone) R.drawable.ic_checked else R.drawable.ic_unchecked),
            contentDescription = null,
            tint = if (isDone) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(12.dp)
        )
        Text(
            text = item.text,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (onEdit != null) {
            TextButton(onClick = onEdit) {
                Text("Edit")
            }
        }
        if (onDelete != null) {
            TextButton(onClick = onDelete) {
                Text("Delete")
            }
        }
    }
}
