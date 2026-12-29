package com.example.dailynotes

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.lifecycleScope
import com.example.dailynotes.ui.theme.DailyNotesTheme
import kotlinx.coroutines.launch

/** Small window that the "+" button in the widget opens. */
class AddItemActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val blockId = intent.getIntExtra(BLOCK_ID.name, 0)
        if (blockId == 0) {
            finish()
            return
        }

        setContent {
            DailyNotesTheme {
                Surface(shape = MaterialTheme.shapes.large) {
                    AddRow(
                        label = "New item",
                        maxLength = MAX_ITEM_TEXT_LENGTH,
                        onAdd = { text -> addItem(blockId, text) },
                        modifier = Modifier.padding(12.dp),
                        autoFocus = true
                    )
                }
            }
        }
    }

    private fun addItem(blockId: Int, text: String) {
        lifecycleScope.launch {
            AppDatabase.get(this@AddItemActivity).blockDao()
                .addItem(Item(blockId = blockId, text = text))
            BlockWidget().updateAll(this@AddItemActivity)
            finish()
        }
    }
}
