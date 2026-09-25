package com.unes.projecttracker.data.model

import com.unes.projecttracker.data.local.CategoryEntity
import com.unes.projecttracker.data.local.ExpenseEntity
import com.unes.projecttracker.data.local.ProjectEntity
import com.unes.projecttracker.data.local.SubcategoryEntity
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class BackupData(
    @SerialName("formatVersion")
    val formatVersion: Int = 1,
    @SerialName("projects")
    val projects: List<BackupProject>,
    @SerialName("categories")
    val categories: List<BackupCategory>,
    @SerialName("subcategories")
    val subcategories: List<BackupSubcategory>,
    @SerialName("expenses")
    val expenses: List<BackupExpense>
)

@Serializable
data class BackupProject(
    val id: String,
    val name: String,
    val description: String?,
    val currency: String,
    val createdAt: Long,
    val updatedAt: Long
)

@Serializable
data class BackupCategory(
    val id: String,
    val name: String,
    val iconIdentifier: String,
    val iconColor: String,
    val createdAt: Long,
    val updatedAt: Long,
    val isArchived: Boolean
)

@Serializable
data class BackupSubcategory(
    val id: String,
    val categoryId: String,
    val name: String,
    val iconIdentifier: String,
    val iconColor: String,
    val createdAt: Long,
    val updatedAt: Long,
    val isArchived: Boolean
)

@Serializable
data class BackupExpense(
    val id: String,
    val projectId: String,
    val amount: Long, // exact minor-units integer
    val expenseDate: Long, // epoch day
    val categoryId: String,
    val subcategoryId: String?,
    val note: String?,
    val createdAt: Long,
    val updatedAt: Long
)

fun ProjectEntity.toBackup(): BackupProject = BackupProject(
    id = id,
    name = name,
    description = description,
    currency = currency,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun CategoryEntity.toBackup(): BackupCategory = BackupCategory(
    id = id,
    name = name,
    iconIdentifier = iconIdentifier,
    iconColor = iconColor,
    createdAt = createdAt,
    updatedAt = updatedAt,
    isArchived = isArchived
)

fun SubcategoryEntity.toBackup(): BackupSubcategory = BackupSubcategory(
    id = id,
    categoryId = categoryId,
    name = name,
    iconIdentifier = iconIdentifier,
    iconColor = iconColor,
    createdAt = createdAt,
    updatedAt = updatedAt,
    isArchived = isArchived
)

fun ExpenseEntity.toBackup(): BackupExpense = BackupExpense(
    id = id,
    projectId = projectId,
    amount = amount,
    expenseDate = expenseDate,
    categoryId = categoryId,
    subcategoryId = subcategoryId,
    note = note,
    createdAt = createdAt,
    updatedAt = updatedAt
)
