package com.trama.fynova.feature.calendar

import com.trama.fynova.domain.calc.SpendingCalculator
import com.trama.fynova.domain.model.BillingPeriod
import com.trama.fynova.domain.model.Prepayment
import com.trama.fynova.domain.model.PricePoint
import com.trama.fynova.domain.model.Subscription
import com.trama.fynova.domain.usecase.HistoryBuilder
import com.trama.fynova.domain.usecase.HistoryKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

/**
 * El calendario (resumen del mes, días, lista) y el historial cuentan el mismo dinero que la tira y las estadísticas:
 * un pago anticipado aparece el día en que se hizo y los cobros que cubre se ven, pero no suman.
 */
class MonthRowsTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day)
    private fun ym(y: Int, m: Int) = YearMonth.of(y, m)
    private val today = d(2026, 11, 20)

    private val payment = Prepayment(paidOn = today, firstCharge = d(2026, 11, 30), lastCharge = d(2027, 1, 30), amountMinor = 4497)
    private val netflix = Subscription(
        1, "Netflix", null, d(2026, 8, 30), BillingPeriod.MONTHLY, listOf(PricePoint(d(2026, 8, 30), 1499)),
        paidThrough = payment.lastCharge, prepayments = listOf(payment),
    )

    private fun counted(month: YearMonth) = buildMonthRows(listOf(netflix), month).filter { it.countsInTotal }.sumOf { it.amountMinor }

    @Test fun inThePaymentMonthOnlyThePaymentAppearsNotAlsoTheChargesItCovers() {
        val november = buildMonthRows(listOf(netflix), ym(2026, 11))
        // Un solo apunte: el pago, el día en que se hizo, con cuántos cobros cubre
        val row = november.single()
        assertTrue(row.isPrepayment)
        assertEquals(today, row.date)
        assertEquals(4497L, row.amountMinor)
        assertEquals(3, row.coveredCharges)
        assertEquals(4497L, counted(ym(2026, 11)))
    }

    @Test fun laterMonthsStillShowTheCoveredChargeDimmedAndMarkedAsPaid() {
        val december = buildMonthRows(listOf(netflix), ym(2026, 12)).single()
        assertEquals(false, december.countsInTotal)
        assertEquals(true, december.prepaid)
        assertEquals(false, december.isPrepayment)
    }

    @Test fun coveredMonthsShowTheirChargeButAddNothing() {
        listOf(ym(2026, 12), ym(2027, 1)).forEach { month ->
            val rows = buildMonthRows(listOf(netflix), month)
            assertEquals(1, rows.size)
            assertEquals(false, rows.single().countsInTotal)
            assertEquals(0L, counted(month))
        }
    }

    @Test fun theSummaryTotalsMatchTheMoneyOfTheStripEveryMonth() {
        listOf(ym(2026, 8), ym(2026, 10), ym(2026, 11), ym(2026, 12), ym(2027, 1), ym(2027, 2)).forEach {
            assertEquals("mes $it", SpendingCalculator.monthFlow(listOf(netflix), it, today).totalMinor, counted(it))
        }
    }

    @Test fun subscriptionCountFollowsTheMoney() {
        assertEquals(1, SpendingCalculator.monthSubscriptionCount(listOf(netflix), ym(2026, 11), today)) // el pago
        assertEquals(0, SpendingCalculator.monthSubscriptionCount(listOf(netflix), ym(2026, 12), today)) // cubierto
        assertEquals(1, SpendingCalculator.monthSubscriptionCount(listOf(netflix), ym(2027, 2), today))  // vuelve a cobrar
    }

    @Test fun historyListsThePaymentOnceAndNotTheChargesItCovers() {
        // El 30/11 ya habrá pasado: el cobro cubierto no se lista aparte, solo el pago anticipado
        val events = HistoryBuilder.build(listOf(netflix), d(2026, 12, 15))
        assertEquals(1, events.count { it.kind == HistoryKind.PREPAYMENT })
        assertEquals(4497L, events.single { it.kind == HistoryKind.PREPAYMENT }.amountMinor)
        assertEquals(listOf(d(2026, 10, 30), d(2026, 9, 30), d(2026, 8, 30)), events.filter { it.kind == HistoryKind.CHARGE }.map { it.date })
    }

    @Test fun withoutAPaymentNothingChanges() {
        val plain = netflix.copy(paidThrough = null, prepayments = emptyList())
        val november = buildMonthRows(listOf(plain), ym(2026, 11))
        assertEquals(1, november.size)
        assertEquals(true, november.single().countsInTotal)
        assertEquals(1499L, november.filter { it.countsInTotal }.sumOf { it.amountMinor })
    }

    // --- Marcar de nuevo como pagado una suscripción que ya lo estaba (ampliar el pago) ---

    private fun plain() = Subscription(1, "Netflix", null, d(2026, 8, 30), BillingPeriod.MONTHLY, listOf(PricePoint(d(2026, 8, 30), 1499)))

    private fun markMonths(sub: Subscription, months: Int): Subscription {
        val plan = com.trama.fynova.domain.usecase.PrepaymentPlanner.plan(sub, today, months)!!
        val payment = Prepayment(today, plan.first, plan.paidThrough, plan.totalMinor)
        return com.trama.fynova.domain.usecase.SubscriptionBuilder.withPrepayment(sub, payment)
    }

    @Test fun markingAnAlreadyPaidSubscriptionAgainExtendsTheSamePaymentInsteadOfDuplicatingIt() {
        val twice = markMonths(markMonths(plain(), 2), 2)
        // Un único pago del día: 4 cobros (30/11, 30/12, 30/01, 28/02), 59,96 €
        assertEquals(1, twice.prepayments.size)
        assertEquals(d(2026, 11, 30), twice.prepayments.single().firstCharge)
        assertEquals(d(2027, 2, 28), twice.prepayments.single().lastCharge)
        assertEquals(4 * 1499L, twice.prepayments.single().amountMinor)
        assertEquals(d(2027, 2, 28), twice.paidThrough)
        // Misma contabilidad que marcar 4 meses de una vez
        val once = markMonths(plain(), 4)
        listOf(ym(2026, 11), ym(2026, 12), ym(2027, 1), ym(2027, 2), ym(2027, 3)).forEach {
            assertEquals("mes $it", SpendingCalculator.monthFlow(listOf(once), it, today), SpendingCalculator.monthFlow(listOf(twice), it, today))
        }
        // Y el calendario muestra un solo apunte en el mes del pago
        val rows = buildMonthRows(listOf(twice), ym(2026, 11))
        assertEquals(1, rows.size)
        assertEquals(4, rows.single().coveredCharges)
    }

    @Test fun paymentsAlreadyDuplicatedInStoredDataAreShownAsOneAndNeverRepeatAKey() {
        // Datos ya guardados con dos pagos del mismo día (el fallo que cerraba la app al abrir el día)
        val first = Prepayment(today, d(2026, 11, 30), d(2026, 12, 30), 2998)
        val second = Prepayment(today, d(2027, 1, 30), d(2027, 2, 28), 2998)
        val sub = plain().copy(prepayments = listOf(first, second), paidThrough = second.lastCharge)
        val rows = buildMonthRows(listOf(sub), ym(2026, 11))
        assertEquals(1, rows.size)
        assertEquals(5996L, rows.single().amountMinor)
        assertEquals(4, rows.single().coveredCharges)
        // Todas las filas de un mismo día y suscripción tienen una identidad distinta (no hay claves repetidas)
        val keys = rows.map { Triple(it.subscriptionId, it.date, it.isPrepayment) }
        assertEquals(keys.size, keys.toSet().size)
        // El dinero sigue siendo el real
        assertEquals(5996L, SpendingCalculator.monthFlow(listOf(sub), ym(2026, 11), today).totalMinor)
    }

    @Test fun historyShowsOneEntryForPaymentsOfTheSameDay() {
        val first = Prepayment(today, d(2026, 11, 30), d(2026, 12, 30), 2998)
        val second = Prepayment(today, d(2027, 1, 30), d(2027, 2, 28), 2998)
        val sub = plain().copy(prepayments = listOf(first, second), paidThrough = second.lastCharge)
        val events = HistoryBuilder.build(listOf(sub), d(2026, 12, 15)).filter { it.kind == HistoryKind.PREPAYMENT }
        assertEquals(1, events.size)
        assertEquals(5996L, events.single().amountMinor)
    }

    @Test fun paymentsOnDifferentDaysStaySeparateAndRemovingTheMarkRevertsAllOfThem() {
        val firstDay = Prepayment(d(2026, 11, 10), d(2026, 11, 30), d(2026, 12, 30), 2998)
        val laterDay = Prepayment(today, d(2027, 1, 30), d(2027, 2, 28), 2998)
        val sub = com.trama.fynova.domain.usecase.SubscriptionBuilder.withPrepayment(plain().copy(prepayments = listOf(firstDay), paidThrough = firstDay.lastCharge), laterDay)
        assertEquals(2, sub.prepayments.size)
        assertEquals(2, buildMonthRows(listOf(sub), ym(2026, 11)).count { it.isPrepayment })
        val reverted = com.trama.fynova.domain.usecase.SubscriptionBuilder.withoutPrepayments(sub, today)
        assertEquals(emptyList<Prepayment>(), reverted.prepayments)
        assertEquals(null, reverted.paidThrough)
    }
}
