package com.tunes.track_app.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.tunes.track_app.ui.screens.AppDetailScreen
import com.tunes.track_app.ui.screens.AppSelectionScreen
import com.tunes.track_app.ui.screens.HomeScreen
import com.tunes.track_app.ui.screens.InsightsScreen
import com.tunes.track_app.ui.screens.SettingsScreen
import com.tunes.track_app.ui.screens.TasksScreen

@Composable
fun TrackAppNavHost(
    navController: NavHostController,
    onRequestPermission: () -> Unit
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Home.route
    ) {
        composable(Screen.Home.route) {
            HomeScreen(
                onAppClick = { packageName ->
                    navController.navigate(Screen.AppDetail.createRoute(packageName))
                },
                onAddAppClick = {
                    navController.navigate(Screen.AppSelection.route)
                },
                onRequestPermission = onRequestPermission
            )
        }

        composable(Screen.Insights.route) {
            InsightsScreen()
        }

        composable(Screen.Tasks.route) {
            TasksScreen()
        }

        composable(
            route = Screen.AppDetail.route,
            arguments = listOf(navArgument("packageName") { type = NavType.StringType })
        ) { backStackEntry ->
            val packageName = backStackEntry.arguments?.getString("packageName") ?: return@composable
            AppDetailScreen(
                packageName = packageName,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Screen.AppSelection.route) {
            AppSelectionScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable(Screen.Settings.route) {
            SettingsScreen()
        }
    }
}