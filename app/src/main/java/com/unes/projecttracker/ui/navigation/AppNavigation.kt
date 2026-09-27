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
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.unes.projecttracker.data.local.AppDatabase
import com.unes.projecttracker.data.repository.BackupRepository
import com.unes.projecttracker.data.repository.CategoryRepository
import com.unes.projecttracker.data.repository.ExpenseRepository
import com.unes.projecttracker.data.repository.ProjectRepository
import com.unes.projecttracker.ui.category.CategoriesScreen
import com.unes.projecttracker.ui.category.CategoriesViewModel
import com.unes.projecttracker.ui.category.CategoryDetailScreen
import com.unes.projecttracker.ui.category.CategoryDetailViewModel
import com.unes.projecttracker.ui.project.DeleteProjectDialog
import com.unes.projecttracker.ui.project.ProjectDetailScreen
import com.unes.projecttracker.ui.project.ProjectDetailViewModel
import com.unes.projecttracker.ui.project.ProjectFormDialog
import com.unes.projecttracker.ui.project.ProjectListScreen
import com.unes.projecttracker.ui.project.ProjectStatisticsScreen
import com.unes.projecttracker.ui.project.ProjectStatisticsViewModel
import com.unes.projecttracker.ui.project.ProjectViewModel

object Screen {
    const val ProjectList = "project_list"
    const val ProjectDetail = "project_detail/{projectId}"
    const val ProjectStatistics = "project_statistics/{projectId}"
    const val Categories = "categories"
    const val CategoryDetail = "categories/{categoryId}"
    fun projectDetail(projectId: String) = "project_detail/$projectId"
    fun projectStatistics(projectId: String) = "project_statistics/$projectId"
    fun categoryDetail(categoryId: String) = "categories/$categoryId"
}

@Composable
fun AppNavigation(
    viewModel: ProjectViewModel
) {
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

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

    LaunchedEffect(uiState.navigateToProjectList) {
        if (uiState.navigateToProjectList) {
            navController.navigate(Screen.ProjectList) {
                popUpTo(Screen.ProjectList) { inclusive = true }
            }
            viewModel.clearNavigateToProjectList()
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
                },
                onExportAllClick = { uri ->
                    viewModel.exportAll(context, uri)
                },
                onExportProjectClick = { project, uri ->
                    viewModel.exportProject(context, project.id, uri)
                },
                onImportClick = { uri ->
                    viewModel.importBackup(context, uri)
                },
                onNavigateToCategories = {
                    navController.navigate(Screen.Categories)
                },
                onSnackbarDismissed = {
                    viewModel.clearSnackbarMessage()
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
            val database = remember { AppDatabase.getDatabase(context) }

            val detailViewModel: ProjectDetailViewModel = viewModel(
                key = projectId,
                factory = ProjectDetailViewModel.Factory(
                    projectId = projectId,
                    projectRepository = ProjectRepository(database.projectDao()),
                    expenseRepository = ExpenseRepository(database.expenseDao()),
                    categoryRepository = CategoryRepository(database.categoryDao()),
                    expenseDao = database.expenseDao(),
                    backupRepository = BackupRepository(database.projectDao(), database.categoryDao(), database.expenseDao())
                )
            )
            val detailUiState by detailViewModel.uiState.collectAsStateWithLifecycle()

            ProjectDetailScreen(
                uiState = detailUiState,
                onBackClick = {
                    if (navController.previousBackStackEntry != null) {
                        navController.popBackStack()
                    } else {
                        navController.navigate(Screen.ProjectList) {
                            popUpTo(Screen.ProjectList) { inclusive = true }
                        }
                    }
                },
                onAddExpenseClick = { detailViewModel.openAddExpenseDialog() },
                onEditExpenseClick = { expense -> detailViewModel.openEditExpenseDialog(expense) },
                onDeleteExpenseClick = { expense -> detailViewModel.deleteExpense(expense) },
                onDismissExpenseDialog = { detailViewModel.closeAddEditExpenseDialog() },
                onSaveExpense = { detailViewModel.saveExpense() },
                onAmountChanged = { amount -> detailViewModel.onAmountChanged(amount) },
                onDateChanged = { epochDay -> detailViewModel.onDateChanged(epochDay) },
                onCategorySelected = { category -> detailViewModel.onCategorySelected(category) },
                onSubcategorySelected = { subcategory -> detailViewModel.onSubcategorySelected(subcategory) },
                onNoteChanged = { note -> detailViewModel.onNoteChanged(note) },
                onUndoDelete = { detailViewModel.undoDeleteExpense() },
                onSnackbarDismissed = { detailViewModel.clearSnackbarMessage() },
                onNavigateToCategories = {
                    navController.navigate(Screen.Categories)
                },
                onNavigateToStatistics = {
                    navController.navigate(Screen.projectStatistics(projectId))
                },
                onExportProjectClick = { uri ->
                    detailViewModel.exportProject(context, uri)
                },
                onDuplicateExpense = { detailViewModel.duplicateExpense() }
            )
        }

        composable(
            route = Screen.ProjectStatistics,
            arguments = listOf(
                navArgument("projectId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val projectId = backStackEntry.arguments?.getString("projectId") ?: ""
            val database = remember { AppDatabase.getDatabase(context) }

            val statsViewModel: ProjectStatisticsViewModel = viewModel(
                key = projectId,
                factory = ProjectStatisticsViewModel.Factory(
                    projectId = projectId,
                    projectRepository = ProjectRepository(database.projectDao()),
                    expenseRepository = ExpenseRepository(database.expenseDao()),
                    categoryRepository = CategoryRepository(database.categoryDao())
                )
            )
            val statsUiState by statsViewModel.uiState.collectAsStateWithLifecycle()

            ProjectStatisticsScreen(
                uiState = statsUiState,
                onBackClick = { navController.popBackStack() },
                onSetTimeGrouping = { statsViewModel.setTimeGrouping(it) },
                onOpenFilterSheet = { statsViewModel.openFilterSheet(it) },
                onCloseFilterSheet = { statsViewModel.closeFilterSheet() },
                onSetDateRange = { start, end -> statsViewModel.setDateRange(start, end) },
                onToggleCategorySelection = { statsViewModel.toggleCategorySelection(it) },
                onClearCategories = { statsViewModel.clearCategories() },
                onClearFilters = { statsViewModel.clearFilters() },
                onToggleCategoryExpanded = { statsViewModel.toggleCategoryExpanded(it) }
            )
        }

        composable(Screen.Categories) {
            val database = remember { AppDatabase.getDatabase(context) }
            val categoriesViewModel: CategoriesViewModel = viewModel(
                factory = CategoriesViewModel.Factory(CategoryRepository(database.categoryDao()))
            )
            val categoriesUiState by categoriesViewModel.uiState.collectAsStateWithLifecycle()

            CategoriesScreen(
                uiState = categoriesUiState,
                onBackClick = { navController.popBackStack() },
                onToggleShowArchived = { categoriesViewModel.toggleShowArchived(it) },
                onCreateCategoryClick = { categoriesViewModel.openCreateDialog() },
                onEditCategoryClick = { categoriesViewModel.openEditDialog(it) },
                onCategoryClick = { category ->
                    navController.navigate(Screen.categoryDetail(category.id))
                },
                onArchiveCategoryClick = { categoriesViewModel.requestArchiveCategory(it) },
                onRestoreCategoryClick = { categoriesViewModel.restoreCategory(it) },
                onDismissDialog = { categoriesViewModel.closeDialog() },
                onSaveCategory = { id, name, icon, color -> categoriesViewModel.saveCategory(id, name, icon, color) },
                onNameChanged = { categoriesViewModel.clearNameValidationError() },
                onCancelArchive = { categoriesViewModel.cancelArchiveCategory() },
                onConfirmArchive = { categoriesViewModel.confirmArchiveCategory() },
                onSnackbarDismissed = { categoriesViewModel.clearSnackbarMessage() }
            )
        }

        composable(
            route = Screen.CategoryDetail,
            arguments = listOf(navArgument("categoryId") { type = NavType.StringType })
        ) { backStackEntry ->
            val categoryId = backStackEntry.arguments?.getString("categoryId") ?: ""
            val database = remember { AppDatabase.getDatabase(context) }
            val detailViewModel: CategoryDetailViewModel = viewModel(
                key = categoryId,
                factory = CategoryDetailViewModel.Factory(categoryId, CategoryRepository(database.categoryDao()))
            )
            val detailUiState by detailViewModel.uiState.collectAsStateWithLifecycle()

            CategoryDetailScreen(
                uiState = detailUiState,
                onBackClick = { navController.popBackStack() },
                onToggleShowArchived = { detailViewModel.toggleShowArchived(it) },
                onCreateSubcategoryClick = { detailViewModel.openCreateDialog() },
                onEditSubcategoryClick = { detailViewModel.openEditDialog(it) },
                onArchiveSubcategoryClick = { detailViewModel.requestArchiveSubcategory(it) },
                onRestoreSubcategoryClick = { detailViewModel.restoreSubcategory(it) },
                onDismissDialog = { detailViewModel.closeDialog() },
                onSaveSubcategory = { id, name, icon, color -> detailViewModel.saveSubcategory(id, name, icon, color) },
                onNameChanged = { detailViewModel.clearNameValidationError() },
                onCancelArchive = { detailViewModel.cancelArchiveSubcategory() },
                onConfirmArchive = { detailViewModel.confirmArchiveSubcategory() },
                onSnackbarDismissed = { detailViewModel.clearSnackbarMessage() }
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
