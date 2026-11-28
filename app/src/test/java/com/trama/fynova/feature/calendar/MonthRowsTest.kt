package com.trama.fynova.feature.calendar

import com.trama.fynova.domain.calc.SpendingCalculator
import com.trama.fynova.domain.model.BillingPeriod
import com.trama.fynova.domain.model.Prepayment
import com.trama.fynova.domain.model.PricePoint
import com.trama.fynova.domain.model.Subscription
import com.trama.fynova.domain.usecase.CoverageEditor
import com.trama.fynova.domain.usecase.HistoryBuilder
import com.trama.fynova.domain.usecase.HistoryKind
import com.trama.fynova.domain.usecase.SubscriptionBuilder
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

/**
 * El calendario mantiene cada cobro en su fecha original: los cubiertos por un pago anticipado se ven atenuados y como «Pagado»
 * pero no suman, y su dinero se cuenta íntegro en el mes del pago (que el resumen explica con una línea). El Historial sí
 * muestra el pago en la fecha en que se hizo.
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

    private fun counted(sub: Subscription, month: YearMonth) = buildMonthRows(listOf(sub), month).filter { it.countsInTotal }.sumOf { it.amountMinor }

    @Test fun inThePaymentMonthTheCoveredChargeKeepsItsOriginalDateDimmedAndDoesNotCount() {
        val row = buildMonthRows(listOf(netflix), ym(2026, 11)).single()
        assertEquals(d(2026, 11, 30), row.date)
        assertEquals(true, row.prepaid)
        assertEquals(false, row.countsInTotal)
    }

    @Test fun laterMonthsAlsoKeepTheirCoveredChargeOnItsDate() {
        listOf(ym(2026, 12) to d(2026, 12, 30), ym(2027, 1) to d(2027, 1, 30)).forEach { (month, date) ->
            val row = buildMonthRows(listOf(netflix), month).single()
            assertEquals(date, row.date)
            assertEquals(false, row.countsInTotal)
            assertEquals(true, row.prepaid)
        }
    }

    @Test fun theNoteOfThePaymentMonthExplainsWhereTheMoneyComesFrom() {
        assertEquals(4497L to 3, prepaymentsMadeIn(listOf(netflix), ym(2026, 11)))
        assertEquals(0L to 0, prepaymentsMadeIn(listOf(netflix), ym(2026, 12)))
        assertEquals(4497L, SpendingCalculator.monthFlow(listOf(netflix), ym(2026, 11), today).totalMinor)
    }

    @Test fun monthMoneyIsTheVisibleChargesThatCountPlusThePaymentsMadeThatMonth() {
        listOf(ym(2026, 8), ym(2026, 10), ym(2026, 11), ym(2026, 12), ym(2027, 1), ym(2027, 2)).forEach {
            val expected = SpendingCalculator.monthFlow(listOf(netflix), it, today).totalMinor
            assertEquals("mes $it", expected, counted(netflix, it) + prepaymentsMadeIn(listOf(netflix), it).first)
        }
    }

    @Test fun withoutAPaymentNothingChanges() {
        val plain = netflix.copy(paidThrough = null, prepayments = emptyList())
        val november = buildMonthRows(listOf(plain), ym(2026, 11))
        assertEquals(1, november.size)
        assertEquals(true, november.single().countsInTotal)
        assertEquals(0L to 0, prepaymentsMadeIn(listOf(plain), ym(2026, 11)))
    }

    @Test fun historyListsThePaymentOnceOnTheDateItWasMade() {
        val events = HistoryBuilder.build(listOf(netflix), d(2026, 12, 15))
        val prepayment = events.single { it.kind == HistoryKind.PREPAYMENT }
        assertEquals(today, prepayment.date)
        assertEquals(4497L, prepayment.amountMinor)
    }

    private fun plain() = Subscription(1, "Netflix", null, d(2026, 8, 30), BillingPeriod.MONTHLY, listOf(PricePoint(d(2026, 8, 30), 1499)))

    @Test fun editingTheSameDayExtendsTheSamePaymentInsteadOfDuplicatingIt() {
        val twice = CoverageEditor.setCoverage(CoverageEditor.setCoverage(plain(), today, 2), today, 4)
        assertEquals(1, twice.prepayments.size)
        assertEquals(4 * 1499L, twice.prepayments.single().amountMinor)
        val once = CoverageEditor.setCoverage(plain(), today, 4)
        listOf(ym(2026, 11), ym(2026, 12), ym(2027, 1), ym(2027, 2), ym(2027, 3)).forEach {
            assertEquals("mes $it", SpendingCalculator.monthFlow(listOf(once), it, today), SpendingCalculator.monthFlow(listOf(twice), it, today))
        }
        assertEquals(4 * 1499L to 4, prepaymentsMadeIn(listOf(twice), ym(2026, 11)))
    }

    @Test fun paymentsAlreadyDuplicatedInStoredDataStillAddUpAndNeverBreakTheRows() {
        val first = Prepayment(today, d(2026, 11, 30), d(2026, 12, 30), 2998)
        val second = Prepayment(today, d(2027, 1, 30), d(2027, 2, 28), 2998)
        val sub = plain().copy(prepayments = listOf(first, second), paidThrough = second.lastCharge)
        assertEquals(1, buildMonthRows(listOf(sub), ym(2026, 11)).size)
        assertEquals(5996L to 4, prepaymentsMadeIn(listOf(sub), ym(2026, 11)))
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

    @Test fun removingTheMarkRevertsAllPayments() {
        val firstDay = Prepayment(d(2026, 11, 10), d(2026, 11, 30), d(2026, 12, 30), 2998)
        val laterDay = Prepayment(today, d(2027, 1, 30), d(2027, 2, 28), 2998)
        val sub = SubscriptionBuilder.withPrepayment(plain().copy(prepayments = listOf(firstDay), paidThrough = firstDay.lastCharge), laterDay)
        assertEquals(2, sub.prepayments.size)
        assertEquals(5996L to 4, prepaymentsMadeIn(listOf(sub), ym(2026, 11)))
        val reverted = SubscriptionBuilder.withoutPrepayments(sub, today)
        assertEquals(emptyList<Prepayment>(), reverted.prepayments)
        assertEquals(null, reverted.paidThrough)
    }
}
