package com.trama.fynova.domain.usecase

import com.trama.fynova.domain.model.BillingPeriod
import com.trama.fynova.domain.model.PricePoint
import com.trama.fynova.domain.model.StatusChange
import com.trama.fynova.domain.model.Subscription
import com.trama.fynova.domain.model.SubscriptionStatus
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime

class ReminderPlannerTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day)

    private fun sub(
        name: String = "Netflix",
        period: BillingPeriod = BillingPeriod.MONTHLY,
        daysBefore: Int = 1,
        enabled: Boolean = true,
        statuses: List<StatusChange> = emptyList(),
        start: LocalDate = d(2026, 1, 10),
    ) = Subscription(1, name, null, start, period, listOf(PricePoint(start, 1399)), statuses, reminderEnabled = enabled, reminderDaysBefore = daysBefore)

    @Test fun remindsTheDayBeforeTheCharge() {
        val reminders = ReminderPlanner.dueOn(listOf(sub()), today = d(2026, 11, 9))
        assertEquals(1, reminders.size)
        assertEquals(d(2026, 11, 10), reminders.single().chargeDate)
        assertEquals(1399L, reminders.single().amountMinor)
        assertEquals(emptyList<Reminder>(), ReminderPlanner.dueOn(listOf(sub()), today = d(2026, 11, 8)))
        assertEquals(emptyList<Reminder>(), ReminderPlanner.dueOn(listOf(sub()), today = d(2026, 11, 10)))
    }

    @Test fun zeroDaysMeansTheSameDay() {
        assertEquals(1, ReminderPlanner.dueOn(listOf(sub(daysBefore = 0)), today = d(2026, 11, 10)).size)
    }

    @Test fun weeklyWithAWeekOfNoticeStillGetsEveryReminder() {
        val weekly = sub(period = BillingPeriod.WEEKLY, daysBefore = 7, start = d(2026, 11, 2))
        // Cobra cada lunes (2, 9, 16...): el 9 de noviembre toca avisar del cobro del 16.
        val reminders = ReminderPlanner.dueOn(listOf(weekly), today = d(2026, 11, 9))
        assertEquals(listOf(d(2026, 11, 16)), reminders.map { it.chargeDate })
    }

    @Test fun disabledPausedAndCanceledProduceNothing() {
        val today = d(2026, 11, 9)
        assertEquals(0, ReminderPlanner.dueOn(listOf(sub(enabled = false)), today).size)
        val paused = sub(statuses = listOf(StatusChange(d(2026, 11, 1), SubscriptionStatus.PAUSED)))
        assertEquals(0, ReminderPlanner.dueOn(listOf(paused), today).size)
        val canceled = sub(statuses = listOf(StatusChange(d(2026, 10, 1), SubscriptionStatus.CANCELED)))
        assertEquals(0, ReminderPlanner.dueOn(listOf(canceled), today).size)
    }

    @Test fun resultsAreSortedByDateThenName() {
        val a = sub("Zeta").copy(id = 1)
        val b = sub("Alfa").copy(id = 2)
        assertEquals(listOf("Alfa", "Zeta"), ReminderPlanner.dueOn(listOf(a, b), d(2026, 11, 9)).map { it.name })
    }

    @Test fun nextCheckIsAlwaysAfterNowAtNineLocal() {
        assertEquals(Duration.ofHours(1), ReminderTiming.delayUntilNext(LocalDateTime.of(2026, 11, 18, 8, 0)))
        assertEquals(Duration.ofHours(24), ReminderTiming.delayUntilNext(LocalDateTime.of(2026, 11, 18, 9, 0)))
        assertEquals(Duration.ofHours(18), ReminderTiming.delayUntilNext(LocalDateTime.of(2026, 11, 18, 15, 0)))
        assertEquals(Duration.ofMinutes(9 * 60 + 30), ReminderTiming.delayUntilNext(LocalDateTime.of(2026, 11, 18, 23, 30)))
        // Hora elegida por el usuario: 21:30 (1290 min)
        assertEquals(Duration.ofMinutes(90), ReminderTiming.delayUntilNext(LocalDateTime.of(2026, 11, 18, 20, 0), 21 * 60 + 30))
        assertEquals(Duration.ofHours(24), ReminderTiming.delayUntilNext(LocalDateTime.of(2026, 11, 18, 21, 30), 21 * 60 + 30))
        assertEquals(Duration.ofMinutes(23 * 60 + 59), ReminderTiming.delayUntilNext(LocalDateTime.of(2026, 11, 18, 0, 1), 0))
    }
}
