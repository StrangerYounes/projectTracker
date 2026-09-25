package com.unes.projecttracker.data.repository

import com.unes.projecttracker.data.local.CategoryDao
import com.unes.projecttracker.data.local.CategoryEntity
import com.unes.projecttracker.data.local.ExpenseDao
import com.unes.projecttracker.data.local.ExpenseEntity
import com.unes.projecttracker.data.local.ProjectDao
import com.unes.projecttracker.data.local.ProjectEntity
import com.unes.projecttracker.data.local.SubcategoryEntity
import com.unes.projecttracker.data.model.BackupData
import com.unes.projecttracker.data.model.toBackup
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

data class ImportResult(
    val projectsCount: Int,
    val expensesCount: Int
)

class BackupRepository(
    private val projectDao: ProjectDao,
    private val categoryDao: CategoryDao,
    private val expenseDao: ExpenseDao,
    private val transactionRunner: suspend (suspend () -> Unit) -> Unit = { block -> block() }
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    suspend fun exportAllProjectsJson(): String {
        val projects = projectDao.getAllProjectsDirect().map { it.toBackup() }
        val categories = categoryDao.getAllCategoriesDirect().map { it.toBackup() }
        val subcategories = categoryDao.getAllSubcategoriesDirect().map { it.toBackup() }
        val expenses = expenseDao.getAllExpensesDirect().map { it.toBackup() }

        val backup = BackupData(
            formatVersion = 1,
            projects = projects,
            categories = categories,
            subcategories = subcategories,
            expenses = expenses
        )
        return json.encodeToString(backup)
    }

    suspend fun exportProjectJson(projectId: String): String {
        val project = projectDao.getProjectByIdDirect(projectId)
            ?: throw IllegalArgumentException("Project not found: $projectId")
        val expenses = expenseDao.getExpensesForProjectDirect(projectId)

        val categoryIds = expenses.map { it.categoryId }.toSet()
        val categories = mutableListOf<CategoryEntity>()
        for (catId in categoryIds) {
            categoryDao.getCategoryByIdDirect(catId)?.let { categories.add(it) }
        }

        val subcategoryIds = expenses.mapNotNull { it.subcategoryId }.toSet()
        val subcategories = mutableListOf<SubcategoryEntity>()
        for (subId in subcategoryIds) {
            categoryDao.getSubcategoryByIdDirect(subId)?.let { subcategories.add(it) }
        }

        for (cat in categories) {
            val subs = categoryDao.getSubcategoriesForCategoryDirect(cat.id)
            for (sub in subs) {
                if (subcategories.none { it.id == sub.id }) {
                    subcategories.add(sub)
                }
            }
        }

        val backup = BackupData(
            formatVersion = 1,
            projects = listOf(project.toBackup()),
            categories = categories.map { it.toBackup() },
            subcategories = subcategories.map { it.toBackup() },
            expenses = expenses.map { it.toBackup() }
        )
        return json.encodeToString(backup)
    }

    suspend fun importJson(jsonString: String): ImportResult {
        val backupData = try {
            json.decodeFromString<BackupData>(jsonString)
        } catch (e: Exception) {
            throw IllegalArgumentException("Invalid backup JSON file: ${e.localizedMessage ?: "malformed data"}", e)
        }

        if (backupData.formatVersion != 1) {
            throw IllegalArgumentException("Unsupported backup format version: ${backupData.formatVersion}. Supported version is 1.")
        }

        val projectIds = backupData.projects.map { it.id }.toSet()
        val categoryIds = backupData.categories.map { it.id }.toSet()
        val subcategoryIds = backupData.subcategories.map { it.id }.toSet()
        val expenseIds = backupData.expenses.map { it.id }.toSet()

        if (projectIds.size != backupData.projects.size) {
            throw IllegalArgumentException("Duplicate project IDs in backup file")
        }
        if (categoryIds.size != backupData.categories.size) {
            throw IllegalArgumentException("Duplicate category IDs in backup file")
        }
        if (subcategoryIds.size != backupData.subcategories.size) {
            throw IllegalArgumentException("Duplicate subcategory IDs in backup file")
        }
        if (expenseIds.size != backupData.expenses.size) {
            throw IllegalArgumentException("Duplicate expense IDs in backup file")
        }

        for (sub in backupData.subcategories) {
            if (sub.categoryId !in categoryIds) {
                throw IllegalArgumentException("Subcategory '${sub.name}' references non-existent category ID: ${sub.categoryId}")
            }
        }

        for (exp in backupData.expenses) {
            if (exp.projectId !in projectIds) {
                throw IllegalArgumentException("Expense references non-existent project ID: ${exp.projectId}")
            }
            if (exp.categoryId !in categoryIds) {
                throw IllegalArgumentException("Expense references non-existent category ID: ${exp.categoryId}")
            }
            if (exp.subcategoryId != null && exp.subcategoryId !in subcategoryIds) {
                throw IllegalArgumentException("Expense references non-existent subcategory ID: ${exp.subcategoryId}")
            }
        }

        var importedProjectsCount = 0
        var importedExpensesCount = 0

        transactionRunner {
            val projectOldToNew = mutableMapOf<String, String>()
            val categoryOldToNew = mutableMapOf<String, String>()
            val subcategoryOldToNew = mutableMapOf<String, String>()

            for (p in backupData.projects) {
                val newId = UUID.randomUUID().toString()
                projectOldToNew[p.id] = newId
                projectDao.insertProject(
                    ProjectEntity(
                        id = newId,
                        name = p.name,
                        description = p.description,
                        currency = p.currency,
                        createdAt = p.createdAt,
                        updatedAt = p.updatedAt
                    )
                )
                importedProjectsCount++
            }

            for (c in backupData.categories) {
                val newId = UUID.randomUUID().toString()
                categoryOldToNew[c.id] = newId
                categoryDao.insertCategory(
                    CategoryEntity(
                        id = newId,
                        name = c.name,
                        iconIdentifier = c.iconIdentifier,
                        iconColor = c.iconColor,
                        createdAt = c.createdAt,
                        updatedAt = c.updatedAt,
                        isArchived = c.isArchived
                    )
                )
            }

            for (s in backupData.subcategories) {
                val newId = UUID.randomUUID().toString()
                subcategoryOldToNew[s.id] = newId
                val newCatId = categoryOldToNew[s.categoryId]
                    ?: throw IllegalStateException("Category mapping missing for ${s.categoryId}")
                categoryDao.insertSubcategory(
                    SubcategoryEntity(
                        id = newId,
                        categoryId = newCatId,
                        name = s.name,
                        iconIdentifier = s.iconIdentifier,
                        iconColor = s.iconColor,
                        createdAt = s.createdAt,
                        updatedAt = s.updatedAt,
                        isArchived = s.isArchived
                    )
                )
            }

            for (e in backupData.expenses) {
                val newId = UUID.randomUUID().toString()
                val newProjId = projectOldToNew[e.projectId]
                    ?: throw IllegalStateException("Project mapping missing for ${e.projectId}")
                val newCatId = categoryOldToNew[e.categoryId]
                    ?: throw IllegalStateException("Category mapping missing for ${e.categoryId}")
                val newSubId = e.subcategoryId?.let { subcategoryOldToNew[it] }

                expenseDao.insertExpense(
                    ExpenseEntity(
                        id = newId,
                        projectId = newProjId,
                        amount = e.amount,
                        expenseDate = e.expenseDate,
                        categoryId = newCatId,
                        subcategoryId = newSubId,
                        note = e.note,
                        createdAt = e.createdAt,
                        updatedAt = e.updatedAt
                    )
                )
                importedExpensesCount++
            }
        }

        return ImportResult(importedProjectsCount, importedExpensesCount)
    }
}
