package com.unes.projecttracker.data.repository

import com.unes.projecttracker.data.local.CategoryDao
import com.unes.projecttracker.data.local.ExpenseDao
import com.unes.projecttracker.data.local.ProjectDao
import com.unes.projecttracker.data.model.BackupData
import com.unes.projecttracker.data.model.toBackup
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class BackupRepository(
    private val projectDao: ProjectDao,
    private val categoryDao: CategoryDao,
    private val expenseDao: ExpenseDao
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
        val categories = mutableListOf<com.unes.projecttracker.data.local.CategoryEntity>()
        for (catId in categoryIds) {
            categoryDao.getCategoryByIdDirect(catId)?.let { categories.add(it) }
        }

        val subcategoryIds = expenses.mapNotNull { it.subcategoryId }.toSet()
        val subcategories = mutableListOf<com.unes.projecttracker.data.local.SubcategoryEntity>()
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
}
