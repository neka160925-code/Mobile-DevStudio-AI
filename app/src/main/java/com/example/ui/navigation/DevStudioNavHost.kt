package com.example.ui.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.di.AppContainer
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.workspace.WorkspaceScreen
import com.example.ui.viewmodel.HomeViewModel
import com.example.ui.viewmodel.SettingsViewModel
import com.example.ui.viewmodel.WorkspaceViewModel

object DevStudioRoutes {
    const val HOME = "home"
    const val SETTINGS = "settings"
    const val WORKSPACE_PATTERN = "workspace/{projectId}"

    fun workspace(projectId: Long): String = "workspace/$projectId"
}

@Composable
fun DevStudioNavHost(container: AppContainer) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = DevStudioRoutes.HOME
    ) {
        composable(route = DevStudioRoutes.HOME) {
            val vm: HomeViewModel = viewModel(
                factory = HomeViewModel.factory(
                    repository = container.projectRepository,
                    settingsRepository = container.settingsRepository
                )
            )
            HomeScreen(
                viewModel = vm,
                onOpenProject = { projectId ->
                    navController.navigate(DevStudioRoutes.workspace(projectId))
                },
                onOpenSettings = {
                    navController.navigate(DevStudioRoutes.SETTINGS)
                }
            )
        }

        composable(
            route = DevStudioRoutes.WORKSPACE_PATTERN,
            arguments = listOf(navArgument("projectId") { type = NavType.LongType })
        ) { backStackEntry ->
            val projectId = backStackEntry.arguments?.getLong("projectId") ?: return@composable
            val vm: WorkspaceViewModel = viewModel(
                key = "workspace_$projectId",
                factory = WorkspaceViewModel.factory(
                    projectId = projectId,
                    repository = container.projectRepository,
                    settingsRepository = container.settingsRepository
                )
            )
            WorkspaceScreen(
                viewModel = vm,
                onBack = { navController.popBackStack() },
                onOpenSettings = { navController.navigate(DevStudioRoutes.SETTINGS) }
            )
        }

        composable(route = DevStudioRoutes.SETTINGS) {
            val vm: SettingsViewModel = viewModel(
                factory = SettingsViewModel.factory(
                    settingsRepository = container.settingsRepository,
                    geminiClient = container.geminiClient,
                    githubClient = container.githubClient
                )
            )
            SettingsScreen(
                viewModel = vm,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
