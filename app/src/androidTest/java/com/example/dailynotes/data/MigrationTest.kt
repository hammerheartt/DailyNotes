package com.example.dailynotes.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

private const val TEST_DB = "migration-test.db"

/**
 * Makes an old database by hand and opens it with today's code.
 * Room itself checks that the tables look right after the migrations, and throws if they don't.
 */
@RunWith(AndroidJUnit4::class)
class MigrationTest {
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    @After
    fun deleteTestDatabase() {
        context.deleteDatabase(TEST_DB)
    }

    private fun createOldDatabase(version: Int, addRows: (SQLiteDatabase) -> Unit) {
        context.openOrCreateDatabase(TEST_DB, Context.MODE_PRIVATE, null).use { db ->
            val noteColumn = if (version >= 2) ", `note` TEXT" else ""
            val updatedAtColumn = if (version >= 3) ", `updatedAt` INTEGER NOT NULL" else ""
            val positionColumn = if (version >= 4) ", `position` INTEGER NOT NULL" else ""
            db.execSQL(
                "CREATE TABLE `Block` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`title` TEXT NOT NULL, `tab` TEXT NOT NULL, `isActive` INTEGER NOT NULL" +
                    "$noteColumn$updatedAtColumn)"
            )
            db.execSQL(
                "CREATE TABLE `Item` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`blockId` INTEGER NOT NULL, `text` TEXT NOT NULL, `lastDone` TEXT$positionColumn, " +
                    "FOREIGN KEY(`blockId`) REFERENCES `Block`(`id`) " +
                    "ON UPDATE NO ACTION ON DELETE CASCADE )"
            )
            db.execSQL("CREATE INDEX `index_Item_blockId` ON `Item` (`blockId`)")
            addRows(db)
            db.version = version
        }
    }

    private fun readWithTodaysCode(): Backup = runBlocking {
        val database = Room.databaseBuilder<AppDatabase>(context, TEST_DB)
            .setDriver(AndroidSQLiteDriver())
            .addMigrations(*MIGRATIONS)
            .build()
        val dao = database.blockDao()
        val data = Backup(dao.getAllBlocks().first(), dao.getItems().first())
        database.close()
        data
    }

    @Test
    fun version1KeepsListsAndTasks() {
        createOldDatabase(version = 1) { db ->
            db.execSQL("INSERT INTO Block VALUES (1, 'Morning', 'DAILY', 1), (2, 'Old', 'DAILY', 0)")
            db.execSQL("INSERT INTO Item VALUES (1, 1, 'Water', '2026-03-01'), (2, 1, 'Bed', NULL)")
        }

        val data = readWithTodaysCode()

        assertEquals(
            listOf(
                Block(id = 1, title = "Morning", updatedAt = 0),
                Block(id = 2, title = "Old", isActive = false, updatedAt = 0)
            ),
            data.blocks
        )
        assertEquals(
            listOf(
                Item(id = 1, blockId = 1, text = "Water", lastDone = LocalDate.of(2026, 3, 1)),
                Item(id = 2, blockId = 1, text = "Bed")
            ),
            data.items
        )
    }

    @Test
    fun version2KeepsNotes() {
        createOldDatabase(version = 2) { db ->
            db.execSQL("INSERT INTO Block VALUES (1, 'Ideas', 'GENERAL', 1, 'My text')")
        }

        assertEquals(
            listOf(Block(id = 1, title = "Ideas", tab = BlockTab.GENERAL, note = "My text", updatedAt = 0)),
            readWithTodaysCode().blocks
        )
    }

    @Test
    fun version3KeepsTheOrderOfTasks() {
        createOldDatabase(version = 3) { db ->
            db.execSQL("INSERT INTO Block VALUES (1, 'Morning', 'DAILY', 1, NULL, 50)")
            db.execSQL("INSERT INTO Item VALUES (2, 1, 'Second', NULL), (1, 1, 'First', '2026-03-01')")
        }

        val data = readWithTodaysCode()

        assertEquals(listOf(Block(id = 1, title = "Morning", updatedAt = 50)), data.blocks)
        assertEquals(
            listOf(
                Item(id = 1, blockId = 1, text = "First", lastDone = LocalDate.of(2026, 3, 1)),
                Item(id = 2, blockId = 1, text = "Second")
            ),
            data.items
        )
    }

    @Test
    fun version4ListsGetAllDays() {
        createOldDatabase(version = 4) { db ->
            db.execSQL(
                "INSERT INTO Block VALUES (1, 'Workout', 'DAILY', 0, NULL, 50), " +
                    "(2, 'Ideas', 'GENERAL', 1, 'My text', 40)"
            )
            db.execSQL("INSERT INTO Item VALUES (1, 1, 'Squats', '2026-03-01', 1), (2, 1, 'Warm up', NULL, 0)")
        }

        val data = readWithTodaysCode()

        assertEquals(
            listOf(
                Block(id = 1, title = "Workout", isActive = false, updatedAt = 50, days = ALL_DAYS),
                Block(
                    id = 2,
                    title = "Ideas",
                    tab = BlockTab.GENERAL,
                    note = "My text",
                    updatedAt = 40,
                    days = ALL_DAYS
                )
            ),
            data.blocks
        )
        assertEquals(
            listOf(
                Item(id = 2, blockId = 1, text = "Warm up", position = 0),
                Item(
                    id = 1,
                    blockId = 1,
                    text = "Squats",
                    lastDone = LocalDate.of(2026, 3, 1),
                    position = 1
                )
            ),
            data.items
        )
    }
}
