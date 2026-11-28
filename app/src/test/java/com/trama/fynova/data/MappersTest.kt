package com.trama.fynova.data

import com.trama.fynova.data.local.SubscriptionWithHistory
import com.trama.fynova.data.local.toDomain
import com.trama.fynova.data.local.toEntity
import com.trama.fynova.data.local.toPrepaymentEntities
import com.trama.fynova.data.local.toPriceEntities
import com.trama.fynova.data.local.toStatusEntities
import com.trama.fynova.domain.model.BillingPeriod
import com.trama.fynova.domain.model.PricePoint
import com.trama.fynova.domain.model.StatusChange
import com.trama.fynova.domain.model.Subscription
import com.trama.fynova.domain.model.SubscriptionStatus
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class MappersTest {
    @Test fun subscriptionSurvivesRoundTripThroughEntities() {
        val original = Subscription(
            id = 7,
            name = "Netflix",
            categoryId = 2,
            startDate = LocalDate.of(2026, 1, 12),
            period = BillingPeriod.QUARTERLY,
            priceHistory = listOf(PricePoint(LocalDate.of(2026, 1, 12), 1399), PricePoint(LocalDate.of(2026, 6, 1), 1599)),
            statusHistory = listOf(StatusChange(LocalDate.of(2026, 9, 1), SubscriptionStatus.PAUSED)),
            provider = "Netflix Inc.",
            logoUri = "content://logo/1",
            paymentMethodId = 3,
            notes = "Plan familiar",
            reminderEnabled = false,
        )
        val restored = SubscriptionWithHistory(
            original.toEntity(),
            original.toPriceEntities(),
            original.toStatusEntities(),
            original.toPrepaymentEntities(),
        ).toDomain()
        assertEquals(original, restored)
    }
}
