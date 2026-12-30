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
import androidx.room3.Update
import androidx.room3.migration.Migration
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface BlockDao {
    @Query("SELECT * FROM Block ORDER BY id")
    fun getAllBlocks(): Flow<List<Block>>

    @Query("SELECT * FROM Item ORDER BY id")
    fun getItems(): Flow<List<Item>>

    @Insert
    suspend fun addBlock(block: Block)

    @Update
    suspend fun updateBlock(block: Block)

    @Query("UPDATE Block SET title = :title WHERE id = :blockId")
    suspend fun renameBlock(blockId: Int, title: String)

    @Query("UPDATE Block SET note = :note WHERE id = :blockId")
    suspend fun setNote(blockId: Int, note: String)

    @Delete
    suspend fun deleteBlock(block: Block)

    @Insert
    suspend fun addItem(item: Item)

    @Query("UPDATE Item SET text = :text WHERE id = :itemId")
    suspend fun renameItem(itemId: Int, text: String)

    @Query("UPDATE Item SET lastDone = :lastDone WHERE id = :itemId")
    suspend fun setLastDone(itemId: Int, lastDone: LocalDate?)

    @Delete
    suspend fun deleteItem(item: Item)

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

@Database(entities = [Block::class, Item::class], version = 2, exportSchema = false)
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
                .addMigrations(MIGRATION_1_2)
                .build()
                .also { instance = it }
        }
    }
}
