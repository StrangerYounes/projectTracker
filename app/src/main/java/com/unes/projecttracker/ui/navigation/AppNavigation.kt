package com.unes.projecttracker.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.unes.projecttracker.AppContainer
import com.unes.projecttracker.ui.category.CategoriesScreen
import com.unes.projecttracker.ui.category.CategoriesViewModel
import com.unes.projecttracker.ui.category.CategoryDetailScreen
import com.unes.projecttracker.ui.category.CategoryDetailViewModel
import com.unes.projecttracker.ui.estimates.EstimatesScreen
import com.unes.projecttracker.ui.estimates.EstimatesViewModel
import com.unes.projecttracker.ui.home.HomeScreen
import com.unes.projecttracker.ui.home.HomeViewModel
import com.unes.projecttracker.ui.project.ProjectDetailScreen
import com.unes.projecttracker.ui.project.ProjectDetailViewModel
import com.unes.projecttracker.ui.settings.SettingsScreen
import com.unes.projecttracker.ui.settings.SettingsViewModel
import com.unes.projecttracker.ui.stats.StatisticsScreen
import com.unes.projecttracker.ui.stats.StatisticsViewModel
import kotlinx.coroutines.flow.first

object Routes {
    const val HOME = "home"
    const val PROJECT = "project/{projectId}?add={add}"
    const val STATS = "stats/{projectId}"
    const val ESTIMATES = "estimates/{projectId}"
    const val SETTINGS = "settings"
    const val CATEGORIES = "categories"
    const val CATEGORY = "category/{categoryId}"

    fun project(id: String, add: Boolean = false) = "project/$id?add=$add"
    fun stats(id: String) = "stats/$id"
    fun estimates(id: String) = "estimates/$id"
    fun category(id: String) = "category/$id"
}

private const val ANIM_MS = 280

@Composable
fun AppNavigation(
    container: AppContainer,
    addExpenseRequest: Int,
    navController: NavHostController = rememberNavController()
) {
    var startupHandled by rememberSaveable { mutableStateOf(false) }
    var handledAddRequest by rememberSaveable { mutableIntStateOf(0) }

    // On first launch, open the only active project directly (common single-project use).
    // A launcher "Add expense" shortcut opens the last used project with the editor.
    LaunchedEffect(addExpenseRequest) {
        val wantsAdd = addExpenseRequest > handledAddRequest
        if (startupHandled && !wantsAdd) return@LaunchedEffect
        val active = container.projectRepository.getProjectOverviews().first()
            .filter { !it.project.isArchived }
            .map { it.project.id }
        val lastId = container.settingsRepository.settings.value.lastProjectId?.takeIf { it in active }
        val target = when {
            wantsAdd -> lastId ?: active.singleOrNull() ?: active.firstOrNull()
            active.size == 1 -> active.single()
            else -> null
        }
        startupHandled = true
        handledAddRequest = addExpenseRequest
        if (target != null) {
            navController.navigate(Routes.project(target, add = wantsAdd)) {
                popUpTo(Routes.HOME)
                launchSingleTop = true
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = Routes.HOME,
        enterTransition = { slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(ANIM_MS), initialOffset = { it / 5 }) + fadeIn(tween(ANIM_MS)) },
        exitTransition = { fadeOut(tween(ANIM_MS / 2)) },
        popEnterTransition = { fadeIn(tween(ANIM_MS)) },
        popExitTransition = { slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(ANIM_MS), targetOffset = { it / 5 }) + fadeOut(tween(ANIM_MS)) }
    ) {
        composable(Routes.HOME) {
            HomeScreen(
                viewModel = viewModel(factory = HomeViewModel.Factory),
                onOpenProject = { navController.navigate(Routes.project(it)) { launchSingleTop = true } },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) }
            )
        }

        composable(
            route = Routes.PROJECT,
            arguments = listOf(
                navArgument(ProjectDetailViewModel.ARG_PROJECT_ID) { type = NavType.StringType },
                navArgument(ProjectDetailViewModel.ARG_ADD) { type = NavType.BoolType; defaultValue = false }
            )
        ) { entry ->
            val projectId = entry.arguments?.getString(ProjectDetailViewModel.ARG_PROJECT_ID).orEmpty()
            ProjectDetailScreen(
                viewModel = viewModel(factory = ProjectDetailViewModel.Factory),
                onBack = {
                    if (!navController.popBackStack(Routes.HOME, inclusive = false)) {
                        navController.navigate(Routes.HOME) { popUpTo(0) }
                    }
                },
                onOpenStatistics = { navController.navigate(Routes.stats(projectId)) },
                onOpenEstimates = { navController.navigate(Routes.estimates(projectId)) },
                onManageCategories = { navController.navigate(Routes.CATEGORIES) }
            )
        }

        composable(
            route = Routes.STATS,
            arguments = listOf(navArgument(StatisticsViewModel.ARG_PROJECT_ID) { type = NavType.StringType })
        ) { entry ->
            val projectId = entry.arguments?.getString(StatisticsViewModel.ARG_PROJECT_ID).orEmpty()
            StatisticsScreen(
                viewModel = viewModel(factory = StatisticsViewModel.Factory),
                onBack = { navController.popBackStack() },
                onOpenEstimates = { navController.navigate(Routes.estimates(projectId)) { launchSingleTop = true } }
            )
        }

        composable(
            route = Routes.ESTIMATES,
            arguments = listOf(navArgument(EstimatesViewModel.ARG_PROJECT_ID) { type = NavType.StringType })
        ) {
            EstimatesScreen(
                viewModel = viewModel(factory = EstimatesViewModel.Factory),
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(
                viewModel = viewModel(factory = SettingsViewModel.Factory),
                onBack = { navController.popBackStack() },
                onOpenCategories = { navController.navigate(Routes.CATEGORIES) }
            )
        }

        composable(Routes.CATEGORIES) {
            CategoriesScreen(
                viewModel = viewModel(factory = CategoriesViewModel.Factory),
                onBack = { navController.popBackStack() },
                onOpenCategory = { navController.navigate(Routes.category(it)) }
            )
        }

        composable(
            route = Routes.CATEGORY,
            arguments = listOf(navArgument(CategoryDetailViewModel.ARG_CATEGORY_ID) { type = NavType.StringType })
        ) {
            CategoryDetailScreen(
                viewModel = viewModel(factory = CategoryDetailViewModel.Factory),
                onBack = { navController.popBackStack() }
            )
        }
    }
}
