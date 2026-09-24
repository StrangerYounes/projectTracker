package com.unes.projecttracker.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val iconIdentifier: String,
    val iconColor: String,
    val createdAt: Long,
    val updatedAt: Long,
    val isArchived: Boolean = false
)
