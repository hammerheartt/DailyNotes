package com.example.dailynotes.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.dailynotes.R
import com.example.dailynotes.data.Block
import com.example.dailynotes.data.BlockOrder
import com.example.dailynotes.data.BlockTab
import com.example.dailynotes.data.Item
import com.example.dailynotes.data.hasTitle
import java.time.LocalDate

const val PREVIEW_ITEM_COUNT = 3

@Composable
fun BlocksScreen(
    tab: BlockTab,
    blocks: List<Block>,
    allItems: List<Item>,
    today: LocalDate,
    showPaused: Boolean,
    onShowPausedChange: (Boolean) -> Unit,
    order: BlockOrder,
    onOrderChange: (BlockOrder) -> Unit,
    isWide: Boolean,
    onSwitchView: () -> Unit,
    onOpenSearch: () -> Unit,
    showAddChoices: Boolean,
    onShowAddChoicesChange: (Boolean) -> Unit,
    onAddBlock: (title: String, isNote: Boolean) -> Unit,
    onOpenBlock: (Block) -> Unit,
    onDoneChange: (Item, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val (activeBlocks, pausedBlocks) = blocks.partition { it.isActive }
    // Block id -> its items. Made once, so not every card has to search through all items.
    val itemsByBlock = remember(allItems) { allItems.groupBy { it.blockId } }

    // BoxWithConstraints tells how much space there is (maxHeight).
    BoxWithConstraints(modifier = modifier) {
        val halfHeight = maxHeight / 2

        Column {
            // Outside of the grid, so it stays visible while the grid scrolls.
            ToolRow(
                order = order,
                onOrderChange = onOrderChange,
                isWide = isWide,
                onSwitchView = onSwitchView,
                onOpenSearch = onOpenSearch,
                modifier = Modifier.onAnyTouch { onShowAddChoicesChange(false) }
            )

            // weight: takes all the space that the other parts leave free.
            Box(modifier = Modifier.weight(1f)) {
                Panel(modifier = Modifier.padding(horizontal = 12.dp)) {
                    BlockGrid(
                        blocks = activeBlocks,
                        itemsByBlock = itemsByBlock,
                        today = today,
                        order = order,
                        isWide = isWide,
                        onOpenBlock = onOpenBlock,
                        onDoneChange = onDoneChange,
                        spaceAtEnd = ADD_BUTTON_SPACE,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                // Drawn over the grid. Only General can have notes.
                AddButton(
                    canAddNote = tab == BlockTab.GENERAL,
                    showChoices = showAddChoices,
                    onShowChoicesChange = onShowAddChoicesChange,
                    isTaken = { name -> blocks.hasTitle(name, tab) },
                    onAdd = onAddBlock,
                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp)
                )
            }

            if (tab == BlockTab.DAILY) {
                // As high as its content, but never more than half of the screen.
                Panel(
                    modifier = Modifier
                        .padding(start = 12.dp, top = 12.dp, end = 12.dp)
                        .heightIn(max = halfHeight)
                ) {
                    PausedBar(
                        count = pausedBlocks.size,
                        isOpen = showPaused,
                        onClick = { onShowPausedChange(!showPaused) }
                    )

                    // Top: the first cards stay under the bar while the panel opens and closes.
                    AnimatedVisibility(
                        visible = showPaused,
                        enter = expandVertically(fastAnimation(), Alignment.Top) + fadeIn(fastAnimation()),
                        exit = shrinkVertically(fastAnimation(), Alignment.Top) + fadeOut(fastAnimation())
                    ) {
                        if (pausedBlocks.isEmpty()) {
                            Text(
                                text = "No paused lists.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 20.dp, top = 4.dp, bottom = 16.dp)
                            )
                        } else {
                            BlockGrid(
                                blocks = pausedBlocks,
                                itemsByBlock = itemsByBlock,
                                today = today,
                                order = order,
                                isWide = isWide,
                                onOpenBlock = onOpenBlock,
                                onDoneChange = onDoneChange
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PausedBar(count: Int, isOpen: Boolean, onClick: () -> Unit) {
    val arrowAngle by animateFloatAsState(if (isOpen) 0f else 180f, fastAnimation())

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
                        .rotate(arrowAngle)
                )
            }
        }
    }
}

/**
 * isWide: one card per row, as high as its content. Otherwise two per row, all the same size.
 * blocks are already sorted. order is only needed to scroll to the top and animate when it changes.
 */
@Composable
fun BlockGrid(
    blocks: List<Block>,
    itemsByBlock: Map<Int, List<Item>>,
    today: LocalDate,
    order: BlockOrder,
    isWide: Boolean,
    onOpenBlock: (Block) -> Unit,
    onDoneChange: (Item, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    spaceAtEnd: Dp = 8.dp
) {
    val cardColor = MaterialTheme.colorScheme.surfaceVariant
    val gridState = rememberLazyGridState()

    // Without this the grid stays on the card it was showing, and a new first card is hidden above.
    // The last top is saved, so coming back from a list or search does not scroll.
    val top = Pair(order, blocks.firstOrNull()?.id)
    var lastTop by rememberSaveable { mutableStateOf(top) }
    // SideEffect and request: it scrolls in the same frame that shows the new order, not one later.
    SideEffect {
        if (top != lastTop) {
            lastTop = top
            gridState.requestScrollToItem(0)
        }
    }

    // Another order or view pops in as a whole, then the cards must not slide too.
    // So sliding is off in the one frame where the look changes.
    val look = Pair(order, isWide)
    var lastLook by remember { mutableStateOf(look) }
    val canSlide = look == lastLook
    LaunchedEffect(look) { lastLook = look }

    LazyVerticalGrid(
        columns = GridCells.Fixed(if (isWide) 1 else 2),
        state = gridState,
        // 8dp here + 4dp around each card = 12dp from the edge of the panel.
        contentPadding = PaddingValues(start = 8.dp, top = 8.dp, end = 8.dp, bottom = spaceAtEnd),
        modifier = modifier.popIn(key = look)
    ) {
        items(blocks, key = { it.id }) { block ->
            val blockItems = itemsByBlock[block.id].orEmpty()
            val previewItems = blockItems.take(PREVIEW_ITEM_COUNT)
            val hasMore = blockItems.size > PREVIEW_ITEM_COUNT

            Card(
                onClick = { onOpenBlock(block) },
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = cardColor,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier
                    .then(
                        if (canSlide) {
                            Modifier.animateItem(
                                fadeInSpec = fastAnimation(),
                                placementSpec = fastAnimation(),
                                fadeOutSpec = fastAnimation()
                            )
                        } else {
                            Modifier
                        }
                    )
                    .padding(4.dp)
                    .then(if (isWide) Modifier else Modifier.height(132.dp))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, top = 12.dp, end = 12.dp, bottom = 4.dp)
                ) {
                    Text(
                        text = block.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                    // Notes have no tasks, so they get no counter either.
                    if (blockItems.isNotEmpty()) {
                        Text(
                            text = block.counter(blockItems, today),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 6.dp)
                        )
                    }
                }
                if (!block.note.isNullOrEmpty()) {
                    NotePreview(block.note, cardColor)
                }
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
                if (isWide) Spacer(Modifier.height(8.dp))
            }
        }
    }
}

/** The first lines of a note. They fade out if there is more text. */
@Composable
private fun NotePreview(note: String, cardColor: Color) {
    var hasMore by remember { mutableStateOf(false) }

    Text(
        text = note,
        style = MaterialTheme.typography.bodyMedium,
        maxLines = 5,
        onTextLayout = { hasMore = it.hasVisualOverflow },
        modifier = Modifier
            .padding(horizontal = 12.dp)
            .drawWithContent {
                drawContent()
                if (hasMore) drawFade(cardColor, start = 0.5f)
            }
    )
}

private fun Modifier.fadeOut(color: Color): Modifier = drawWithContent {
    drawContent()
    drawFade(color, start = 0f)
}

/**
 * Covers what is already drawn with color: nothing at start, fully covered at the bottom.
 * start is a part of the height: 0 is the top, 0.5 the middle.
 */
private fun DrawScope.drawFade(color: Color, start: Float) {
    drawRect(Brush.verticalGradient(start to color.copy(alpha = 0f), 1f to color))
}
