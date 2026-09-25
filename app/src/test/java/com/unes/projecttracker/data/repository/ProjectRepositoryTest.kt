package com.unes.projecttracker.data.repository

import com.unes.projecttracker.data.local.ProjectDao
import com.unes.projecttracker.data.local.ProjectEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test

class FakeProjectDao : ProjectDao {
    private val projectsMap = mutableMapOf<String, ProjectEntity>()
    private val projectsFlow = MutableStateFlow<List<ProjectEntity>>(emptyList())

    private fun emit() {
        projectsFlow.value = projectsMap.values.sortedByDescending { it.updatedAt }
    }

    override fun getProjects(): Flow<List<ProjectEntity>> = projectsFlow

    override fun getProjectById(id: String): Flow<ProjectEntity?> = projectsFlow.map { list ->
        list.find { it.id == id }
    }

    override suspend fun getProjectByIdDirect(id: String): ProjectEntity? = projectsMap[id]

    override suspend fun getAllProjectsDirect(): List<ProjectEntity> = projectsMap.values.toList()

    override suspend fun insertProject(project: ProjectEntity) {
        projectsMap[project.id] = project
        emit()
    }

    override suspend fun updateProject(project: ProjectEntity) {
        projectsMap[project.id] = project
        emit()
    }

    override suspend fun deleteProject(project: ProjectEntity) {
        projectsMap.remove(project.id)
        emit()
    }

    override suspend fun deleteProjectById(id: String) {
        projectsMap.remove(id)
        emit()
    }
}

class ProjectRepositoryTest {

    private lateinit var fakeDao: FakeProjectDao
    private lateinit var repository: ProjectRepository

    @Before
    fun setUp() {
        fakeDao = FakeProjectDao()
        repository = ProjectRepository(fakeDao)
    }

    @Test
    fun createProject_addsProjectToFlow() = runTest {
        val created = repository.createProject("House Renovation", "Remodel kitchen", "USD")

        assertEquals("House Renovation", created.name)
        assertEquals("Remodel kitchen", created.description)
        assertEquals("USD", created.currency)

        val projectList = repository.projects.first()
        assertEquals(1, projectList.size)
        assertEquals(created.id, projectList.first().id)
    }

    @Test
    fun updateProject_modifiesExistingProject() = runTest {
        val created = repository.createProject("Car Repair", null, "EUR")

        repository.updateProject(created.id, "Car Maintenance", "Brakes & Tires", "EUR")

        val updated = repository.getProject(created.id).first()
        assertNotNull(updated)
        assertEquals("Car Maintenance", updated?.name)
        assertEquals("Brakes & Tires", updated?.description)
    }

    @Test
    fun deleteProject_removesProject() = runTest {
        val p1 = repository.createProject("Project 1", null, "USD")
        val p2 = repository.createProject("Project 2", null, "EUR")

        assertEquals(2, repository.projects.first().size)

        repository.deleteProject(p1.id)

        val remaining = repository.projects.first()
        assertEquals(1, remaining.size)
        assertEquals(p2.id, remaining.first().id)
    }
}
