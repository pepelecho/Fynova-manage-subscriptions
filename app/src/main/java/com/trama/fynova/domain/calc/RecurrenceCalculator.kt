package com.trama.fynova.domain.calc

import com.trama.fynova.domain.model.BillingPeriod
import com.trama.fynova.domain.model.PeriodUnit
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Calcula fechas de cobro siempre desde la fecha de inicio (n-ésimo cobro = inicio + n periodos),
 * no sumando periodos sobre el resultado anterior. Así el 31 de enero da 28 feb, 31 mar, 30 abr…
 */
object RecurrenceCalculator {

    fun occurrence(start: LocalDate, period: BillingPeriod, n: Long): LocalDate {
        val amount = n * period.count
        return when (period.unit) {
            PeriodUnit.DAY -> start.plusDays(amount)
            PeriodUnit.WEEK -> start.plusWeeks(amount)
            PeriodUnit.MONTH -> start.plusMonths(amount)
            PeriodUnit.YEAR -> start.plusYears(amount)
        }
    }

    /** Fechas de cobro >= [onOrAfter], de forma perezosa e ilimitada. */
    fun occurrencesFrom(start: LocalDate, period: BillingPeriod, onOrAfter: LocalDate): Sequence<LocalDate> {
        var n = firstIndexNear(start, period, onOrAfter)
        while (occurrence(start, period, n) < onOrAfter) n++
        return generateSequence(n) { it + 1 }.map { occurrence(start, period, it) }
    }

    /** Fechas de cobro en [from]..[to], ambos incluidos. */
    fun occurrencesBetween(start: LocalDate, period: BillingPeriod, from: LocalDate, to: LocalDate): List<LocalDate> =
        occurrencesFrom(start, period, from).takeWhile { it <= to }.toList()

    /** Índice seguro (anterior o igual) desde el que empezar a avanzar. */
    private fun firstIndexNear(start: LocalDate, period: BillingPeriod, date: LocalDate): Long {
        if (date <= start) return 0
        val units = when (period.unit) {
            PeriodUnit.DAY -> ChronoUnit.DAYS.between(start, date)
            PeriodUnit.WEEK -> ChronoUnit.WEEKS.between(start, date)
            PeriodUnit.MONTH -> ChronoUnit.MONTHS.between(start, date)
            PeriodUnit.YEAR -> ChronoUnit.YEARS.between(start, date)
        }
        return maxOf(0L, units / period.count - 1)
    }
}
