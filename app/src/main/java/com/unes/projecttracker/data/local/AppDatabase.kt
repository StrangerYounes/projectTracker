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
        ExpenseEntity::class,
        EstimateEntity::class
    ],
    version = 5,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun projectDao(): ProjectDao
    abstract fun categoryDao(): CategoryDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun estimateDao(): EstimateDao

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

        /**
         * v4 is purely additive: new optional project fields (budget, look, archived),
         * an optional payee on expenses, and an index for date-ordered project queries.
         * Existing rows are not rewritten.
         */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE `projects` ADD COLUMN `budget` INTEGER")
                database.execSQL("ALTER TABLE `projects` ADD COLUMN `iconIdentifier` TEXT")
                database.execSQL("ALTER TABLE `projects` ADD COLUMN `color` TEXT")
                database.execSQL("ALTER TABLE `projects` ADD COLUMN `isArchived` INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE `expenses` ADD COLUMN `payee` TEXT")
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_expenses_projectId_expenseDate` ON `expenses` (`projectId`, `expenseDate`)"
                )
            }
        }

        /** v5 adds the estimates table (per-project category/subcategory estimates). Additive. */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `estimates` (
                        `id` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `categoryId` TEXT NOT NULL,
                        `subcategoryId` TEXT,
                        `amount` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`projectId`) REFERENCES `projects`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(`categoryId`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(`subcategoryId`) REFERENCES `subcategories`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_estimates_projectId` ON `estimates` (`projectId`)")
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_estimates_categoryId` ON `estimates` (`categoryId`)")
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_estimates_subcategoryId` ON `estimates` (`subcategoryId`)")
            }
        }

        val ALL_MIGRATIONS = arrayOf(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)

        internal fun seedDefaultCategories(database: SupportSQLiteDatabase) {
            val now = System.currentTimeMillis()
            val defaultCategories = listOf(
                Triple("Materials", "construction", "#FFFB8C00"),
                Triple("Tools", "build", "#FF546E7A"),
                Triple("Labor", "engineering", "#FF3949AB"),
                Triple("Transportation", "directions_car", "#FF00ACC1"),
                Triple("Accommodation", "hotel", "#FF8E24AA"),
                Triple("Food", "restaurant", "#FFF4511E"),
                Triple("Utilities", "bolt", "#FFFFB300"),
                Triple("Equipment", "handyman", "#FF43A047"),
                Triple("Services", "room_service", "#FF1E88E5"),
                Triple("Other", "category", "#FF757575")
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
                    .addMigrations(*ALL_MIGRATIONS)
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
