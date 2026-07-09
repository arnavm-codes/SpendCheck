package com.example.spendcheck.ui.nav

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.spendcheck.settings.AppPreferences
import com.example.spendcheck.settings.ThemeMode
import com.example.spendcheck.ui.components.BottomTab
import com.example.spendcheck.ui.components.BottomTaskBar
import com.example.spendcheck.ui.screens.AddEditTransactionScreen
import com.example.spendcheck.ui.screens.ChartsScreen
import com.example.spendcheck.ui.screens.SettingsScreen
import com.example.spendcheck.ui.screens.TransactionListScreen
import com.example.spendcheck.ui.viewmodel.TransactionViewModel

/** All the destinations (screens) in the app, and how their routes are built. */
private object Routes {
    const val LIST = "list"
    const val CHARTS = "charts"
    const val SETTINGS = "settings"
    const val ADD_EDIT = "add_edit?id={id}"

    fun addEdit(id: Long? = null) = if (id == null) "add_edit" else "add_edit?id=$id"
}

/**
 * The app's single NavHost, wiring together all four screens (list, add/edit, charts,
 * settings). This is the "map" of how screens can navigate to each other - each screen
 * itself stays unaware of the others and just calls the lambda callbacks passed into it.
 *
 * [BottomTaskBar] is hosted once here, outside the NavHost, rather than inside each
 * individual screen - that's what keeps it on-screen and unchanging as you move between
 * List/Charts/Settings, instead of it disappearing and re-appearing (with a fresh
 * animation) on every navigation. It's hidden only for the Add/Edit screen, which is a
 * full-screen form with its own bottom keypad UI.
 */
@Composable
fun SpendCheckNavGraph(
    viewModel: TransactionViewModel,
    preferences: AppPreferences,
    onThemeChanged: (ThemeMode) -> Unit,
    navController: NavHostController = rememberNavController()
) {
    val currentBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentBackStackEntry?.destination?.route
    val showBottomBar = currentRoute != Routes.ADD_EDIT

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                BottomTaskBar(
                    activeTab = when (currentRoute) {
                        Routes.LIST -> BottomTab.HOME
                        Routes.CHARTS -> BottomTab.CHARTS
                        Routes.SETTINGS -> BottomTab.SETTINGS
                        else -> null
                    },
                    onHomeClick = {
                        navController.navigate(Routes.LIST) {
                            popUpTo(Routes.LIST) { inclusive = true }
                        }
                    },
                    onChartsClick = { navController.navigate(Routes.CHARTS) { launchSingleTop = true } },
                    onAddClick = { navController.navigate(Routes.addEdit()) },
                    onSettingsClick = { navController.navigate(Routes.SETTINGS) { launchSingleTop = true } }
                )
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding())) {
            NavHost(navController = navController, startDestination = Routes.LIST) {
                composable(Routes.LIST) {
                    TransactionListScreen(
                        viewModel = viewModel,
                        onTransactionClick = { id -> navController.navigate(Routes.addEdit(id)) }
                    )
                }

                composable(
                    route = Routes.ADD_EDIT,
                    arguments = listOf(
                        navArgument("id") {
                            type = NavType.LongType
                            defaultValue = -1L
                        }
                    )
                ) { backStackEntry ->
                    val id = backStackEntry.arguments?.getLong("id") ?: -1L
                    AddEditTransactionScreen(
                        viewModel = viewModel,
                        transactionId = if (id == -1L) null else id,
                        onDone = { navController.popBackStack() }
                    )
                }

                composable(Routes.CHARTS) {
                    ChartsScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                }

                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        viewModel = viewModel,
                        preferences = preferences,
                        onThemeChanged = onThemeChanged,
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}
