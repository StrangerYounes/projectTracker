package com.unes.projecttracker.data.model

import com.unes.projecttracker.data.local.ProjectEntity

data class Project(
    val id: String,
    val name: String,
    val description: String?,
    val currency: String,
    val createdAt: Long,
    val updatedAt: Long
)

fun ProjectEntity.toDomainModel(): Project = Project(
    id = id,
    name = name,
    description = description,
    currency = currency,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun Project.toEntity(): ProjectEntity = ProjectEntity(
    id = id,
    name = name,
    description = description,
    currency = currency,
    createdAt = createdAt,
    updatedAt = updatedAt
)
