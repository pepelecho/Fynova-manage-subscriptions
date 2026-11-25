package com.trama.fynova.domain.usecase

import com.trama.fynova.domain.calc.SpendingCalculator
import com.trama.fynova.domain.model.BillingPeriod
import com.trama.fynova.domain.model.PricePoint
import com.trama.fynova.domain.model.StatusChange
import com.trama.fynova.domain.model.Subscription
import com.trama.fynova.domain.model.SubscriptionStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth

class PrepaymentPlannerTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day)
    private val today = d(2026, 11, 20)

    private fun sub(period: BillingPeriod = BillingPeriod.MONTHLY, start: LocalDate = d(2026, 1, 25), price: Long = 1000) =
        Subscription(1, "Netflix", null, start, period, listOf(PricePoint(start, price)))

    @Test fun threeMonthsOfAMonthlySubscriptionMarkThreeCharges() {
        val plan = PrepaymentPlanner.plan(sub(), today, 3)!!
        assertEquals(listOf(d(2026, 11, 25), d(2026, 12, 25), d(2027, 1, 25)), plan.charges.map { it.date })
        assertEquals(d(2027, 1, 25), plan.paidThrough)
        assertEquals(3000L, plan.totalMinor)
    }

    @Test fun aYearlySubscriptionAlwaysMarksAtLeastTheNextCharge() {
        val yearly = sub(BillingPeriod.YEARLY, start = d(2026, 3, 10), price = 5000)
        val plan = PrepaymentPlanner.plan(yearly, today, 1)!!
        assertEquals(listOf(d(2027, 3, 10)), plan.charges.map { it.date })
        assertEquals(2, PrepaymentPlanner.plan(yearly, today, 24)!!.charges.size)
    }

    @Test fun quarterlyWithSixMonthsMarksTwoCharges() {
        val quarterly = sub(BillingPeriod.QUARTERLY, start = d(2026, 2, 5)) // 5 feb, 5 may, 5 ago, 5 nov, 5 feb…
        val plan = PrepaymentPlanner.plan(quarterly, today, 6)!!
        assertEquals(listOf(d(2027, 2, 5), d(2027, 5, 5)), plan.charges.map { it.date })
    }

    @Test fun planContinuesAfterWhatIsAlreadyPaid() {
        val paid = sub().copy(paidThrough = d(2026, 12, 25))
        val plan = PrepaymentPlanner.plan(paid, today, 1)!!
        assertEquals(d(2027, 1, 25), plan.first)
    }

    @Test fun anOldPaidMarkInThePastDoesNotBlockNewPlans() {
        val stale = sub().copy(paidThrough = d(2026, 3, 25))
        assertEquals(d(2026, 11, 25), PrepaymentPlanner.plan(stale, today, 1)!!.first)
    }

    @Test fun pausedOrEndedSubscriptionsHaveNothingToMark() {
        val paused = sub().copy(statusHistory = listOf(StatusChange(d(2026, 11, 1), SubscriptionStatus.PAUSED)))
        assertNull(PrepaymentPlanner.plan(paused, today, 3))
        val ended = sub().copy(endDate = d(2026, 11, 1))
        assertNull(PrepaymentPlanner.plan(ended, today, 3))
    }

    @Test fun anEndDateLimitsTheMarkedCharges() {
        val limited = sub().copy(endDate = d(2026, 12, 31))
        assertEquals(listOf(d(2026, 11, 25), d(2026, 12, 25)), PrepaymentPlanner.plan(limited, today, 6)!!.charges.map { it.date })
    }

    @Test fun monthsAreClampedToTheAllowedRange() {
        assertEquals(1, PrepaymentPlanner.plan(sub(), today, 0)!!.charges.size)
        assertTrue(PrepaymentPlanner.plan(sub(), today, 999)!!.charges.size <= PrepaymentPlanner.MAX_MONTHS)
    }

    @Test fun prepaidChargesCountAsPaidInTheMonthAndStopReminders() {
        val s = sub().copy(paidThrough = d(2026, 12, 25))
        // Noviembre: el cobro del 25 aún no ha llegado, pero está marcado como pagado
        val (paid, pending) = SpendingCalculator.paidAndPending(listOf(s), YearMonth.of(2026, 11), today)
        assertEquals(1000L, paid)
        assertEquals(0L, pending)
        assertEquals(0L, SpendingCalculator.paidAndPending(listOf(s), YearMonth.of(2026, 12), today).second)
        assertEquals(1000L, SpendingCalculator.paidAndPending(listOf(s), YearMonth.of(2027, 1), today).second) // enero sin marcar
        // Sin marca, noviembre tiene el cobro pendiente
        assertEquals(1000L, SpendingCalculator.paidAndPending(listOf(sub()), YearMonth.of(2026, 11), today).second)

        val now = LocalDateTime.of(2026, 11, 24, 10, 0)
        assertFalse(ReminderPlanner.pending(listOf(sub()), now, 9 * 60, 1, emptySet()).isEmpty())
        assertTrue(ReminderPlanner.pending(listOf(s), now, 9 * 60, 1, emptySet()).isEmpty())
    }
}
