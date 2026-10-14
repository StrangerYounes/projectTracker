package com.unes.projecttracker.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val description: String?,
    val currency: String,
    val createdAt: Long,
    val updatedAt: Long,
    // Added in v4. All optional so v3 rows migrate without rewriting.
    val budget: Long? = null, // minor units of [currency]
    val iconIdentifier: String? = null,
    val color: String? = null,
    @ColumnInfo(defaultValue = "0")
    val isArchived: Boolean = false
)
