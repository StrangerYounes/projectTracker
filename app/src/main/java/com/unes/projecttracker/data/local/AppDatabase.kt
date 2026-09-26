package com.unes.projecttracker.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import java.util.UUID

@Database(
    entities = [
        ProjectEntity::class,
        CategoryEntity::class,
        SubcategoryEntity::class,
        ExpenseEntity::class
    ],
    version = 3,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun projectDao(): ProjectDao
    abstract fun categoryDao(): CategoryDao
    abstract fun expenseDao(): ExpenseDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Create categories table
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `categories` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `iconIdentifier` TEXT NOT NULL,
                        `iconColor` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `isArchived` INTEGER NOT NULL DEFAULT 0,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )

                // Create subcategories table
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `subcategories` (
                        `id` TEXT NOT NULL,
                        `categoryId` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `iconIdentifier` TEXT NOT NULL,
                        `iconColor` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `isArchived` INTEGER NOT NULL DEFAULT 0,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`categoryId`) REFERENCES `categories`(`id`) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_subcategories_categoryId` ON `subcategories` (`categoryId`)")

                // Create expenses table
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `expenses` (
                        `id` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `amount` INTEGER NOT NULL,
                        `expenseDate` INTEGER NOT NULL,
                        `categoryId` TEXT NOT NULL,
                        `subcategoryId` TEXT,
                        `note` TEXT,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`projectId`) REFERENCES `projects`(`id`) ON DELETE CASCADE,
                        FOREIGN KEY(`categoryId`) REFERENCES `categories`(`id`) ON DELETE RESTRICT,
                        FOREIGN KEY(`subcategoryId`) REFERENCES `subcategories`(`id`) ON DELETE RESTRICT
                    )
                    """.trimIndent()
                )
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_expenses_projectId` ON `expenses` (`projectId`)")
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_expenses_categoryId` ON `expenses` (`categoryId`)")
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_expenses_subcategoryId` ON `expenses` (`subcategoryId`)")

                // Seed default categories
                seedDefaultCategories(database)
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                val duplicatesQuery = """
                    SELECT name, MIN(id) AS kept_id, MIN(isArchived) AS min_archived
                    FROM categories
                    GROUP BY name
                    HAVING COUNT(*) > 1
                """.trimIndent()

                val duplicatesToProcess = mutableListOf<Triple<String, String, Int>>()
                database.query(duplicatesQuery).use { cursor ->
                    while (cursor.moveToNext()) {
                        val name = cursor.getString(0)
                        val keptId = cursor.getString(1)
                        val minArchived = cursor.getInt(2)
                        duplicatesToProcess.add(Triple(name, keptId, minArchived))
                    }
                }

                for ((name, keptId, minArchived) in duplicatesToProcess) {
                    database.execSQL(
                        "UPDATE categories SET isArchived = ? WHERE id = ?",
                        arrayOf(minArchived, keptId)
                    )

                    val dupIds = mutableListOf<String>()
                    database.query(
                        "SELECT id FROM categories WHERE name = ? AND id != ?",
                        arrayOf(name, keptId)
                    ).use { cursor ->
                        while (cursor.moveToNext()) {
                            dupIds.add(cursor.getString(0))
                        }
                    }

                    for (dupId in dupIds) {
                        database.execSQL(
                            "UPDATE subcategories SET categoryId = ? WHERE categoryId = ?",
                            arrayOf(keptId, dupId)
                        )
                        database.execSQL(
                            "UPDATE expenses SET categoryId = ? WHERE categoryId = ?",
                            arrayOf(keptId, dupId)
                        )
                        database.execSQL(
                            "DELETE FROM categories WHERE id = ?",
                            arrayOf(dupId)
                        )
                    }
                }
            }
        }

        internal fun seedDefaultCategories(database: SupportSQLiteDatabase) {
            val now = System.currentTimeMillis()
            val defaultCategories = listOf(
                Triple("Materials", "construction", "#FF6200EE"),
                Triple("Tools", "build", "#FF3700B3"),
                Triple("Labor", "group", "#FF03DAC5"),
                Triple("Transportation", "directions_car", "#FF018786"),
                Triple("Accommodation", "hotel", "#FFB00020"),
                Triple("Food", "restaurant", "#FFFF5722"),
                Triple("Utilities", "bolt", "#FFFFEB3B"),
                Triple("Equipment", "handyman", "#FF4CAF50"),
                Triple("Services", "room_service", "#FF2196F3"),
                Triple("Other", "category", "#FF9C27B0")
            )

            for ((name, icon, color) in defaultCategories) {
                val exists = database.query(
                    "SELECT 1 FROM categories WHERE name = ?",
                    arrayOf(name)
                ).use { cursor ->
                    cursor.moveToFirst()
                }

                if (!exists) {
                    val id = UUID.randomUUID().toString()
                    database.execSQL(
                        "INSERT INTO categories (id, name, iconIdentifier, iconColor, createdAt, updatedAt, isArchived) VALUES (?, ?, ?, ?, ?, ?, 0)",
                        arrayOf(id, name, icon, color, now, now)
                    )
                }
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "project_tracker.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            seedDefaultCategories(db)
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
