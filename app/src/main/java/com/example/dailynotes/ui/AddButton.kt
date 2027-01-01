package com.example.dailynotes.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.dailynotes.R
import com.example.dailynotes.data.MAX_BLOCK_TITLE_LENGTH

/** Free space that a list needs at its end, so the button does not cover the last row. */
val ADD_BUTTON_SPACE = 76.dp

/**
 * The round "+" in the bottom right corner of its area. It asks for the name in a small window.
 * With canAddNote it first shows two choices in the same corner: list or note.
 * showChoices lives in MainScreen, because a touch on the bottom bar must close them too.
 */
@Composable
fun AddButton(
    canAddNote: Boolean,
    showChoices: Boolean,
    onShowChoicesChange: (Boolean) -> Unit,
    isTaken: (String) -> Boolean,
    onAdd: (title: String, isNote: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var showDialog by rememberSaveable { mutableStateOf(false) }
    var isNote by rememberSaveable { mutableStateOf(false) }

    fun askName(forNote: Boolean) {
        isNote = forNote
        onShowChoicesChange(false)
        showDialog = true
    }

    Box(contentAlignment = Alignment.BottomEnd, modifier = modifier) {
        BackHandler(enabled = showChoices) { onShowChoicesChange(false) }
        // Darkens the lists. A tap anywhere next to the choices closes them.
        AnimatedVisibility(
            visible = showChoices,
            enter = fadeIn(fastAnimation()),
            exit = fadeOut(fastAnimation())
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.7f))
                    .clickable(
                        interactionSource = null,
                        indication = null,
                        onClickLabel = "Close",
                        onClick = { onShowChoicesChange(false) }
                    )
            )
        }
        CornerVisibility(visible = showChoices) {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(16.dp)
            ) {
                ChoiceButton(R.drawable.ic_checked, "New list") { askName(forNote = false) }
                ChoiceButton(R.drawable.ic_note, "New note") { askName(forNote = true) }
            }
        }
        CornerVisibility(visible = !showChoices) {
            FloatingActionButton(
                onClick = { if (canAddNote) onShowChoicesChange(true) else askName(forNote = false) },
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.padding(16.dp).size(52.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_add),
                    contentDescription = if (canAddNote) "New list or note" else "New list",
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }

    if (showDialog) {
        NameDialog(
            title = if (isNote) "New note" else "New list",
            maxLength = MAX_BLOCK_TITLE_LENGTH,
            onSave = { title -> onAdd(title, isNote) },
            onClose = { showDialog = false },
            action = "Add",
            isTaken = isTaken
        )
    }
}

/** Grows out of the bottom right corner, and shrinks back into it. */
@Composable
private fun CornerVisibility(visible: Boolean, content: @Composable () -> Unit) {
    val corner = TransformOrigin(1f, 1f)
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(fastAnimation()) + scaleIn(fastAnimation(), 0.7f, corner),
        exit = fadeOut(fastAnimation()) + scaleOut(fastAnimation(), 0.7f, corner)
    ) {
        content()
    }
}

@Composable
private fun ChoiceButton(@DrawableRes icon: Int, text: String, onClick: () -> Unit) {
    ExtendedFloatingActionButton(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        // Screen readers read only the icon here, this button hides its text from them.
        icon = { Icon(painterResource(icon), contentDescription = text, Modifier.size(20.dp)) },
        text = { Text(text) },
        modifier = Modifier.height(48.dp)
    )
}
