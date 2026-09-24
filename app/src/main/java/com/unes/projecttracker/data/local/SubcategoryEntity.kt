package com.unes.projecttracker.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "subcategories",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["categoryId"])]
)
data class SubcategoryEntity(
    @PrimaryKey
    val id: String,
    val categoryId: String,
    val name: String,
    val iconIdentifier: String,
    val iconColor: String,
    val createdAt: Long,
    val updatedAt: Long,
    val isArchived: Boolean = false
)
