package com.trama.fynova.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trama.fynova.di.AppContainer
import com.trama.fynova.domain.calc.CategoryShares
import com.trama.fynova.domain.calc.ChargeScheduler
import com.trama.fynova.domain.calc.ChartRange
import com.trama.fynova.domain.calc.ChartWindow
import com.trama.fynova.domain.calc.SpendingCalculator
import com.trama.fynova.domain.model.BillingPeriod
import com.trama.fynova.domain.model.StatusFilter
import com.trama.fynova.domain.model.SubscriptionStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

data class MonthBar(val month: YearMonth, val amountMinor: Long, val isCurrent: Boolean, val pendingMinor: Long = 0)

enum class SliceKind { CATEGORY, UNCATEGORIZED, OTHER }

data class CategorySlice(val kind: SliceKind, val name: String?, val key: String?, val colorArgb: Long, val monthlyMinor: Long, val percent: Int)

data class UpcomingItem(
    val date: LocalDate,
    val subscriptionId: Long,
    val name: String,
    val logoPath: String?,
    val period: BillingPeriod,
    val amountMinor: Long,
    val prepaid: Boolean = false,
)

data class HomeUiState(
    val loaded: Boolean = false,
    val hasAny: Boolean = false,
    val currencyCode: String = "EUR",
    val monthlyMinor: Long = 0,
    /** Del [monthlyMinor] de este mes: lo ya cobrado y lo que falta por cobrar. */
    val paidMinor: Long = 0,
    val pendingMinor: Long = 0,
    val annualMinor: Long = 0,
    val activeCount: Int = 0,
    val pausedCount: Int = 0,
    val range: ChartRange = ChartRange.SIX,
    val bars: List<MonthBar> = emptyList(),
    val categories: List<CategorySlice> = emptyList(),
    val upcoming: List<UpcomingItem> = emptyList(),
    /** Cobros previstos dentro de la ventana de «próximos cobros» elegida en Ajustes (15 días por defecto). */
    val upcomingCount: Int = 0,
    val upcomingDays: Int = 15,
    /** Estado del interruptor general de recordatorios (la campana de la cabecera lo cambia). */
    val remindersEnabled: Boolean = true,
)

class HomeViewModel(private val container: AppContainer) : ViewModel() {
    private val range = MutableStateFlow(ChartRange.SIX)

    val uiState: StateFlow<HomeUiState> = combine(
        container.subscriptionsToday,
        container.categories.observeAll(),
        container.settings.settings,
        range,
    ) { subs, categories, settings, selectedRange ->
        val today = LocalDate.now(container.clock)
        val current = YearMonth.from(today)
        val (paid, pending) = SpendingCalculator.paidAndPending(subs, current, today)
        val monthly = paid + pending

        val months = ChartWindow.months(current, selectedRange, subs.minOfOrNull { YearMonth.from(it.startDate) })
        val bars = months.map { MonthBar(it, SpendingCalculator.monthFlow(subs, it, today).totalMinor, it == current, if (it == current) pending else 0L) }

        val breakdown = SpendingCalculator.categoryFlow(subs, current, today)
        val raw = breakdown.map { entry ->
            val category = categories.firstOrNull { it.id == entry.categoryId }
            CategorySlice(
                kind = if (category == null) SliceKind.UNCATEGORIZED else SliceKind.CATEGORY,
                name = category?.name,
                key = category?.key,
                colorArgb = category?.colorArgb ?: UNCATEGORIZED_COLOR,
                monthlyMinor = entry.monthlyMinor,
                percent = 0,
            )
        }
        val grouped = if (raw.size > MAX_SLICES) {
            raw.take(MAX_SLICES - 1) + CategorySlice(SliceKind.OTHER, null, null, OTHER_COLOR, raw.drop(MAX_SLICES - 1).sumOf { it.monthlyMinor }, 0)
        } else raw
        val percents = CategoryShares.percentages(grouped.map { it.monthlyMinor })
        val slices = grouped.mapIndexed { i, s -> s.copy(percent = percents[i]) }

        val windowEnd = today.plusDays(settings.upcomingDays.toLong())
        val upcoming = ChargeScheduler.upcoming(subs, today).filter { it.date <= windowEnd }.take(3).mapNotNull { charge ->
            subs.firstOrNull { it.id == charge.subscriptionId }?.let {
                UpcomingItem(charge.date, it.id, it.name, it.logoUri, it.period, charge.amountMinor, it.isPrepaid(charge.date))
            }
        }

        HomeUiState(
            loaded = true,
            hasAny = subs.isNotEmpty(),
            currencyCode = settings.currencyCode,
            monthlyMinor = monthly,
            paidMinor = paid,
            pendingMinor = pending,
            annualMinor = SpendingCalculator.twelveMonthsFlow(subs, current, today),
            activeCount = subs.count { it.statusOn(today) == SubscriptionStatus.ACTIVE },
            pausedCount = subs.count { it.statusOn(today) == SubscriptionStatus.PAUSED },
            range = selectedRange,
            bars = bars,
            categories = slices,
            upcoming = upcoming,
            upcomingCount = ChargeScheduler.chargesBetween(subs, today, windowEnd).size,
            upcomingDays = settings.upcomingDays,
            remindersEnabled = settings.remindersEnabled,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    fun onRange(value: ChartRange) = range.update { value }

    fun setReminders(enabled: Boolean) {
        viewModelScope.launch { container.settings.setRemindersEnabled(enabled) }
    }

    /** Pide a Mis suscripciones que abra con este filtro ya aplicado. */
    fun requestFilter(filter: StatusFilter) { container.subscriptionFilterRequests.value = filter }

    private companion object {
        const val MAX_SLICES = 5
        const val UNCATEGORIZED_COLOR = 0xFF94A3B8
        const val OTHER_COLOR = 0xFFCBD5E1
    }
}
