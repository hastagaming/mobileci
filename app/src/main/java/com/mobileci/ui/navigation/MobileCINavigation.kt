package com.mobileci.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.mobileci.ui.screen.*

sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    object Home : Screen("home", "Home", Icons.Filled.Home)
    object Projects : Screen("projects", "Projects", Icons.Filled.Folder)
    object Builds : Screen("builds", "Builds", Icons.Filled.Build)
    object Logs : Screen("logs", "Logs", Icons.Filled.Article)
    object Artifacts : Screen("artifacts", "Artifacts", Icons.Filled.Archive)
    object Settings : Screen("settings", "Settings", Icons.Filled.Settings)
    object Terminal : Screen("terminal", "Terminal", Icons.Filled.Terminal)
}

@Composable
fun MobileCINavigation() {
    val navController = rememberNavController()

    val items = listOf(
        Screen.Home,
        Screen.Projects,
        Screen.Builds,
        Screen.Terminal,
        Screen.Logs,
        Screen.Artifacts,
        Screen.Settings
    )

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = androidx.compose.ui.graphics.Color(0xFF1A1A3E)
            ) {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination

                items.forEach { screen ->
                    NavigationBarItem(
                        icon = { Icon(screen.icon, contentDescription = screen.title) },
                        label = { Text(screen.title) },
                        selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true,
                        alwaysShowLabel = false,
                        onClick = {
                            navController.navigate(screen.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Home.route) {
                HomeScreen(navController = navController)
            }
            composable(Screen.Projects.route) {
                ProjectsScreen(navController = navController)
            }
            composable(Screen.Builds.route) {
                BuildsScreen(navController = navController)
            }
            composable(Screen.Logs.route) {
                LogsScreen(navController = navController)
            }
            composable(Screen.Artifacts.route) {
                ArtifactsScreen(navController = navController)
            }
            composable(Screen.Settings.route) {
                SettingsScreen(navController = navController)
            }
            composable(Screen.Terminal.route) {
                TerminalScreen(navController = navController)
            }
        }
    }
}