package com.trama.fynova.domain.usecase

import com.trama.fynova.domain.model.BillingPeriod
import com.trama.fynova.domain.model.PricePoint
import com.trama.fynova.domain.model.StatusChange
import com.trama.fynova.domain.model.Subscription
import com.trama.fynova.domain.model.SubscriptionStatus
import java.time.LocalDate

/** Datos ya validados que vienen del formulario. */
data class SubscriptionDraft(
    val name: String,
    val provider: String?,
    val logoUri: String?,
    val priceMinor: Long,
    val period: BillingPeriod,
    val startDate: LocalDate,
    val paymentMethodId: Long?,
    val categoryId: Long?,
    val notes: String,
    val reminderEnabled: Boolean,
    val reminderDaysBefore: Int,
    val endDate: LocalDate? = null,
)

/** Reglas de alta y edición de suscripciones (historial de precios incluido). */
/** A qué cobros afecta un cambio de precio al editar. */
enum class PriceScope { UPCOMING, PAST, ALL }

object SubscriptionBuilder {

    fun create(draft: SubscriptionDraft): Subscription = Subscription(
        id = 0,
        name = draft.name.trim(),
        categoryId = draft.categoryId,
        startDate = draft.startDate,
        period = draft.period,
        priceHistory = listOf(PricePoint(draft.startDate, draft.priceMinor)),
        provider = draft.provider?.trim()?.ifBlank { null },
        logoUri = draft.logoUri,
        paymentMethodId = draft.paymentMethodId,
        notes = draft.notes.trim(),
        reminderEnabled = draft.reminderEnabled,
        reminderDaysBefore = draft.reminderDaysBefore,
        endDate = draft.endDate,
    )

    /**
     * Cambia el estado desde [effectiveFrom]. Sin efecto si ya tiene ese estado; un segundo cambio
     * el mismo día sustituye al primero para no dejar entradas contradictorias.
     */
    fun withStatus(existing: Subscription, status: SubscriptionStatus, effectiveFrom: LocalDate): Subscription {
        if (existing.statusOn(effectiveFrom) == status) return existing
        val history = existing.statusHistory.filterNot { it.effectiveFrom == effectiveFrom } + StatusChange(effectiveFrom, status)
        return existing.copy(statusHistory = history)
    }

    /**
     * Aplica la edición conservando el historial:
     *  - un precio distinto rige desde hoy (o desde el inicio, si la suscripción empieza en el futuro);
     *  - si cambia la fecha de inicio, el primer precio se mueve con ella;
     *  - el historial de estados no se toca aquí.
     */
    fun update(existing: Subscription, draft: SubscriptionDraft, today: LocalDate, scope: PriceScope = PriceScope.UPCOMING): Subscription {
        var prices = existing.priceHistory.map {
            if (it.effectiveFrom == existing.startDate) it.copy(effectiveFrom = draft.startDate) else it
        }
        // Precio vigente hoy; si la suscripción aún no ha empezado, el inicial.
        val currentPrice = if (today >= draft.startDate) existing.priceOn(today) else prices.minBy { it.effectiveFrom }.priceMinor
        if (draft.priceMinor != currentPrice) {
            val effective = maxOf(today, draft.startDate)
            prices = when {
                // Sin cobros pasados no hay nada que distinguir: rige desde el principio
                draft.startDate >= today -> prices.filterNot { it.effectiveFrom >= effective } + PricePoint(effective, draft.priceMinor)
                scope == PriceScope.UPCOMING -> prices.filterNot { it.effectiveFrom >= effective } + PricePoint(effective, draft.priceMinor)
                // Todos los cobros (pasados y futuros) al precio nuevo; se descarta el historial de precios
                scope == PriceScope.ALL -> listOf(PricePoint(draft.startDate, draft.priceMinor))
                // Solo los cobros ya pasados cambian; los próximos siguen al precio que tenía
                else -> listOf(PricePoint(draft.startDate, draft.priceMinor), PricePoint(today, currentPrice))
            }
        }
        return existing.copy(
            name = draft.name.trim(),
            categoryId = draft.categoryId,
            startDate = draft.startDate,
            period = draft.period,
            priceHistory = prices,
            provider = draft.provider?.trim()?.ifBlank { null },
            logoUri = draft.logoUri,
            paymentMethodId = draft.paymentMethodId,
            notes = draft.notes.trim(),
            reminderEnabled = draft.reminderEnabled,
            reminderDaysBefore = draft.reminderDaysBefore,
            endDate = draft.endDate,
        )
    }
}
