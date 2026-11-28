package com.trama.fynova.domain.usecase

import com.trama.fynova.domain.calc.ChargeScheduler
import com.trama.fynova.domain.calc.SpendingCalculator
import com.trama.fynova.domain.model.BillingPeriod
import com.trama.fynova.domain.model.PeriodUnit
import com.trama.fynova.domain.model.PricePoint
import com.trama.fynova.domain.model.Subscription
import com.trama.fynova.domain.model.SubscriptionStatus
import com.trama.fynova.feature.calendar.buildMonthRows
import com.trama.fynova.feature.calendar.prepaymentsMadeIn
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import kotlin.random.Random

/**
 * Prueba de coherencia: miles de secuencias aleatorias de operaciones del usuario (pasar los días, marcar/editar/quitar pagos
 * anticipados, cambiar el precio con cada alcance, pausar y reanudar) sobre suscripciones de todas las periodicidades. Después de
 * CADA operación se comprueba que las pantallas cuentan el mismo dinero:
 *  - el calendario (cobros que suman + pagos anticipados del mes) == el dinero del mes de Inicio, la tira y las estadísticas;
 *  - el Historial (cobros + pagos hasta hoy) == todo lo pagado en los meses hasta hoy;
 *  - cada pago anticipado vale exactamente lo que suman los cobros que cubre (sin pausas de por medio);
 *  - el dinero se conserva: sumando todos los meses sale lo mismo que los cobros reales.
 */
class CoherenceTest {
    private companion object {
        val ALL_PERIODS = listOf(
            BillingPeriod.WEEKLY, BillingPeriod.MONTHLY, BillingPeriod.QUARTERLY, BillingPeriod.SEMIANNUAL, BillingPeriod.YEARLY,
            BillingPeriod(PeriodUnit.DAY, 10), BillingPeriod(PeriodUnit.MONTH, 2),
        )
    }

    private val periods = listOf(
        BillingPeriod.WEEKLY, BillingPeriod.MONTHLY, BillingPeriod.QUARTERLY, BillingPeriod.SEMIANNUAL, BillingPeriod.YEARLY,
        BillingPeriod(PeriodUnit.DAY, 10), BillingPeriod(PeriodUnit.MONTH, 2),
    )

    private fun draftOf(sub: Subscription, price: Long) = SubscriptionDraft(
        sub.name, sub.provider, sub.logoUri, price, sub.period, sub.startDate, sub.paymentMethodId, sub.categoryId, sub.notes, sub.reminderEnabled, sub.endDate,
    )

    private class Scenario(val seed: Int, withPauses: Boolean, val rnd: Random = Random(seed)) {
        val period: BillingPeriod
        var today: LocalDate
        var sub: Subscription
        val log = StringBuilder()
        val pauses = withPauses

        init {
            period = ALL_PERIODS[rnd.nextInt(ALL_PERIODS.size)]
            val start = LocalDate.of(2025, 1, 1).plusDays(rnd.nextLong(0, 540))
            today = start.plusDays(rnd.nextLong(0, 200))
            sub = Subscription(1, "S$seed", null, start, period, listOf(PricePoint(start, rnd.nextLong(300, 3000))))
            log.append("seed=$seed period=$period start=$start today=$today price=${sub.priceHistory}\n")
        }

        fun step() {
            when (rnd.nextInt(if (pauses) 7 else 6)) {
                0 -> { val days = rnd.nextLong(1, 45); today = today.plusDays(days); log.append("avanzar $days -> $today\n") }
                1, 2 -> { val m = rnd.nextInt(0, 8); log.append("cobertura $m en $today\n"); sub = CoverageEditor.setCoverage(sub, today, m) }
                3 -> {
                    val price = rnd.nextLong(300, 3000)
                    val hasCoverage = CoverageEditor.coverage(sub, today) != null
                    val scope = if (hasCoverage) PriceScope.entries[rnd.nextInt(3)] else listOf(PriceScope.UPCOMING, PriceScope.ALL)[rnd.nextInt(2)]
                    log.append("precio $price alcance $scope en $today (cobertura=$hasCoverage)\n")
                    sub = SubscriptionBuilder.update(sub, SubscriptionDraft(
                        sub.name, sub.provider, sub.logoUri, price, sub.period, sub.startDate, sub.paymentMethodId, sub.categoryId, sub.notes, sub.reminderEnabled, sub.endDate,
                    ), today, scope)
                }
                4 -> { log.append("quitar marca en $today\n"); sub = SubscriptionBuilder.withoutPrepayments(sub, today) }
                5 -> {
                    // Editar fecha de inicio y/o periodicidad (mueve todos los cobros)
                    val newStart = sub.startDate.plusDays(rnd.nextLong(-20, 20)).let { if (it >= today) today.minusDays(1) else it }
                    val newPeriod = if (rnd.nextBoolean()) sub.period else ALL_PERIODS[rnd.nextInt(ALL_PERIODS.size)]
                    log.append("inicio $newStart periodo $newPeriod en $today\n")
                    sub = SubscriptionBuilder.update(sub, SubscriptionDraft(
                        sub.name, sub.provider, sub.logoUri, SubscriptionBuilder.referencePrice(sub, today), newPeriod, newStart, sub.paymentMethodId, sub.categoryId, sub.notes, sub.reminderEnabled, sub.endDate,
                    ), today)
                }
                else -> {
                    val next = if (sub.statusOn(today) == SubscriptionStatus.ACTIVE) SubscriptionStatus.PAUSED else SubscriptionStatus.ACTIVE
                    log.append("estado $next en $today\n"); sub = SubscriptionBuilder.withStatus(sub, next, today)
                }
            }
        }
    }

    private fun months(from: YearMonth, to: YearMonth) = generateSequence(from) { it.plusMonths(1) }.takeWhile { it <= to }.toList()

    private fun check(s: Scenario, exactPayments: Boolean) {
        val sub = s.sub
        val today = s.today
        val start = YearMonth.from(sub.startDate)
        val current = YearMonth.from(today)
        val where = "\n${s.log}"

        // 1) Calendario == dinero del mes (Inicio, tira, estadísticas)
        months(start.minusMonths(1), current.plusMonths(14)).forEach { m ->
            val rows = buildMonthRows(listOf(sub), m)
            val calendar = rows.filter { it.countsInTotal }.sumOf { it.amountMinor } + prepaymentsMadeIn(listOf(sub), m).first
            assertEquals("calendario vs dinero del mes $m $where", SpendingCalculator.monthFlow(listOf(sub), m, today).totalMinor, calendar)
            val unique = rows.map { "${it.subscriptionId}:${it.date}" }
            assertEquals("filas duplicadas en $m $where", unique.size, unique.toSet().size)
        }

        // 2) Historial == pagado hasta hoy
        val history = HistoryBuilder.build(listOf(sub), today).filter { it.kind == HistoryKind.CHARGE || it.kind == HistoryKind.PREPAYMENT }.sumOf { it.amountMinor ?: 0 }
        val paid = months(start, current).sumOf { SpendingCalculator.monthFlow(listOf(sub), it, today).paidMinor }
        assertEquals("historial vs pagado hasta hoy $where", paid, history)

        // 3) Estructura de los pagos anticipados
        sub.prepayments.forEach {
            assert(it.firstCharge <= it.lastCharge) { "pago con rango invertido $it $where" }
            assert(it.amountMinor >= 0) { "importe negativo $it $where" }
        }
        if (exactPayments) {
            sub.prepayments.forEach {
                val charges = ChargeScheduler.chargesBetween(sub, it.firstCharge, it.lastCharge).sumOf { c -> c.amountMinor }
                assertEquals("el pago $it debe valer lo que suman los cobros que cubre $where", charges, it.amountMinor)
            }
            // 4) Conservación del dinero: todos los meses == todos los cobros reales
            val from = start.minusMonths(1)
            val to = current.plusMonths(60)
            val total = months(from, to).sumOf { SpendingCalculator.monthFlow(listOf(sub), it, today).totalMinor }
            val real = ChargeScheduler.chargesBetween(sub, from.atDay(1), to.atEndOfMonth()).sumOf { it.amountMinor }
            assertEquals("conservación del dinero $where", real, total)
        }
    }

    @Test fun moneyAddsUpAcrossScreensWhateverTheUserDoes() {
        for (seed in 0 until 400) {
            val s = Scenario(seed, withPauses = false)
            repeat(14) { s.step(); check(s, exactPayments = true) }
        }
    }

    @Test fun screensAgreeEvenWithPausesAndResumes() {
        for (seed in 1000 until 1400) {
            val s = Scenario(seed, withPauses = true)
            repeat(14) { s.step(); check(s, exactPayments = false) }
        }
    }

    @Test fun editingCoverageIsIdempotentAndNeverLeavesNegativeMoney() {
        for (seed in 2000 until 2300) {
            val s = Scenario(seed, withPauses = false)
            repeat(10) {
                s.step()
                val m = s.rnd.nextInt(1, 8)
                val once = CoverageEditor.setCoverage(s.sub, s.today, m)
                assertEquals("setCoverage no es idempotente (m=$m)\n${s.log}", once, CoverageEditor.setCoverage(once, s.today, m))
                val preview = CoverageEditor.preview(s.sub, s.today, m)
                assertEquals("la vista previa debe coincidir con lo que se guarda\n${s.log}", once.prepayments.sumOf { it.amountMinor } - s.sub.prepayments.sumOf { it.amountMinor }, preview.changeMinor)
            }
        }
    }
}
