package com.unes.projecttracker.data.local

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException

@RunWith(AndroidJUnit4::class)
class MigrationTest {
    private val TEST_DB = "migration-test"

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java
    )

    @Test
    @Throws(IOException::class)
    fun migrate1To2() {
        helper.createDatabase(TEST_DB, 1).apply {
            // Insert test project in v1
            execSQL("INSERT INTO projects (id, name, description, currency, createdAt, updatedAt) VALUES ('p1', 'Old Project', 'Desc', 'USD', 100, 100)")
            close()
        }

        // Open database with version 2 and apply MIGRATION_1_2
        val migratedDb = helper.runMigrationsAndValidate(TEST_DB, 2, true, AppDatabase.MIGRATION_1_2)

        // Verify project survived migration
        migratedDb.query("SELECT * FROM projects WHERE id = 'p1'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Old Project", cursor.getString(cursor.getColumnIndexOrThrow("name")))
        }

        // Verify default categories were seeded
        migratedDb.query("SELECT COUNT(*) FROM categories").use { cursor ->
            assertTrue(cursor.moveToFirst())
            val count = cursor.getInt(0)
            assertTrue(count >= 10)
        }
    }
}
