package com.trama.fynova.domain.usecase

import com.trama.fynova.domain.calc.ChargeScheduler
import com.trama.fynova.domain.model.BillingPeriod
import com.trama.fynova.domain.model.Prepayment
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
    val endDate: LocalDate? = null,
)

/** Reglas de alta y edición de suscripciones (historial de precios incluido). */
/** A qué cobros afecta un cambio de precio al editar. */
enum class PriceScope { UPCOMING, WITH_PREPAID, ALL }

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
        endDate = draft.endDate,
    )

    /** Registra un pago anticipado: el importe se contabiliza en el mes de [Prepayment.paidOn] y los cobros cubiertos dejan de preverse. */
    fun withPrepayment(existing: Subscription, payment: Prepayment): Subscription {
        // Ampliar un pago hecho hoy (marcar de nuevo una suscripción ya pagada) lo une al del mismo día en vez de duplicarlo
        val sameDay = existing.prepayments.firstOrNull { it.paidOn == payment.paidOn }
        val merged = if (sameDay == null) payment else Prepayment(
            paidOn = payment.paidOn,
            firstCharge = minOf(sameDay.firstCharge, payment.firstCharge),
            lastCharge = maxOf(sameDay.lastCharge, payment.lastCharge),
            amountMinor = sameDay.amountMinor + payment.amountMinor,
        )
        val others = existing.prepayments.filter { it !== sameDay }
        return existing.copy(paidThrough = maxOf(payment.lastCharge, existing.paidThrough ?: payment.lastCharge), prepayments = others + merged)
    }

    /**
     * Quita la marca de pagado: los pagos que aún cubren cobros por venir se retiran enteros (el dinero vuelve a su mes y los cobros
     * a su calendario); los ya consumidos del todo son historial y se conservan.
     */
    fun withoutPrepayments(existing: Subscription, today: LocalDate): Subscription =
        existing.copy(paidThrough = null, prepayments = existing.prepayments.filter { it.lastCharge < today })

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
     * Precio con el que se compara un cambio al editar: el del próximo cobro que no está pagado por adelantado. Lo ya pagado
     * conserva su precio, así que mientras dure la cobertura el precio de referencia es el de justo después.
     */
    fun referencePrice(existing: Subscription, today: LocalDate): Long {
        val coverageEnd = CoverageEditor.coverage(existing, today)?.last
        return existing.priceOn(coverageEnd?.plusDays(1) ?: today)
    }

    /** Cambiar la fecha de inicio o la periodicidad mueve todos los cobros: los pagos anticipados dejarían de coincidir con ellos, así que se quitan. */
    fun dropsPrepayments(existing: Subscription, draft: SubscriptionDraft, today: LocalDate): Boolean =
        (draft.startDate != existing.startDate || draft.period != existing.period) && (existing.prepayments.isNotEmpty() || existing.paidThrough != null)

    /**
     * ¿Hay que preguntar a qué pagos se aplica el nuevo precio? Sí si cambia y ya hay algún cobro (la suscripción empezó hoy o antes)
     * o hay meses pagados por adelantado, que son dinero que ya salió.
     */
    fun asksPriceScope(existing: Subscription, draft: SubscriptionDraft, today: LocalDate): Boolean {
        val price = if (dropsPrepayments(existing, draft, today)) existing.priceOn(today) else referencePrice(existing, today)
        return draft.priceMinor != price && (draft.startDate <= today || CoverageEditor.coverage(existing, today) != null)
    }

    /** Qué pasaría con los cobros ya marcados como pagados si se elige «Desde ahora y los meses ya pagados». */
    data class PrepaidImpact(val charges: Int, val oldMinor: Long, val newMinor: Long)

    fun prepaidImpact(existing: Subscription, draft: SubscriptionDraft, today: LocalDate): PrepaidImpact? {
        if (dropsPrepayments(existing, draft, today)) return null // esa marca se quitará, no hay nada que recalcular
        val coverage = CoverageEditor.coverage(existing, today) ?: return null
        val after = update(existing, draft, today, PriceScope.WITH_PREPAID)
        val from = maxOf(coverage.first, today)
        if (from > coverage.last) return null
        val before = ChargeScheduler.chargesBetween(existing, from, coverage.last)
        val now = ChargeScheduler.chargesBetween(after, from, coverage.last)
        return PrepaidImpact(before.size, before.sumOf { it.amountMinor }, now.sumOf { it.amountMinor })
    }

    /** Recalcula el importe de los pagos anticipados tras un cambio de precio, solo para los cobros desde [from] (null = todos). */
    private fun repricePrepayments(old: Subscription, new: Subscription, payments: List<Prepayment>, from: LocalDate?): List<Prepayment> = payments.map { p ->
        val lo = if (from == null) p.firstCharge else maxOf(p.firstCharge, from)
        if (lo > p.lastCharge) p else {
            val delta = ChargeScheduler.chargesBetween(new, lo, p.lastCharge).sumOf { it.amountMinor } -
                ChargeScheduler.chargesBetween(old, lo, p.lastCharge).sumOf { it.amountMinor }
            p.copy(amountMinor = (p.amountMinor + delta).coerceAtLeast(0))
        }
    }

    /**
     * Aplica la edición conservando el historial:
     *  - un precio distinto rige desde hoy (o desde el inicio, si la suscripción empieza en el futuro); lo ya pagado por
     *    adelantado conserva su precio salvo que se elija [PriceScope.WITH_PREPAID] o [PriceScope.ALL];
     *  - si cambia la fecha de inicio, el primer precio se mueve con ella;
     *  - el historial de estados no se toca aquí.
     */
    fun update(existing: Subscription, draft: SubscriptionDraft, today: LocalDate, scope: PriceScope = PriceScope.UPCOMING): Subscription {
        var prices = existing.priceHistory.map {
            if (it.effectiveFrom == existing.startDate) it.copy(effectiveFrom = draft.startDate) else it
        }
        // Precio vigente para el próximo cobro no pagado; si la suscripción aún no ha empezado, el inicial.
        val dropCoverage = dropsPrepayments(existing, draft, today)
        val currentPrice = if (today >= draft.startDate) { if (dropCoverage) existing.priceOn(today) else referencePrice(existing, today) } else prices.minBy { it.effectiveFrom }.priceMinor
        val priceChanged = draft.priceMinor != currentPrice
        val effective = maxOf(today, draft.startDate)
        if (priceChanged) {
            val coverageEnd = if (dropCoverage) null else CoverageEditor.coverage(existing, today)?.last
            prices = when {
                // Aún no hay cobros ni nada pagado por adelantado: no hay nada que distinguir, rige desde el principio
                draft.startDate > today && coverageEnd == null -> prices.filterNot { it.effectiveFrom >= effective } + PricePoint(effective, draft.priceMinor)
                // Lo ya cobrado y lo pagado por adelantado se quedan como estaban: el precio nuevo rige tras la cobertura
                scope == PriceScope.UPCOMING -> {
                    val from = maxOf(effective, coverageEnd?.plusDays(1) ?: effective)
                    prices.filterNot { it.effectiveFrom >= from } + PricePoint(from, draft.priceMinor)
                }
                // Rige desde hoy, también para los cobros ya pagados por adelantado (su importe se recalcula)
                scope == PriceScope.WITH_PREPAID -> prices.filterNot { it.effectiveFrom >= effective } + PricePoint(effective, draft.priceMinor)
                // Todos los cobros (pasados y futuros) al precio nuevo; se descarta el historial de precios
                else -> listOf(PricePoint(draft.startDate, draft.priceMinor))
            }
        }
        val updated = existing.copy(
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
            endDate = draft.endDate,
        )
        // Al mover los cobros, los pagos anticipados dejan de corresponder a ellos y se retiran (cada cobro vuelve a contarse en su fecha)
        val base = if (dropCoverage) updated.copy(paidThrough = null, prepayments = emptyList()) else updated
        if (!priceChanged) return base
        return when (scope) {
            PriceScope.UPCOMING -> base
            PriceScope.WITH_PREPAID -> base.copy(prepayments = repricePrepayments(existing, updated, base.prepayments, from = today))
            PriceScope.ALL -> base.copy(prepayments = repricePrepayments(existing, updated, base.prepayments, from = null))
        }
    }
}
