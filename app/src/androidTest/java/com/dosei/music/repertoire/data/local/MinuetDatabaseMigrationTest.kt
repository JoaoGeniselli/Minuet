package com.dosei.music.repertoire.data.local

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val TEST_DATABASE = "migration-test.db"

@RunWith(AndroidJUnit4::class)
class MinuetDatabaseMigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), MinuetDatabase::class.java)

    @Test
    fun migrate1To2_keepsSetListsWithoutLabels() {
        helper.createDatabase(TEST_DATABASE, 1).use {
            it.execSQL(
                "INSERT INTO set_lists (id, title, tags, createdAt, orderedSongIds) " +
                    "VALUES ('1', 'Missa', '[]', 100, '[\"a\"]')",
            )
        }

        helper.runMigrationsAndValidate(TEST_DATABASE, 2, true).use { database ->
            database.query("SELECT title, orderedSongIds, songLabels FROM set_lists").use {
                assertTrue(it.moveToFirst())
                assertEquals("Missa", it.getString(0))
                assertEquals("[\"a\"]", it.getString(1))
                assertEquals("{}", it.getString(2))
            }
        }
    }
}
