package com.unes.projecttracker.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.unes.projecttracker.ui.project.DeleteProjectDialog
import com.unes.projecttracker.ui.project.ProjectDetailScreen
import com.unes.projecttracker.ui.project.ProjectFormDialog
import com.unes.projecttracker.ui.project.ProjectListScreen
import com.unes.projecttracker.ui.project.ProjectViewModel

object Screen {
    const val ProjectList = "project_list"
    const val ProjectDetail = "project_detail/{projectId}"
    fun projectDetail(projectId: String) = "project_detail/$projectId"
}

@Composable
fun AppNavigation(
    viewModel: ProjectViewModel
) {
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var hasEvaluatedInitialDestination by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.isLoading, uiState.projects) {
        if (!uiState.isLoading && !hasEvaluatedInitialDestination) {
            hasEvaluatedInitialDestination = true
            if (uiState.projects.size == 1) {
                val singleProjectId = uiState.projects.first().id
                navController.navigate(Screen.projectDetail(singleProjectId)) {
                    popUpTo(Screen.ProjectList) { inclusive = false }
                }
            }
        }
    }

    if (uiState.isLoading && !hasEvaluatedInitialDestination) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }

    NavHost(
        navController = navController,
        startDestination = Screen.ProjectList
    ) {
        composable(Screen.ProjectList) {
            ProjectListScreen(
                uiState = uiState,
                onProjectClick = { projectId ->
                    navController.navigate(Screen.projectDetail(projectId))
                },
                onCreateProjectClick = {
                    viewModel.openCreateDialog()
                },
                onEditProjectClick = { project ->
                    viewModel.openEditDialog(project)
                },
                onDeleteProjectClick = { project ->
                    viewModel.requestDeleteProject(project)
                }
            )
        }

        composable(
            route = Screen.ProjectDetail,
            arguments = listOf(
                navArgument("projectId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val projectId = backStackEntry.arguments?.getString("projectId") ?: ""
            val selectedProject = uiState.projects.find { it.id == projectId }

            ProjectDetailScreen(
                project = selectedProject,
                onBackClick = {
                    if (navController.previousBackStackEntry != null) {
                        navController.popBackStack()
                    } else {
                        navController.navigate(Screen.ProjectList) {
                            popUpTo(Screen.ProjectList) { inclusive = true }
                        }
                    }
                }
            )
        }
    }

    if (uiState.isCreateDialogOpen || uiState.projectToEdit != null) {
        ProjectFormDialog(
            projectToEdit = uiState.projectToEdit,
            nameValidationError = uiState.nameValidationError,
            onDismiss = {
                if (uiState.isCreateDialogOpen) viewModel.closeCreateDialog()
                if (uiState.projectToEdit != null) viewModel.closeEditDialog()
            },
            onSave = { id, name, description, currency ->
                viewModel.saveProject(id, name, description, currency)
            },
            onNameChanged = {
                viewModel.clearNameValidationError()
            }
        )
    }

    if (uiState.projectToDelete != null) {
        DeleteProjectDialog(
            project = uiState.projectToDelete!!,
            onConfirm = {
                viewModel.confirmDeleteProject()
            },
            onDismiss = {
                viewModel.cancelDeleteProject()
            }
        )
    }
}
