package com.unes.projecttracker.data.repository

import com.unes.projecttracker.data.local.CategoryDao
import com.unes.projecttracker.data.local.CategoryEntity
import com.unes.projecttracker.data.local.SubcategoryEntity
import com.unes.projecttracker.data.model.Category
import com.unes.projecttracker.data.model.Subcategory
import com.unes.projecttracker.data.model.toDomainModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import java.util.UUID

class CategoryRepository(private val categoryDao: CategoryDao) {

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
            iconColor = iconColor.ifBlank { "#FF6200EE" },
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
        categoryDao.insertCategory(updatedEntity)
        return Result.success(Unit)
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
            iconColor = iconColor.ifBlank { "#FF6200EE" },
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

        val existingFlow = categoryDao.getSubcategoryById(id).first()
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
        categoryDao.insertSubcategory(updatedEntity)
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

private fun <T, R> Flow<T>.map(transform: suspend (T) -> R): Flow<R> = kotlinx.coroutines.flow.flow {
    collect { value ->
        emit(transform(value))
    }
}
