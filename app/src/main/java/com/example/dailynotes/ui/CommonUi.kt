package com.example.dailynotes.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.dailynotes.R
import com.example.dailynotes.data.Item

/** The rounded box behind a list of rows or a note. */
@Composable
fun Panel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(shape = MaterialTheme.shapes.medium, modifier = modifier) {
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
    return onAnyTouch { focusManager.clearFocus() }
}

/** Runs action when a finger touches anything here. The touch still does its normal job. */
@Composable
fun Modifier.onAnyTouch(action: () -> Unit): Modifier {
    // pointerInput keeps running, so without this it would only know the first action.
    val currentAction by rememberUpdatedState(action)
    return pointerInput(Unit) {
        awaitEachGesture {
            // Initial: we see the touch before the buttons inside do, and we don't use it up.
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            currentAction()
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
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(horizontal = 4.dp)
        )
        actions()
    }
}

/** No line under the text field, because the field is a box with round corners. */
@Composable
fun fieldColors() = TextFieldDefaults.colors(
    focusedIndicatorColor = Color.Transparent,
    unfocusedIndicatorColor = Color.Transparent,
    errorIndicatorColor = Color.Transparent
)

/**
 * Looks like a row of the list: "+" above the checkboxes, and the text above the names of the tasks.
 * It has no box of its own. Add appears only when there is something to add.
 */
@Composable
fun AddRow(
    hint: String,
    maxLength: Int,
    onAdd: (String) -> Unit,
    modifier: Modifier = Modifier,
    autoFocus: Boolean = false
) {
    var newText by rememberSaveable { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val colors = MaterialTheme.colorScheme
    val textStyle = MaterialTheme.typography.bodyLarge

    LaunchedEffect(Unit) {
        if (autoFocus) focusRequester.requestFocus()
    }

    fun add() {
        val text = newText.trim()
        if (text.isNotEmpty()) {
            onAdd(text)
            newText = ""
        }
    }

    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        // The text field without any look. TextField has its own spaces, they would not fit the tasks.
        BasicTextField(
            value = newText,
            onValueChange = { newText = it.take(maxLength) },
            singleLine = true,
            textStyle = textStyle.copy(color = colors.onSurface),
            cursorBrush = SolidColor(colors.primary),
            // The Done key on the keyboard does the same as the Add button.
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = { add() }),
            modifier = Modifier.weight(1f).focusRequester(focusRequester),
            // What is drawn around the typed text (innerField). A tap on the "+" is a tap on the field.
            decorationBox = { innerField ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(R.drawable.ic_add),
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        if (newText.isEmpty()) {
                            Text(text = hint, style = textStyle, color = colors.onSurfaceVariant)
                        }
                        innerField()
                    }
                }
            }
        )
        if (newText.isNotBlank()) {
            TextButton(
                onClick = {
                    add()
                    focusRequester.requestFocus()
                    // For when the field has focus, but the keyboard was closed with Back.
                    keyboard?.show()
                },
                shape = MaterialTheme.shapes.small
            ) {
                Text("Add")
            }
        }
    }
}

/**
 * compact: a smaller row with one line of text, for the cards. There only the checkbox ticks,
 * so a tap on the text goes to the card and opens the list. Otherwise the whole row ticks.
 * isEnabled = false: grey and can't be ticked, for a free day. On a card the checkbox then
 * opens the list too, like the rest of the card.
 */
@Composable
fun ItemRow(
    item: Item,
    isDone: Boolean,
    onDoneChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    compact: Boolean = false,
    isEnabled: Boolean = true
) {
    val colors = MaterialTheme.colorScheme

    // No ripple, and a plain icon instead of Checkbox, because Checkbox always animates.
    val tickOnTap = if (compact && !isEnabled) {
        // A disabled toggleable would still catch the tap, and the card would not open.
        Modifier
    } else {
        Modifier.toggleable(
            value = isDone,
            enabled = isEnabled,
            interactionSource = null,
            indication = null,
            role = Role.Checkbox,
            onValueChange = onDoneChange
        )
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = if (compact) modifier else modifier.then(tickOnTap)
    ) {
        Icon(
            painter = painterResource(if (isDone) R.drawable.ic_checked else R.drawable.ic_unchecked),
            // For screen readers. Only the checkbox on a card needs it, elsewhere the text is read.
            contentDescription = if (compact && isEnabled) item.text else null,
            tint = when {
                !isEnabled -> colors.outline
                isDone -> colors.primary
                else -> colors.onSurfaceVariant
            },
            modifier = if (compact) {
                // tickOnTap is first, so the space around the icon ticks too.
                tickOnTap
                    .padding(start = 10.dp, top = 7.dp, end = 8.dp, bottom = 7.dp)
                    .size(16.dp)
            } else {
                Modifier.padding(12.dp)
            }
        )
        Text(
            text = item.text,
            color = if (isEnabled) colors.onSurface else colors.outline,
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
