package com.wattcoste.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CompareArrows
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.wattcoste.R
import com.wattcoste.ui.bill.BillScanRoute as BillScanScreenRoute
import com.wattcoste.ui.compare.CompareRoute as CompareScreenRoute
import com.wattcoste.ui.editor.EditorRoute as EditorScreenRoute
import com.wattcoste.ui.home.HomeRoute as HomeScreenRoute
import com.wattcoste.ui.pvpc.PvpcRoute as PvpcScreenRoute
import com.wattcoste.ui.result.ResultRoute as ResultScreenRoute
import com.wattcoste.ui.settings.BackupSection
import com.wattcoste.ui.settings.SettingsRoute as SettingsScreenRoute

/** Pestaña de la barra inferior. */
private data class TopLevelDestination(val route: Any, @StringRes val label: Int, val icon: ImageVector)

private val topLevelDestinations = listOf(
    TopLevelDestination(HomeRoute, R.string.nav_home, Icons.Outlined.Home),
    TopLevelDestination(CompareRoute, R.string.nav_compare, Icons.Outlined.CompareArrows),
    TopLevelDestination(PvpcRoute, R.string.nav_best_hour, Icons.Outlined.Schedule),
    TopLevelDestination(SettingsRoute, R.string.nav_settings, Icons.Outlined.Settings),
)

/**
 * Grafo de navegación de la app con barra inferior.
 * La barra solo se muestra en las pantallas principales (no en el editor ni en el resultado).
 */
@Composable
fun WattCosteNavHost() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination
    val showBottomBar = topLevelDestinations.any { top -> destination?.hasRoute(top.route::class) == true }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    topLevelDestinations.forEach { top ->
                        val selected = destination?.hierarchy?.any { it.hasRoute(top.route::class) } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(top.route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(top.icon, contentDescription = null) },
                            label = { Text(stringResource(top.label)) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = HomeRoute,
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
        ) {
            composable<HomeRoute> {
                HomeScreenRoute(
                    onAdd = { navController.navigate(EditorRoute()) },
                    onOpen = { navController.navigate(ResultRoute(it)) },
                )
            }
            composable<EditorRoute> {
                EditorScreenRoute(
                    onBack = { navController.popBackStack() },
                    onSaved = { id ->
                        // Tras guardar, el editor se sustituye por el resultado.
                        navController.navigate(ResultRoute(id)) {
                            popUpTo<EditorRoute> { inclusive = true }
                        }
                    },
                )
            }
            composable<ResultRoute> {
                ResultScreenRoute(
                    onBack = { navController.popBackStack() },
                    onEdit = { navController.navigate(EditorRoute(it)) },
                )
            }
            composable<CompareRoute> { CompareScreenRoute() }
            composable<PvpcRoute> { PvpcScreenRoute() }
            composable<SettingsRoute> {
                SettingsScreenRoute(
                    onReadBill = { navController.navigate(BillScanRoute) },
                    extraContent = { BackupSection() },
                )
            }
            composable<BillScanRoute> {
                BillScanScreenRoute(
                    onBack = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() },
                )
            }
        }
    }
}
