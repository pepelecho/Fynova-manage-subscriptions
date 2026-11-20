package com.trama.fynova.feature.subscriptions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trama.fynova.di.AppContainer
import com.trama.fynova.domain.calc.ChargeScheduler
import com.trama.fynova.domain.calc.SpendingCalculator
import com.trama.fynova.domain.model.BillingPeriod
import com.trama.fynova.domain.model.StatusFilter
import com.trama.fynova.domain.model.Subscription
import com.trama.fynova.domain.model.SubscriptionStatus
import com.trama.fynova.domain.model.toMinorRounded
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

enum class SubscriptionSort { NEXT_CHARGE, NAME_ASC, NAME_DESC, PRICE_ASC, PRICE_DESC }

data class SubscriptionItem(
    val id: Long,
    val name: String,
    val logoPath: String?,
    val priceMinor: Long,
    val monthlyMinor: Long,
    val period: BillingPeriod,
    val nextCharge: LocalDate?,
    val status: SubscriptionStatus,
    val provider: String?,
)

data class SubscriptionsUiState(
    val loaded: Boolean = false,
    val items: List<SubscriptionItem> = emptyList(),
    val counts: Map<StatusFilter, Int> = StatusFilter.entries.associateWith { 0 },
    val filter: StatusFilter = StatusFilter.ALL,
    val query: String = "",
    val sort: SubscriptionSort = SubscriptionSort.NEXT_CHARGE,
    val monthlyMinor: Long = 0,
    val annualMinor: Long = 0,
    val activeCount: Int = 0,
    val currencyCode: String = "EUR",
    /** Hay suscripciones registradas, aunque el filtro o la búsqueda las oculten. */
    val hasAny: Boolean = false,
)

class SubscriptionsViewModel(private val container: AppContainer) : ViewModel() {
    private val filter = MutableStateFlow(StatusFilter.ALL)
    private val query = MutableStateFlow("")
    private val sort = MutableStateFlow(SubscriptionSort.NEXT_CHARGE)

    val uiState: StateFlow<SubscriptionsUiState> = combine(
        container.subscriptions.observeAll(),
        container.settings.settings,
        filter, query, sort,
    ) { subs, settings, f, q, s ->
        val today = LocalDate.now(container.clock)
        val all = subs.map { it.toItem(today) }
        val counts = StatusFilter.entries.associateWith { sf -> all.count { sf.matches(it.status) } }
        val term = q.trim()
        val visible = all
            .filter { f.matches(it.status) }
            .filter { item ->
                term.isEmpty() || item.name.contains(term, ignoreCase = true) ||
                    item.provider?.contains(term, ignoreCase = true) == true
            }
            .sortedWith(s.comparator())
        SubscriptionsUiState(
            loaded = true,
            items = visible,
            counts = counts,
            filter = f,
            query = q,
            sort = s,
            // Lo ya pagado este mes y el total estimado de los próximos doce meses (igual que en Inicio)
            monthlyMinor = SpendingCalculator.paidAndPending(subs, YearMonth.from(today), today).first,
            annualMinor = SpendingCalculator.cashInTwelveMonths(subs, YearMonth.from(today)),
            activeCount = counts.getValue(StatusFilter.ACTIVE),
            currencyCode = settings.currencyCode,
            hasAny = all.isNotEmpty(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SubscriptionsUiState())

    init {
        // Atiende peticiones de otras pantallas (p. ej. las tarjetas "Activas"/"Pausadas" de Inicio).
        viewModelScope.launch {
            container.subscriptionFilterRequests.collect { request ->
                if (request != null) {
                    filter.value = request
                    query.value = ""
                    container.subscriptionFilterRequests.value = null
                }
            }
        }
    }

    fun onFilter(value: StatusFilter) = filter.update { value }
    fun onQuery(value: String) = query.update { value }
    fun onSort(value: SubscriptionSort) = sort.update { value }

    private fun Subscription.toItem(today: LocalDate): SubscriptionItem {
        val price = priceOn(today)
        return SubscriptionItem(
            id = id,
            name = name,
            logoPath = logoUri,
            priceMinor = price,
            monthlyMinor = period.monthlyAmount(price).toMinorRounded(),
            period = period,
            nextCharge = ChargeScheduler.nextCharge(this, today)?.date,
            status = statusOn(today),
            provider = provider,
        )
    }

    private fun StatusFilter.matches(status: SubscriptionStatus) = when (this) {
        StatusFilter.ALL -> true
        StatusFilter.ACTIVE -> status == SubscriptionStatus.ACTIVE
        StatusFilter.PAUSED -> status == SubscriptionStatus.PAUSED
        StatusFilter.CANCELED -> status == SubscriptionStatus.CANCELED
    }

    /** Orden alfabético según el idioma (las tildes y la ñ no van al final). */
    private fun nameComparator(): Comparator<SubscriptionItem> {
        val collator = java.text.Collator.getInstance(java.util.Locale.getDefault())
        return Comparator { a, b -> collator.compare(a.name, b.name) }
    }

    private fun SubscriptionSort.comparator(): Comparator<SubscriptionItem> = when (this) {
        SubscriptionSort.NEXT_CHARGE ->
            compareBy<SubscriptionItem, LocalDate?>(nullsLast()) { it.nextCharge }.thenBy { it.name.lowercase() }
        SubscriptionSort.NAME_ASC -> nameComparator()
        SubscriptionSort.NAME_DESC -> nameComparator().reversed()
        // El precio se compara en equivalente mensual para que una anual y una mensual sean comparables.
        SubscriptionSort.PRICE_ASC -> compareBy<SubscriptionItem> { it.monthlyMinor }.thenComparing(nameComparator())
        SubscriptionSort.PRICE_DESC -> compareByDescending<SubscriptionItem> { it.monthlyMinor }.thenComparing(nameComparator())
    }
}
