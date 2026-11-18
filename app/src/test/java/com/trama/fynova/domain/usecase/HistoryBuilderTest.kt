package com.trama.fynova.domain.usecase

import com.trama.fynova.domain.model.BillingPeriod
import com.trama.fynova.domain.model.PricePoint
import com.trama.fynova.domain.model.StatusChange
import com.trama.fynova.domain.model.Subscription
import com.trama.fynova.domain.model.SubscriptionStatus
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class HistoryBuilderTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day)

    @Test fun listsChargesChangesAndStatusInReverseOrder() {
        val sub = Subscription(
            id = 1, name = "Netflix", categoryId = null, startDate = d(2026, 1, 10), period = BillingPeriod.MONTHLY,
            priceHistory = listOf(PricePoint(d(2026, 1, 10), 1000), PricePoint(d(2026, 3, 1), 1200)),
            statusHistory = listOf(StatusChange(d(2026, 4, 20), SubscriptionStatus.PAUSED), StatusChange(d(2026, 6, 1), SubscriptionStatus.ACTIVE)),
        )
        val events = HistoryBuilder.build(listOf(sub), today = d(2026, 6, 15))

        // Cobros: ene, feb, mar, abr (10) y jun (10); mayo no cobra por estar pausada.
        val charges = events.filter { it.kind == HistoryKind.CHARGE }
        assertEquals(listOf(d(2026, 6, 10), d(2026, 4, 10), d(2026, 3, 10), d(2026, 2, 10), d(2026, 1, 10)), charges.map { it.date })
        assertEquals(listOf(1200L, 1200L, 1200L, 1000L, 1000L), charges.map { it.amountMinor })
        assertEquals(HistoryKind.PRICE_CHANGE, events.single { it.kind == HistoryKind.PRICE_CHANGE }.kind)
        assertEquals(1200L, events.single { it.kind == HistoryKind.PRICE_CHANGE }.amountMinor)
        assertEquals(d(2026, 4, 20), events.single { it.kind == HistoryKind.PAUSED }.date)
        assertEquals(d(2026, 6, 1), events.single { it.kind == HistoryKind.RESUMED }.date)
        assertEquals(events.sortedByDescending { it.date }.map { it.date }, events.map { it.date })
    }

    @Test fun ignoresFutureEvents() {
        val sub = Subscription(1, "X", null, d(2026, 8, 1), BillingPeriod.MONTHLY, listOf(PricePoint(d(2026, 8, 1), 500)))
        assertEquals(emptyList<HistoryEvent>(), HistoryBuilder.build(listOf(sub), today = d(2026, 6, 1)))
    }
}
