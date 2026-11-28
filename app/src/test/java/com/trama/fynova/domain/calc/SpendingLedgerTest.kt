package com.trama.fynova.domain.calc

import com.trama.fynova.domain.model.BillingPeriod
import com.trama.fynova.domain.model.Prepayment
import com.trama.fynova.domain.model.PricePoint
import com.trama.fynova.domain.model.Subscription
import com.trama.fynova.domain.usecase.PrepaymentPlanner
import com.trama.fynova.domain.usecase.SubscriptionBuilder
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

/**
 * Movimientos de dinero: pagado (gasto real), pendiente y previsión. Ejemplo de referencia: 14,99 € al mes, tres meses pagados de
 * golpe (44,97 €) el 20/11 → noviembre 44,97 €; diciembre y enero 0 €; febrero 14,99 € de previsión.
 */
class SpendingLedgerTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day)
    private fun ym(y: Int, m: Int) = YearMonth.of(y, m)
    private val today = d(2026, 11, 20)

    /** Cobra el día 30 de cada mes (el 28 en febrero). Antes de hoy: 30/08, 30/09 y 30/10. */
    private fun netflix(id: Long = 1, category: Long? = null) =
        Subscription(id, "Netflix", category, d(2026, 8, 30), BillingPeriod.MONTHLY, listOf(PricePoint(d(2026, 8, 30), 1499)))

    private val threeMonths = Prepayment(paidOn = today, firstCharge = d(2026, 11, 30), lastCharge = d(2027, 1, 30), amountMinor = 4497)

    private fun flow(sub: Subscription, month: YearMonth) = SpendingCalculator.monthFlow(listOf(sub), month, today)

    @Test fun threeMonthsPaidAtOnceCountInFullInTheMonthTheyWerePaid() {
        val sub = netflix().copy(prepayments = listOf(threeMonths), paidThrough = threeMonths.lastCharge)
        assertEquals(MonthFlow(paidMinor = 4497, pendingMinor = 0, forecastMinor = 0), flow(sub, ym(2026, 11)))
        assertEquals(0L, flow(sub, ym(2026, 12)).totalMinor)
        assertEquals(0L, flow(sub, ym(2027, 1)).totalMinor)
        // Febrero: primer desembolso nuevo, solo como previsión
        assertEquals(MonthFlow(paidMinor = 0, pendingMinor = 0, forecastMinor = 1499), flow(sub, ym(2027, 2)))
    }

    @Test fun coveredMonthsGenerateNoNewForecast() {
        val sub = netflix().copy(prepayments = listOf(threeMonths), paidThrough = threeMonths.lastCharge)
        listOf(ym(2026, 12), ym(2027, 1)).forEach {
            val f = flow(sub, it)
            assertEquals(0L, f.forecastMinor)
            assertEquals(0L, f.pendingMinor)
        }
    }

    @Test fun chargesBeforeTodayAreUnchangedAndStillCountAsPaidOnTheirOwnDate() {
        val sub = netflix().copy(prepayments = listOf(threeMonths), paidThrough = threeMonths.lastCharge)
        listOf(ym(2026, 8), ym(2026, 9), ym(2026, 10)).forEach { assertEquals(MonthFlow(1499, 0, 0), flow(sub, it)) }
    }

    @Test fun withoutAPrepaymentTheCurrentMonthKeepsItsChargePendingAndLaterMonthsAreForecast() {
        val sub = netflix()
        assertEquals(MonthFlow(paidMinor = 0, pendingMinor = 1499, forecastMinor = 0), flow(sub, ym(2026, 11)))
        assertEquals(MonthFlow(paidMinor = 0, pendingMinor = 0, forecastMinor = 1499), flow(sub, ym(2026, 12)))
    }

    @Test fun annualTotalsStillIncludeEveryPaymentInFull() {
        val plain = netflix()
        val prepaid = plain.copy(prepayments = listOf(threeMonths), paidThrough = threeMonths.lastCharge)
        // Doce meses desde noviembre: 12 cobros en los dos casos; con el pago anticipado, tres de ellos entran juntos en noviembre
        val expected = 12 * 1499L
        assertEquals(expected, SpendingCalculator.twelveMonthsFlow(listOf(plain), ym(2026, 11), today))
        assertEquals(expected, SpendingCalculator.twelveMonthsFlow(listOf(prepaid), ym(2026, 11), today))
    }

    @Test fun aPrepaymentMadeInAPastMonthCountsInFullInThatMonth() {
        val paidInOctober = Prepayment(paidOn = d(2026, 10, 5), firstCharge = d(2026, 10, 30), lastCharge = d(2026, 12, 30), amountMinor = 4497)
        val sub = netflix().copy(prepayments = listOf(paidInOctober), paidThrough = paidInOctober.lastCharge)
        assertEquals(MonthFlow(4497, 0, 0), flow(sub, ym(2026, 10)))   // el cobro del 30/10 no se cuenta otra vez
        assertEquals(0L, flow(sub, ym(2026, 11)).totalMinor)            // noviembre está cubierto
        assertEquals(0L, flow(sub, ym(2026, 12)).totalMinor)
        assertEquals(1499L, flow(sub, ym(2027, 1)).forecastMinor)
    }

    @Test fun removingTheMarkRevertsTheMovementAndRestoresTheSchedule() {
        val plain = netflix()
        val marked = SubscriptionBuilder.withPrepayment(plain, threeMonths)
        assertEquals(d(2027, 1, 30), marked.paidThrough)
        assertEquals(4497L, flow(marked, ym(2026, 11)).paidMinor)
        val reverted = SubscriptionBuilder.withoutPrepayments(marked, today)
        assertEquals(null, reverted.paidThrough)
        listOf(ym(2026, 8), ym(2026, 10), ym(2026, 11), ym(2026, 12), ym(2027, 1), ym(2027, 2)).forEach {
            assertEquals("mes $it", flow(plain, it), flow(reverted, it))
        }
    }

    @Test fun removingTheMarkKeepsPaymentsThatAreCompletelyInThePast() {
        val old = Prepayment(paidOn = d(2026, 6, 1), firstCharge = d(2026, 6, 30), lastCharge = d(2026, 8, 30), amountMinor = 4497)
        val sub = netflix().copy(prepayments = listOf(old, threeMonths))
        val reverted = SubscriptionBuilder.withoutPrepayments(sub, today)
        assertEquals(listOf(old), reverted.prepayments)
    }

    @Test fun oldMarksWithoutDateOrAmountKeepTheirCurrentAccounting() {
        // Marca antigua: solo «pagado hasta» (sin pago registrado). Cuenta como pagada en el mes de cada cobro, como antes.
        val legacy = netflix().copy(paidThrough = d(2027, 1, 30))
        assertEquals(MonthFlow(paidMinor = 1499, pendingMinor = 0, forecastMinor = 0), flow(legacy, ym(2026, 11)))
        assertEquals(1499L, flow(legacy, ym(2026, 12)).totalMinor)
        assertEquals(1499L, flow(legacy, ym(2027, 1)).totalMinor)
        assertEquals(0L, flow(legacy, ym(2026, 11)).pendingMinor)
    }

    @Test fun paidAndPendingFollowsTheSameAccounting() {
        val sub = netflix().copy(prepayments = listOf(threeMonths), paidThrough = threeMonths.lastCharge)
        assertEquals(4497L to 0L, SpendingCalculator.paidAndPending(listOf(sub), ym(2026, 11), today))
        assertEquals(0L to 1499L, SpendingCalculator.paidAndPending(listOf(sub), ym(2027, 2), today))
    }

    @Test fun categoriesGroupThePaymentAtTheMonthItWasMade() {
        val a = netflix(id = 1, category = 7).copy(prepayments = listOf(threeMonths), paidThrough = threeMonths.lastCharge)
        val b = Subscription(2, "Gimnasio", 9, d(2026, 8, 25), BillingPeriod.MONTHLY, listOf(PricePoint(d(2026, 8, 25), 3000)))
        val november = SpendingCalculator.categoryFlow(listOf(a, b), ym(2026, 11), today)
        // Noviembre: 44,97 € de la categoría 7 (el pago anticipado entero) y 30 € de la 9 (cobro del 25/11, pendiente)
        assertEquals(listOf(CategoryAmount(7, 4497), CategoryAmount(9, 3000)), november)
        val december = SpendingCalculator.categoryFlow(listOf(a, b), ym(2026, 12), today)
        assertEquals(listOf(CategoryAmount(9, 3000)), december)
    }

    @Test fun planThenRecordGivesTheExampleAmounts() {
        // Con el planificador real: 3 meses de una suscripción de 14,99 € desde hoy
        val plan = PrepaymentPlanner.plan(netflix(), today, 3)!!
        assertEquals(4497L, plan.totalMinor)
        val payment = Prepayment(today, plan.first, plan.paidThrough, plan.totalMinor)
        val sub = SubscriptionBuilder.withPrepayment(netflix(), payment)
        assertEquals(4497L, flow(sub, ym(2026, 11)).paidMinor)
        assertEquals(0L, flow(sub, ym(2026, 12)).totalMinor)
        assertEquals(0L, flow(sub, ym(2027, 1)).totalMinor)
        assertEquals(1499L, flow(sub, ym(2027, 2)).forecastMinor)
    }
}
