package com.example.dailynotes.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import java.time.DayOfWeek
import java.time.LocalDate

/** On the phone, because the JSON classes are a part of Android. No files, only text. */
@RunWith(AndroidJUnit4::class)
class BackupTest {
    @Test
    fun exportAndImportGiveTheSameData() {
        val blocks = listOf(
            Block(
                id = 1,
                title = "Morning \"quoted\"",
                updatedAt = 30,
                days = setOf(DayOfWeek.MONDAY, DayOfWeek.SUNDAY)
            ),
            Block(id = 2, title = "Paused", isActive = false, updatedAt = 20),
            Block(id = 3, title = "Empty note", tab = BlockTab.GENERAL, note = "", updatedAt = 10),
            Block(id = 4, title = "Note", tab = BlockTab.GENERAL, note = "Two\nlines", updatedAt = 5)
        )
        val items = listOf(
            // Not in the order of their ids, like after dragging.
            Item(id = 2, blockId = 1, text = "Done", lastDone = LocalDate.of(2026, 3, 1), position = 0),
            Item(id = 1, blockId = 1, text = "Not done", position = 1)
        )

        val result = parseBackup(Backup(blocks, items).toJson())

        assertEquals(blocks, result.blocks)
        assertEquals(items, result.items)
    }

    @Test
    fun oldVersion1FileStillWorks() {
        val result = parseBackup(file(version = 1, LIST_1))

        assertEquals(listOf(Block(id = 1, title = "Morning", updatedAt = 0)), result.blocks)
        assertEquals(listOf(Item(id = 7, blockId = 1, text = "Water", position = 0)), result.items)
    }

    @Test
    fun badFilesAreRefused() {
        val badFiles = listOf(
            "",
            "{}",
            file(version = 99, LIST_1),
            // The same list twice, so the same id twice.
            file(version = 2, "$LIST_1, $LIST_1"),
            file(version = 2, LIST_1.replace("DAILY", "WEEKLY")),
            // There is no weekday 8.
            file(version = 2, LIST_1.replace("\"isActive\"", "\"days\": \"18\", \"isActive\""))
        )
        for (text in badFiles) {
            assertThrows("Accepted: $text", Exception::class.java) { parseBackup(text) }
        }
    }

    private fun file(version: Int, lists: String) = """{"version": $version, "lists": [$lists]}"""
}

private const val LIST_1 =
    """{"id": 1, "title": "Morning", "tab": "DAILY", "isActive": true, "tasks": [{"id": 7, "text": "Water"}]}"""
