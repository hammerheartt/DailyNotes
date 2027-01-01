package com.example.dailynotes.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.dailynotes.R
import com.example.dailynotes.data.BlockOrder

/** The row above the grid: the name of the tab on the left, the tools on the right. */
@Composable
fun ToolRow(
    title: String,
    order: BlockOrder,
    onOrderChange: (BlockOrder) -> Unit,
    isWide: Boolean,
    onSwitchView: () -> Unit,
    onOpenSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth().padding(start = 16.dp, top = 4.dp, end = 12.dp, bottom = 4.dp)
    ) {
        // weight: the title takes the free space and pushes the tools to the right.
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.weight(1f)
        )
        SortButton(order = order, onOrderChange = onOrderChange)
        // Shows the view that you get with a tap, not the one you have.
        if (isWide) {
            IconAction(R.drawable.ic_view_squares, "Show squares", onSwitchView)
        } else {
            IconAction(R.drawable.ic_view_wide, "Show full width", onSwitchView)
        }
        IconAction(R.drawable.ic_search, "Search", onOpenSearch)
    }
}

/** Opens a small menu with all orders. The current one has a check mark. */
@Composable
private fun SortButton(order: BlockOrder, onOrderChange: (BlockOrder) -> Unit) {
    var showMenu by remember { mutableStateOf(false) }

    // The menu opens next to the Box that it is in.
    Box {
        IconAction(R.drawable.ic_sort, "Sort", onClick = { showMenu = true })
        DropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false },
            shape = MaterialTheme.shapes.medium,
            // Lighter than the cards, so the menu stands out.
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        ) {
            for (choice in BlockOrder.entries) {
                DropdownMenuItem(
                    text = { Text(choice.label) },
                    trailingIcon = {
                        if (choice == order) {
                            Icon(painterResource(R.drawable.ic_check), contentDescription = "Selected")
                        }
                    },
                    onClick = {
                        showMenu = false
                        onOrderChange(choice)
                    }
                )
            }
        }
    }
}
