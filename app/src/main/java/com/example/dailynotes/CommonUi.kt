package com.example.dailynotes

import androidx.annotation.DrawableRes
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** The big rounded box that holds the cards or the tasks. */
@Composable
fun Panel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(shape = RoundedCornerShape(24.dp), modifier = modifier) {
        Column(content = content)
    }
}

/**
 * Any touch here closes the keyboard, and still does its normal job (tick, scroll, open).
 * Put it on everything around a text field, but not on the field itself.
 */
@Composable
fun Modifier.closeKeyboardOnTouch(): Modifier {
    val focusManager = LocalFocusManager.current
    return pointerInput(focusManager) {
        awaitEachGesture {
            // Initial: we see the touch before the buttons inside do, and we don't use it up.
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            focusManager.clearFocus()
        }
    }
}

/** Thin line between two rows of a list. */
@Composable
fun RowLine(modifier: Modifier = Modifier) {
    HorizontalDivider(modifier = modifier, thickness = 1.dp)
}

@Composable
fun IconAction(@DrawableRes icon: Int, description: String, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(40.dp)) {
        Icon(
            painter = painterResource(icon),
            contentDescription = description,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

/** The top row of a screen: back arrow, title, and icons on the right (actions). */
@Composable
fun ScreenHeader(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.padding(start = 8.dp, top = 8.dp, end = 8.dp)
    ) {
        IconAction(R.drawable.ic_back, "Back", onBack)
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(horizontal = 4.dp)
        )
        actions()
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

/** No line under the text field, because the field is a pill. */
@Composable
private fun pillFieldColors() = TextFieldDefaults.colors(
    focusedIndicatorColor = Color.Transparent,
    unfocusedIndicatorColor = Color.Transparent,
    errorIndicatorColor = Color.Transparent
)

/** A pill with a text field and the Add button inside. */
@Composable
fun AddRow(
    hint: String,
    maxLength: Int,
    onAdd: (String) -> Unit,
    modifier: Modifier = Modifier,
    autoFocus: Boolean = false,
    isTaken: (String) -> Boolean = { false },
    leadingIcon: (@Composable () -> Unit)? = null
) {
    var newText by rememberSaveable { mutableStateOf("") }
    val showTaken = isTaken(newText.trim())
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) {
        if (autoFocus) focusRequester.requestFocus()
    }

    fun add() {
        val text = newText.trim()
        if (text.isNotEmpty() && !showTaken) {
            onAdd(text)
            newText = ""
        }
    }

    TextField(
        value = newText,
        onValueChange = { newText = it.take(maxLength) },
        placeholder = { Text(hint) },
        leadingIcon = leadingIcon,
        trailingIcon = {
            Button(
                onClick = {
                    add()
                    focusRequester.requestFocus()
                    // For when the field has focus, but the keyboard was closed with Back.
                    keyboard?.show()
                },
                enabled = !showTaken,
                modifier = Modifier.padding(end = 8.dp)
            ) {
                Text("Add")
            }
        },
        singleLine = true,
        isError = showTaken,
        supportingText = if (showTaken) {
            { Text("This name already exists") }
        } else {
            null
        },
        // The Done key on the keyboard does the same as the Add button.
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Done
        ),
        keyboardActions = KeyboardActions(onDone = { add() }),
        shape = CircleShape,
        colors = pillFieldColors(),
        modifier = modifier.fillMaxWidth().focusRequester(focusRequester)
    )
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
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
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

/** compact: a smaller row with one line of text, for the cards. */
@Composable
fun ItemRow(
    item: Item,
    isDone: Boolean,
    onDoneChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    compact: Boolean = false
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        // No ripple, and a plain icon instead of Checkbox, because Checkbox always animates.
        modifier = modifier.toggleable(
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
            modifier = if (compact) {
                Modifier.padding(horizontal = 10.dp, vertical = 8.dp).size(20.dp)
            } else {
                Modifier.padding(12.dp)
            }
        )
        Text(
            text = item.text,
            style = if (compact) {
                MaterialTheme.typography.bodyMedium
            } else {
                MaterialTheme.typography.bodyLarge
            },
            maxLines = if (compact) 1 else Int.MAX_VALUE,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(
                    end = if (compact) 10.dp else 0.dp,
                    top = if (compact) 0.dp else 12.dp,
                    bottom = if (compact) 0.dp else 12.dp
                )
        )
        if (onEdit != null) {
            IconAction(R.drawable.ic_edit, "Edit task", onEdit)
        }
        if (onDelete != null) {
            IconAction(R.drawable.ic_delete, "Delete task", onDelete)
        }
    }
}
