package com.example.dailynotes

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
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
import java.time.LocalDate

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
fun ItemRow(
    item: Item,
    today: LocalDate,
    onDoneChange: (Boolean) -> Unit,
    onDelete: (() -> Unit)? = null,
    maxLines: Int = Int.MAX_VALUE
) {
    val isDone = item.isDoneOn(today)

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
        if (onDelete != null) {
            TextButton(onClick = onDelete) {
                Text("Delete")
            }
        }
    }
}
