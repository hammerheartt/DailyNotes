package com.example.dailynotes.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.dailynotes.data.Backup
import com.example.dailynotes.data.exportBackup
import com.example.dailynotes.data.readBackup
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onImport: (Backup) -> Unit,
    onDeleteEverything: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var message by remember { mutableStateOf("") }
    var backupToImport by remember { mutableStateOf<Backup?>(null) }
    var askDelete by remember { mutableStateOf(false) }

    // Android's own "save file" and "open file" windows. file is null if the user goes back.
    val saveFile = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { file ->
        if (file != null) {
            scope.launch {
                message = if (exportBackup(context, file)) "Exported." else "Could not save the file."
            }
        }
    }
    val openFile = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { file ->
        if (file != null) {
            scope.launch {
                backupToImport = readBackup(context, file)
                message = if (backupToImport == null) {
                    "Not a DailyNotes backup."
                } else {
                    ""
                }
            }
        }
    }

    BackHandler { onBack() }

    Column(modifier = modifier) {
        ScreenHeader(title = "Settings", onBack = onBack, modifier = Modifier.padding(bottom = 8.dp))

        Panel(modifier = Modifier.padding(horizontal = 12.dp)) {
            SettingsRow("Export") {
                saveFile.launch("dailynotes-${LocalDate.now()}.json")
            }
            RowLine(Modifier.padding(horizontal = 20.dp))
            SettingsRow("Import") {
                // Some phones don't know the .json type, so allow plain text and unknown files too.
                openFile.launch(
                    arrayOf("application/json", "text/*", "application/octet-stream")
                )
            }
            RowLine(Modifier.padding(horizontal = 20.dp))
            SettingsRow("Delete everything", color = MaterialTheme.colorScheme.error) {
                askDelete = true
            }
        }

        Text(
            text = message,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 32.dp, vertical = 12.dp)
        )
    }

    backupToImport?.let { backup ->
        val (notes, lists) = backup.blocks.partition { it.isNote }
        ConfirmDialog(
            title = "Replace everything?",
            text = "In the file: ${lists.size} lists, ${backup.items.size} tasks, ${notes.size} notes.",
            action = "Replace",
            onConfirm = {
                onImport(backup)
                message = "Imported."
            },
            onClose = { backupToImport = null }
        )
    }

    if (askDelete) {
        ConfirmDialog(
            title = "Delete everything?",
            text = "This can't be undone.",
            action = "Delete",
            onConfirm = {
                onDeleteEverything()
                message = ""
            },
            onClose = { askDelete = false }
        )
    }
}

@Composable
private fun SettingsRow(
    title: String,
    color: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = color,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 16.dp)
    )
}
