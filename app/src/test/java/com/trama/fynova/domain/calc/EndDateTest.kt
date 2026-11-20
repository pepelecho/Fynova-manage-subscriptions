package com.trama.fynova.domain.calc

import com.trama.fynova.domain.model.BillingPeriod
import com.trama.fynova.domain.model.PricePoint
import com.trama.fynova.domain.model.Subscription
import com.trama.fynova.domain.model.SubscriptionStatus
import com.trama.fynova.domain.usecase.SubscriptionBuilder
import com.trama.fynova.domain.usecase.SubscriptionDraft
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Fecha de fin opcional: sin ella la suscripción no termina; con ella no hay cobros después de ese día. */
class EndDateTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day)

    private fun sub(end: LocalDate? = null) = Subscription(
        1, "Gimnasio", null, d(2026, 1, 10), BillingPeriod.MONTHLY, listOf(PricePoint(d(2026, 1, 10), 3000)), endDate = end,
    )

    @Test fun withoutEndDateItNeverEnds() {
        val s = sub()
        assertNull(s.endDate)
        assertFalse(s.hasEndedOn(d(2040, 1, 1)))
        assertEquals(SubscriptionStatus.ACTIVE, s.statusOn(d(2040, 1, 1)))
        assertEquals(12, ChargeScheduler.chargesBetween(s, d(2027, 1, 1), d(2027, 12, 31)).size)
    }

    @Test fun lastChargeIsTheOneOnOrBeforeTheEndDate() {
        val s = sub(end = d(2026, 6, 10)) // el cobro del 10/06 aún cuenta
        assertEquals(listOf(d(2026, 5, 10), d(2026, 6, 10)), ChargeScheduler.chargesBetween(s, d(2026, 5, 1), d(2026, 12, 31)).map { it.date })
        assertEquals(d(2026, 6, 10), ChargeScheduler.nextCharge(s, d(2026, 6, 1))?.date)
        assertNull(ChargeScheduler.nextCharge(s, d(2026, 6, 11)))
    }

    @Test fun afterTheEndDateItCountsAsCanceledAndStopsSpending() {
        val s = sub(end = d(2026, 6, 10))
        assertEquals(SubscriptionStatus.ACTIVE, s.statusOn(d(2026, 6, 10)))
        assertEquals(SubscriptionStatus.CANCELED, s.statusOn(d(2026, 6, 11)))
        assertTrue(s.isActiveOn(d(2026, 6, 10)))
        assertFalse(s.isActiveOn(d(2026, 6, 11)))
    }

    @Test fun builderCarriesTheEndDateOnCreateAndUpdate() {
        val draft = SubscriptionDraft("Gimnasio", null, null, 3000, BillingPeriod.MONTHLY, d(2026, 1, 10), null, null, "", true, 1, d(2026, 6, 10))
        val created = SubscriptionBuilder.create(draft)
        assertEquals(d(2026, 6, 10), created.endDate)
        // Editar y quitar la fecha de fin la vuelve a dejar sin límite
        val cleared = SubscriptionBuilder.update(created, draft.copy(endDate = null), d(2026, 2, 1))
        assertNull(cleared.endDate)
    }
}
