package com.unes.projecttracker.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories WHERE isArchived = 0 ORDER BY name ASC")
    fun getCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY name ASC")
    fun getAllCategoriesIncludeArchived(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM subcategories WHERE categoryId = :categoryId AND isArchived = 0 ORDER BY name ASC")
    fun getSubcategoriesForCategory(categoryId: String): Flow<List<SubcategoryEntity>>

    @Query("SELECT * FROM subcategories WHERE categoryId = :categoryId ORDER BY name ASC")
    fun getSubcategoriesForCategoryIncludeArchived(categoryId: String): Flow<List<SubcategoryEntity>>

    @Query("SELECT * FROM subcategories WHERE isArchived = 0 ORDER BY name ASC")
    fun getAllSubcategories(): Flow<List<SubcategoryEntity>>

    @Query("SELECT * FROM subcategories ORDER BY name ASC")
    fun getAllSubcategoriesIncludeArchived(): Flow<List<SubcategoryEntity>>

    @Query("SELECT * FROM categories WHERE id = :id")
    fun getCategoryById(id: String): Flow<CategoryEntity?>

    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun getCategoryByIdDirect(id: String): CategoryEntity?

    @Query("SELECT * FROM subcategories WHERE id = :id")
    fun getSubcategoryById(id: String): Flow<SubcategoryEntity?>

    @Query("SELECT * FROM subcategories WHERE id = :id")
    suspend fun getSubcategoryByIdDirect(id: String): SubcategoryEntity?

    @Query("SELECT * FROM categories ORDER BY name ASC")
    suspend fun getAllCategoriesDirect(): List<CategoryEntity>

    @Query("SELECT * FROM subcategories ORDER BY name ASC")
    suspend fun getAllSubcategoriesDirect(): List<SubcategoryEntity>

    @Query("SELECT * FROM subcategories WHERE categoryId = :categoryId ORDER BY name ASC")
    suspend fun getSubcategoriesForCategoryDirect(categoryId: String): List<SubcategoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: CategoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubcategory(subcategory: SubcategoryEntity)

    @Update
    suspend fun updateCategory(category: CategoryEntity)

    @Update
    suspend fun updateSubcategory(subcategory: SubcategoryEntity)

    @Query("UPDATE categories SET isArchived = :isArchived, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateCategoryArchived(id: String, isArchived: Boolean, updatedAt: Long)

    @Query("UPDATE subcategories SET isArchived = :isArchived, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateSubcategoryArchived(id: String, isArchived: Boolean, updatedAt: Long)
}
