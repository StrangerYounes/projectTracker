package com.unes.projecttracker.data.model

import com.unes.projecttracker.data.local.CategoryEntity
import com.unes.projecttracker.data.local.SubcategoryEntity

data class Category(
    val id: String,
    val name: String,
    val iconIdentifier: String,
    val iconColor: String,
    val createdAt: Long,
    val updatedAt: Long,
    val isArchived: Boolean,
    val subcategories: List<Subcategory> = emptyList()
)

data class Subcategory(
    val id: String,
    val categoryId: String,
    val name: String,
    val iconIdentifier: String,
    val iconColor: String,
    val createdAt: Long,
    val updatedAt: Long,
    val isArchived: Boolean
)

fun CategoryEntity.toDomainModel(subcategories: List<Subcategory> = emptyList()): Category = Category(
    id = id,
    name = name,
    iconIdentifier = iconIdentifier,
    iconColor = iconColor,
    createdAt = createdAt,
    updatedAt = updatedAt,
    isArchived = isArchived,
    subcategories = subcategories
)

fun Category.toEntity(): CategoryEntity = CategoryEntity(
    id = id,
    name = name,
    iconIdentifier = iconIdentifier,
    iconColor = iconColor,
    createdAt = createdAt,
    updatedAt = updatedAt,
    isArchived = isArchived
)

fun SubcategoryEntity.toDomainModel(): Subcategory = Subcategory(
    id = id,
    categoryId = categoryId,
    name = name,
    iconIdentifier = iconIdentifier,
    iconColor = iconColor,
    createdAt = createdAt,
    updatedAt = updatedAt,
    isArchived = isArchived
)

fun Subcategory.toEntity(): SubcategoryEntity = SubcategoryEntity(
    id = id,
    categoryId = categoryId,
    name = name,
    iconIdentifier = iconIdentifier,
    iconColor = iconColor,
    createdAt = createdAt,
    updatedAt = updatedAt,
    isArchived = isArchived
)
