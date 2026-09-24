package com.unes.projecttracker.data.repository

import com.unes.projecttracker.data.local.ProjectDao
import com.unes.projecttracker.data.local.ProjectEntity
import com.unes.projecttracker.data.model.Project
import com.unes.projecttracker.data.model.toDomainModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class ProjectRepository(private val projectDao: ProjectDao) {

    val projects: Flow<List<Project>> = projectDao.getProjects().map { entities ->
        entities.map { it.toDomainModel() }
    }

    fun getProject(id: String): Flow<Project?> {
        return projectDao.getProjectById(id).map { entity ->
            entity?.toDomainModel()
        }
    }

    suspend fun createProject(name: String, description: String?, currency: String): Project {
        val now = System.currentTimeMillis()
        val projectEntity = ProjectEntity(
            id = UUID.randomUUID().toString(),
            name = name.trim(),
            description = description?.trim()?.ifEmpty { null },
            currency = currency.trim().uppercase(),
            createdAt = now,
            updatedAt = now
        )
        projectDao.insertProject(projectEntity)
        return projectEntity.toDomainModel()
    }

    suspend fun updateProject(id: String, name: String, description: String?, currency: String) {
        val existingEntity = projectDao.getProjectByIdDirect(id)
        val now = System.currentTimeMillis()
        val updatedEntity = ProjectEntity(
            id = id,
            name = name.trim(),
            description = description?.trim()?.ifEmpty { null },
            currency = currency.trim().uppercase(),
            createdAt = existingEntity?.createdAt ?: now,
            updatedAt = now
        )
        projectDao.updateProject(updatedEntity)
    }

    suspend fun deleteProject(id: String) {
        projectDao.deleteProjectById(id)
    }
}
