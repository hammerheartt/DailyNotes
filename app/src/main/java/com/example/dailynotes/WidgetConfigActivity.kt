package com.example.dailynotes

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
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
                Surface(shape = MaterialTheme.shapes.large) {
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
    val activeBlocks = blocks.filter { it.isActive }

    Column(modifier = modifier) {
        Text(
            text = if (activeBlocks.isEmpty()) {
                "No lists to show. Add one in the app first."
            } else {
                "Which list should the widget show?"
            },
            modifier = Modifier.padding(12.dp)
        )
        // fill = false: a short list keeps the window small, a long one scrolls.
        LazyColumn(modifier = Modifier.weight(1f, fill = false)) {
            for (tab in BlockTab.entries) {
                val tabBlocks = activeBlocks.filter { it.tab == tab }
                if (tabBlocks.isNotEmpty()) {
                    item {
                        Text(
                            text = tab.label,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    items(tabBlocks, key = { it.id }) { block ->
                        TextButton(onClick = { onChoose(block) }) {
                            Text(block.title)
                        }
                    }
                }
            }
        }
    }
}
