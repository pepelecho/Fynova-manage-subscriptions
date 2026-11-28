package com.trama.fynova.domain.usecase

import com.trama.fynova.domain.calc.ChargeScheduler
import com.trama.fynova.domain.model.Subscription
import java.time.LocalDate

/** Cobros pagados por adelantado que siguen vigentes: desde el primero cubierto hasta el último, ambos incluidos. */
data class Coverage(val first: LocalDate, val last: LocalDate)

/**
 * Qué pasaría al dejar la cobertura en N meses: cuántos cobros quedan cubiertos y hasta cuándo, y cuánto dinero cambia
 * ([changeMinor] > 0 = se paga hoy; < 0 = se quita de un pago anterior).
 */
data class CoveragePreview(val charges: Int, val first: LocalDate?, val last: LocalDate?, val changeMinor: Long, val removesAll: Boolean)

/**
 * «Editar pago»: la cobertura de una suscripción se deja en un número de meses contados desde su primer cobro pagado.
 *  - Más meses: se amplía desde donde terminaba; solo se paga la diferencia y ese dinero cuenta en el mes de hoy.
 *  - Menos meses: se quitan primero los últimos cobros cubiertos, que son lo último que se añadió; el importe de ese pago baja.
 *  - Cero meses: equivale a quitar la marca de pagado.
 * Los pagos ya consumidos del todo (todos sus cobros pasaron) son historial y no se tocan.
 */
object CoverageEditor {

    /** La cobertura vigente en [today], o null si no hay nada pagado por adelantado. Las marcas antiguas (solo «pagado hasta») también cuentan. */
    fun coverage(sub: Subscription, today: LocalDate): Coverage? {
        val active = sub.prepayments.filter { it.lastCharge >= today }
        if (active.isNotEmpty()) {
            val last = maxOf(active.maxOf { it.lastCharge }, sub.paidThrough ?: active.maxOf { it.lastCharge })
            // Solo cuenta lo que aún queda por cubrir: si parte del pago ya pasó, la cobertura empieza en el próximo cobro cubierto
            val firstPaid = active.minOf { it.firstCharge }
            val first = if (firstPaid >= today) firstPaid else ChargeScheduler.nextCharge(sub, today)?.date?.takeIf { it <= last } ?: last
            return Coverage(first, last)
        }
        val through = sub.paidThrough?.takeIf { it >= today } ?: return null
        val first = ChargeScheduler.nextCharge(sub, today)?.date ?: return null
        return Coverage(first, through)
    }

    /** Número de meses que reproduce [coverage] (el menor N tal que N meses desde su primer cobro llegan a su último cobro). */
    fun monthsFor(sub: Subscription, coverage: Coverage): Int {
        for (m in 1..PrepaymentPlanner.MAX_MONTHS) {
            val plan = PrepaymentPlanner.planFrom(sub, coverage.first, m) ?: continue
            if (plan.paidThrough >= coverage.last) return m
        }
        return PrepaymentPlanner.MAX_MONTHS
    }

    /** Deja la cobertura de [sub] en [months] meses (ver descripción del objeto). */
    fun setCoverage(sub: Subscription, today: LocalDate, months: Int): Subscription {
        if (months <= 0) return SubscriptionBuilder.withoutPrepayments(sub, today)
        val current = coverage(sub, today)
        val start = current?.first ?: ChargeScheduler.nextCharge(sub, today)?.date ?: return sub
        val target = PrepaymentPlanner.planFrom(sub, start, months) ?: return sub
        val currentLast = current?.last
        return when {
            currentLast == null || target.paidThrough > currentLast -> {
                val added = if (currentLast == null) target.charges else target.charges.filter { it.date > currentLast }
                if (added.isEmpty()) sub else SubscriptionBuilder.withPrepayment(
                    sub,
                    com.trama.fynova.domain.model.Prepayment(
                        paidOn = today, firstCharge = added.first().date, lastCharge = target.paidThrough, amountMinor = added.sumOf { it.amountMinor },
                    ),
                )
            }
            target.paidThrough < currentLast -> shorten(sub, target.paidThrough)
            else -> sub
        }
    }

    /** Acorta la cobertura hasta [newLast] quitando los últimos cobros cubiertos (primero del último pago). */
    private fun shorten(sub: Subscription, newLast: LocalDate): Subscription {
        val updated = sub.prepayments.mapNotNull { payment ->
            when {
                payment.lastCharge <= newLast -> payment // no afectado (incluye el historial)
                payment.firstCharge > newLast -> null    // todo lo que cubría se quita
                else -> {
                    val removed = ChargeScheduler.chargesBetween(sub, newLast.plusDays(1), payment.lastCharge).sumOf { it.amountMinor }
                    payment.copy(lastCharge = newLast, amountMinor = (payment.amountMinor - removed).coerceAtLeast(0))
                }
            }
        }
        return sub.copy(paidThrough = newLast, prepayments = updated)
    }

    /** Vista previa de dejar la cobertura en [months] meses, para mostrarla antes de confirmar. */
    fun preview(sub: Subscription, today: LocalDate, months: Int): CoveragePreview {
        val after = setCoverage(sub, today, months)
        val covered = coverage(after, today)
        return CoveragePreview(
            charges = covered?.let { ChargeScheduler.chargesBetween(after, it.first, it.last).size } ?: 0,
            first = covered?.first,
            last = covered?.last,
            changeMinor = after.prepayments.sumOf { it.amountMinor } - sub.prepayments.sumOf { it.amountMinor },
            removesAll = months <= 0,
        )
    }
}
