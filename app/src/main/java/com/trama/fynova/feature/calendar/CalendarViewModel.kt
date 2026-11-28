package com.trama.fynova.feature.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trama.fynova.di.AppContainer
import com.trama.fynova.domain.calc.CalendarGrid
import com.trama.fynova.domain.calc.ChargeScheduler
import com.trama.fynova.domain.calc.SpendingCalculator
import com.trama.fynova.domain.model.BillingPeriod
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

enum class CalendarMode { CALENDAR, LIST }

data class DayCell(val date: LocalDate, val charges: List<ChargeRow>, val isToday: Boolean) {
    val chargeCount: Int get() = charges.size
}

data class ChargeRow(
    val date: LocalDate,
    val subscriptionId: Long,
    val name: String,
    val logoPath: String?,
    val period: BillingPeriod,
    val amountMinor: Long,
    /** Marcado como pagado por adelantado por el usuario. */
    val prepaid: Boolean = false,
)

/** Un mes de la tira inferior, con su variación respecto al mes anterior ([isSelected] = el que muestra el calendario). */
data class StripMonth(
    val month: YearMonth,
    val amountMinor: Long,
    val deltaMinor: Long,
    val isSelected: Boolean,
    /** Solo el mes actual: la parte del total que aún falta por pagar (se dibuja en morado sobre el azul de lo pagado). */
    val pendingMinor: Long = 0,
)

data class CalendarUiState(
    val loaded: Boolean = false,
    val month: YearMonth = YearMonth.now(),
    val isCurrentMonth: Boolean = true,
    val mode: CalendarMode = CalendarMode.CALENDAR,
    val selectedDate: LocalDate? = null,
    val currencyCode: String = "EUR",
    val weekOrder: List<DayOfWeek> = CalendarGrid.weekOrder(DayOfWeek.MONDAY),
    val weeks: List<List<DayCell?>> = emptyList(),
    val monthTotalMinor: Long = 0,
    val monthSubscriptionCount: Int = 0,
    val strip: List<StripMonth> = emptyList(),
    val dayCharges: List<ChargeRow> = emptyList(),
    val monthCharges: List<ChargeRow> = emptyList(),
    val upcoming: List<ChargeRow> = emptyList(),
    val upcomingDays: Int = 15,
)

class CalendarViewModel(private val container: AppContainer) : ViewModel() {
    private val today get() = LocalDate.now(container.clock)

    private val month = MutableStateFlow(YearMonth.from(LocalDate.now(container.clock)))
    private val mode = MutableStateFlow(CalendarMode.CALENDAR)
    private val selected = MutableStateFlow<LocalDate?>(LocalDate.now(container.clock))

    val uiState: StateFlow<CalendarUiState> = combine(
        container.subscriptionsToday,
        container.settings.settings,
        month, mode, selected,
    ) { subs, settings, shownMonth, shownMode, selectedDate ->
        val now = today
        val byId = subs.associateBy { it.id }
        fun rowOf(charge: com.trama.fynova.domain.model.Charge): ChargeRow? = byId[charge.subscriptionId]?.let {
            ChargeRow(charge.date, it.id, it.name, it.logoUri, it.period, charge.amountMinor, it.isPrepaid(charge.date))
        }

        val monthCharges = ChargeScheduler.chargesBetween(subs, shownMonth.atDay(1), shownMonth.atEndOfMonth()).mapNotNull(::rowOf)
        val perDay = monthCharges.groupBy { it.date }
        val weeks = CalendarGrid.weeks(shownMonth, settings.firstDayOfWeek).map { week ->
            week.map { date -> date?.let { DayCell(it, perDay[it].orEmpty(), it == now) } }
        }
        // La tira de barras cubre 2 años a cada lado de hoy y se desliza por su cuenta: no depende del mes que se vea en el calendario.
        val strip = (-24L..24L).map { YearMonth.from(now).plusMonths(it) }.map { m ->
            // Dinero real de cada mes (cada pago anticipado, íntegro en el mes en que se hizo) más lo previsto; ver SpendingCalculator.monthFlow
            val flow = SpendingCalculator.monthFlow(subs, m, now)
            StripMonth(
                m, flow.totalMinor, flow.totalMinor - SpendingCalculator.monthFlow(subs, m.minusMonths(1), now).totalMinor, m == shownMonth,
                pendingMinor = if (m == YearMonth.from(now)) flow.pendingMinor else 0L,
            )
        }
        val validSelected = selectedDate?.takeIf { YearMonth.from(it) == shownMonth }

        CalendarUiState(
            loaded = true,
            month = shownMonth,
            isCurrentMonth = shownMonth == YearMonth.from(now),
            mode = shownMode,
            selectedDate = validSelected,
            currencyCode = settings.currencyCode,
            weekOrder = CalendarGrid.weekOrder(settings.firstDayOfWeek),
            weeks = weeks,
            monthTotalMinor = monthCharges.sumOf { it.amountMinor },
            monthSubscriptionCount = monthCharges.map { it.subscriptionId }.distinct().size,
            strip = strip,
            dayCharges = monthCharges.filter { it.date == validSelected },
            monthCharges = monthCharges,
            upcoming = ChargeScheduler.upcoming(subs, now).filter { it.date <= now.plusDays(settings.upcomingDays.toLong()) }.take(3).mapNotNull(::rowOf),
            upcomingDays = settings.upcomingDays,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CalendarUiState())

    init {
        viewModelScope.launch {
            container.calendarListRequests.collect { requested ->
                if (requested) {
                    mode.value = CalendarMode.LIST
                    onToday()
                    container.calendarListRequests.value = false
                }
            }
        }
    }

    fun onMode(value: CalendarMode) = mode.update { value }

    fun onMonth(value: YearMonth) {
        month.value = value
        // Al cambiar de mes se conserva "hoy" como selección solo en el mes actual.
        selected.value = if (value == YearMonth.from(today)) today else null
    }

    fun onPreviousMonth() = onMonth(month.value.minusMonths(1))
    fun onNextMonth() = onMonth(month.value.plusMonths(1))

    fun onToday() {
        month.value = YearMonth.from(today)
        selected.value = today
    }

    fun onSelectDay(date: LocalDate) {
        selected.value = date
    }
}
