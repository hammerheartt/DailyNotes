package com.example.dailynotes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.text.style.TextOverflow
import java.time.LocalDate

@Composable
fun AddRow(
    label: String,
    maxLength: Int,
    onAdd: (String) -> Unit,
    modifier: Modifier = Modifier,
    autoFocus: Boolean = false
) {
    var newText by remember { mutableStateOf("") }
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
            modifier = Modifier.weight(1f).focusRequester(focusRequester)
        )
        Button(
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
        modifier = Modifier.clickable { onDoneChange(!isDone) }
    ) {
        Checkbox(
            checked = isDone,
            onCheckedChange = onDoneChange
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
