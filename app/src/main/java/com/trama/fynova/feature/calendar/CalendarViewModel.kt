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
    /** Si suma en el dinero del mes. Un cobro cubierto por un pago anticipado es informativo: el dinero ya se contó en el pago. */
    val countsInTotal: Boolean = true,
    /** Es el propio pago anticipado (aparece el día en que se hizo); [coveredCharges] = cuántos cobros cubre. */
    val isPrepayment: Boolean = false,
    val coveredCharges: Int = 0,
)

/**
 * Filas de [month]: los cobros programados (los cubiertos por un pago anticipado se muestran pero no suman) y, el día en que se
 * hicieron, los pagos anticipados. La suma de las filas que cuentan coincide con el dinero del mes de [SpendingCalculator.monthFlow].
 */
internal fun buildMonthRows(subs: List<com.trama.fynova.domain.model.Subscription>, month: YearMonth): List<ChargeRow> {
    val byId = subs.associateBy { it.id }
    // En el mes en que se hizo un pago anticipado solo sale el propio pago («Pago anticipado · N cobros»); los cobros que cubre
    // y caen en ese mismo mes no se listan aparte. En los meses siguientes sí se ven (atenuados, como «Pagado»), sin sumar.
    fun coveredByPaymentMadeThisMonth(sub: com.trama.fynova.domain.model.Subscription, date: LocalDate) =
        sub.prepayments.any { date >= it.firstCharge && date <= it.lastCharge && YearMonth.from(it.paidOn) == month }
    val scheduled = ChargeScheduler.chargesBetween(subs, month.atDay(1), month.atEndOfMonth()).mapNotNull { charge ->
        byId[charge.subscriptionId]?.takeUnless { coveredByPaymentMadeThisMonth(it, charge.date) }?.let {
            ChargeRow(
                charge.date, it.id, it.name, it.logoUri, it.period, charge.amountMinor,
                prepaid = it.isPrepaid(charge.date), countsInTotal = !it.isCoveredByPrepayment(charge.date),
            )
        }
    }
    // Los pagos de la misma suscripción hechos el mismo día se muestran como un solo apunte (importes y cobros cubiertos sumados)
    val payments = subs.flatMap { sub ->
        sub.prepayments.filter { YearMonth.from(it.paidOn) == month }.groupBy { it.paidOn }.map { (paidOn, sameDay) ->
            ChargeRow(
                paidOn, sub.id, sub.name, sub.logoUri, sub.period, sameDay.sumOf { it.amountMinor }, prepaid = true, isPrepayment = true,
                coveredCharges = sameDay.sumOf { ChargeScheduler.chargesBetween(sub, it.firstCharge, it.lastCharge).size },
            )
        }
    }
    return (scheduled + payments).sortedWith(compareBy({ it.date }, { it.isPrepayment }, { it.subscriptionId }))
}

/** Un mes de la tira inferior, con su variación respecto al mes anterior ([isSelected] = el que muestra el calendario). */
data class StripMonth(val month: YearMonth, val amountMinor: Long, val deltaMinor: Long, val isSelected: Boolean)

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

        val monthCharges = buildMonthRows(subs, shownMonth)
        val monthFlow = SpendingCalculator.monthFlow(subs, shownMonth, now)
        val perDay = monthCharges.groupBy { it.date }
        val weeks = CalendarGrid.weeks(shownMonth, settings.firstDayOfWeek).map { week ->
            week.map { date -> date?.let { DayCell(it, perDay[it].orEmpty(), it == now) } }
        }
        // La tira de barras cubre 2 años a cada lado de hoy y se desliza por su cuenta: no depende del mes que se vea en el calendario.
        val strip = (-24L..24L).map { YearMonth.from(now).plusMonths(it) }.map { m ->
            // Dinero real de cada mes (cada pago anticipado, íntegro en el mes en que se hizo) más lo previsto; ver SpendingCalculator.monthFlow
            val flow = SpendingCalculator.monthFlow(subs, m, now)
            StripMonth(m, flow.totalMinor, flow.totalMinor - SpendingCalculator.monthFlow(subs, m.minusMonths(1), now).totalMinor, m == shownMonth)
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
            // El resumen usa el mismo dinero real que la tira: los pagos anticipados cuentan en su mes y los cobros cubiertos no suman
            monthTotalMinor = monthFlow.totalMinor,
            monthSubscriptionCount = SpendingCalculator.monthSubscriptionCount(subs, shownMonth, now),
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
