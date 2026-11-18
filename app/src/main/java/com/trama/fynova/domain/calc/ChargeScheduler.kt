package com.trama.fynova.domain.calc

import com.trama.fynova.domain.model.Charge
import com.trama.fynova.domain.model.Subscription
import java.time.LocalDate

/** Genera cobros a partir de las suscripciones respetando su estado y su historial de precios. */
object ChargeScheduler {

    /** Cobros de una suscripción en [from]..[to] (incluidos). Pausada/cancelada no cobra desde su fecha. */
    fun chargesBetween(sub: Subscription, from: LocalDate, to: LocalDate): List<Charge> =
        RecurrenceCalculator.occurrencesBetween(sub.startDate, sub.period, from, to)
            .filter { sub.isActiveOn(it) }
            .map { Charge(sub.id, it, sub.priceOn(it)) }

    fun chargesBetween(subs: List<Subscription>, from: LocalDate, to: LocalDate): List<Charge> =
        subs.flatMap { chargesBetween(it, from, to) }.sortedWith(compareBy({ it.date }, { it.subscriptionId }))

    /** Primer cobro >= [onOrAfter], o null si no hay ninguno en los próximos [horizonYears] años. */
    fun nextCharge(sub: Subscription, onOrAfter: LocalDate, horizonYears: Long = 5): Charge? {
        val limit = onOrAfter.plusYears(horizonYears)
        return RecurrenceCalculator.occurrencesFrom(sub.startDate, sub.period, onOrAfter)
            .takeWhile { it <= limit }
            .firstOrNull { sub.isActiveOn(it) }
            ?.let { Charge(sub.id, it, sub.priceOn(it)) }
    }

    /** Próximos cobros de todas las suscripciones, ordenados por fecha (uno por suscripción). */
    fun upcoming(subs: List<Subscription>, onOrAfter: LocalDate, limit: Int = Int.MAX_VALUE): List<Charge> =
        subs.mapNotNull { nextCharge(it, onOrAfter) }
            .sortedWith(compareBy({ it.date }, { it.subscriptionId }))
            .take(limit)
}
