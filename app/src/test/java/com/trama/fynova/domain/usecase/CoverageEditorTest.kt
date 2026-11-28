package com.trama.fynova.domain.usecase

import com.trama.fynova.domain.calc.SpendingCalculator
import com.trama.fynova.domain.model.BillingPeriod
import com.trama.fynova.domain.model.Prepayment
import com.trama.fynova.domain.model.PricePoint
import com.trama.fynova.domain.model.Subscription
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

/**
 * «Editar pago»: ampliar, acortar y quitar la cobertura. Netflix: 10 € al mes, cobra el día 30 (el 28 en febrero).
 * El 10/11 cobertura de 2 meses = 30/11 y 30/12.
 */
class CoverageEditorTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day)
    private fun ym(y: Int, m: Int) = YearMonth.of(y, m)
    private val nov10 = d(2026, 11, 10)
    private val dec5 = d(2026, 12, 5)

    private fun netflix() = Subscription(1, "Netflix", null, d(2026, 8, 30), BillingPeriod.MONTHLY, listOf(PricePoint(d(2026, 8, 30), 1000)))

    private fun money(sub: Subscription, month: YearMonth, today: LocalDate) = SpendingCalculator.monthFlow(listOf(sub), month, today).totalMinor

    @Test fun payingTwoMonthsCreatesOnePayment() {
        val sub = CoverageEditor.setCoverage(netflix(), nov10, 2)
        val payment = sub.prepayments.single()
        assertEquals(nov10, payment.paidOn)
        assertEquals(d(2026, 11, 30), payment.firstCharge)
        assertEquals(d(2026, 12, 30), payment.lastCharge)
        assertEquals(2000L, payment.amountMinor)
        assertEquals(d(2026, 12, 30), sub.paidThrough)
    }

    @Test fun theCurrentCoverageShowsAsTheMonthsAlreadyPaid() {
        val sub = CoverageEditor.setCoverage(netflix(), nov10, 2)
        val coverage = CoverageEditor.coverage(sub, nov10)!!
        assertEquals(Coverage(d(2026, 11, 30), d(2026, 12, 30)), coverage)
        assertEquals(2, CoverageEditor.monthsFor(sub, coverage))
        assertNull(CoverageEditor.coverage(netflix(), nov10))
    }

    @Test fun onceSomeCoveredChargesHavePassedTheMonthsCountOnlyWhatIsLeft() {
        val sub = CoverageEditor.setCoverage(netflix(), nov10, 3) // 30/11, 30/12 y 30/1
        val coverage = CoverageEditor.coverage(sub, dec5)!!
        assertEquals(Coverage(d(2026, 12, 30), d(2027, 1, 30)), coverage)
        assertEquals(2, CoverageEditor.monthsFor(sub, coverage))
        // Dejarlo en 1 mes quita solo el último cobro cubierto; el del 30/11 ya pasó y se queda como estaba
        val shortened = CoverageEditor.setCoverage(sub, dec5, 1)
        assertEquals(d(2026, 12, 30), shortened.paidThrough)
        assertEquals(2000L, shortened.prepayments.single().amountMinor)
        assertEquals(1, CoverageEditor.preview(sub, dec5, 1).charges)
    }

    @Test fun extendingTheSameDayMergesIntoOnePayment() {
        val sub = CoverageEditor.setCoverage(CoverageEditor.setCoverage(netflix(), nov10, 2), nov10, 4)
        val payment = sub.prepayments.single()
        assertEquals(d(2026, 11, 30), payment.firstCharge)
        assertEquals(d(2027, 2, 28), payment.lastCharge)
        assertEquals(4000L, payment.amountMinor)
        assertEquals(d(2027, 2, 28), sub.paidThrough)
    }

    @Test fun extendingOnALaterDayAddsOnlyTheDifferenceAndItCountsInThatMonth() {
        val first = CoverageEditor.setCoverage(netflix(), nov10, 2)
        val extended = CoverageEditor.setCoverage(first, dec5, 3) // los meses se cuentan desde el primer cobro que queda por cubrir (30/12)
        assertEquals(2, extended.prepayments.size)
        val extra = extended.prepayments.single { it.paidOn == dec5 }
        assertEquals(d(2027, 1, 30), extra.firstCharge)
        assertEquals(d(2027, 2, 28), extra.lastCharge)
        assertEquals(2000L, extra.amountMinor)
        // El dinero: noviembre conserva sus 20 € y los 20 € nuevos cuentan en diciembre
        assertEquals(2000L, money(extended, ym(2026, 11), dec5))
        assertEquals(2000L, money(extended, ym(2026, 12), dec5))
        assertEquals(0L, money(extended, ym(2027, 1), dec5))
        assertEquals(0L, money(extended, ym(2027, 2), dec5))
        assertEquals(1000L, money(extended, ym(2027, 3), dec5)) // vuelve a cobrar, como previsión
    }

    @Test fun shorteningRemovesWhatWasAddedLastAndLeavesTheEarlierPaymentUntouched() {
        val extended = CoverageEditor.setCoverage(CoverageEditor.setCoverage(netflix(), nov10, 2), dec5, 3)
        val shortened = CoverageEditor.setCoverage(extended, dec5, 1)
        assertEquals(listOf(Prepayment(nov10, d(2026, 11, 30), d(2026, 12, 30), 2000)), shortened.prepayments)
        assertEquals(d(2026, 12, 30), shortened.paidThrough)
        assertEquals(0L, money(shortened, ym(2026, 12), dec5))   // los 20 € de la ampliación desaparecen de diciembre
        assertEquals(2000L, money(shortened, ym(2026, 11), dec5)) // noviembre no se toca
        assertEquals(1000L, money(shortened, ym(2027, 1), dec5))  // enero vuelve a ser previsión
    }

    @Test fun shorteningTheOriginalPaymentLowersItsAmount() {
        val shortened = CoverageEditor.setCoverage(CoverageEditor.setCoverage(netflix(), nov10, 2), nov10, 1)
        val payment = shortened.prepayments.single()
        assertEquals(d(2026, 11, 30), payment.lastCharge)
        assertEquals(1000L, payment.amountMinor)
        assertEquals(d(2026, 11, 30), shortened.paidThrough)
        assertEquals(1000L, money(shortened, ym(2026, 11), nov10))
        assertEquals(1000L, money(shortened, ym(2026, 12), nov10)) // diciembre vuelve a cobrar
    }

    @Test fun zeroMonthsRemovesThePayment() {
        val removed = CoverageEditor.setCoverage(CoverageEditor.setCoverage(netflix(), nov10, 3), nov10, 0)
        assertEquals(emptyList<Prepayment>(), removed.prepayments)
        assertNull(removed.paidThrough)
        assertEquals(money(netflix(), ym(2026, 12), nov10), money(removed, ym(2026, 12), nov10))
    }

    @Test fun sameMonthsChangesNothing() {
        val sub = CoverageEditor.setCoverage(netflix(), nov10, 3)
        assertEquals(sub, CoverageEditor.setCoverage(sub, nov10, 3))
    }

    @Test fun editingNeverChangesTheYearlyTotalOnlyWhereTheMoneyCounts() {
        val plain = netflix()
        val marked = CoverageEditor.setCoverage(CoverageEditor.setCoverage(plain, nov10, 2), dec5, 5)
        // Doce meses desde noviembre: 12 cobros pase lo que pase con los pagos
        assertEquals(
            SpendingCalculator.twelveMonthsFlow(listOf(plain), ym(2026, 11), dec5),
            SpendingCalculator.twelveMonthsFlow(listOf(marked), ym(2026, 11), dec5),
        )
    }

    @Test fun previewShowsWhatWillBePaidOrRemoved() {
        val sub = CoverageEditor.setCoverage(netflix(), nov10, 2)
        // El 5/12 solo queda por cubrir el cobro del 30/12: los meses se cuentan desde ahí
        assertEquals(2000L, CoverageEditor.preview(sub, dec5, 3).changeMinor)
        assertEquals(3, CoverageEditor.preview(sub, dec5, 3).charges)
        assertEquals(d(2027, 2, 28), CoverageEditor.preview(sub, dec5, 3).last)
        assertEquals(1000L, CoverageEditor.preview(sub, dec5, 2).changeMinor)
        assertEquals(0L, CoverageEditor.preview(sub, dec5, 1).changeMinor)
        val none = CoverageEditor.preview(sub, dec5, 0)
        assertEquals(true, none.removesAll)
        assertEquals(0, none.charges)
    }

    @Test fun marksMadeBeforeThePaymentsWereRecordedKeepWorkingAndCanBeEdited() {
        // Marca antigua: solo «pagado hasta» el 30/12, sin pago registrado
        val legacy = netflix().copy(paidThrough = d(2026, 12, 30))
        val coverage = CoverageEditor.coverage(legacy, nov10)!!
        assertEquals(Coverage(d(2026, 11, 30), d(2026, 12, 30)), coverage)
        assertEquals(2, CoverageEditor.monthsFor(legacy, coverage))
        // Ampliar crea un pago solo para lo nuevo; lo antiguo no se reconstruye
        val extended = CoverageEditor.setCoverage(legacy, nov10, 3)
        assertEquals(Prepayment(nov10, d(2027, 1, 30), d(2027, 1, 30), 1000), extended.prepayments.single())
        assertEquals(d(2027, 1, 30), extended.paidThrough)
        // Acortar solo mueve la fecha
        val shortened = CoverageEditor.setCoverage(legacy, nov10, 1)
        assertEquals(d(2026, 11, 30), shortened.paidThrough)
        assertEquals(emptyList<Prepayment>(), shortened.prepayments)
    }

    @Test fun aQuarterlySubscriptionMapsOneCoveredChargeToTheMonthsThatReproduceIt() {
        val quarterly = Subscription(2, "Seguro", null, d(2026, 2, 5), BillingPeriod.QUARTERLY, listOf(PricePoint(d(2026, 2, 5), 3000)))
        val sub = CoverageEditor.setCoverage(quarterly, nov10, 1) // un cobro: el del 5/2
        val coverage = CoverageEditor.coverage(sub, nov10)!!
        assertEquals(1, CoverageEditor.monthsFor(sub, coverage))
        assertEquals(3000L, sub.prepayments.single().amountMinor)
    }
}
