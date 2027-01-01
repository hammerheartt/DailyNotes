package com.example.dailynotes.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.dailynotes.data.Block
import com.example.dailynotes.data.MAX_BLOCK_TITLE_LENGTH
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

/** Changes the name and the weekdays of a Daily list. */
@Composable
fun EditListDialog(
    block: Block,
    isTaken: (String) -> Boolean,
    onSave: (title: String, days: Set<DayOfWeek>) -> Unit,
    onClose: () -> Unit
) {
    var days by remember { mutableStateOf(block.days) }

    NameDialog(
        title = "Edit list",
        currentName = block.title,
        maxLength = MAX_BLOCK_TITLE_LENGTH,
        onSave = { title -> onSave(title, days) },
        onClose = onClose,
        isTaken = isTaken,
        // Often you only want to change the days, and then the keyboard is in the way.
        autoFocus = false
    ) {
        DayButtons(days = days, onDaysChange = { days = it })
    }
}

/**
 * Seven small buttons, Monday to Sunday. The weekend stands a bit apart and has its own grey.
 * The last day that is on can't be turned off.
 */
@Composable
private fun DayButtons(days: Set<DayOfWeek>, onDaysChange: (Set<DayOfWeek>) -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.closeKeyboardOnTouch().fillMaxWidth().padding(top = 12.dp)
    ) {
        for (day in DayOfWeek.entries) {
            val isOn = day in days
            val isWeekend = day >= DayOfWeek.SATURDAY
            val colors = MaterialTheme.colorScheme
            val onColor = if (isWeekend) colors.tertiary else colors.primary

            if (day == DayOfWeek.SATURDAY) Spacer(Modifier.width(4.dp))

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(if (isOn) onColor else colors.surfaceVariant)
                    .toggleable(
                        value = isOn,
                        interactionSource = null,
                        indication = null,
                        role = Role.Checkbox,
                        onValueChange = {
                            val newDays = if (isOn) days - day else days + day
                            if (newDays.isNotEmpty()) onDaysChange(newDays)
                        }
                    )
                    // Screen readers get the full name.
                    .semantics {
                        contentDescription = day.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
                    }
            ) {
                Text(
                    // SHORT is "Mon", and two letters are enough.
                    text = day.getDisplayName(TextStyle.SHORT, Locale.ENGLISH).take(2),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isOn) colors.onPrimary else colors.onSurfaceVariant
                )
            }
        }
    }
}
