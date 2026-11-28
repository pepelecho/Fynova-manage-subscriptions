package com.trama.fynova.core.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation.NamedNavArgument
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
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
    const val DuplicatePattern = "duplicate/{id}"
    fun duplicate(id: Long) = "duplicate/$id"
    fun detail(id: Long) = "subscription/$id"
}

private const val SlideMillis = 300

/** Una pantalla con fondo opaco propio: durante la transición dos pantallas se solapan y, sin fondo, se verían una a través de la otra. */
private fun NavGraphBuilder.screen(
    route: String,
    arguments: List<NamedNavArgument> = emptyList(),
    content: @Composable (NavBackStackEntry) -> Unit,
) = composable(route, arguments) { entry ->
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) { content(entry) }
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

    // La barra inferior se dibuja encima y se desliza hacia abajo al entrar en una subpantalla; el hueco que reserva para el contenido
    // se anima a la vez (misma duración), así no hay saltos ni se recorta la barra.
    var barHeightPx by remember { mutableIntStateOf(0) }
    var lastTab by remember { mutableStateOf(MainTab.Home) }
    if (currentTab != null) lastTab = currentTab
    val density = LocalDensity.current
    val barPadding by animateDpAsState(
        targetValue = if (currentTab != null) with(density) { barHeightPx.toDp() } else 0.dp,
        animationSpec = tween(SlideMillis, easing = FastOutSlowInEasing),
        label = "barPadding",
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
      Box(Modifier.fillMaxSize().padding(innerPadding)) {
        NavHost(
            navController = navController,
            startDestination = MainTab.Home.route,
            modifier = Modifier.padding(bottom = barPadding),
            // Entre pestañas el cambio es instantáneo; las subpantallas (detalle, añadir, historial…) entran deslizando desde la derecha
            // por encima de la pantalla anterior, que se queda casi quieta y opaca (todas las pantallas tienen fondo propio: no se
            // transparenta nada).
            enterTransition = { if (betweenTabs()) EnterTransition.None else slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(SlideMillis, easing = FastOutSlowInEasing)) },
            exitTransition = { if (betweenTabs()) ExitTransition.None else slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(SlideMillis, easing = FastOutSlowInEasing), targetOffset = { it / 6 }) },
            popEnterTransition = { if (betweenTabs()) EnterTransition.None else slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(SlideMillis, easing = FastOutSlowInEasing), initialOffset = { it / 6 }) },
            popExitTransition = { if (betweenTabs()) ExitTransition.None else slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(SlideMillis, easing = FastOutSlowInEasing)) },
        ) {
            screen(MainTab.Home.route) {
                HomeRoute(
                    onOpenSubscription = { navController.navigate(Routes.detail(it)) },
                    onOpenFilter = { goToTab(MainTab.Subscriptions) },
                    onHistory = { navController.navigate(Routes.History) },
                    onCalendar = { goToTab(MainTab.Calendar) },
                    onAdd = { navController.navigate(Routes.Add) { launchSingleTop = true } },
                )
            }
            screen(Routes.History) {
                HistoryRoute(
                    onBack = { navController.popBackStack() },
                    onOpenSubscription = { navController.navigate(Routes.detail(it)) },
                )
            }
            screen(MainTab.Subscriptions.route) { SubscriptionsRoute(onOpen = { navController.navigate(Routes.detail(it)) }) }
            screen(Routes.DetailPattern, arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
                DetailRoute(
                    id = entry.arguments?.getLong("id") ?: return@screen,
                    onBack = { navController.popBackStack() },
                    onEdit = { navController.navigate(Routes.edit(it)) },
                    onDuplicate = { navController.navigate(Routes.duplicate(it)) },
                )
            }
            screen(MainTab.Calendar.route) { CalendarRoute(onOpenSubscription = { navController.navigate(Routes.detail(it)) }) }
            screen(MainTab.Settings.route) {
                SettingsRoute(
                    onOpenAppearance = { navController.navigate(Routes.Appearance) },
                    onOpenBackup = { navController.navigate(Routes.Backup) },
                    onOpenImportExport = { navController.navigate(Routes.ImportExport) },
                    onOpenLicenses = { navController.navigate(Routes.Licenses) },
                )
            }
            screen(Routes.Backup) { BackupRoute(onBack = { navController.popBackStack() }) }
            screen(Routes.ImportExport) { ImportExportRoute(onBack = { navController.popBackStack() }) }
            screen(Routes.Licenses) { LicensesRoute(onBack = { navController.popBackStack() }) }
            screen(Routes.Appearance) { AppearanceRoute(onBack = { navController.popBackStack() }) }
            screen(Routes.Add) { AddEditRoute(subscriptionId = null, onBack = { navController.popBackStack() }) }
            screen(Routes.DuplicatePattern, arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
                AddEditRoute(
                    subscriptionId = null,
                    onBack = { navController.popBackStack() },
                    duplicateOf = entry.arguments?.getLong("id"),
                    // Tras guardar la copia se abre su detalle; el detalle de la original y el formulario salen de la pila
                    onDuplicated = { newId -> navController.navigate(Routes.detail(newId)) { popUpTo(Routes.DetailPattern) { inclusive = true } } },
                )
            }
            screen(Routes.EditPattern, arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
                AddEditRoute(subscriptionId = entry.arguments?.getLong("id"), onBack = { navController.popBackStack() })
            }
        }
        AnimatedVisibility(
            visible = currentTab != null,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(tween(SlideMillis, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(SlideMillis)),
            exit = slideOutVertically(tween(SlideMillis, easing = FastOutSlowInEasing)) { it } + fadeOut(tween(SlideMillis / 2)), // se desvanece al bajar: no pasa por encima de los botones del sistema
        ) {
            Box(Modifier.onSizeChanged { barHeightPx = it.height }) {
                FynovaBottomBar(
                    selected = lastTab,
                    onTabClick = goToTab,
                    onAddClick = { navController.navigate(Routes.Add) { launchSingleTop = true } },
                )
            }
        }
      }
    }
}
