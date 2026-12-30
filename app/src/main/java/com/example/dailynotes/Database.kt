package com.example.dailynotes

import android.content.Context
import androidx.room3.ColumnTypeConverter
import androidx.room3.ColumnTypeConverters
import androidx.room3.Dao
import androidx.room3.Database
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.room3.Transaction
import androidx.room3.migration.Migration
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/** Every change of a block or its items also sets updatedAt. Only ticking (setLastDone) does not. */
@Dao
interface BlockDao {
    /** The last changed block comes first. */
    @Query("SELECT * FROM Block ORDER BY updatedAt DESC, id")
    fun getAllBlocks(): Flow<List<Block>>

    @Query("SELECT * FROM Item ORDER BY id")
    fun getItems(): Flow<List<Item>>

    @Insert
    suspend fun addBlock(block: Block)

    @Query("UPDATE Block SET updatedAt = :now WHERE id = :blockId")
    suspend fun markUpdated(blockId: Int, now: Long = System.currentTimeMillis())

    @Transaction
    suspend fun setActive(blockId: Int, isActive: Boolean) {
        saveActive(blockId, isActive)
        markUpdated(blockId)
    }

    @Transaction
    suspend fun renameBlock(blockId: Int, title: String) {
        saveTitle(blockId, title)
        markUpdated(blockId)
    }

    @Transaction
    suspend fun setNote(blockId: Int, note: String) {
        saveNote(blockId, note)
        markUpdated(blockId)
    }

    @Delete
    suspend fun deleteBlock(block: Block)

    @Transaction
    suspend fun addItem(item: Item) {
        addItems(listOf(item))
        markUpdated(item.blockId)
    }

    @Transaction
    suspend fun renameItem(item: Item, text: String) {
        saveText(item.id, text)
        markUpdated(item.blockId)
    }

    @Query("UPDATE Item SET lastDone = :lastDone WHERE id = :itemId")
    suspend fun setLastDone(itemId: Int, lastDone: LocalDate?)

    @Transaction
    suspend fun deleteItem(item: Item) {
        removeItem(item)
        markUpdated(item.blockId)
    }

    // Only for the functions above, because these do not set updatedAt.

    @Query("UPDATE Block SET isActive = :isActive WHERE id = :blockId")
    suspend fun saveActive(blockId: Int, isActive: Boolean)

    @Query("UPDATE Block SET title = :title WHERE id = :blockId")
    suspend fun saveTitle(blockId: Int, title: String)

    @Query("UPDATE Block SET note = :note WHERE id = :blockId")
    suspend fun saveNote(blockId: Int, note: String)

    @Query("UPDATE Item SET text = :text WHERE id = :itemId")
    suspend fun saveText(itemId: Int, text: String)

    @Delete
    suspend fun removeItem(item: Item)

    // For import and "Delete everything"

    @Insert
    suspend fun addBlocks(blocks: List<Block>)

    @Insert
    suspend fun addItems(items: List<Item>)

    /** The items go too, because each item belongs to a block (CASCADE in Models.kt). */
    @Query("DELETE FROM Block")
    suspend fun deleteEverything()

    /** Transaction: all three steps work, or nothing changes. */
    @Transaction
    suspend fun replaceEverything(blocks: List<Block>, items: List<Item>) {
        deleteEverything()
        addBlocks(blocks)
        addItems(items)
    }
}

class DateConverter {
    @ColumnTypeConverter
    fun dateToText(date: LocalDate?): String? = date?.toString()

    @ColumnTypeConverter
    fun textToDate(text: String?): LocalDate? = text?.let { LocalDate.parse(it) }
}

/** Version 2: a block can be a text note. Old blocks get null, so they stay lists. */
private val MIGRATION_1_2 = Migration(1, 2) { connection ->
    connection.execSQL("ALTER TABLE Block ADD COLUMN note TEXT")
}

/** Version 3: blocks remember when they were changed. Old blocks get 0, so they keep their order. */
private val MIGRATION_2_3 = Migration(2, 3) { connection ->
    connection.execSQL("ALTER TABLE Block ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
}

@Database(entities = [Block::class, Item::class], version = 3, exportSchema = false)
@ColumnTypeConverters(DateConverter::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun blockDao(): BlockDao

    companion object {
        private var instance: AppDatabase? = null

        @Synchronized
        fun get(context: Context): AppDatabase {
            return instance ?: Room.databaseBuilder<AppDatabase>(
                context.applicationContext,
                "dailynotes.db"
            )
                .setDriver(AndroidSQLiteDriver())
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .build()
                .also { instance = it }
        }
    }
}
