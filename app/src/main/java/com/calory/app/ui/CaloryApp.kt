package com.calory.app.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("today", "Today", Icons.Default.Today),
    Tab("history", "History", Icons.Default.BarChart),
    Tab("settings", "Settings", Icons.Default.Settings),
)

@Composable
fun CaloryApp(vm: CaloryViewModel = viewModel()) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val showBar = tabs.any { it.route == route }

    Scaffold(
        bottomBar = {
            if (showBar) {
                NavigationBar {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = route == tab.route,
                            onClick = {
                                nav.navigate(tab.route) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(tab.label) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(nav, startDestination = "today", modifier = Modifier.padding(padding)) {
            composable("today") {
                TodayScreen(
                    vm = vm,
                    onOpenReview = { nav.navigate("review") },
                    onOpenSettings = { nav.navigate("settings") },
                )
            }
            composable("history") {
                HistoryScreen(vm = vm, onOpenDay = { date -> nav.navigate("day/$date") })
            }
            composable("day/{date}") { entry ->
                val date = entry.arguments?.getString("date") ?: return@composable
                DayScreen(
                    vm = vm,
                    date = date,
                    onBack = { nav.popBackStack() },
                    onOpenReview = { nav.navigate("review") },
                )
            }
            composable("settings") { SettingsScreen(vm = vm) }
            composable("review") {
                ReviewScreen(vm = vm, onClose = { nav.popBackStack() })
            }
        }
    }
}
