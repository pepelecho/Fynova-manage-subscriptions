package com.trama.fynova.domain.calc

import com.trama.fynova.domain.model.BillingPeriod
import com.trama.fynova.domain.model.PeriodUnit
import com.trama.fynova.domain.model.PricePoint
import com.trama.fynova.domain.model.StatusChange
import com.trama.fynova.domain.model.Subscription
import com.trama.fynova.domain.model.SubscriptionStatus
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class SpendingCalculatorTest {
    private val today = LocalDate.of(2026, 11, 18)

    private fun sub(
        id: Long,
        price: Long,
        period: BillingPeriod,
        cat: Long? = null,
        start: LocalDate = LocalDate.of(2026, 1, 12),
        statuses: List<StatusChange> = emptyList(),
    ) = Subscription(id, "S$id", cat, start, period, listOf(PricePoint(start, price)), statuses)

    @Test fun monthlyTenEuros() {
        val s = listOf(sub(1, 1000, BillingPeriod.MONTHLY))
        assertEquals(1000L, SpendingCalculator.monthlyNormalized(s, today))
        assertEquals(12000L, SpendingCalculator.annualNormalized(s, today))
    }

    @Test fun yearlySixtyEuros() {
        val s = listOf(sub(1, 6000, BillingPeriod.YEARLY))
        assertEquals(500L, SpendingCalculator.monthlyNormalized(s, today))
        assertEquals(6000L, SpendingCalculator.annualNormalized(s, today))
    }

    @Test fun quarterlyAndWeekly() {
        assertEquals(1000L, SpendingCalculator.monthlyNormalized(listOf(sub(1, 3000, BillingPeriod.QUARTERLY)), today))
        assertEquals(10400L, SpendingCalculator.annualNormalized(listOf(sub(1, 200, BillingPeriod.WEEKLY)), today))
    }

    @Test fun customPeriodsNormalizeToMonthAndYear() {
        // 1 EUR al dia = 365 EUR al ano; cada 10 dias a 5 EUR = 182,50 EUR al ano; cada 2 anos a 100 EUR = 50 EUR al ano
        assertEquals(36500L, SpendingCalculator.annualNormalized(listOf(sub(1, 100, BillingPeriod(PeriodUnit.DAY))), today))
        assertEquals(18250L, SpendingCalculator.annualNormalized(listOf(sub(1, 500, BillingPeriod(PeriodUnit.DAY, 10))), today))
        assertEquals(5000L, SpendingCalculator.annualNormalized(listOf(sub(1, 10000, BillingPeriod(PeriodUnit.YEAR, 2))), today))
        assertEquals(1500L, SpendingCalculator.monthlyNormalized(listOf(sub(1, 3000, BillingPeriod(PeriodUnit.MONTH, 2))), today))
    }

    @Test fun sumRoundsOnlyOnce() {
        // 2 anuales de 10,01 EUR: 2 x 83,4166 = 166,83 -> 167 (redondear cada una daria 83 + 83 = 166)
        val s = listOf(sub(1, 1001, BillingPeriod.YEARLY), sub(2, 1001, BillingPeriod.YEARLY))
        assertEquals(167L, SpendingCalculator.monthlyNormalized(s, today))
    }

    @Test fun inactiveSubscriptionsDoNotCount() {
        val canceled = sub(1, 1000, BillingPeriod.MONTHLY, statuses = listOf(StatusChange(LocalDate.of(2026, 10, 1), SubscriptionStatus.CANCELED)))
        val active = sub(2, 500, BillingPeriod.MONTHLY)
        assertEquals(500L, SpendingCalculator.monthlyNormalized(listOf(canceled, active), today))
    }

    @Test fun cashInMonthCountsRealCharges() {
        val s = listOf(sub(1, 1000, BillingPeriod.MONTHLY), sub(2, 6000, BillingPeriod.YEARLY, start = LocalDate.of(2026, 3, 9)))
        assertEquals(1000L, SpendingCalculator.cashInMonth(s, YearMonth.of(2026, 2)))
        assertEquals(7000L, SpendingCalculator.cashInMonth(s, YearMonth.of(2026, 3)))
        val byMonth = SpendingCalculator.cashByMonth(s, listOf(YearMonth.of(2026, 2), YearMonth.of(2026, 3)))
        assertEquals(listOf(1000L, 7000L), byMonth.map { it.amountMinor })
    }

    @Test fun categoryBreakdownSortedDescending() {
        val s = listOf(
            sub(1, 1000, BillingPeriod.MONTHLY, cat = 1),
            sub(2, 2500, BillingPeriod.MONTHLY, cat = 2),
            sub(3, 500, BillingPeriod.MONTHLY, cat = 1),
        )
        assertEquals(
            listOf(CategoryAmount(2, 2500), CategoryAmount(1, 1500)),
            SpendingCalculator.categoryBreakdown(s, today),
        )
    }
}
