package com.example.dailynotes

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.lifecycle.lifecycleScope
import com.example.dailynotes.ui.theme.DailyNotesTheme
import kotlinx.coroutines.launch

/** Small window that Android opens when a widget is placed. */
class WidgetConfigActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val appWidgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        val result = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)

        // If the user leaves without choosing, the widget is not added.
        setResult(RESULT_CANCELED, result)

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        setContent {
            DailyNotesTheme {
                // The darker background makes the panel inside visible, like in the app.
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.background
                ) {
                    ChooseBlockScreen(
                        onChoose = { block ->
                            lifecycleScope.launch {
                                saveChoice(appWidgetId, block)
                                setResult(RESULT_OK, result)
                                finish()
                            }
                        },
                        modifier = Modifier.fillMaxWidth().padding(12.dp)
                    )
                }
            }
        }
    }

    private suspend fun saveChoice(appWidgetId: Int, block: Block) {
        val glanceId = GlanceAppWidgetManager(this).getGlanceIdBy(appWidgetId)
        updateAppWidgetState(this, glanceId) { it[WIDGET_BLOCK_ID] = block.id }
        BlockWidget().update(this, glanceId)
    }
}

@Composable
fun ChooseBlockScreen(onChoose: (Block) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val dao = remember { AppDatabase.get(context).blockDao() }
    val blocks by remember { dao.getAllBlocks() }.collectAsState(initial = emptyList())
    var tab by rememberSaveable { mutableStateOf(BlockTab.DAILY) }
    val tabBlocks = blocks.filter { it.isActive && it.tab == tab }

    Column(modifier = modifier) {
        Text(
            text = "Which list should the widget show?",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(12.dp)
        )
        TabBar(selected = tab, onSelect = { tab = it })

        // key: each tab starts at the top of its own list.
        key(tab) {
            // The height is fixed, so the window does not jump when the tab changes.
            // weight: on a low screen the list gets smaller instead of being cut off.
            Panel(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .padding(top = 12.dp)
                    .fillMaxWidth()
                    .height(320.dp)
            ) {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(12.dp)
                ) {
                    if (tabBlocks.isEmpty()) {
                        item {
                            Text(
                                text = "No lists here. Add one in the app first.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    items(tabBlocks, key = { it.id }) { block ->
                        ChooseBlockRow(title = block.title, onClick = { onChoose(block) })
                    }
                }
            }
        }
    }
}

@Composable
fun ChooseBlockRow(title: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = title,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        )
    }
}
