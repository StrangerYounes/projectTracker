package com.unes.projecttracker.data.repository

import com.unes.projecttracker.data.local.ProjectDao
import com.unes.projecttracker.data.local.ProjectEntity
import com.unes.projecttracker.data.model.Project
import com.unes.projecttracker.data.model.ProjectOverview
import com.unes.projecttracker.data.model.toDomainModel
import com.unes.projecttracker.ui.util.DateUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

/** Editable project fields, shared by create and update. */
data class ProjectInput(
    val name: String,
    val description: String?,
    val currency: String,
    val budget: Long? = null,
    val iconIdentifier: String? = null,
    val color: String? = null
)

class ProjectRepository(
    private val projectDao: ProjectDao,
    private val clock: () -> Long = System::currentTimeMillis
) {

    val projects: Flow<List<Project>> = projectDao.getProjects().map { entities ->
        entities.map { it.toDomainModel() }
    }

    fun getProjectOverviews(): Flow<List<ProjectOverview>> {
        val monthStart = DateUtils.monthStart(DateUtils.todayEpochDay())
        return projectDao.getProjectOverviews(monthStart).map { list -> list.map { it.toDomainModel() } }
    }

    fun getProject(id: String): Flow<Project?> {
        return projectDao.getProjectById(id).map { entity -> entity?.toDomainModel() }
    }

    suspend fun getProjectDirect(id: String): Project? = projectDao.getProjectByIdDirect(id)?.toDomainModel()

    suspend fun createProject(input: ProjectInput): Project {
        val now = clock()
        val entity = ProjectEntity(
            id = UUID.randomUUID().toString(),
            name = input.name.trim(),
            description = input.description?.trim()?.ifEmpty { null },
            currency = input.currency.trim().uppercase(),
            createdAt = now,
            updatedAt = now,
            budget = input.budget?.takeIf { it > 0 },
            iconIdentifier = input.iconIdentifier,
            color = input.color
        )
        projectDao.insertProject(entity)
        return entity.toDomainModel()
    }

    suspend fun createProject(name: String, description: String?, currency: String): Project =
        createProject(ProjectInput(name, description, currency))

    suspend fun updateProject(id: String, input: ProjectInput) {
        val existing = projectDao.getProjectByIdDirect(id) ?: return
        projectDao.updateProject(
            existing.copy(
                name = input.name.trim(),
                description = input.description?.trim()?.ifEmpty { null },
                currency = input.currency.trim().uppercase(),
                budget = input.budget?.takeIf { it > 0 },
                iconIdentifier = input.iconIdentifier,
                color = input.color,
                updatedAt = clock()
            )
        )
    }

    suspend fun updateProject(id: String, name: String, description: String?, currency: String) {
        val existing = projectDao.getProjectByIdDirect(id) ?: return
        updateProject(id, ProjectInput(name, description, currency, existing.budget, existing.iconIdentifier, existing.color))
    }

    suspend fun setArchived(id: String, archived: Boolean) {
        projectDao.setProjectArchived(id, archived, clock())
    }

    suspend fun deleteProject(id: String) {
        projectDao.deleteProjectById(id)
    }
}
