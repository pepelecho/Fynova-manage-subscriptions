package com.trama.fynova.feature.calendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.trama.fynova.FynovaApp
import com.trama.fynova.R
import com.trama.fynova.core.designsystem.contentWidth
import com.trama.fynova.core.util.DateFormats
import com.trama.fynova.core.designsystem.FynovaTheme
import com.trama.fynova.core.designsystem.components.FynovaCard
import com.trama.fynova.core.designsystem.components.FynovaHeader
import com.trama.fynova.core.designsystem.components.HeaderIconButton
import com.trama.fynova.core.designsystem.components.PillButton
import com.trama.fynova.core.designsystem.components.HeaderLogo
import com.trama.fynova.core.designsystem.components.SubscriptionAvatar
import com.trama.fynova.core.designsystem.components.UpcomingChargeRow
import com.trama.fynova.core.designsystem.icons.FynovaIcons
import com.trama.fynova.core.designsystem.label
import com.trama.fynova.core.util.MoneyFormatter
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun CalendarRoute(onOpenSubscription: (Long) -> Unit) {
    val container = (LocalContext.current.applicationContext as FynovaApp).container
    val vm: CalendarViewModel = viewModel(factory = viewModelFactory { initializer { CalendarViewModel(container) } })
    val state by vm.uiState.collectAsState()
    CalendarScreen(
        state = state,
        onMode = vm::onMode,
        onPrevious = vm::onPreviousMonth,
        onNext = vm::onNextMonth,
        onMonth = vm::onMonth,
        onToday = vm::onToday,
        onSelectDay = vm::onSelectDay,
        onOpenSubscription = onOpenSubscription,
    )
}

@Composable
fun CalendarScreen(
    state: CalendarUiState,
    onMode: (CalendarMode) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onMonth: (YearMonth) -> Unit,
    onToday: () -> Unit,
    onSelectDay: (LocalDate) -> Unit,
    onOpenSubscription: (Long) -> Unit,
) {
    var pickerOpen by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        FynovaHeader(
            title = stringResource(R.string.nav_calendar),
            leading = { HeaderLogo() },
        )
        if (!state.loaded) return@Column
        LazyColumn(
            Modifier.fillMaxHeight().contentWidth().testTag("calendar_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item { ViewToggle(state.mode, onMode) }
            item { MonthSelector(state.month, onPrevious, onNext) { pickerOpen = true } }
            if (!state.isCurrentMonth) {
                // Atajo para volver al mes actual: solo aparece cuando se está viendo otro mes.
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        PillButton(stringResource(R.string.calendar_today_chip), onClick = onToday, leadingIcon = FynovaIcons.Calendar, modifier = Modifier.testTag("today_chip"))
                    }
                }
            }
            item { MonthSummary(state) }
            if (state.mode == CalendarMode.CALENDAR) {
                item { MonthGrid(state, onSelectDay, onPrevious, onNext) }
                state.selectedDate?.let { date -> item { DayDetail(date, state, onOpenSubscription) } }
                item { MonthStrip(state, onMonth) }
                item {
                    UpcomingCard(state, onOpenSubscription, onShowAll = { onToday(); onMode(CalendarMode.LIST) })
                }
            } else {
                monthList(state, onOpenSubscription)
            }
        }
    }
    if (pickerOpen) MonthPickerDialog(state.month, onPick = { onMonth(it); pickerOpen = false }, onDismiss = { pickerOpen = false })
}

// --- Selector de vista y de mes --------------------------------------------------------------

@Composable
private fun ViewToggle(mode: CalendarMode, onMode: (CalendarMode) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surface)
            .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outline), RoundedCornerShape(50))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Segment(FynovaIcons.Calendar, stringResource(R.string.calendar_view_calendar), mode == CalendarMode.CALENDAR, Modifier.weight(1f).testTag("mode_calendar")) { onMode(CalendarMode.CALENDAR) }
        Segment(FynovaIcons.List, stringResource(R.string.calendar_view_list), mode == CalendarMode.LIST, Modifier.weight(1f).testTag("mode_list")) { onMode(CalendarMode.LIST) }
    }
}

@Composable
private fun Segment(icon: ImageVector, label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val content = if (selected) MaterialTheme.colorScheme.surface else FynovaTheme.colors.textSecondary
    Row(
        modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = content, modifier = Modifier.size(20.dp))
        Spacer(Modifier.size(8.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = content, maxLines = 1)
    }
}

@Composable
private fun MonthSelector(month: YearMonth, onPrevious: () -> Unit, onNext: () -> Unit, onTitleClick: () -> Unit) {
    val monthNames = stringArrayResource(R.array.months_full)
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(FynovaTheme.colors.accentContainer).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HeaderlessIconButton(FynovaIcons.ChevronLeft, stringResource(R.string.cd_previous_month), Modifier.testTag("prev_month"), onPrevious)
        Row(
            Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).clickable(onClick = onTitleClick).padding(vertical = 8.dp).testTag("month_title"),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("${monthNames[month.monthValue - 1]} ${month.year}", style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
            Icon(FynovaIcons.ChevronDown, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
        }
        HeaderlessIconButton(FynovaIcons.ChevronRight, stringResource(R.string.cd_next_month), Modifier.testTag("next_month"), onNext)
    }
}

@Composable
private fun HeaderlessIconButton(icon: ImageVector, description: String, modifier: Modifier, onClick: () -> Unit) {
    Box(modifier.size(48.dp).clip(CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, description, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
    }
}

@Composable
private fun MonthSummary(state: CalendarUiState) {
    val monthNames = stringArrayResource(R.array.months_full)
    val label = if (state.isCurrentMonth) stringResource(R.string.calendar_this_month) else monthNames[state.month.monthValue - 1]
    val count = pluralStringResource(R.plurals.subs_count, state.monthSubscriptionCount, state.monthSubscriptionCount)
    val total = MoneyFormatter.format(state.monthTotalMinor, state.currencyCode)
    Text(
        stringResource(R.string.calendar_summary, label, count, total),
        style = MaterialTheme.typography.bodyMedium,
        color = FynovaTheme.colors.textSecondary,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().testTag("month_summary"),
    )
}

@Composable
private fun MonthPickerDialog(current: YearMonth, onPick: (YearMonth) -> Unit, onDismiss: () -> Unit) {
    val monthNames = stringArrayResource(R.array.months_short)
    var year by remember { mutableIntStateOf(current.year) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.calendar_pick_month)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    HeaderlessIconButton(FynovaIcons.ChevronLeft, stringResource(R.string.cd_previous_year), Modifier, { year-- })
                    Text("$year", style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                    HeaderlessIconButton(FynovaIcons.ChevronRight, stringResource(R.string.cd_next_year), Modifier, { year++ })
                }
                (0 until 4).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        (0 until 3).forEach { col ->
                            val index = row * 3 + col
                            val selected = YearMonth.of(year, index + 1) == current
                            Text(
                                monthNames[index],
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) MaterialTheme.colorScheme.primary else FynovaTheme.colors.accentContainer)
                                    .clickable { onPick(YearMonth.of(year, index + 1)) }
                                    .testTag("pick_month_${index + 1}")
                                    .padding(vertical = 12.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.calendar_pick_close)) } },
    )
}

// --- Cuadrícula del mes -----------------------------------------------------------------------

@Composable
private fun MonthGrid(state: CalendarUiState, onSelectDay: (LocalDate) -> Unit, onPrevious: () -> Unit, onNext: () -> Unit) {
    val narrow = stringArrayResource(R.array.weekdays_narrow)
    Column(
        Modifier.testTag("month_grid").pointerInput(Unit) {
            // Deslizar a la derecha = mes anterior; a la izquierda = mes siguiente.
            var drag = 0f
            detectHorizontalDragGestures(
                onDragStart = { drag = 0f },
                onDragEnd = { if (drag > SWIPE_THRESHOLD) onPrevious() else if (drag < -SWIPE_THRESHOLD) onNext() },
                onHorizontalDrag = { _, amount -> drag += amount },
            )
        },
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row {
            state.weekOrder.forEach { day ->
                Text(
                    narrow[day.value - 1],
                    style = MaterialTheme.typography.labelLarge,
                    color = FynovaTheme.colors.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        state.weeks.forEach { week ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                week.forEach { cell ->
                    if (cell == null) Spacer(Modifier.weight(1f)) else DayCellView(cell, cell.date == state.selectedDate, Modifier.weight(1f)) { onSelectDay(cell.date) }
                }
            }
        }
    }
}

@Composable
private fun DayCellView(cell: DayCell, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    // «jueves, 19 de noviembre de 2026: 2 cobros» (antes decía solo «19: 2»)
    val dayDescription = pluralStringResource(R.plurals.cd_calendar_day, cell.chargeCount, DateFormats.full(cell.date), cell.chargeCount)
    val shape = RoundedCornerShape(14.dp)
    val primary = MaterialTheme.colorScheme.primary
    val background = if (cell.isToday) primary else FynovaTheme.colors.accentContainer.copy(alpha = 0.55f)
    val textColor = if (cell.isToday) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    Box(
        modifier
            .aspectRatio(0.9f)
            .clip(shape)
            .background(background)
            .then(if (selected && !cell.isToday) Modifier.border(BorderStroke(2.dp, primary), shape) else Modifier)
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = dayDescription
                this.selected = selected
            }
            .testTag("day_${cell.date}"),
        contentAlignment = Alignment.Center,
    ) {
        Text("${cell.date.dayOfMonth}", style = MaterialTheme.typography.titleMedium, color = textColor, modifier = Modifier.align(Alignment.Center))
        if (cell.chargeCount > 0) {
            Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 7.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                repeat(minOf(cell.chargeCount, 3)) {
                    Box(Modifier.size(5.dp).background(if (cell.isToday) textColor else primary, CircleShape))
                }
            }
        }
    }
}

// --- Detalle del día --------------------------------------------------------------------------

@Composable
private fun DayDetail(date: LocalDate, state: CalendarUiState, onOpenSubscription: (Long) -> Unit) {
    FynovaCard(Modifier.testTag("day_detail")) {
        Column(Modifier.padding(vertical = 14.dp)) {
            Text(dayTitle(date), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
            if (state.dayCharges.isEmpty()) {
                Text(
                    stringResource(R.string.calendar_day_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = FynovaTheme.colors.textSecondary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            } else {
                state.dayCharges.forEach { ChargeLine(it, state.currencyCode) { onOpenSubscription(it.subscriptionId) } }
            }
        }
    }
}

@Composable
private fun dayTitle(date: LocalDate): String {
    val weekday = stringArrayResource(R.array.weekdays_full)[date.dayOfWeek.value - 1]
    val month = stringArrayResource(R.array.months_in_date)[date.monthValue - 1]
    return stringResource(R.string.calendar_day_title, weekday, date.dayOfMonth, month)
}

@Composable
private fun ChargeLine(row: ChargeRow, currencyCode: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp).testTag("charge_line"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SubscriptionAvatar(row.name, row.logoPath, size = 40.dp)
        Column(Modifier.weight(1f)) {
            Text(row.name, style = MaterialTheme.typography.titleMedium, maxLines = 1)
            Text(row.period.label(), style = MaterialTheme.typography.bodyMedium, color = FynovaTheme.colors.textSecondary)
        }
        Text(MoneyFormatter.format(row.amountMinor, currencyCode), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
    }
}

// --- Tira de meses -----------------------------------------------------------------------------

@Composable
private fun MonthStrip(state: CalendarUiState, onMonth: (YearMonth) -> Unit) {
    val months = stringArrayResource(R.array.months_short)
    val maxAmount = state.strip.maxOfOrNull { it.amountMinor }?.coerceAtLeast(1L) ?: 1L
    Row(Modifier.fillMaxWidth().testTag("month_strip"), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
        state.strip.forEach { item ->
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).clickable { onMonth(item.month) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    deltaText(item.deltaMinor, state.currencyCode),
                    fontSize = 11.sp,
                    fontWeight = if (item.isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = if (item.isSelected) MaterialTheme.colorScheme.onSurface else FynovaTheme.colors.textSecondary,
                    maxLines = 1,
                )
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height((36f + 96f * item.amountMinor / maxAmount).dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (item.isSelected) MaterialTheme.colorScheme.primary else FynovaTheme.colors.accentContainer.copy(alpha = 0.7f)),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Text(
                        stripAmount(item.amountMinor, state.currencyCode),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (item.isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        modifier = Modifier.padding(bottom = 14.dp),
                    )
                }
                Text(
                    months[item.month.monthValue - 1],
                    style = MaterialTheme.typography.labelMedium,
                    color = if (item.isSelected) MaterialTheme.colorScheme.primary else FynovaTheme.colors.textSecondary,
                )
            }
        }
    }
}

private fun deltaText(delta: Long, currencyCode: String): String = when {
    delta > 0 -> "+" + MoneyFormatter.formatWhole(delta, currencyCode)
    delta < 0 -> "−" + MoneyFormatter.formatWhole(-delta, currencyCode)
    else -> ""
}

/** Importe corto para que quepa en la columna: sin decimales a partir de 100. */
private fun stripAmount(minor: Long, currencyCode: String): String {
    val unit = MoneyFormatter.minorUnit(currencyCode)
    return if (minor >= 100 * unit) MoneyFormatter.formatWhole(minor, currencyCode) else MoneyFormatter.format(minor, currencyCode)
}

// --- Próximos cobros y vista de lista ---------------------------------------------------------

@Composable
private fun UpcomingCard(state: CalendarUiState, onOpenSubscription: (Long) -> Unit, onShowAll: () -> Unit) {
    FynovaCard {
        Column(Modifier.padding(vertical = 16.dp)) {
            Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.home_upcoming), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f).semantics { heading() })
                Row(Modifier.clickable(onClick = onShowAll), verticalAlignment = Alignment.CenterVertically) {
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
                    modifier = Modifier.testTag("calendar_upcoming_row"),
                    onClick = { onOpenSubscription(item.subscriptionId) },
                )
            }
            if (state.upcoming.isEmpty()) {
                Text(
                    stringResource(R.string.home_upcoming_none, state.upcomingDays),
                    style = MaterialTheme.typography.bodyMedium,
                    color = FynovaTheme.colors.textSecondary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp).testTag("calendar_upcoming_none"),
                )
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.monthList(state: CalendarUiState, onOpenSubscription: (Long) -> Unit) {
    if (state.monthCharges.isEmpty()) {
        item {
            Text(
                stringResource(R.string.calendar_month_empty),
                style = MaterialTheme.typography.bodyLarge,
                color = FynovaTheme.colors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp),
            )
        }
        return
    }
    state.monthCharges.groupBy { it.date }.forEach { (date, rows) ->
        item(key = "day-$date") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(dayTitle(date), style = MaterialTheme.typography.titleMedium, color = FynovaTheme.colors.textSecondary)
                FynovaCard {
                    Column(Modifier.padding(vertical = 6.dp)) {
                        rows.forEach { ChargeLine(it, state.currencyCode) { onOpenSubscription(it.subscriptionId) } }
                    }
                }
            }
        }
    }
}
private const val SWIPE_THRESHOLD = 120f
