package com.trama.fynova.domain.calc

import com.trama.fynova.domain.model.BillingPeriod
import com.trama.fynova.domain.model.Charge
import com.trama.fynova.domain.model.PricePoint
import com.trama.fynova.domain.model.StatusChange
import com.trama.fynova.domain.model.Subscription
import com.trama.fynova.domain.model.SubscriptionStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class ChargeSchedulerTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day)

    private fun sub(
        prices: List<PricePoint> = listOf(PricePoint(d(2026, 1, 5), 1000)),
        statuses: List<StatusChange> = emptyList(),
        period: BillingPeriod = BillingPeriod.MONTHLY,
    ) = Subscription(1, "Test", null, d(2026, 1, 5), period, prices, statuses)

    private fun dates(s: Subscription, from: LocalDate, to: LocalDate) =
        ChargeScheduler.chargesBetween(s, from, to).map { it.date }

    @Test fun cancelStopsFutureChargesButKeepsPast() {
        val s = sub(statuses = listOf(StatusChange(d(2026, 3, 20), SubscriptionStatus.CANCELED)))
        assertEquals(listOf(d(2026, 1, 5), d(2026, 2, 5), d(2026, 3, 5)), dates(s, d(2026, 1, 1), d(2026, 8, 1)))
        assertNull(ChargeScheduler.nextCharge(s, d(2026, 4, 1)))
    }

    @Test fun pauseSkipsChargesAndResumeKeepsOriginalAnchor() {
        val s = sub(
            statuses = listOf(
                StatusChange(d(2026, 2, 10), SubscriptionStatus.PAUSED),
                StatusChange(d(2026, 5, 1), SubscriptionStatus.ACTIVE),
            )
        )
        assertEquals(
            listOf(d(2026, 1, 5), d(2026, 2, 5), d(2026, 5, 5), d(2026, 6, 5)),
            dates(s, d(2026, 1, 1), d(2026, 6, 30)),
        )
    }

    @Test fun pausedHasNoNextCharge() {
        val s = sub(statuses = listOf(StatusChange(d(2026, 2, 10), SubscriptionStatus.PAUSED)))
        assertNull(ChargeScheduler.nextCharge(s, d(2026, 3, 1)))
    }

    @Test fun priceChangeAppliesOnlyFromItsDate() {
        val s = sub(prices = listOf(PricePoint(d(2026, 1, 5), 1000), PricePoint(d(2026, 3, 1), 1200)))
        assertEquals(
            listOf(1000L, 1000L, 1200L),
            ChargeScheduler.chargesBetween(s, d(2026, 1, 1), d(2026, 3, 31)).map { it.amountMinor },
        )
    }

    @Test fun upcomingIsSortedAndLimited() {
        val a = sub().copy(id = 1, startDate = d(2026, 1, 20))
        val b = sub().copy(id = 2, startDate = d(2026, 1, 12))
        val result = ChargeScheduler.upcoming(listOf(a, b), d(2026, 11, 18), limit = 1)
        assertEquals(listOf(Charge(1, d(2026, 11, 20), 1000)), result)
    }

    @Test fun nextChargeIncludesToday() {
        assertEquals(d(2026, 11, 5), ChargeScheduler.nextCharge(sub(), d(2026, 11, 5))?.date)
    }
}
