package com.unes.projecttracker.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "expenses",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = SubcategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["subcategoryId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["projectId"]),
        Index(value = ["categoryId"]),
        Index(value = ["subcategoryId"]),
        Index(value = ["projectId", "expenseDate"])
    ]
)
data class ExpenseEntity(
    @PrimaryKey
    val id: String,
    val projectId: String,
    val amount: Long, // minor units
    val expenseDate: Long, // date-only, epoch day
    val categoryId: String,
    val subcategoryId: String?,
    val note: String?,
    val createdAt: Long,
    val updatedAt: Long,
    // Added in v4: who was paid (contractor, shop, ...). Optional.
    val payee: String? = null
)
