package com.example.dailynotes

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
            hint = "New list",
            maxLength = MAX_BLOCK_TITLE_LENGTH,
            onAdd = onAddBlock,
            isTaken = { name -> blocks.hasTitle(name, tab) },
            modifier = Modifier.padding(12.dp)
        )

        Panel(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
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
}

@Composable
fun InactiveBar(count: Int, isOpen: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.padding(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 16.dp, top = 8.dp, end = 8.dp, bottom = 8.dp)
        ) {
            Text(text = "Paused ($count)", modifier = Modifier.weight(1f))
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_down),
                    contentDescription = if (isOpen) "Hide" else "Show",
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 4.dp)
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
    val cardColor = MaterialTheme.colorScheme.surfaceVariant

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        // 8dp here + 4dp around each card = 12dp from the edge of the panel.
        contentPadding = PaddingValues(8.dp),
        modifier = modifier
    ) {
        items(blocks, key = { it.id }) { block ->
            val blockItems = allItems.filter { it.blockId == block.id }
            val previewItems = blockItems.take(PREVIEW_ITEM_COUNT)
            val hasMore = blockItems.size > PREVIEW_ITEM_COUNT

            Card(
                onClick = { onOpenBlock(block) },
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = cardColor,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier.padding(4.dp).height(156.dp)
            ) {
                Text(
                    text = block.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, top = 12.dp, end = 12.dp, bottom = 4.dp)
                )
                for (item in previewItems) {
                    val isFaded = hasMore && item == previewItems.last()
                    ItemRow(
                        item = item,
                        isDone = block.isDone(item, today),
                        onDoneChange = { isChecked -> onDoneChange(item, isChecked) },
                        compact = true,
                        modifier = if (isFaded) Modifier.fadeOut(cardColor) else Modifier
                    )
                }
            }
        }
    }
}

/** Draws the content, then covers it with color: nothing at the top, fully covered at the bottom. */
private fun Modifier.fadeOut(color: Color): Modifier = drawWithContent {
    drawContent()
    drawRect(Brush.verticalGradient(listOf(color.copy(alpha = 0f), color)))
}
