package com.unes.projecttracker.data.model

import com.unes.projecttracker.data.local.CategoryEntity
import com.unes.projecttracker.data.local.EstimateEntity
import com.unes.projecttracker.data.local.ExpenseEntity
import com.unes.projecttracker.data.local.ProjectEntity
import com.unes.projecttracker.data.local.SubcategoryEntity
import kotlinx.serialization.Serializable

/**
 * Backup file format.
 *
 * - v1: original format (projects, categories, subcategories, expenses).
 * - v2: adds optional project budget/icon/color/isArchived, expense payee and export metadata.
 * - v3: adds per-project category/subcategory estimates.
 *
 * Every field added after v1 has a default, so v1 files decode unchanged. A missing
 * formatVersion is treated as v1 (v1 exports omitted it because it equalled the default).
 */
@Serializable
data class BackupData(
    val formatVersion: Int = 1,
    val exportedAt: Long? = null,
    val appVersion: String? = null,
    val projects: List<BackupProject> = emptyList(),
    val categories: List<BackupCategory> = emptyList(),
    val subcategories: List<BackupSubcategory> = emptyList(),
    val expenses: List<BackupExpense> = emptyList(),
    val estimates: List<BackupEstimate> = emptyList()
) {
    companion object {
        const val CURRENT_VERSION = 3
        val SUPPORTED_VERSIONS = 1..CURRENT_VERSION
    }
}

@Serializable
data class BackupProject(
    val id: String,
    val name: String,
    val description: String? = null,
    val currency: String,
    val createdAt: Long,
    val updatedAt: Long,
    val budget: Long? = null,
    val iconIdentifier: String? = null,
    val color: String? = null,
    val isArchived: Boolean = false
)

@Serializable
data class BackupCategory(
    val id: String,
    val name: String,
    val iconIdentifier: String,
    val iconColor: String,
    val createdAt: Long,
    val updatedAt: Long,
    val isArchived: Boolean = false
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
    val isArchived: Boolean = false
)

@Serializable
data class BackupExpense(
    val id: String,
    val projectId: String,
    val amount: Long, // exact minor-units integer
    val expenseDate: Long, // epoch day
    val categoryId: String,
    val subcategoryId: String? = null,
    val note: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val payee: String? = null
)

@Serializable
data class BackupEstimate(
    val projectId: String,
    val categoryId: String,
    val subcategoryId: String? = null,
    val amount: Long, // minor units of the project's currency
    val createdAt: Long,
    val updatedAt: Long
)

fun EstimateEntity.toBackup(): BackupEstimate = BackupEstimate(
    projectId = projectId,
    categoryId = categoryId,
    subcategoryId = subcategoryId,
    amount = amount,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun ProjectEntity.toBackup(): BackupProject = BackupProject(
    id = id,
    name = name,
    description = description,
    currency = currency,
    createdAt = createdAt,
    updatedAt = updatedAt,
    budget = budget,
    iconIdentifier = iconIdentifier,
    color = color,
    isArchived = isArchived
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
    updatedAt = updatedAt,
    payee = payee
)

fun BackupProject.toEntity() = ProjectEntity(
    id = id,
    name = name,
    description = description,
    currency = currency,
    createdAt = createdAt,
    updatedAt = updatedAt,
    budget = budget,
    iconIdentifier = iconIdentifier,
    color = color,
    isArchived = isArchived
)
