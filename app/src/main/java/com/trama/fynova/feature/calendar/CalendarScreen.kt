package com.trama.fynova.feature.calendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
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
import com.trama.fynova.core.designsystem.components.centeredLabelStyle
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
    // Día cuyo detalle se muestra en un diálogo flotante (solo se abre en días con cobros).
    var dialogDate by remember { mutableStateOf<LocalDate?>(null) }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        FynovaHeader(
            title = stringResource(R.string.nav_calendar),
            leading = { HeaderLogo() },
        )
        if (!state.loaded) return@Column
        // Al pulsar una barra de la tira, el calendario cambia de mes y lo de encima puede crecer o encogerse (5 o 6 semanas, atajo
        // «Hoy»): se corrige el desplazamiento para que la tira se quede donde está bajo el dedo.
        val listState = androidx.compose.foundation.lazy.rememberLazyListState()
        var stripAnchor by remember { mutableStateOf<Int?>(null) }
        fun stripOffset() = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == "strip" }?.offset
        // Al cambiar entre calendario y lista (también con «Ver todos») la pantalla empieza desde arriba
        LaunchedEffect(state.mode) { listState.scrollToItem(0) }
        com.trama.fynova.core.navigation.ScrollToTopOnTabReselect("calendar") { listState.animateScrollToItem(0) }
        LaunchedEffect(state.month) {
            val before = stripAnchor ?: return@LaunchedEffect
            stripAnchor = null
            androidx.compose.runtime.withFrameNanos { }
            val after = stripOffset() ?: return@LaunchedEffect
            if (after != before) listState.scrollBy((after - before).toFloat())
        }
        LazyColumn(
            Modifier.fillMaxHeight().contentWidth().testTag("calendar_list"),
            state = listState,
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
                item { MonthGrid(state, { date, hasCharges -> onSelectDay(date); if (hasCharges) dialogDate = date }) }
                item(key = "strip") { MonthStrip(state) { month -> stripAnchor = stripOffset(); onMonth(month) } }
                item {
                    UpcomingCard(state, onOpenSubscription, onShowAll = { onToday(); onMode(CalendarMode.LIST) })
                }
            } else {
                monthList(state, onOpenSubscription)
            }
        }
    }
    dialogDate?.let { date ->
        DayDialog(
            date = date,
            charges = state.monthCharges.filter { it.date == date },
            currencyCode = state.currencyCode,
            onOpenSubscription = { id -> dialogDate = null; onOpenSubscription(id) },
            onDismiss = { dialogDate = null },
        )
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
    Column(Modifier.fillMaxWidth()) {
        Text(
            stringResource(R.string.calendar_summary, label, count, total),
            style = MaterialTheme.typography.bodyMedium,
            color = FynovaTheme.colors.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().testTag("month_summary"),
        )
        // Si en este mes se hizo un pago anticipado, se explica de dónde sale parte del total (los cobros cubiertos se ven atenuados y no suman)
        if (state.monthPrepaymentMinor > 0) {
            Text(
                pluralStringResource(
                    R.plurals.calendar_prepayment_note, state.monthPrepaymentCharges,
                    MoneyFormatter.format(state.monthPrepaymentMinor, state.currencyCode), state.monthPrepaymentCharges,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = FynovaTheme.colors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp).testTag("month_prepayment_note"),
            )
        }
    }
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
private fun MonthGrid(state: CalendarUiState, onSelectDay: (LocalDate, Boolean) -> Unit) {
    val narrow = stringArrayResource(R.array.weekdays_narrow)
    Column(
        Modifier.testTag("month_grid"),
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
                    if (cell == null) Spacer(Modifier.weight(1f)) else DayCellView(cell, cell.date == state.selectedDate, Modifier.weight(1f)) { onSelectDay(cell.date, cell.chargeCount > 0) }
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
            .aspectRatio(0.8f)
            .clip(shape)
            .background(background)
            .then(if (selected && !cell.isToday) Modifier.border(BorderStroke(2.dp, primary), shape) else Modifier)
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = dayDescription
                this.selected = selected
            }
            .testTag("day_${cell.date}"),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(top = 7.dp)) {
            Text("${cell.date.dayOfMonth}", style = MaterialTheme.typography.titleMedium, color = textColor)
            Spacer(Modifier.height(5.dp))
            MiniAvatars(cell.charges, ringColor = background)
        }
    }
}

// --- Detalle del día --------------------------------------------------------------------------

/**
 * Iconos en miniatura (redondos) de las suscripciones que cobran ese día, bajo el número. Con una o dos se ven todas;
 * con tres o más, las dos primeras y un círculo «+N» con las que faltan. Se solapan un poco para caber en la celda.
 */
@Composable
private fun MiniAvatars(charges: List<ChargeRow>, ringColor: androidx.compose.ui.graphics.Color) {
    val size = 18.dp
    Row(Modifier.height(size), horizontalArrangement = Arrangement.spacedBy((-5).dp), verticalAlignment = Alignment.CenterVertically) {
        charges.take(2).forEach { row ->
            SubscriptionAvatar(row.name, row.logoPath, Modifier.alpha(if (row.countsInTotal) 1f else 0.4f).border(1.5.dp, ringColor, CircleShape), size = size, circular = true)
        }
        if (charges.size > 2) {
            // Gris claro uniforme y sin borde; algo separado del icono anterior para que no se mezclen
            val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
            Box(Modifier.padding(start = 6.dp).size(size).clip(CircleShape).background(if (dark) Color(0xFF3B4663) else Color(0xFFE2E8F0)), contentAlignment = Alignment.Center) {
                Text("+${charges.size - 2}", color = if (dark) Color(0xFFE2E8F0) else Color(0xFF475569), style = centeredLabelStyle(8.sp, FontWeight.Bold), maxLines = 1)
            }
        }
    }
}

// --- Diálogo flotante del día -----------------------------------------------------------------

/** Detalle de un día: fondo oscuro translúcido y un cuadro blanco flotante con todas las suscripciones (con desplazamiento). */
@Composable
private fun DayDialog(
    date: LocalDate,
    charges: List<ChargeRow>,
    currencyCode: String,
    onOpenSubscription: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(26.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth().testTag("day_dialog")) {
            Column(Modifier.padding(top = 20.dp, bottom = 8.dp)) {
                Text(
                    dayTitle(date),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 20.dp).semantics { heading() },
                )
                // Total del día: solo lo que suma (los cobros ya pagados por adelantado se ven atenuados y no suman)
                val counted = charges.filter { it.countsInTotal }
                if (counted.isNotEmpty()) {
                    Text(
                        MoneyFormatter.format(counted.sumOf { it.amountMinor }, currencyCode),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                    )
                }
                LazyColumn(Modifier.heightIn(max = 380.dp).padding(top = 6.dp).testTag("day_dialog_list")) {
                    // Clave única por posición: dos apuntes de la misma suscripción el mismo día nunca pueden repetir clave (eso cerraba la app)
                    itemsIndexed(charges, key = { index, it -> "$index:${it.subscriptionId}:${it.date}" }) { _, row -> ChargeLine(row, currencyCode) { onOpenSubscription(row.subscriptionId) } }
                }
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End).padding(end = 8.dp).testTag("day_dialog_close")) {
                    Text(stringResource(R.string.calendar_pick_close))
                }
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
        // Un cobro cubierto por un pago anticipado se ve atenuado: es informativo y no suma (el dinero ya se contó en el pago)
        Modifier.fillMaxWidth().alpha(if (row.countsInTotal) 1f else 0.55f).clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp).testTag("charge_line"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SubscriptionAvatar(row.name, row.logoPath, size = 40.dp)
        Column(Modifier.weight(1f)) {
            Text(row.name, style = MaterialTheme.typography.titleMedium, maxLines = 1)
            Text(row.period.label(), style = MaterialTheme.typography.bodyMedium, color = FynovaTheme.colors.textSecondary)
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(MoneyFormatter.format(row.amountMinor, currencyCode), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            if (row.prepaid) com.trama.fynova.core.designsystem.components.PaidTag()
        }
    }
}

// --- Tira de meses -----------------------------------------------------------------------------

@Composable
private fun MonthStrip(state: CalendarUiState, onMonth: (YearMonth) -> Unit) {
    val months = stringArrayResource(R.array.months_short)
    val maxAmount = state.strip.maxOfOrNull { it.amountMinor }?.coerceAtLeast(1L) ?: 1L
    // Se desliza por su cuenta (no sigue al calendario); solo al pulsar un mes, el calendario se mueve a él.
    // Empieza con el mes de hoy hacia la mitad.
    val todayIndex = remember(state.strip.size) { state.strip.indexOfFirst { it.month == YearMonth.now() }.coerceAtLeast(0) }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState(initialFirstVisibleItemIndex = (todayIndex - 3).coerceAtLeast(0))
    androidx.compose.foundation.lazy.LazyRow(
        Modifier.fillMaxWidth().testTag("month_strip"),
        state = listState,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        items(state.strip, key = { it.month.toString() }) { item ->
            Column(
                Modifier.width(MonthBarWidth).clip(RoundedCornerShape(14.dp)).clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) { onMonth(item.month) }.testTag("strip_${item.month}"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                // Área de ALTO FIJO: la barra crece dentro de ella según el gasto (el mayor llena el área, los demás son proporcionales)
                // y la variación va justo encima. Así un mes con mucho gasto nunca agranda la tira ni empuja lo de debajo.
                Box(Modifier.fillMaxWidth().height(BarAreaHeight), contentAlignment = Alignment.BottomCenter) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        // Variación con dos decimales; si el texto es largo, la letra baja un punto para que quepa en la columna
                        val delta = deltaText(item.deltaMinor, state.currencyCode)
                        Text(
                            delta,
                    fontSize = stripFontSize(delta),
                    fontWeight = if (item.isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = if (item.isSelected) MaterialTheme.colorScheme.onSurface else FynovaTheme.colors.textSecondary,
                            maxLines = 1,
                            softWrap = false,
                        )
                        // El mes actual va SIEMPRE en azul oscuro. Al navegar, el mes seleccionado se marca con un azul más claro (el mismo
                        // azul aclarado, con letras blancas para que se lean); el resto, como siempre.
                        val isCurrentMonth = item.month == YearMonth.now()
                        val barColor = when {
                            isCurrentMonth -> MaterialTheme.colorScheme.primary
                            item.isSelected -> SelectedMonthBar
                            else -> FynovaTheme.colors.accentContainer.copy(alpha = 0.7f)
                        }
                        // Letras: blancas sobre el azul oscuro del mes actual y azul marino sobre el azul claro (así se leen bien)
                        val barTextColor = when {
                            isCurrentMonth -> MaterialTheme.colorScheme.onPrimary
                            item.isSelected -> SelectedMonthText
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(BarMinHeight + (BarMaxHeight - BarMinHeight) * (item.amountMinor.toFloat() / maxAmount).coerceIn(0f, 1f))
                        .clip(RoundedCornerShape(14.dp))
                        .background(barColor),
                            contentAlignment = Alignment.BottomCenter,
                        ) {
                    Text(
                        // El importe va siempre con céntimos; si es largo (p. ej. 1.235,53 €) baja la letra para caber en la columna
                        stripAmount(item.amountMinor, state.currencyCode),
                        fontSize = stripFontSize(stripAmount(item.amountMinor, state.currencyCode)),
                        fontWeight = FontWeight.SemiBold,
                        color = barTextColor,
                        maxLines = 1,
                        modifier = Modifier.padding(bottom = 14.dp),
                            )
                        }
                    }
                }
                // Con el año si no es el actual, para no perderse al deslizar por varios años
                val label = months[item.month.monthValue - 1] + if (item.month.year != YearMonth.now().year) " ${item.month.year % 100}" else ""
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (item.isSelected) MaterialTheme.colorScheme.primary else FynovaTheme.colors.textSecondary,
                    maxLines = 1,
                )
            }
        }
    }
}

private val MonthBarWidth = 54.dp
/** Color del mes seleccionado al navegar por otros meses (azul claro A6C8FF, elegido por el usuario) y su texto azul marino. */
private val SelectedMonthBar = Color(0xFFA6C8FF)
private val SelectedMonthText = Color(0xFF0F172A)

private val BarMinHeight = 36.dp
private val BarMaxHeight = 132.dp

/** Alto fijo del área de una barra: barra más alta + hueco + línea de variación. */
private val BarAreaHeight = BarMaxHeight + 6.dp + 16.dp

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
                    paid = item.prepaid,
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
