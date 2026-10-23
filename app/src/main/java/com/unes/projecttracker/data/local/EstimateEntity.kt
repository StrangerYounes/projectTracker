package com.unes.projecttracker.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * What the user expects a category (or one of its subcategories) to cost within a project.
 * Added in v5. A row with a null [subcategoryId] is the estimate for the whole category.
 *
 * [id] is derived from (project, category, subcategory) by [keyFor] so there is at most one
 * estimate per line, without relying on a UNIQUE index (SQLite treats NULLs as distinct).
 */
@Entity(
    tableName = "estimates",
    foreignKeys = [
        ForeignKey(entity = ProjectEntity::class, parentColumns = ["id"], childColumns = ["projectId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = CategoryEntity::class, parentColumns = ["id"], childColumns = ["categoryId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = SubcategoryEntity::class, parentColumns = ["id"], childColumns = ["subcategoryId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index(value = ["projectId"]), Index(value = ["categoryId"]), Index(value = ["subcategoryId"])]
)
data class EstimateEntity(
    @PrimaryKey
    val id: String,
    val projectId: String,
    val categoryId: String,
    val subcategoryId: String?,
    val amount: Long, // minor units of the project's currency
    val createdAt: Long,
    val updatedAt: Long
) {
    companion object {
        fun keyFor(projectId: String, categoryId: String, subcategoryId: String?) =
            "$projectId/$categoryId/${subcategoryId ?: "*"}"
    }
}

/** Spending of one project grouped by category and subcategory (null = no subcategory). */
data class LineSpendingEntity(
    val categoryId: String,
    val subcategoryId: String?,
    val totalSpent: Long,
    val count: Int
)
