package com.trama.fynova.domain.usecase

import com.trama.fynova.domain.model.BillingPeriod
import com.trama.fynova.domain.model.PricePoint
import com.trama.fynova.domain.model.SubscriptionStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class SubscriptionBuilderTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day)

    private fun draft(price: Long = 1000, start: LocalDate = d(2026, 1, 10), name: String = "  Netflix ") = SubscriptionDraft(
        name = name, provider = "  ", logoUri = null, priceMinor = price, period = BillingPeriod.MONTHLY,
        startDate = start, paymentMethodId = null, categoryId = null, notes = " nota ", reminderEnabled = true, reminderDaysBefore = 1,
    )

    @Test fun createTrimsAndStartsPriceHistoryAtStartDate() {
        val s = SubscriptionBuilder.create(draft())
        assertEquals("Netflix", s.name)
        assertNull(s.provider)
        assertEquals("nota", s.notes)
        assertEquals(listOf(PricePoint(d(2026, 1, 10), 1000)), s.priceHistory)
        assertEquals(0L, s.id)
    }

    @Test fun editWithSamePriceKeepsHistory() {
        val original = SubscriptionBuilder.create(draft()).copy(id = 5)
        val edited = SubscriptionBuilder.update(original, draft(name = "Otro"), today = d(2026, 11, 18))
        assertEquals(original.priceHistory, edited.priceHistory)
        assertEquals("Otro", edited.name)
        assertEquals(5L, edited.id)
    }

    @Test fun editWithNewPriceAppliesFromToday() {
        val original = SubscriptionBuilder.create(draft()).copy(id = 5)
        val edited = SubscriptionBuilder.update(original, draft(price = 1200), today = d(2026, 11, 18))
        assertEquals(listOf(PricePoint(d(2026, 1, 10), 1000), PricePoint(d(2026, 11, 18), 1200)), edited.priceHistory)
        assertEquals(1000L, edited.priceOn(d(2026, 11, 17)))
        assertEquals(1200L, edited.priceOn(d(2026, 11, 18)))
    }

    @Test fun twoPriceEditsOnSameDayDoNotStackPoints() {
        val original = SubscriptionBuilder.create(draft()).copy(id = 5)
        val first = SubscriptionBuilder.update(original, draft(price = 1200), today = d(2026, 11, 18))
        val second = SubscriptionBuilder.update(first, draft(price = 1300), today = d(2026, 11, 18))
        assertEquals(2, second.priceHistory.size)
        assertEquals(1300L, second.priceOn(d(2026, 11, 18)))
    }

    @Test fun movingStartDateMovesFirstPrice() {
        val original = SubscriptionBuilder.create(draft()).copy(id = 5)
        val edited = SubscriptionBuilder.update(original, draft(start = d(2026, 3, 1)), today = d(2026, 11, 18))
        assertEquals(listOf(PricePoint(d(2026, 3, 1), 1000)), edited.priceHistory)
        assertEquals(d(2026, 3, 1), edited.startDate)
    }

    @Test fun pauseThenResumeBuildsStatusHistory() {
        val s = SubscriptionBuilder.create(draft()).copy(id = 5)
        val paused = SubscriptionBuilder.withStatus(s, SubscriptionStatus.PAUSED, d(2026, 3, 1))
        val resumed = SubscriptionBuilder.withStatus(paused, SubscriptionStatus.ACTIVE, d(2026, 5, 1))
        assertEquals(SubscriptionStatus.PAUSED, resumed.statusOn(d(2026, 4, 1)))
        assertEquals(SubscriptionStatus.ACTIVE, resumed.statusOn(d(2026, 5, 1)))
        assertEquals(SubscriptionStatus.ACTIVE, resumed.statusOn(d(2026, 2, 1)))
    }

    @Test fun sameStatusIsNoOpAndSameDayChangeReplaces() {
        val s = SubscriptionBuilder.create(draft()).copy(id = 5)
        assertEquals(s, SubscriptionBuilder.withStatus(s, SubscriptionStatus.ACTIVE, d(2026, 3, 1)))
        val paused = SubscriptionBuilder.withStatus(s, SubscriptionStatus.PAUSED, d(2026, 3, 1))
        val canceled = SubscriptionBuilder.withStatus(paused, SubscriptionStatus.CANCELED, d(2026, 3, 1))
        assertEquals(1, canceled.statusHistory.size)
        assertEquals(SubscriptionStatus.CANCELED, canceled.statusOn(d(2026, 3, 1)))
    }

    @Test fun priceChangeOnFutureSubscriptionReplacesInitialPrice() {
        val future = d(2027, 2, 1)
        val original = SubscriptionBuilder.create(draft(start = future)).copy(id = 5)
        val edited = SubscriptionBuilder.update(original, draft(price = 1500, start = future), today = d(2026, 11, 18))
        assertEquals(listOf(PricePoint(future, 1500)), edited.priceHistory)
        assertEquals(1500L, edited.priceOn(future))
    }

    @Test fun priceScopePastOnlyChangesPastChargesAndKeepsTheOldPriceAhead() {
        val original = SubscriptionBuilder.create(draft()).copy(id = 5)
        val edited = SubscriptionBuilder.update(original, draft(price = 1200), today = d(2026, 11, 18), scope = PriceScope.PAST)
        assertEquals(1200L, edited.priceOn(d(2026, 11, 10)))
        assertEquals(1000L, edited.priceOn(d(2026, 11, 18)))
        assertEquals(1000L, edited.priceOn(d(2026, 12, 10)))
    }

    @Test fun priceScopeAllReplacesThePriceEverywhere() {
        val original = SubscriptionBuilder.create(draft()).copy(id = 5)
        val raised = SubscriptionBuilder.update(original, draft(price = 1200), today = d(2026, 6, 1)) // ya tiene una subida registrada
        val edited = SubscriptionBuilder.update(raised, draft(price = 1500), today = d(2026, 11, 18), scope = PriceScope.ALL)
        assertEquals(listOf(PricePoint(d(2026, 1, 10), 1500)), edited.priceHistory)
        assertEquals(1500L, edited.priceOn(d(2026, 2, 10)))
        assertEquals(1500L, edited.priceOn(d(2027, 2, 10)))
    }

    @Test fun priceScopeUpcomingIsTheDefaultAndMatchesAPriceRise() {
        val original = SubscriptionBuilder.create(draft()).copy(id = 5)
        val a = SubscriptionBuilder.update(original, draft(price = 1200), today = d(2026, 11, 18))
        val b = SubscriptionBuilder.update(original, draft(price = 1200), today = d(2026, 11, 18), scope = PriceScope.UPCOMING)
        assertEquals(a, b)
    }
}
