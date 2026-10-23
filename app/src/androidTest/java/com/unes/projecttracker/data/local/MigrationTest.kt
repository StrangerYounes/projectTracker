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

    @Test
    @Throws(IOException::class)
    fun migrate2To3() {
        helper.createDatabase(TEST_DB, 2).apply {
            execSQL("INSERT INTO projects (id, name, description, currency, createdAt, updatedAt) VALUES ('p1', 'Project 1', 'Desc', 'USD', 100, 100)")

            // Insert duplicate categories (2 Electrical, 3 Accommodation, 1 Tools)
            execSQL("INSERT INTO categories (id, name, iconIdentifier, iconColor, createdAt, updatedAt, isArchived) VALUES ('elec1', 'Electrical', 'bolt', '#FF0000', 100, 100, 0)")
            execSQL("INSERT INTO categories (id, name, iconIdentifier, iconColor, createdAt, updatedAt, isArchived) VALUES ('elec2', 'Electrical', 'bolt', '#FF0000', 100, 100, 0)")

            execSQL("INSERT INTO categories (id, name, iconIdentifier, iconColor, createdAt, updatedAt, isArchived) VALUES ('acc1', 'Accommodation', 'hotel', '#00FF00', 100, 100, 1)")
            execSQL("INSERT INTO categories (id, name, iconIdentifier, iconColor, createdAt, updatedAt, isArchived) VALUES ('acc2', 'Accommodation', 'hotel', '#00FF00', 100, 100, 0)")
            execSQL("INSERT INTO categories (id, name, iconIdentifier, iconColor, createdAt, updatedAt, isArchived) VALUES ('acc3', 'Accommodation', 'hotel', '#00FF00', 100, 100, 1)")

            execSQL("INSERT INTO categories (id, name, iconIdentifier, iconColor, createdAt, updatedAt, isArchived) VALUES ('tools1', 'Tools', 'build', '#0000FF', 100, 100, 0)")

            // Insert subcategories referencing duplicate categories
            execSQL("INSERT INTO subcategories (id, categoryId, name, iconIdentifier, iconColor, createdAt, updatedAt, isArchived) VALUES ('sub_elec1', 'elec1', 'Wiring', 'bolt', '#FF0000', 100, 100, 0)")
            execSQL("INSERT INTO subcategories (id, categoryId, name, iconIdentifier, iconColor, createdAt, updatedAt, isArchived) VALUES ('sub_elec2', 'elec2', 'Outlets', 'bolt', '#FF0000', 100, 100, 0)")

            // Insert expenses referencing duplicate categories and subcategories
            execSQL("INSERT INTO expenses (id, projectId, amount, expenseDate, categoryId, subcategoryId, note, createdAt, updatedAt) VALUES ('exp1', 'p1', 1000, 1, 'elec1', 'sub_elec1', 'Note 1', 100, 100)")
            execSQL("INSERT INTO expenses (id, projectId, amount, expenseDate, categoryId, subcategoryId, note, createdAt, updatedAt) VALUES ('exp2', 'p1', 2000, 1, 'elec2', 'sub_elec2', 'Note 2', 100, 100)")
            execSQL("INSERT INTO expenses (id, projectId, amount, expenseDate, categoryId, subcategoryId, note, createdAt, updatedAt) VALUES ('exp3', 'p1', 3000, 1, 'acc2', NULL, 'Note 3', 100, 100)")
            execSQL("INSERT INTO expenses (id, projectId, amount, expenseDate, categoryId, subcategoryId, note, createdAt, updatedAt) VALUES ('exp4', 'p1', 4000, 1, 'acc3', NULL, 'Note 4', 100, 100)")

            close()
        }

        // Apply MIGRATION_2_3
        val migratedDb = helper.runMigrationsAndValidate(TEST_DB, 3, true, AppDatabase.MIGRATION_2_3)

        // Verify category deduplication
        migratedDb.query("SELECT COUNT(*) FROM categories").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(3, cursor.getInt(0))
        }

        migratedDb.query("SELECT COUNT(*) FROM categories WHERE name = 'Electrical'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(1, cursor.getInt(0))
        }

        migratedDb.query("SELECT COUNT(*) FROM categories WHERE name = 'Accommodation'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(1, cursor.getInt(0))
        }

        // Verify Accommodation was set to unarchived (since acc2 was unarchived)
        migratedDb.query("SELECT isArchived FROM categories WHERE name = 'Accommodation'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(0, cursor.getInt(0))
        }

        // Get the kept Electrical category ID
        var keptElecId = ""
        migratedDb.query("SELECT id FROM categories WHERE name = 'Electrical'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            keptElecId = cursor.getString(0)
        }

        // Get the kept Accommodation category ID
        var keptAccId = ""
        migratedDb.query("SELECT id FROM categories WHERE name = 'Accommodation'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            keptAccId = cursor.getString(0)
        }

        // Verify all subcategories reassigned to kept Electrical category
        migratedDb.query("SELECT COUNT(*) FROM subcategories WHERE categoryId = ?", arrayOf(keptElecId)).use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(2, cursor.getInt(0))
        }

        // Verify expenses reassigned to kept categories
        migratedDb.query("SELECT categoryId, subcategoryId FROM expenses WHERE id = 'exp1'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(keptElecId, cursor.getString(0))
            assertEquals("sub_elec1", cursor.getString(1))
        }

        migratedDb.query("SELECT categoryId, subcategoryId FROM expenses WHERE id = 'exp2'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(keptElecId, cursor.getString(0))
            assertEquals("sub_elec2", cursor.getString(1))
        }

        migratedDb.query("SELECT categoryId FROM expenses WHERE id = 'exp3'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(keptAccId, cursor.getString(0))
        }

        migratedDb.query("SELECT categoryId FROM expenses WHERE id = 'exp4'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(keptAccId, cursor.getString(0))
        }
    }

    @Test
    @Throws(IOException::class)
    fun seedDefaultCategoriesIsIdempotent() {
        val db = helper.createDatabase(TEST_DB, 2)
        // Seed defaults once
        AppDatabase.seedDefaultCategories(db)
        // Seed defaults second time
        AppDatabase.seedDefaultCategories(db)

        db.query("SELECT COUNT(*) FROM categories").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(10, cursor.getInt(0))
        }
        db.close()
    }

    @Test
    @Throws(IOException::class)
    fun migrate3To4_keepsDataAndAddsColumns() {
        helper.createDatabase(TEST_DB, 3).apply {
            execSQL("INSERT INTO projects (id, name, description, currency, createdAt, updatedAt) VALUES ('p1', 'House', NULL, 'USD', 1, 2)")
            execSQL("INSERT INTO categories (id, name, iconIdentifier, iconColor, createdAt, updatedAt, isArchived) VALUES ('c1', 'Materials', 'construction', '#FF6200EE', 1, 1, 0)")
            execSQL("INSERT INTO subcategories (id, categoryId, name, iconIdentifier, iconColor, createdAt, updatedAt, isArchived) VALUES ('s1', 'c1', 'Cement', 'foundation', '#FF795548', 1, 1, 0)")
            execSQL("INSERT INTO expenses (id, projectId, amount, expenseDate, categoryId, subcategoryId, note, createdAt, updatedAt) VALUES ('e1', 'p1', 12550, 20000, 'c1', 's1', 'Bags', 3, 4)")
            close()
        }

        val db = helper.runMigrationsAndValidate(TEST_DB, 4, true, AppDatabase.MIGRATION_3_4)

        db.query("SELECT name, budget, iconIdentifier, color, isArchived, updatedAt FROM projects WHERE id = 'p1'").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("House", c.getString(0))
            assertTrue(c.isNull(1))
            assertTrue(c.isNull(2))
            assertTrue(c.isNull(3))
            assertEquals(0, c.getInt(4))
            assertEquals(2L, c.getLong(5))
        }
        db.query("SELECT amount, expenseDate, categoryId, subcategoryId, note, payee, createdAt, updatedAt FROM expenses WHERE id = 'e1'").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals(12550L, c.getLong(0))
            assertEquals(20000L, c.getLong(1))
            assertEquals("c1", c.getString(2))
            assertEquals("s1", c.getString(3))
            assertEquals("Bags", c.getString(4))
            assertTrue(c.isNull(5))
            assertEquals(3L, c.getLong(6))
            assertEquals(4L, c.getLong(7))
        }
    }

    @Test
    @Throws(IOException::class)
    fun migrateAllTheWayFrom1() {
        helper.createDatabase(TEST_DB, 1).apply {
            execSQL("INSERT INTO projects (id, name, description, currency, createdAt, updatedAt) VALUES ('p1', 'Old', NULL, 'EUR', 1, 1)")
            close()
        }
        val db = helper.runMigrationsAndValidate(TEST_DB, 5, true, *AppDatabase.ALL_MIGRATIONS)
        db.query("SELECT currency FROM projects").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("EUR", c.getString(0))
        }
    }

    @Test
    @Throws(IOException::class)
    fun migrate4To5_keepsDataAndAddsEstimates() {
        helper.createDatabase(TEST_DB, 4).apply {
            execSQL("INSERT INTO projects (id, name, description, currency, createdAt, updatedAt, budget, isArchived) VALUES ('p1', 'House', NULL, 'USD', 1, 2, 500000, 0)")
            execSQL("INSERT INTO categories (id, name, iconIdentifier, iconColor, createdAt, updatedAt, isArchived) VALUES ('c1', 'Materials', 'construction', '#FF6200EE', 1, 1, 0)")
            execSQL("INSERT INTO subcategories (id, categoryId, name, iconIdentifier, iconColor, createdAt, updatedAt, isArchived) VALUES ('s1', 'c1', 'Cement', 'foundation', '#FF795548', 1, 1, 0)")
            execSQL("INSERT INTO expenses (id, projectId, amount, expenseDate, categoryId, subcategoryId, note, createdAt, updatedAt, payee) VALUES ('e1', 'p1', 12550, 20000, 'c1', 's1', 'Bags', 3, 4, 'Ahmad')")
            close()
        }

        val db = helper.runMigrationsAndValidate(TEST_DB, 5, true, AppDatabase.MIGRATION_4_5)

        db.query("SELECT amount, payee FROM expenses WHERE id = 'e1'").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals(12550L, c.getLong(0))
            assertEquals("Ahmad", c.getString(1))
        }
        db.execSQL("INSERT INTO estimates (id, projectId, categoryId, subcategoryId, amount, createdAt, updatedAt) VALUES ('p1/c1/s1', 'p1', 'c1', 's1', 20000, 5, 5)")
        // Deleting the project removes its estimates.
        db.execSQL("PRAGMA foreign_keys = ON")
        db.execSQL("DELETE FROM expenses")
        db.execSQL("DELETE FROM projects WHERE id = 'p1'")
        db.query("SELECT COUNT(*) FROM estimates").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals(0, c.getInt(0))
        }
    }
}
