package com.example.dailynotes

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.time.LocalDate

const val PREVIEW_ITEM_COUNT = 3

@Composable
fun BlocksScreen(
    tab: BlockTab,
    blocks: List<Block>,
    allItems: List<Item>,
    today: LocalDate,
    showInactive: Boolean,
    onShowInactiveChange: (Boolean) -> Unit,
    onAddBlock: (String) -> Unit,
    onOpenBlock: (Block) -> Unit,
    onDoneChange: (Item, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val (activeBlocks, inactiveBlocks) = blocks.partition { it.isActive }

    Column(modifier = modifier) {
        AddRow(
            label = "New list",
            maxLength = MAX_BLOCK_TITLE_LENGTH,
            onAdd = onAddBlock,
            isTaken = { name -> blocks.hasTitle(name, tab) }
        )

        BlockGrid(
            blocks = activeBlocks,
            allItems = allItems,
            today = today,
            onOpenBlock = onOpenBlock,
            onDoneChange = onDoneChange,
            modifier = Modifier.weight(1f)
        )

        if (tab == BlockTab.DAILY) {
            InactiveBar(
                count = inactiveBlocks.size,
                isOpen = showInactive,
                onClick = { onShowInactiveChange(!showInactive) }
            )

            if (showInactive) {
                BlockGrid(
                    blocks = inactiveBlocks,
                    allItems = allItems,
                    today = today,
                    onOpenBlock = onOpenBlock,
                    onDoneChange = onDoneChange,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun InactiveBar(count: Int, isOpen: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.padding(4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text(text = "Paused ($count)", modifier = Modifier.weight(1f))
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surface) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_down),
                    contentDescription = if (isOpen) "Hide" else "Show",
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .rotate(if (isOpen) 0f else 180f)
                )
            }
        }
    }
}

@Composable
fun BlockGrid(
    blocks: List<Block>,
    allItems: List<Item>,
    today: LocalDate,
    onOpenBlock: (Block) -> Unit,
    onDoneChange: (Item, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyVerticalGrid(columns = GridCells.Fixed(2), modifier = modifier) {
        items(blocks, key = { it.id }) { block ->
            val blockItems = allItems.filter { it.blockId == block.id }
            val hiddenCount = blockItems.size - PREVIEW_ITEM_COUNT

            Card(
                onClick = { onOpenBlock(block) },
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier.padding(4.dp).height(240.dp)
            ) {
                Text(
                    text = block.title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(12.dp)
                )
                for (item in blockItems.take(PREVIEW_ITEM_COUNT)) {
                    ItemRow(
                        item = item,
                        isDone = block.isDone(item, today),
                        onDoneChange = { isChecked -> onDoneChange(item, isChecked) },
                        maxLines = 1
                    )
                }
                if (hiddenCount > 0) {
                    Text(text = "+$hiddenCount more", modifier = Modifier.padding(12.dp))
                }
            }
        }
    }
}
