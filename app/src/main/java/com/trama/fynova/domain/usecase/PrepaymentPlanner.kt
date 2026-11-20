package com.trama.fynova.domain.usecase

import com.trama.fynova.domain.calc.ChargeScheduler
import com.trama.fynova.domain.model.Charge
import com.trama.fynova.domain.model.Subscription
import java.time.LocalDate

/** Resultado de marcar como pagados los próximos [months] meses: los cobros afectados y la fecha hasta la que quedará pagado. */
data class Prepayment(val charges: List<Charge>, val paidThrough: LocalDate) {
    val totalMinor: Long get() = charges.sumOf { it.amountMinor }
    val first: LocalDate get() = charges.first().date
}

/**
 * «Marcar como pagado para X meses»: parte del primer cobro que aún no está pagado (a partir de hoy) y marca todos los que
 * caen dentro de esos X meses, contados desde ese cobro. Siempre se marca al menos uno, aunque el periodo sea más largo
 * que los meses elegidos (una anual con «1 mes» marca el próximo cobro anual). Respeta pausas, cancelaciones y fecha de fin.
 */
object PrepaymentPlanner {
    const val MAX_MONTHS = 36

    fun plan(sub: Subscription, today: LocalDate, months: Int): Prepayment? {
        val m = months.coerceIn(1, MAX_MONTHS).toLong()
        val from = sub.paidThrough?.takeIf { it >= today }?.plusDays(1) ?: today
        val first = ChargeScheduler.nextCharge(sub, from) ?: return null
        val charges = ChargeScheduler.chargesBetween(sub, first.date, first.date.plusMonths(m).minusDays(1))
        if (charges.isEmpty()) return null
        return Prepayment(charges, charges.last().date)
    }
}
