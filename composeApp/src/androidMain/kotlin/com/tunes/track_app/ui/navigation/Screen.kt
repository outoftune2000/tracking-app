package com.tunes.track_app.ui.navigation

sealed class Screen(val route: String, val label: String) {
    data object Home : Screen("home", "Home")
    data object Insights : Screen("insights", "Insights")
    data object Tasks : Screen("tasks", "Tasks")
    data object AppDetail : Screen("app_detail/{packageName}", "App Detail") {
        fun createRoute(packageName: String) = "app_detail/$packageName"
    }
    data object AppSelection : Screen("app_selection", "Select Apps")
    data object Settings : Screen("settings", "Settings")
}

val bottomNavScreens = listOf(Screen.Home, Screen.Insights, Screen.Tasks)