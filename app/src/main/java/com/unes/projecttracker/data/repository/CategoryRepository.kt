package com.unes.projecttracker.data.repository

import com.unes.projecttracker.data.local.CategoryDao
import com.unes.projecttracker.data.local.CategoryEntity
import com.unes.projecttracker.data.local.EstimateDao
import com.unes.projecttracker.data.local.EstimateEntity
import com.unes.projecttracker.data.local.ExpenseDao
import com.unes.projecttracker.data.local.SubcategoryEntity
import com.unes.projecttracker.data.model.Category
import com.unes.projecttracker.data.model.Subcategory
import com.unes.projecttracker.data.model.toDomainModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID

class CategoryRepository(
    private val categoryDao: CategoryDao,
    private val expenseDao: ExpenseDao? = null,
    private val transactionRunner: suspend (suspend () -> Unit) -> Unit = { block -> block() },
    private val estimateDao: EstimateDao? = null
) {

    val categories: Flow<List<Category>> = getCategories(false)

    fun getCategories(includeArchived: Boolean = false): Flow<List<Category>> {
        val categoriesFlow = if (includeArchived) {
            categoryDao.getAllCategoriesIncludeArchived()
        } else {
            categoryDao.getCategories()
        }
        val subcategoriesFlow = if (includeArchived) {
            categoryDao.getAllSubcategoriesIncludeArchived()
        } else {
            categoryDao.getAllSubcategories()
        }

        return combine(categoriesFlow, subcategoriesFlow) { categoryEntities, subcategoryEntities ->
            val subcategoriesMap = subcategoryEntities.map { it.toDomainModel() }.groupBy { it.categoryId }
            categoryEntities.map { categoryEntity ->
                categoryEntity.toDomainModel(subcategories = subcategoriesMap[categoryEntity.id] ?: emptyList())
            }
        }
    }

    fun getSubcategoriesForCategory(categoryId: String, includeArchived: Boolean = false): Flow<List<Subcategory>> {
        val flow = if (includeArchived) {
            categoryDao.getSubcategoriesForCategoryIncludeArchived(categoryId)
        } else {
            categoryDao.getSubcategoriesForCategory(categoryId)
        }
        return flow.map { list -> list.map { it.toDomainModel() } }
    }

    suspend fun createCategory(name: String, iconIdentifier: String, iconColor: String): Result<Category> {
        val trimmedName = name.trim()
        if (trimmedName.isBlank()) {
            return Result.failure(IllegalArgumentException("Category name is required"))
        }

        // Check uniqueness among active categories
        val activeCategories = categoryDao.getCategories().first()
        if (activeCategories.any { it.name.equals(trimmedName, ignoreCase = true) }) {
            return Result.failure(IllegalArgumentException("Category name must be unique"))
        }

        val now = System.currentTimeMillis()
        val id = UUID.randomUUID().toString()
        val entity = CategoryEntity(
            id = id,
            name = trimmedName,
            iconIdentifier = iconIdentifier.ifBlank { "category" },
            iconColor = iconColor.ifBlank { "#FF757575" },
            createdAt = now,
            updatedAt = now,
            isArchived = false
        )
        categoryDao.insertCategory(entity)
        return Result.success(entity.toDomainModel())
    }

    suspend fun updateCategory(id: String, name: String, iconIdentifier: String, iconColor: String): Result<Unit> {
        val trimmedName = name.trim()
        if (trimmedName.isBlank()) {
            return Result.failure(IllegalArgumentException("Category name is required"))
        }

        val activeCategories = categoryDao.getCategories().first()
        if (activeCategories.any { it.id != id && it.name.equals(trimmedName, ignoreCase = true) }) {
            return Result.failure(IllegalArgumentException("Category name must be unique"))
        }

        val existingFlow = categoryDao.getCategoryById(id).first()
        if (existingFlow == null) {
            return Result.failure(IllegalArgumentException("Category not found"))
        }

        val now = System.currentTimeMillis()
        val updatedEntity = existingFlow.copy(
            name = trimmedName,
            iconIdentifier = iconIdentifier.ifBlank { existingFlow.iconIdentifier },
            iconColor = iconColor.ifBlank { existingFlow.iconColor },
            updatedAt = now
        )
        categoryDao.updateCategory(updatedEntity)
        return Result.success(Unit)
    }

    /**
     * Moves every expense from [fromId] to [intoId] and archives [fromId]. Subcategories of
     * the source don't exist under the target, so moved expenses lose their subcategory.
     * Estimates follow the same way: per project, the source's estimate is added to the
     * target category's own estimate.
     */
    suspend fun mergeCategory(fromId: String, intoId: String) {
        require(fromId != intoId)
        val dao = requireNotNull(expenseDao) { "mergeCategory needs an ExpenseDao" }
        transactionRunner {
            val now = System.currentTimeMillis()
            dao.reassignCategory(fromId, intoId, now)
            estimateDao?.let { foldEstimates(it, fromId, intoId, now) }
            categoryDao.updateCategoryArchived(fromId, true, now)
        }
    }

    private suspend fun foldEstimates(dao: EstimateDao, fromId: String, intoId: String, now: Long) {
        val source = dao.getEstimatesForCategoryDirect(fromId)
        if (source.isEmpty()) return
        val target = dao.getEstimatesForCategoryDirect(intoId).groupBy { it.projectId }
        // A category's estimate is its own one, or else the sum of its subcategory estimates.
        fun total(rows: List<EstimateEntity>) =
            rows.firstOrNull { it.subcategoryId == null }?.amount ?: rows.sumOf { it.amount }

        source.groupBy { it.projectId }.forEach { (projectId, rows) ->
            val targetRows = target[projectId].orEmpty()
            val amount = total(rows) + if (targetRows.isEmpty()) 0L else total(targetRows)
            val id = EstimateEntity.keyFor(projectId, intoId, null)
            val existing = targetRows.firstOrNull { it.subcategoryId == null }
            if (existing != null) dao.updateEstimate(existing.copy(amount = amount, updatedAt = now))
            else dao.insertEstimate(EstimateEntity(id, projectId, intoId, null, amount, now, now))
            rows.forEach { dao.deleteEstimateById(it.id) }
        }
    }

    suspend fun archiveCategory(id: String) {
        val now = System.currentTimeMillis()
        categoryDao.updateCategoryArchived(id, true, now)
    }

    suspend fun restoreCategory(id: String) {
        val now = System.currentTimeMillis()
        categoryDao.updateCategoryArchived(id, false, now)
    }

    suspend fun createSubcategory(categoryId: String, name: String, iconIdentifier: String, iconColor: String): Result<Subcategory> {
        val trimmedName = name.trim()
        if (trimmedName.isBlank()) {
            return Result.failure(IllegalArgumentException("Subcategory name is required"))
        }

        val activeSubcategories = categoryDao.getSubcategoriesForCategory(categoryId).first()
        if (activeSubcategories.any { it.name.equals(trimmedName, ignoreCase = true) }) {
            return Result.failure(IllegalArgumentException("Subcategory name must be unique"))
        }

        val now = System.currentTimeMillis()
        val id = UUID.randomUUID().toString()
        val entity = SubcategoryEntity(
            id = id,
            categoryId = categoryId,
            name = trimmedName,
            iconIdentifier = iconIdentifier.ifBlank { "category" },
            iconColor = iconColor.ifBlank { "#FF757575" },
            createdAt = now,
            updatedAt = now,
            isArchived = false
        )
        categoryDao.insertSubcategory(entity)
        return Result.success(entity.toDomainModel())
    }

    suspend fun updateSubcategory(id: String, categoryId: String, name: String, iconIdentifier: String, iconColor: String): Result<Unit> {
        val trimmedName = name.trim()
        if (trimmedName.isBlank()) {
            return Result.failure(IllegalArgumentException("Subcategory name is required"))
        }

        val activeSubcategories = categoryDao.getSubcategoriesForCategory(categoryId).first()
        if (activeSubcategories.any { it.id != id && it.name.equals(trimmedName, ignoreCase = true) }) {
            return Result.failure(IllegalArgumentException("Subcategory name must be unique"))
        }

        val existingFlow = categoryDao.getSubcategoryByIdDirect(id)
        if (existingFlow == null) {
            return Result.failure(IllegalArgumentException("Subcategory not found"))
        }

        val now = System.currentTimeMillis()
        val updatedEntity = existingFlow.copy(
            name = trimmedName,
            iconIdentifier = iconIdentifier.ifBlank { existingFlow.iconIdentifier },
            iconColor = iconColor.ifBlank { existingFlow.iconColor },
            updatedAt = now
        )
        categoryDao.updateSubcategory(updatedEntity)
        return Result.success(Unit)
    }

    suspend fun archiveSubcategory(id: String) {
        val now = System.currentTimeMillis()
        categoryDao.updateSubcategoryArchived(id, true, now)
    }

    suspend fun restoreSubcategory(id: String) {
        val now = System.currentTimeMillis()
        categoryDao.updateSubcategoryArchived(id, false, now)
    }
}
