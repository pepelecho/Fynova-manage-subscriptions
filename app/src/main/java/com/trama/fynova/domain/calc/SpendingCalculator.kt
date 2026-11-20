package com.trama.fynova.domain.calc

import com.trama.fynova.domain.model.Subscription
import com.trama.fynova.domain.model.toMinorRounded
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth

data class MonthlyTotal(val month: YearMonth, val amountMinor: Long)
data class CategoryAmount(val categoryId: Long?, val monthlyMinor: Long)

/**
 * Cálculos económicos. Distingue entre:
 *  - gasto normalizado: cada suscripción convertida a su equivalente mensual/anual;
 *  - gasto real (caja): lo que realmente se cobra en un mes concreto.
 * Las sumas se hacen con importes exactos y se redondean una sola vez al final.
 */
object SpendingCalculator {

    /** Equivalente mensual de las suscripciones activas en [on], en céntimos. */
    fun monthlyNormalized(subs: List<Subscription>, on: LocalDate): Long =
        sumExact(subs, on) { it.period.monthlyAmount(it.priceOn(on)) }.toMinorRounded()

    /** Equivalente anual de las suscripciones activas en [on], en céntimos. */
    fun annualNormalized(subs: List<Subscription>, on: LocalDate): Long =
        sumExact(subs, on) { it.period.annualAmount(it.priceOn(on)) }.toMinorRounded()

    /** Gasto mensual normalizado por categoría, de mayor a menor. */
    fun categoryBreakdown(subs: List<Subscription>, on: LocalDate): List<CategoryAmount> =
        subs.filter { it.isActiveOn(on) }
            .groupBy { it.categoryId }
            .map { (categoryId, group) ->
                CategoryAmount(categoryId, sumExact(group, on) { it.period.monthlyAmount(it.priceOn(on)) }.toMinorRounded())
            }
            .sortedByDescending { it.monthlyMinor }

    /** Lo realmente cobrado en [month], en céntimos. */
    fun cashInMonth(subs: List<Subscription>, month: YearMonth): Long =
        ChargeScheduler.chargesBetween(subs, month.atDay(1), month.atEndOfMonth()).sumOf { it.amountMinor }

    /** Lo ya cobrado (hasta [today] incluido) y lo que queda por cobrar en [month], en céntimos. */
    fun paidAndPending(subs: List<Subscription>, month: YearMonth, today: LocalDate): Pair<Long, Long> {
        val byId = subs.associateBy { it.id }
        val charges = ChargeScheduler.chargesBetween(subs, month.atDay(1), month.atEndOfMonth())
        // Pagado: lo ya cobrado (hasta hoy) y lo que el usuario marcó como pagado por adelantado
        val paid = charges.filter { it.date <= today || byId[it.subscriptionId]?.isPrepaid(it.date) == true }.sumOf { it.amountMinor }
        return paid to (charges.sumOf { it.amountMinor } - paid)
    }

    /** Gasto de todo el [month] (cobrado y pendiente) por categoría, de mayor a menor. */
    fun categoryCash(subs: List<Subscription>, month: YearMonth): List<CategoryAmount> {
        val byId = subs.associateBy { it.id }
        return ChargeScheduler.chargesBetween(subs, month.atDay(1), month.atEndOfMonth())
            .groupBy { byId[it.subscriptionId]?.categoryId }
            .map { (categoryId, group) -> CategoryAmount(categoryId, group.sumOf { it.amountMinor }) }
            .sortedByDescending { it.monthlyMinor }
    }

    /** Todo lo que se cobra en los doce meses que empiezan en [from] (mensual, trimestral, anual…), en céntimos. */
    fun cashInTwelveMonths(subs: List<Subscription>, from: YearMonth): Long =
        ChargeScheduler.chargesBetween(subs, from.atDay(1), from.plusMonths(11).atEndOfMonth()).sumOf { it.amountMinor }

    fun cashByMonth(subs: List<Subscription>, months: List<YearMonth>): List<MonthlyTotal> =
        months.map { MonthlyTotal(it, cashInMonth(subs, it)) }

    private fun sumExact(subs: List<Subscription>, on: LocalDate, amount: (Subscription) -> BigDecimal): BigDecimal =
        subs.filter { it.isActiveOn(on) }.fold(BigDecimal.ZERO) { acc, s -> acc + amount(s) }
}
