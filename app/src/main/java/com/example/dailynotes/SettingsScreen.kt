package com.example.dailynotes

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
                    "This file is not a DailyNotes backup. Nothing was changed."
                } else {
                    ""
                }
            }
        }
    }

    BackHandler { onBack() }

    Column(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(8.dp)
        ) {
            IconAction(R.drawable.ic_back, "Back", onBack)
            Text(
                text = "Settings",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        Panel(modifier = Modifier.padding(horizontal = 12.dp)) {
            SettingsRow("Export", "Save all lists and tasks to a file") {
                saveFile.launch("dailynotes-${LocalDate.now()}.json")
            }
            SettingsRow("Import", "Replace everything with the data from a file") {
                // Some phones don't know the .json type, so allow plain text and unknown files too.
                openFile.launch(
                    arrayOf("application/json", "text/*", "application/octet-stream")
                )
            }
            SettingsRow("Delete everything", "Delete all lists and tasks") {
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
        ConfirmDialog(
            text = "This deletes everything you have now and puts in the data from the file " +
                "(lists: ${backup.blocks.size}, tasks: ${backup.items.size}).",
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
            text = "This deletes all lists and tasks in both tabs. " +
                "Only an exported file can bring them back.",
            action = "Delete",
            onConfirm = {
                onDeleteEverything()
                message = "Everything was deleted."
            },
            onClose = { askDelete = false }
        )
    }
}

@Composable
private fun SettingsRow(title: String, description: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Text(text = title, style = MaterialTheme.typography.titleMedium)
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ConfirmDialog(
    text: String,
    action: String,
    onConfirm: () -> Unit,
    onClose: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Are you sure?") },
        text = { Text(text) },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm()
                    onClose()
                }
            ) {
                Text(action)
            }
        },
        dismissButton = {
            TextButton(onClick = onClose) {
                Text("Cancel")
            }
        }
    )
}
