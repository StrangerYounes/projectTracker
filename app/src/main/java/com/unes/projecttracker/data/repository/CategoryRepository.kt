package com.unes.projecttracker.data.repository

import com.unes.projecttracker.data.local.CategoryDao
import com.unes.projecttracker.data.model.Category
import com.unes.projecttracker.data.model.toDomainModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class CategoryRepository(private val categoryDao: CategoryDao) {

    val categories: Flow<List<Category>> = combine(
        categoryDao.getCategories(),
        categoryDao.getAllSubcategories()
    ) { categoryEntities, subcategoryEntities ->
        val subcategoriesMap = subcategoryEntities.map { it.toDomainModel() }.groupBy { it.categoryId }
        categoryEntities.map { categoryEntity ->
            categoryEntity.toDomainModel(subcategories = subcategoriesMap[categoryEntity.id] ?: emptyList())
        }
    }
}
