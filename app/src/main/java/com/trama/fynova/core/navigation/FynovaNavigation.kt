package com.trama.fynova.core.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.trama.fynova.core.designsystem.components.FynovaBottomBar
import com.trama.fynova.core.designsystem.components.MainTab
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.trama.fynova.feature.addedit.AddEditRoute
import com.trama.fynova.feature.calendar.CalendarRoute
import com.trama.fynova.feature.history.HistoryRoute
import com.trama.fynova.feature.home.HomeRoute
import com.trama.fynova.feature.settings.AppearanceRoute
import com.trama.fynova.feature.settings.BackupRoute
import com.trama.fynova.feature.settings.ImportExportRoute
import com.trama.fynova.feature.settings.LicensesRoute
import com.trama.fynova.feature.settings.SettingsRoute
import com.trama.fynova.feature.subscriptions.DetailRoute
import com.trama.fynova.feature.subscriptions.SubscriptionsRoute

object Routes {
    const val Add = "add"
    const val History = "history"
    const val Appearance = "appearance"
    const val Backup = "backup"
    const val ImportExport = "import_export"
    const val Licenses = "licenses"
    const val EditPattern = "edit/{id}"
    fun edit(id: Long) = "edit/$id"
    const val DetailPattern = "subscription/{id}"
    fun detail(id: Long) = "subscription/$id"
}

private fun AnimatedContentTransitionScope<androidx.navigation.NavBackStackEntry>.betweenTabs() =
    MainTab.fromRoute(initialState.destination.route) != null && MainTab.fromRoute(targetState.destination.route) != null

/**
 * Raíz de la interfaz: barra inferior compartida por las cuatro secciones principales.
 * El formulario de añadir se abre a pantalla completa, sin barra, como en el diseño.
 */
@Composable
fun FynovaRoot() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentTab = MainTab.fromRoute(backStackEntry?.destination?.route)
    val appContainer = (androidx.compose.ui.platform.LocalContext.current.applicationContext as com.trama.fynova.FynovaApp).container
    val goToTab: (MainTab) -> Unit = { tab ->
        if (tab == currentTab) appContainer.tabReselected.tryEmit(tab.route)
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (currentTab != null) {
                FynovaBottomBar(
                    selected = currentTab,
                    onTabClick = goToTab,
                    onAddClick = { navController.navigate(Routes.Add) { launchSingleTop = true } },
                )
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = MainTab.Home.route,
            modifier = Modifier.padding(bottom = padding.calculateBottomPadding()),
            // Entre pestañas el cambio es instantáneo; las subpantallas (detalle, añadir, historial…) entran deslizando desde la derecha.
            enterTransition = { if (betweenTabs()) EnterTransition.None else slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(280)) },
            exitTransition = { if (betweenTabs()) ExitTransition.None else slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(280), targetOffset = { it / 4 }) },
            popEnterTransition = { if (betweenTabs()) EnterTransition.None else slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(280), initialOffset = { it / 4 }) },
            popExitTransition = { if (betweenTabs()) ExitTransition.None else slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(280)) },
        ) {
            composable(MainTab.Home.route) {
                HomeRoute(
                    onOpenSubscription = { navController.navigate(Routes.detail(it)) },
                    onOpenFilter = { goToTab(MainTab.Subscriptions) },
                    onHistory = { navController.navigate(Routes.History) },
                    onCalendar = { goToTab(MainTab.Calendar) },
                    onAdd = { navController.navigate(Routes.Add) { launchSingleTop = true } },
                )
            }
            composable(Routes.History) {
                HistoryRoute(
                    onBack = { navController.popBackStack() },
                    onOpenSubscription = { navController.navigate(Routes.detail(it)) },
                )
            }
            composable(MainTab.Subscriptions.route) { SubscriptionsRoute(onOpen = { navController.navigate(Routes.detail(it)) }) }
            composable(Routes.DetailPattern, arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
                DetailRoute(
                    id = entry.arguments?.getLong("id") ?: return@composable,
                    onBack = { navController.popBackStack() },
                    onEdit = { navController.navigate(Routes.edit(it)) },
                )
            }
            composable(MainTab.Calendar.route) { CalendarRoute(onOpenSubscription = { navController.navigate(Routes.detail(it)) }) }
            composable(MainTab.Settings.route) {
                SettingsRoute(
                    onOpenAppearance = { navController.navigate(Routes.Appearance) },
                    onOpenBackup = { navController.navigate(Routes.Backup) },
                    onOpenImportExport = { navController.navigate(Routes.ImportExport) },
                    onOpenLicenses = { navController.navigate(Routes.Licenses) },
                )
            }
            composable(Routes.Backup) { BackupRoute(onBack = { navController.popBackStack() }) }
            composable(Routes.ImportExport) { ImportExportRoute(onBack = { navController.popBackStack() }) }
            composable(Routes.Licenses) { LicensesRoute(onBack = { navController.popBackStack() }) }
            composable(Routes.Appearance) { AppearanceRoute(onBack = { navController.popBackStack() }) }
            composable(Routes.Add) { AddEditRoute(subscriptionId = null, onBack = { navController.popBackStack() }) }
            composable(Routes.EditPattern, arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
                AddEditRoute(subscriptionId = entry.arguments?.getLong("id"), onBack = { navController.popBackStack() })
            }
        }
    }
}
