package com.trama.fynova.domain.calc

import com.trama.fynova.domain.model.Subscription
import com.trama.fynova.domain.model.toMinorRounded
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth

data class MonthlyTotal(val month: YearMonth, val amountMinor: Long)
data class CategoryAmount(val categoryId: Long?, val monthlyMinor: Long)

/** Dinero de un mes dividido en sus tres conceptos, en céntimos. */
data class MonthFlow(val paidMinor: Long, val pendingMinor: Long, val forecastMinor: Long) {
    val totalMinor: Long get() = paidMinor + pendingMinor + forecastMinor
}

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

    // --- Movimientos de dinero (única fuente para Inicio, Calendario y Mis suscripciones) ----------------------------------
    //
    // Se separan tres conceptos y nunca se mezclan:
    //  - PAGADO (gasto real): cobros ya vencidos (hasta hoy, que se dan por pagados) y los pagos anticipados, que entran ÍNTEGROS
    //    en el mes en que se hicieron (no se reparten entre los meses que cubren).
    //  - PENDIENTE: lo que falta por pagar de lo programado este mes.
    //  - PREVISIÓN: lo programado para los meses siguientes. Los cobros que cubre un pago anticipado no generan previsión.
    // Las marcas antiguas (solo «pagado hasta», sin fecha ni importe) se conservan como antes: cuentan como pagadas en el mes de su cobro.

    private enum class FlowKind { PAID, PENDING, FORECAST }

    private data class FlowEntry(val subscriptionId: Long, val amountMinor: Long, val kind: FlowKind)

    private fun flowEntries(subs: List<Subscription>, month: YearMonth, today: LocalDate): List<FlowEntry> {
        val current = YearMonth.from(today)
        val byId = subs.associateBy { it.id }
        val entries = mutableListOf<FlowEntry>()
        ChargeScheduler.chargesBetween(subs, month.atDay(1), month.atEndOfMonth()).forEach { charge ->
            val sub = byId[charge.subscriptionId] ?: return@forEach
            if (sub.isCoveredByPrepayment(charge.date)) return@forEach // ya se contó, íntegro, en el mes del pago
            val kind = when {
                charge.date <= today -> FlowKind.PAID
                sub.isPrepaid(charge.date) -> FlowKind.PAID // marca antigua: se mantiene su contabilización actual
                month == current -> FlowKind.PENDING
                else -> FlowKind.FORECAST
            }
            entries += FlowEntry(sub.id, charge.amountMinor, kind)
        }
        subs.forEach { sub ->
            sub.prepayments.filter { YearMonth.from(it.paidOn) == month }.forEach { entries += FlowEntry(sub.id, it.amountMinor, FlowKind.PAID) }
        }
        return entries
    }

    /** Pagado, pendiente y previsión de [month], en céntimos, vistos desde [today]. */
    fun monthFlow(subs: List<Subscription>, month: YearMonth, today: LocalDate): MonthFlow {
        val entries = flowEntries(subs, month, today)
        fun sum(kind: FlowKind) = entries.filter { it.kind == kind }.sumOf { it.amountMinor }
        return MonthFlow(sum(FlowKind.PAID), sum(FlowKind.PENDING), sum(FlowKind.FORECAST))
    }

    /** Cuántas suscripciones mueven dinero en [month]: las que tienen un cobro sin cubrir o un pago anticipado hecho ese mes. */
    fun monthSubscriptionCount(subs: List<Subscription>, month: YearMonth, today: LocalDate): Int =
        flowEntries(subs, month, today).map { it.subscriptionId }.distinct().size

    /** Dinero de todo el [month] (pagado, pendiente y previsión) por categoría, de mayor a menor. */
    fun categoryFlow(subs: List<Subscription>, month: YearMonth, today: LocalDate): List<CategoryAmount> {
        val byId = subs.associateBy { it.id }
        return flowEntries(subs, month, today)
            .groupBy { byId[it.subscriptionId]?.categoryId }
            .map { (categoryId, group) -> CategoryAmount(categoryId, group.sumOf { it.amountMinor }) }
            .sortedByDescending { it.monthlyMinor }
    }

    /** Dinero de los doce meses que empiezan en [from]: pagos hechos (cada pago anticipado íntegro en su mes) y lo previsto. */
    fun twelveMonthsFlow(subs: List<Subscription>, from: YearMonth, today: LocalDate): Long =
        (0L..11L).sumOf { monthFlow(subs, from.plusMonths(it), today).totalMinor }

    /** Lo ya pagado y lo que queda por pagar (pendiente + previsión) en [month], en céntimos. */
    fun paidAndPending(subs: List<Subscription>, month: YearMonth, today: LocalDate): Pair<Long, Long> {
        val flow = monthFlow(subs, month, today)
        return flow.paidMinor to (flow.pendingMinor + flow.forecastMinor)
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
