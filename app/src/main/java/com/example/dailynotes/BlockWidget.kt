package com.example.dailynotes

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.CheckBox
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import kotlinx.coroutines.flow.first
import java.time.LocalDate

val WIDGET_BLOCK_ID = intPreferencesKey("blockId")

class BlockWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = BlockWidget()
}

class BlockWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val dao = AppDatabase.get(context).blockDao()
        val firstBlocks = dao.getBlocks(BlockTab.DAILY).first()
        val firstItems = dao.getItems().first()

        provideContent {
            val blockId = currentState(WIDGET_BLOCK_ID)
            val blocks by remember { dao.getBlocks(BlockTab.DAILY) }.collectAsState(firstBlocks)
            val allItems by remember { dao.getItems() }.collectAsState(firstItems)

            GlanceTheme {
                WidgetContent(
                    block = blocks.find { it.id == blockId },
                    blockItems = allItems.filter { it.blockId == blockId },
                    today = LocalDate.now()
                )
            }
        }
    }
}

@Composable
fun WidgetContent(block: Block?, blockItems: List<Item>, today: LocalDate) {
    val textStyle = TextStyle(color = GlanceTheme.colors.onSurface)

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.widgetBackground)
            .padding(12.dp)
    ) {
        Text(
            text = block?.title ?: "Block not found",
            style = textStyle,
            maxLines = 1,
            modifier = GlanceModifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
                .clickable(actionStartActivity<MainActivity>())
        )

        if (block == null) {
            Text(text = "It was deleted.", style = textStyle)
        } else if (!block.isActive) {
            Text(text = "This block is not active.", style = textStyle)
        } else if (blockItems.isEmpty()) {
            Text(text = "No items yet.", style = textStyle)
        } else {
            LazyColumn {
                items(blockItems, itemId = { it.id.toLong() }) { item ->
                    CheckBox(
                        checked = item.isDoneOn(today),
                        onCheckedChange = null,
                        text = item.text,
                        style = textStyle,
                        modifier = GlanceModifier.fillMaxWidth().padding(vertical = 4.dp)
                    )
                }
            }
        }
    }
}
