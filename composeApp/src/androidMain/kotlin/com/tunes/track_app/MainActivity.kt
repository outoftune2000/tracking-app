package com.tunes.track_app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.tunes.track_app.receiver.BootReceiver
import com.tunes.track_app.ui.navigation.Screen
import com.tunes.track_app.ui.navigation.TrackAppNavHost
import com.tunes.track_app.ui.theme.TrackAppTheme

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        val isDark = SharedPrefsManager.isDarkTheme(this)
        setTheme(if (isDark) R.style.Theme_TrackApp_Dark else R.style.Theme_TrackApp)

        super.onCreate(savedInstanceState)

        NotificationHelper.createNotificationChannel(this)
        BootReceiver.scheduleLimitChecks(this)

        setContent {
            TrackAppTheme {
                MainContent()
            }
        }
    }
}

@Composable
fun MainContent() {
    val navController = rememberNavController()

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val bottomNavItems = listOf(
        Triple(Screen.Home.route, "Home", Icons.Filled.Home),
        Triple(Screen.Insights.route, "Insights", Icons.Filled.BarChart),
        Triple(Screen.Tasks.route, "Tasks", Icons.Filled.CheckCircle)
    )

    val showBottomNav = currentRoute in bottomNavItems.map { it.first }

    var fabEvent by remember { mutableStateOf(0L) }

    Scaffold(
        floatingActionButton = {
            if (showBottomNav) {
                when (currentRoute) {
                    Screen.Home.route -> FloatingActionButton(
                        onClick = { navController.navigate(Screen.AppSelection.route) }
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Add App")
                    }
                    Screen.Insights.route -> FloatingActionButton(
                        onClick = { fabEvent = System.currentTimeMillis() }
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Add Goal")
                    }
                    Screen.Tasks.route -> FloatingActionButton(
                        onClick = { fabEvent = System.currentTimeMillis() }
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Add Task")
                    }
                }
            }
        },
        bottomBar = {
            if (showBottomNav) {
                NavigationBar {
                    bottomNavItems.forEach { (route, label, icon) ->
                        NavigationBarItem(
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label) },
                            selected = currentRoute == route,
                            onClick = {
                                if (currentRoute != route) {
                                    navController.navigate(route) {
                                        popUpTo(Screen.Home.route) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
) { paddingValues ->
        TrackAppNavHost(
            navController = navController,
            onRequestPermission = { },
            fabEvent = fabEvent,
            bottomPadding = paddingValues
        )
    }
}