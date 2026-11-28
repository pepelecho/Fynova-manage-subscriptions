package com.trama.fynova.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.trama.fynova.core.designsystem.icons.LucideIcons
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.trama.fynova.FynovaApp
import com.trama.fynova.R
import com.trama.fynova.core.designsystem.TwoColumn
import com.trama.fynova.core.designsystem.contentWidth
import com.trama.fynova.core.designsystem.isLargeText
import com.trama.fynova.core.designsystem.FynovaTheme
import com.trama.fynova.core.designsystem.charts.BarPoint
import com.trama.fynova.core.designsystem.charts.CategoryDonut
import com.trama.fynova.core.designsystem.charts.DonutSlice
import com.trama.fynova.core.designsystem.charts.SpendingBarChart
import com.trama.fynova.core.designsystem.components.FynovaCard
import com.trama.fynova.core.designsystem.components.FynovaHeader
import com.trama.fynova.core.designsystem.components.HeaderIconButton
import com.trama.fynova.core.designsystem.components.HeaderLogo
import com.trama.fynova.core.designsystem.components.UpcomingChargeRow
import com.trama.fynova.core.designsystem.icons.FynovaIcons
import com.trama.fynova.core.designsystem.categoryNameRes
import com.trama.fynova.core.designsystem.label
import com.trama.fynova.core.designsystem.components.FitText
import com.trama.fynova.core.util.MoneyFormatter
import com.trama.fynova.domain.calc.ChartRange
import com.trama.fynova.notifications.NOTIFICATION_PERMISSION
import com.trama.fynova.notifications.notificationPermissionMissing
import com.trama.fynova.domain.model.StatusFilter
import java.time.LocalDate

@Composable
fun HomeRoute(
    onOpenSubscription: (Long) -> Unit,
    onOpenFilter: (StatusFilter) -> Unit,
    onHistory: () -> Unit,
    onCalendar: () -> Unit,
    onAdd: () -> Unit,
) {
    val context = LocalContext.current
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val container = (LocalContext.current.applicationContext as FynovaApp).container
    val vm: HomeViewModel = viewModel(factory = viewModelFactory { initializer { HomeViewModel(container) } })
    val state by vm.uiState.collectAsState()
    HomeScreen(
        state = state,
        onRange = vm::onRange,
        onOpenSubscription = onOpenSubscription,
        onOpenFilter = { vm.requestFilter(it); onOpenFilter(it) },
        onHistory = onHistory,
        onCalendar = onCalendar,
        onSeeAllCharges = { container.calendarListRequests.value = true; onCalendar() },
        onAdd = onAdd,
        onToggleReminders = { enabled ->
            if (enabled && notificationPermissionMissing(context)) notificationPermission.launch(NOTIFICATION_PERMISSION)
            vm.setReminders(enabled)
        },
    )
}

@Composable
fun HomeScreen(
    state: HomeUiState,
    onRange: (ChartRange) -> Unit,
    onOpenSubscription: (Long) -> Unit,
    onOpenFilter: (StatusFilter) -> Unit,
    onHistory: () -> Unit,
    onCalendar: () -> Unit,
    onSeeAllCharges: () -> Unit,
    onAdd: () -> Unit,
    onToggleReminders: (Boolean) -> Unit,
) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        FynovaHeader(
            title = stringResource(R.string.nav_home),
            leading = { HeaderLogo() },
            // Acceso rápido a los recordatorios: rellena = activados, de trazo = desactivados.
            actions = {
                HeaderIconButton(
                    if (state.remindersEnabled) FynovaIcons.BellFilled else FynovaIcons.Bell,
                    stringResource(if (state.remindersEnabled) R.string.cd_reminders_on else R.string.cd_reminders_off),
                    Modifier.testTag("bell_button"),
                    onClick = { onToggleReminders(!state.remindersEnabled) },
                )
            },
        )
        if (!state.loaded) return@Column
        val listState = androidx.compose.foundation.lazy.rememberLazyListState()
        com.trama.fynova.core.navigation.ScrollToTopOnTabReselect("home") { listState.animateScrollToItem(0) }
        LazyColumn(
            Modifier.fillMaxHeight().contentWidth().testTag("home_list"),
            state = listState,
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (!state.hasAny) {
                item { EmptyHome(onAdd) }
                return@LazyColumn
            }
            item { SummaryCard(state) }
            item { QuickTiles(state, onOpenFilter, onHistory) }
            item { EvolutionCard(state, onRange) }
            item { CategoriesCard(state) }
            item { UpcomingCard(state, onOpenSubscription, onSeeAllCharges) }
        }
    }
}

@Composable
private fun SummaryCard(state: HomeUiState) {
    FynovaCard {
        TwoColumn(Modifier.padding(horizontal = 20.dp, vertical = 18.dp), secondWeight = 0.9f, first = { m -> Column(m, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.home_month_spend), style = MaterialTheme.typography.bodyMedium, color = FynovaTheme.colors.textSecondary)
                FitText(MoneyFormatter.format(state.monthlyMinor, state.currencyCode), MaterialTheme.typography.displaySmall, Modifier.testTag("monthly_total"))
                // Lo ya cobrado (verde) y lo que falta por cobrar este mes (ámbar)
                @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
                androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusTag(
                        stringResource(R.string.home_paid_amount, MoneyFormatter.format(state.paidMinor, state.currencyCode)),
                        FynovaTheme.colors.positive, FynovaTheme.colors.positiveContainer, Modifier.testTag("paid_tag"),
                    )
                    StatusTag(
                        stringResource(R.string.home_pending_amount, MoneyFormatter.format(state.pendingMinor, state.currencyCode)),
                        FynovaTheme.colors.onPendingContainer, FynovaTheme.colors.pendingContainer, Modifier.testTag("pending_tag"),
                    )
                }
            } }, second = { m -> Column(m, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(FynovaIcons.Calendar, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                    Column {
                        FitText(MoneyFormatter.format(state.annualMinor, state.currencyCode), MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        Text(stringResource(R.string.home_annual_estimated), style = MaterialTheme.typography.labelMedium, color = FynovaTheme.colors.textSecondary)
                    }
                }
                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(FynovaIcons.Layers, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                    Column {
                        Text("${state.activeCount}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        Text(stringResource(R.string.home_active_subscriptions), style = MaterialTheme.typography.labelMedium, color = FynovaTheme.colors.textSecondary)
                    }
                }
            } })
    }
}

@Composable
private fun StatusTag(text: String, color: Color, container: Color, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = color,
        modifier = modifier.clip(RoundedCornerShape(10.dp)).background(container).padding(horizontal = 10.dp, vertical = 5.dp),
    )
}

@Composable
private fun QuickTiles(state: HomeUiState, onOpenFilter: (StatusFilter) -> Unit, onHistory: () -> Unit) {
    if (isLargeText()) {
        // Con letra muy grande cada rectángulo ocupa una fila entera.
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Tile(FynovaIcons.Layers, "${state.activeCount}", stringResource(R.string.home_tile_active), Modifier.fillMaxWidth().testTag("tile_active")) { onOpenFilter(StatusFilter.ACTIVE) }
            Tile(FynovaIcons.Pause, "${state.pausedCount}", stringResource(R.string.home_tile_paused), Modifier.fillMaxWidth().testTag("tile_paused")) { onOpenFilter(StatusFilter.PAUSED) }
            Tile(FynovaIcons.History, null, stringResource(R.string.home_tile_history), Modifier.fillMaxWidth().testTag("tile_history"), showChevron = true) { onHistory() }
        }
        return
    }
    // Los tres rectángulos tienen la misma altura (la de los que llevan dos líneas de texto).
    Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Tile(FynovaIcons.Layers, "${state.activeCount}", stringResource(R.string.home_tile_active), Modifier.weight(1f).testTag("tile_active")) { onOpenFilter(StatusFilter.ACTIVE) }
        Tile(FynovaIcons.Pause, "${state.pausedCount}", stringResource(R.string.home_tile_paused), Modifier.weight(1f).testTag("tile_paused")) { onOpenFilter(StatusFilter.PAUSED) }
        Tile(FynovaIcons.History, null, stringResource(R.string.home_tile_history), Modifier.weight(1.3f).testTag("tile_history"), showChevron = true) { onHistory() }
    }
}

@Composable
private fun Tile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String?,
    label: String,
    modifier: Modifier = Modifier,
    showChevron: Boolean = false,
    onClick: () -> Unit,
) {
    FynovaCard(modifier.fillMaxHeight().clickable(onClick = onClick)) {
        Row(Modifier.fillMaxHeight().padding(horizontal = 10.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
            Column(Modifier.weight(1f)) {
                if (value != null) Text(value, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                Text(label, style = MaterialTheme.typography.labelMedium, color = if (value != null) FynovaTheme.colors.textSecondary else MaterialTheme.colorScheme.onSurface, maxLines = 1)
            }
            if (showChevron) Icon(FynovaIcons.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun EvolutionCard(state: HomeUiState, onRange: (ChartRange) -> Unit) {
    val months = stringArrayResource(R.array.months_short)
    val bars = state.bars.map { BarPoint(months[it.month.monthValue - 1], it.amountMinor, it.isCurrent, it.pendingMinor) }
    var selected by remember(state.range, bars.size) { mutableIntStateOf(bars.indexOfFirst { it.isCurrent }.coerceAtLeast(0)) }
    FynovaCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.home_evolution), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f).semantics { heading() })
            }
            RangeSelector(state.range, onRange)
            if (bars.all { it.amountMinor == 0L }) {
                Text(
                    stringResource(R.string.home_chart_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = FynovaTheme.colors.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp),
                )
            } else {
                SpendingBarChart(bars, state.currencyCode, selected, { selected = it }, Modifier.testTag("evolution_chart"))
                if (state.pendingMinor > 0) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        LegendDot(MaterialTheme.colorScheme.primary, stringResource(R.string.home_legend_paid))
                        Spacer(Modifier.size(18.dp))
                        LegendDot(FynovaTheme.colors.pending, stringResource(R.string.home_legend_pending))
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(12.dp).clip(RoundedCornerShape(4.dp)).background(color))
        Text(label, style = MaterialTheme.typography.labelMedium, color = FynovaTheme.colors.textSecondary)
    }
}

@Composable
private fun RangeSelector(selected: ChartRange, onRange: (ChartRange) -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(50)).background(FynovaTheme.colors.accentContainer).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        listOf(
            ChartRange.SIX to R.string.home_range_6,
            ChartRange.TWELVE to R.string.home_range_12,
            ChartRange.ALL to R.string.home_range_all,
        ).forEach { (range, label) ->
            val isSelected = range == selected
            Text(
                stringResource(label),
                style = MaterialTheme.typography.labelLarge,
                color = if (isSelected) MaterialTheme.colorScheme.surface else FynovaTheme.colors.textSecondary,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent)
                    .clickable { onRange(range) }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun CategoriesCard(state: HomeUiState) {
    FynovaCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(stringResource(R.string.home_categories), style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                CategoryDonut(
                    slices = state.categories.map { DonutSlice(Color(it.colorArgb), it.monthlyMinor) },
                    centerTitle = MoneyFormatter.format(state.monthlyMinor, state.currencyCode),
                    centerSubtitle = stringResource(R.string.home_this_month),
                )
                Column(Modifier.weight(1f)) {
                    state.categories.forEachIndexed { index, slice ->
                        if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            // Mismo color que su porción del gráfico, con el icono de la categoría (claro u oscuro según el fondo).
                            val sliceColor = Color(slice.colorArgb)
                            Box(Modifier.size(28.dp).clip(RoundedCornerShape(9.dp)).background(sliceColor), contentAlignment = Alignment.Center) {
                                Icon(
                                    LucideIcons.forKey(if (slice.kind == SliceKind.CATEGORY) slice.key else null), null,
                                    tint = if (sliceColor.luminance() > 0.45f) Color(0xFF1F2937) else Color.White,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                            Column(Modifier.weight(1f)) {
                                Text(sliceName(slice), style = MaterialTheme.typography.labelLarge, maxLines = 1)
                                Text(
                                    MoneyFormatter.format(slice.monthlyMinor, state.currencyCode),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = FynovaTheme.colors.textSecondary,
                                    maxLines = 1,
                                )
                            }
                            Text("${slice.percent} %", style = MaterialTheme.typography.labelLarge, color = FynovaTheme.colors.textSecondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun sliceName(slice: CategorySlice): String = when (slice.kind) {
    SliceKind.CATEGORY -> categoryNameRes(slice.key)?.let { stringResource(it) } ?: slice.name.orEmpty()
    SliceKind.UNCATEGORIZED -> stringResource(R.string.form_no_category)
    SliceKind.OTHER -> stringResource(R.string.home_other_categories)
}

@Composable
private fun UpcomingCard(state: HomeUiState, onOpenSubscription: (Long) -> Unit, onCalendar: () -> Unit) {
    FynovaCard {
        Column(Modifier.padding(vertical = 16.dp)) {
            Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.home_upcoming), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f).semantics { heading() })
                Row(Modifier.clickable(onClick = onCalendar), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.home_see_all), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Icon(FynovaIcons.ChevronRight, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(Modifier.height(8.dp))
            state.upcoming.forEachIndexed { index, item ->
                if (index > 0) HorizontalDivider(Modifier.padding(start = 16.dp), color = MaterialTheme.colorScheme.outline)
                UpcomingChargeRow(
                    date = item.date,
                    name = item.name,
                    logoPath = item.logoPath,
                    periodLabel = item.period.label(),
                    amountText = MoneyFormatter.format(item.amountMinor, state.currencyCode),
                    modifier = Modifier.testTag("upcoming_row"),
                    paid = item.prepaid,
                    onClick = { onOpenSubscription(item.subscriptionId) },
                )
            }
            run {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(FynovaTheme.colors.accentContainer)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(FynovaIcons.Bell, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                    Text(
                        if (state.upcomingCount > 0) pluralStringResource(R.plurals.home_upcoming_banner, state.upcomingCount, state.upcomingCount, state.upcomingDays)
                        else stringResource(R.string.home_upcoming_none, state.upcomingDays),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.testTag("upcoming_banner"),
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyHome(onAdd: () -> Unit) {
    FynovaCard {
        Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.home_empty_title), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            Text(stringResource(R.string.home_empty_body), style = MaterialTheme.typography.bodyMedium, color = FynovaTheme.colors.textSecondary, textAlign = TextAlign.Center)
            Button(onClick = onAdd, shape = RoundedCornerShape(28.dp), modifier = Modifier.testTag("home_add_button")) {
                Text(stringResource(R.string.home_empty_button))
            }
        }
    }
}
