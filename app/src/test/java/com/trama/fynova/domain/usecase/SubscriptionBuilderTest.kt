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
        startDate = start, paymentMethodId = null, categoryId = null, notes = " nota ", reminderEnabled = true,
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

    // --- Cambio de precio con cobros ya pagados por adelantado (Netflix 10 € el día 10; pagado 3 meses el 5/11: 10/11, 10/12, 10/01) ---

    private val nov5 = d(2026, 11, 5)
    private fun withThreeMonthsPaid() = CoverageEditor.setCoverage(SubscriptionBuilder.create(draft()).copy(id = 5), nov5, 3)

    @Test fun upcomingKeepsPaidMonthsAtTheOldPriceAndTheNewPriceStartsAfterThem() {
        val paid = withThreeMonthsPaid()
        assertEquals(3000L, paid.prepayments.single().amountMinor)
        val edited = SubscriptionBuilder.update(paid, draft(price = 1200), today = nov5, scope = PriceScope.UPCOMING)
        assertEquals(3000L, edited.prepayments.single().amountMinor)
        assertEquals(1000L, edited.priceOn(d(2027, 1, 10))) // último cobro pagado: sigue a 10 €
        assertEquals(1200L, edited.priceOn(d(2027, 2, 10))) // el primero sin pagar ya es a 12 €
        // El precio de referencia (el que ve el formulario) es el del primer cobro sin pagar
        assertEquals(1200L, SubscriptionBuilder.referencePrice(edited, nov5))
        // Y guardar de nuevo sin tocar el precio no pregunta ni cambia nada
        assertEquals(edited.priceHistory, SubscriptionBuilder.update(edited, draft(price = 1200), today = nov5).priceHistory)
    }

    @Test fun withPrepaidRepricesThePaidMonthsAndLeavesTheHistoryAlone() {
        val paid = withThreeMonthsPaid()
        val edited = SubscriptionBuilder.update(paid, draft(price = 1200), today = nov5, scope = PriceScope.WITH_PREPAID)
        assertEquals(3600L, edited.prepayments.single().amountMinor)
        assertEquals(1000L, edited.priceOn(d(2026, 10, 10))) // el historial anterior no cambia
        assertEquals(1200L, edited.priceOn(d(2026, 11, 10)))
        assertEquals(paid.prepayments.single().paidOn, edited.prepayments.single().paidOn)
    }

    @Test fun withPrepaidOnlyRepricesTheMonthsStillToCome() {
        // El 12/12 ya pasaron los cobros del 10/11 y del 10/12: se quedan a 10 € y solo el del 10/01 pasa a 12 €
        val dec12 = d(2026, 12, 12)
        val edited = SubscriptionBuilder.update(withThreeMonthsPaid(), draft(price = 1200), today = dec12, scope = PriceScope.WITH_PREPAID)
        assertEquals(1000L + 1000L + 1200L, edited.prepayments.single().amountMinor)
    }

    @Test fun allChargesRepricesEverythingIncludingPastPayments() {
        val edited = SubscriptionBuilder.update(withThreeMonthsPaid(), draft(price = 1200), today = nov5, scope = PriceScope.ALL)
        assertEquals(listOf(PricePoint(d(2026, 1, 10), 1200)), edited.priceHistory)
        assertEquals(3600L, edited.prepayments.single().amountMinor)
    }

    @Test fun theDialogShowsWhatWouldHappenToThePaidMonths() {
        val impact = SubscriptionBuilder.prepaidImpact(withThreeMonthsPaid(), draft(price = 1200), nov5)!!
        assertEquals(SubscriptionBuilder.PrepaidImpact(3, 3000, 3600), impact)
        // Sin nada pagado por adelantado no hay tercera opción
        assertEquals(null, SubscriptionBuilder.prepaidImpact(SubscriptionBuilder.create(draft()).copy(id = 5), draft(price = 1200), nov5))
    }

    @Test fun priceStatsAddUpAfterRepricing() {
        val edited = SubscriptionBuilder.update(withThreeMonthsPaid(), draft(price = 1200), today = nov5, scope = PriceScope.WITH_PREPAID)
        // Todo el dinero de los tres meses cuenta en noviembre (el mes del pago) y suma lo mismo que el pago
        assertEquals(3600L, com.trama.fynova.domain.calc.SpendingCalculator.monthFlow(listOf(edited), java.time.YearMonth.of(2026, 11), nov5).totalMinor)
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

    @Test fun changingStartDateOrPeriodDropsThePrepaymentsSoTheMoneyStillAddsUp() {
        val paid = withThreeMonthsPaid()
        val moved = draft(start = d(2026, 1, 15))
        assertEquals(true, SubscriptionBuilder.dropsPrepayments(paid, moved, nov5))
        assertEquals(false, SubscriptionBuilder.dropsPrepayments(paid, draft(price = 1200), nov5)) // el precio solo no quita nada
        val edited = SubscriptionBuilder.update(paid, moved, nov5)
        assertEquals(emptyList<com.trama.fynova.domain.model.Prepayment>(), edited.prepayments)
        assertEquals(null, edited.paidThrough)
        val months = (0L..14L).map { java.time.YearMonth.of(2026, 1).plusMonths(it) }
        val total = months.sumOf { com.trama.fynova.domain.calc.SpendingCalculator.monthFlow(listOf(edited), it, nov5).totalMinor }
        val real = com.trama.fynova.domain.calc.ChargeScheduler.chargesBetween(edited, d(2026, 1, 1), d(2027, 3, 31)).sumOf { it.amountMinor }
        assertEquals(real, total)
    }

    @Test fun thePriceQuestionAppearsWheneverThereIsAChargeOrPaidMonths() {
        // Empieza hoy: ya hay un cobro (el de hoy), se pregunta
        val startsToday = SubscriptionBuilder.create(draft(start = nov5)).copy(id = 5)
        assertEquals(true, SubscriptionBuilder.asksPriceScope(startsToday, draft(price = 1200, start = nov5), nov5))
        // Empezó antes: se pregunta
        assertEquals(true, SubscriptionBuilder.asksPriceScope(withThreeMonthsPaid(), draft(price = 1200), nov5))
        // Mismo precio: no se pregunta
        assertEquals(false, SubscriptionBuilder.asksPriceScope(withThreeMonthsPaid(), draft(price = 1000), nov5))
        // Empieza en el futuro y sin nada pagado: no hay nada que distinguir
        val future = d(2027, 3, 1)
        val notStarted = SubscriptionBuilder.create(draft(start = future)).copy(id = 5)
        assertEquals(false, SubscriptionBuilder.asksPriceScope(notStarted, draft(price = 1200, start = future), nov5))
        // Empieza en el futuro pero ya se pagó por adelantado: se pregunta
        val prepaidFuture = CoverageEditor.setCoverage(notStarted, nov5, 2)
        assertEquals(true, SubscriptionBuilder.asksPriceScope(prepaidFuture, draft(price = 1200, start = future), nov5))
    }
}
