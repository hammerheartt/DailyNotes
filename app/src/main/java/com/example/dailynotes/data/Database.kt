package com.example.dailynotes.data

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
import java.time.DayOfWeek
import java.time.LocalDate

/** Every change of a block or its items also sets updatedAt. Only ticking and unticking do not. */
@Dao
interface BlockDao {
    /** The last changed block comes first. */
    @Query("SELECT * FROM Block ORDER BY updatedAt DESC, id")
    fun getAllBlocks(): Flow<List<Block>>

    @Query("SELECT * FROM Item ORDER BY position, id")
    fun getItems(): Flow<List<Item>>

    @Insert
    suspend fun addBlock(block: Block)

    @Query("UPDATE Block SET updatedAt = :now WHERE id = :blockId")
    suspend fun markUpdated(blockId: Int, now: Long = System.currentTimeMillis())

    @Query("UPDATE Block SET isActive = :isActive, updatedAt = :now WHERE id = :blockId")
    suspend fun setActive(blockId: Int, isActive: Boolean, now: Long = System.currentTimeMillis())

    @Query("UPDATE Block SET title = :title, updatedAt = :now WHERE id = :blockId")
    suspend fun renameBlock(blockId: Int, title: String, now: Long = System.currentTimeMillis())

    @Query("UPDATE Block SET title = :title, days = :days, updatedAt = :now WHERE id = :blockId")
    suspend fun editBlock(
        blockId: Int,
        title: String,
        days: Set<DayOfWeek>,
        now: Long = System.currentTimeMillis()
    )

    @Query("UPDATE Block SET note = :note, updatedAt = :now WHERE id = :blockId")
    suspend fun setNote(blockId: Int, note: String, now: Long = System.currentTimeMillis())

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

    @Query("UPDATE Item SET lastDone = NULL WHERE blockId = :blockId")
    suspend fun untickAll(blockId: Int)

    @Transaction
    suspend fun deleteItem(item: Item) {
        removeItem(item)
        markUpdated(item.blockId)
    }

    /** itemIds are all items of the block, in their new order. */
    @Transaction
    suspend fun saveOrder(blockId: Int, itemIds: List<Int>) {
        itemIds.forEachIndexed { position, itemId -> savePosition(itemId, position) }
        markUpdated(blockId)
    }

    // Only for the functions above, because these do not set updatedAt.

    @Query("UPDATE Item SET text = :text WHERE id = :itemId")
    suspend fun saveText(itemId: Int, text: String)

    @Query("UPDATE Item SET position = :position WHERE id = :itemId")
    suspend fun savePosition(itemId: Int, position: Int)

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

class DaysConverter {
    @ColumnTypeConverter
    fun daysToText(days: Set<DayOfWeek>): String = days.toText()

    @ColumnTypeConverter
    fun textToDays(text: String): Set<DayOfWeek> = daysFromText(text)
}

/** Version 2: a block can be a text note. Old blocks get null, so they stay lists. */
private val MIGRATION_1_2 = Migration(1, 2) { connection ->
    connection.execSQL("ALTER TABLE Block ADD COLUMN note TEXT")
}

/** Version 3: blocks remember when they were changed. Old blocks get 0, so they keep their order. */
private val MIGRATION_2_3 = Migration(2, 3) { connection ->
    connection.execSQL("ALTER TABLE Block ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
}

/** Version 4: items have a position. Old items get the same one as new items, so they keep their order. */
private val MIGRATION_3_4 = Migration(3, 4) { connection ->
    connection.execSQL("ALTER TABLE Item ADD COLUMN position INTEGER NOT NULL DEFAULT ${Int.MAX_VALUE}")
}

/** Version 5: blocks have weekdays. Old blocks get all seven, so nothing changes for them. */
private val MIGRATION_4_5 = Migration(4, 5) { connection ->
    connection.execSQL("ALTER TABLE Block ADD COLUMN days TEXT NOT NULL DEFAULT '1234567'")
}

/** All migrations, for the app and for MigrationTest. Add every new one here. */
internal val MIGRATIONS = arrayOf(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)

@Database(entities = [Block::class, Item::class], version = 5, exportSchema = false)
@ColumnTypeConverters(DateConverter::class, DaysConverter::class)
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
                .addMigrations(*MIGRATIONS)
                .build()
                .also { instance = it }
        }
    }
}
