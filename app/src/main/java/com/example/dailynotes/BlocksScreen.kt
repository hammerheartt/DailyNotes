package com.example.dailynotes

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (activeBlocks, inactiveBlocks) = blocks.partition { it.isActive }

    // BoxWithConstraints tells how much space there is (maxHeight).
    BoxWithConstraints(modifier = modifier) {
        val halfHeight = maxHeight / 2

        Column {
            Row(modifier = Modifier.padding(start = 12.dp, top = 12.dp, end = 8.dp, bottom = 12.dp)) {
                AddRow(
                    hint = "New list",
                    maxLength = MAX_BLOCK_TITLE_LENGTH,
                    onAdd = onAddBlock,
                    isTaken = { name -> blocks.hasTitle(name, tab) },
                    modifier = Modifier.weight(1f)
                )
                // The field is 56dp high and the icon 40dp, so 8dp puts it in the middle.
                Box(modifier = Modifier.padding(start = 4.dp, top = 8.dp)) {
                    IconAction(R.drawable.ic_settings, "Settings", onOpenSettings)
                }
            }

            // weight: takes all the space that the Paused panel leaves free.
            Panel(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
                BlockGrid(
                    blocks = activeBlocks,
                    allItems = allItems,
                    today = today,
                    onOpenBlock = onOpenBlock,
                    onDoneChange = onDoneChange,
                    modifier = Modifier.fillMaxSize()
                )
            }

            if (tab == BlockTab.DAILY) {
                // As high as its content, but never more than half of the screen.
                Panel(
                    modifier = Modifier
                        .padding(start = 12.dp, top = 12.dp, end = 12.dp)
                        .heightIn(max = halfHeight)
                ) {
                    InactiveBar(
                        count = inactiveBlocks.size,
                        isOpen = showInactive,
                        onClick = { onShowInactiveChange(!showInactive) }
                    )

                    if (showInactive && inactiveBlocks.isEmpty()) {
                        Text(
                            text = "No paused lists.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 20.dp, top = 4.dp, bottom = 16.dp)
                        )
                    } else if (showInactive) {
                        BlockGrid(
                            blocks = inactiveBlocks,
                            allItems = allItems,
                            today = today,
                            onOpenBlock = onOpenBlock,
                            onDoneChange = onDoneChange
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun InactiveBar(count: Int, isOpen: Boolean, onClick: () -> Unit) {
    // No own shape or space around it: the panel gives it the round corners.
    Surface(onClick = onClick, contentColor = MaterialTheme.colorScheme.onSurfaceVariant) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 20.dp, top = 8.dp, end = 8.dp, bottom = 8.dp)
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
