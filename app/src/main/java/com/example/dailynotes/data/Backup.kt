package com.example.dailynotes.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/** Goes up if the file format changes. Version 1 had no notes, it can still be imported. */
private const val BACKUP_VERSION = 2

class Backup(val blocks: List<Block>, val items: List<Item>)

/** Saves everything from the database to the file. Returns false if it did not work. */
suspend fun exportBackup(context: Context, file: Uri): Boolean {
    val dao = AppDatabase.get(context).blockDao()
    val json = Backup(dao.getAllBlocks().first(), dao.getItems().first()).toJson()

    return withContext(Dispatchers.IO) {
        try {
            // "wt": write and truncate, so nothing is left of an older, longer file.
            context.contentResolver.openOutputStream(file, "wt")!!.use {
                it.write(json.toByteArray())
            }
            true
        } catch (_: Exception) {
            false
        }
    }
}

/** Only reads and checks the file, changes nothing. Returns null if it is not a good backup. */
suspend fun readBackup(context: Context, file: Uri): Backup? = withContext(Dispatchers.IO) {
    try {
        val json = context.contentResolver.openInputStream(file)!!.use {
            it.readBytes().decodeToString()
        }
        parseBackup(json)
    } catch (_: Exception) {
        null
    }
}

internal fun Backup.toJson(): String {
    val lists = JSONArray()
    for (block in blocks) {
        val tasks = JSONArray()
        for (item in items.filter { it.blockId == block.id }) {
            tasks.put(
                JSONObject()
                    .put("id", item.id)
                    .put("text", item.text)
                    // If the value is null, put leaves it out of the file. Same for note below.
                    .put("lastDone", item.lastDone?.toString())
            )
        }
        lists.put(
            JSONObject()
                .put("id", block.id)
                .put("title", block.title)
                .put("tab", block.tab.name)
                .put("isActive", block.isActive)
                .put("note", block.note)
                .put("updatedAt", block.updatedAt)
                .put("days", block.days.toText())
                .put("tasks", tasks)
        )
    }
    return JSONObject()
        .put("version", BACKUP_VERSION)
        .put("lists", lists)
        .toString(2)
}

/** Throws an exception if something is missing or wrong. */
internal fun parseBackup(text: String): Backup {
    val root = JSONObject(text)
    require(root.getInt("version") in 1..BACKUP_VERSION)

    val blocks = mutableListOf<Block>()
    val items = mutableListOf<Item>()

    val lists = root.getJSONArray("lists")
    for (i in 0 until lists.length()) {
        val list = lists.getJSONObject(i)
        val block = Block(
            id = list.getInt("id"),
            title = list.getString("title"),
            tab = BlockTab.valueOf(list.getString("tab")),
            isActive = list.getBoolean("isActive"),
            note = if (list.has("note")) list.getString("note") else null,
            // Older files don't have it. With 0 the lists keep their old order.
            updatedAt = if (list.has("updatedAt")) list.getLong("updatedAt") else 0,
            // Older files don't have it either. Then the list is for every day.
            days = if (list.has("days")) daysFromText(list.getString("days")) else ALL_DAYS
        )
        blocks.add(block)

        val tasks = list.getJSONArray("tasks")
        for (j in 0 until tasks.length()) {
            val task = tasks.getJSONObject(j)
            items.add(
                Item(
                    id = task.getInt("id"),
                    blockId = block.id,
                    text = task.getString("text"),
                    lastDone = if (task.has("lastDone")) {
                        LocalDate.parse(task.getString("lastDone"))
                    } else {
                        null
                    },
                    // The tasks are in the file in their order.
                    position = j
                )
            )
        }
    }

    // The database needs a different id for every list and every task.
    require(blocks.all { it.id > 0 } && blocks.distinctBy { it.id }.size == blocks.size)
    require(items.all { it.id > 0 } && items.distinctBy { it.id }.size == items.size)
    return Backup(blocks, items)
}
