package com.unes.projecttracker.data.model

import com.unes.projecttracker.data.local.ProjectEntity
import com.unes.projecttracker.data.local.ProjectOverviewEntity

data class Project(
    val id: String,
    val name: String,
    val description: String?,
    val currency: String,
    val createdAt: Long,
    val updatedAt: Long,
    val budget: Long? = null,
    val iconIdentifier: String? = null,
    val color: String? = null,
    val isArchived: Boolean = false
)

/** A project together with the aggregates shown on the home screen. */
data class ProjectOverview(
    val project: Project,
    val totalSpent: Long,
    val expenseCount: Int,
    val lastExpenseDay: Long?,
    val spentThisMonth: Long
)

fun ProjectEntity.toDomainModel(): Project = Project(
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

fun Project.toEntity(): ProjectEntity = ProjectEntity(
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

fun ProjectOverviewEntity.toDomainModel(): ProjectOverview = ProjectOverview(
    project = project.toDomainModel(),
    totalSpent = totalSpent,
    expenseCount = expenseCount,
    lastExpenseDay = lastExpenseDay,
    spentThisMonth = spentThisMonth
)
