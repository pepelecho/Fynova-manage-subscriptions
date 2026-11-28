package com.trama.fynova.feature.subscriptions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trama.fynova.di.AppContainer
import com.trama.fynova.domain.calc.ChargeScheduler
import com.trama.fynova.domain.model.Category
import com.trama.fynova.domain.model.PaymentMethod
import com.trama.fynova.domain.model.Prepayment
import com.trama.fynova.domain.model.Subscription
import com.trama.fynova.domain.model.SubscriptionStatus
import com.trama.fynova.domain.model.toMinorRounded
import com.trama.fynova.domain.usecase.Coverage
import com.trama.fynova.domain.usecase.CoverageEditor
import com.trama.fynova.domain.usecase.PrepaymentPlanner
import com.trama.fynova.domain.usecase.SubscriptionBuilder
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class DetailUiState(
    val loaded: Boolean = false,
    /** null con [loaded] = la suscripción ya no existe (borrada). */
    val subscription: Subscription? = null,
    val status: SubscriptionStatus = SubscriptionStatus.ACTIVE,
    val priceMinor: Long = 0,
    val monthlyMinor: Long = 0,
    val annualMinor: Long = 0,
    val nextCharge: LocalDate? = null,
    val category: Category? = null,
    val paymentMethod: PaymentMethod? = null,
    val currencyCode: String = "EUR",
    val today: LocalDate = LocalDate.now(),
    /** Cobros pagados por adelantado que siguen vigentes (null = ninguno): decide si el botón dice «Marcar como pagado» o «Editar pago». */
    val coverage: Coverage? = null,
)

class DetailViewModel(private val container: AppContainer, private val id: Long) : ViewModel() {

    val uiState: StateFlow<DetailUiState> = combine(
        container.subscriptionToday(id),
        container.settings.settings,
        container.categories.observeAll(),
        container.paymentMethods.observeAll(),
    ) { sub, settings, categories, methods ->
        if (sub == null) return@combine DetailUiState(loaded = true)
        val today = LocalDate.now(container.clock)
        val price = sub.priceOn(today)
        DetailUiState(
            loaded = true,
            subscription = sub,
            status = sub.statusOn(today),
            priceMinor = price,
            monthlyMinor = sub.period.monthlyAmount(price).toMinorRounded(),
            annualMinor = sub.period.annualAmount(price).toMinorRounded(),
            nextCharge = ChargeScheduler.nextCharge(sub, today)?.date,
            category = categories.firstOrNull { it.id == sub.categoryId },
            paymentMethod = methods.firstOrNull { it.id == sub.paymentMethodId },
            currencyCode = settings.currencyCode,
            today = today,
            coverage = CoverageEditor.coverage(sub, today),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DetailUiState())

    fun setStatus(status: SubscriptionStatus) {
        val sub = uiState.value.subscription ?: return
        viewModelScope.launch {
            container.subscriptions.save(SubscriptionBuilder.withStatus(sub, status, LocalDate.now(container.clock)))
        }
    }

    /** Marca como pagados los próximos [months] meses (ver [PrepaymentPlanner]). */
    fun markPaid(months: Int) {
        val s = uiState.value
        val sub = s.subscription ?: return
        // Deja la cobertura en [months] meses: crea el pago, lo amplía (solo se paga la diferencia, que cuenta hoy), lo acorta o lo quita
        val updated = CoverageEditor.setCoverage(sub, s.today, months)
        if (updated != sub) viewModelScope.launch { container.subscriptions.save(updated) }
    }

    /** Quita la marca de pagado por adelantado. */
    fun clearPaid() {
        val sub = uiState.value.subscription ?: return
        // Se deshace el pago: el dinero vuelve a su mes y los cobros a su calendario (ver SubscriptionBuilder.withoutPrepayments)
        viewModelScope.launch { container.subscriptions.save(SubscriptionBuilder.withoutPrepayments(sub, uiState.value.today)) }
    }

    fun delete() {
        val sub = uiState.value.subscription ?: return
        viewModelScope.launch {
            container.subscriptions.delete(sub.id)
            container.logos.delete(sub.logoUri)
        }
    }
}
