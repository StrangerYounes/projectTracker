package com.unes.projecttracker.ui.project

import com.unes.projecttracker.data.repository.FakeProjectDao
import com.unes.projecttracker.data.repository.ProjectRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProjectViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var fakeDao: FakeProjectDao
    private lateinit var repository: ProjectRepository
    private lateinit var viewModel: ProjectViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeDao = FakeProjectDao()
        repository = ProjectRepository(fakeDao)
        viewModel = ProjectViewModel(repository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun saveProject_withBlankName_showsInlineValidationError() = runTest {
        val success = viewModel.saveProject(
            id = null,
            name = "   ",
            description = "Some description",
            currency = "USD"
        )

        assertFalse(success)
        assertEquals("Project name is required", viewModel.uiState.value.nameValidationError)
    }

    @Test
    fun saveProject_withValidName_createsProject() = runTest {
        val success = viewModel.saveProject(
            id = null,
            name = "New Office Setup",
            description = "Monitors & Desk",
            currency = "EUR"
        )

        assertTrue(success)
        assertNull(viewModel.uiState.value.nameValidationError)

        testDispatcher.scheduler.advanceUntilIdle()

        val projects = viewModel.uiState.value.projects
        assertEquals(1, projects.size)
        assertEquals("New Office Setup", projects.first().name)
    }

    @Test
    fun deleteProject_confirmationRemovesProject() = runTest {
        viewModel.saveProject(null, "Test Project", null, "USD")
        testDispatcher.scheduler.advanceUntilIdle()

        val project = viewModel.uiState.value.projects.first()
        viewModel.requestDeleteProject(project)

        assertNotNull(viewModel.uiState.value.projectToDelete)

        viewModel.confirmDeleteProject()
        testDispatcher.scheduler.advanceUntilIdle()

        assertNull(viewModel.uiState.value.projectToDelete)
        assertTrue(viewModel.uiState.value.projects.isEmpty())
    }
}
