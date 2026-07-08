package com.example.spendcheck.ui.nav

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.spendcheck.settings.AppPreferences
import com.example.spendcheck.settings.ThemeMode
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
 */
@Composable
fun SpendCheckNavGraph(
    viewModel: TransactionViewModel,
    preferences: AppPreferences,
    onThemeChanged: (ThemeMode) -> Unit,
    navController: NavHostController = rememberNavController()
) {
    NavHost(navController = navController, startDestination = Routes.LIST) {
        composable(Routes.LIST) {
            TransactionListScreen(
                viewModel = viewModel,
                onAddClick = { navController.navigate(Routes.addEdit()) },
                onTransactionClick = { id -> navController.navigate(Routes.addEdit(id)) },
                onChartsClick = { navController.navigate(Routes.CHARTS) },
                onSettingsClick = { navController.navigate(Routes.SETTINGS) }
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
                preferences = preferences,
                onThemeChanged = onThemeChanged,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
