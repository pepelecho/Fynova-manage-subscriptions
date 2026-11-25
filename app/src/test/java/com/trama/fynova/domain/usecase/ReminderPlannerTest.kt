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
        enabled: Boolean = true,
        statuses: List<StatusChange> = emptyList(),
        start: LocalDate = d(2026, 1, 10),
    ) = Subscription(1, name, null, start, period, listOf(PricePoint(start, 1399)), statuses, reminderEnabled = enabled)

    private val nineAm = 9 * 60

    /** Revisión en el día [day] a las [hour]:[minute] con los avisos ya entregados [delivered]. */
    private fun pending(
        subs: List<Subscription>,
        day: LocalDate,
        hour: Int = 10,
        minute: Int = 0,
        delivered: Set<String> = emptySet(),
        reminderMinutes: Int = nineAm,
        leadDays: Int = 1,
    ) = ReminderPlanner.pending(subs, day.atTime(hour, minute), reminderMinutes, leadDays, delivered)

    @Test fun remindsTheDayBeforeTheChargeOnceTheTimeIsReached() {
        // El cobro es el 10/11 y avisa 1 día antes: el aviso toca el 9/11 a las 9:00
        assertEquals(emptyList<Reminder>(), pending(listOf(sub()), d(2026, 11, 9), hour = 8, minute = 59))
        val reminders = pending(listOf(sub()), d(2026, 11, 9), hour = 9)
        assertEquals(1, reminders.size)
        assertEquals(d(2026, 11, 10), reminders.single().chargeDate)
        assertEquals(1399L, reminders.single().amountMinor)
        // Antes de tiempo: ni el día 8 ni... el 10 el cobro es hoy: sigue pendiente si aún no se avisó
        assertEquals(emptyList<Reminder>(), pending(listOf(sub()), d(2026, 11, 8)))
    }

    @Test fun anOverdueReminderStillFiresWhileTheChargeIsAhead() {
        // El móvil estuvo apagado el día 9: el 10 (día del cobro) el aviso atrasado sale igualmente
        assertEquals(1, pending(listOf(sub()), d(2026, 11, 10), hour = 7).size)
        // Pasado el cobro (el 11) ya no tiene sentido avisar
        assertEquals(emptyList<Reminder>(), pending(listOf(sub()), d(2026, 11, 11)))
    }

    @Test fun aReminderAlreadyDeliveredNeverFiresAgain() {
        val first = pending(listOf(sub()), d(2026, 11, 9)).single()
        assertEquals(emptyList<Reminder>(), pending(listOf(sub()), d(2026, 11, 9), delivered = setOf(first.key)))
        assertEquals(emptyList<Reminder>(), pending(listOf(sub()), d(2026, 11, 10), delivered = setOf(first.key)))
    }

    @Test fun changingTheDateAfterItRangGivesANewReminderForTheNewDateOnly() {
        // Sonó para el cobro del 10/11. El usuario cambia el inicio para que el cobro sea el día 20 de cada mes.
        val ranFor = pending(listOf(sub()), d(2026, 11, 9)).single()
        val moved = sub(start = d(2026, 1, 20))
        // Aún no es el día de avisar del 20/11: nada
        assertEquals(emptyList<Reminder>(), pending(listOf(moved), d(2026, 11, 9), delivered = setOf(ranFor.key)))
        // El 19/11 a las 9:00 sale el aviso del cobro del 20/11 (clave distinta: la fecha es otra)...
        val newOne = pending(listOf(moved), d(2026, 11, 19), delivered = setOf(ranFor.key)).single()
        assertEquals(d(2026, 11, 20), newOne.chargeDate)
        // ...y, una vez entregado, tampoco se repite
        assertEquals(emptyList<Reminder>(), pending(listOf(moved), d(2026, 11, 19), delivered = setOf(ranFor.key, newOne.key)))
        // Si la nueva fecha ya está en el pasado del aviso (cobro mañana, aviso de hace un rato), sale ya
        assertEquals(d(2026, 11, 10), pending(listOf(sub()), d(2026, 11, 9), hour = 23).single().chargeDate)
    }

    @Test fun zeroDaysMeansTheSameDayAtTheChosenTime() {
        assertEquals(emptyList<Reminder>(), pending(listOf(sub()), d(2026, 11, 10), hour = 8, leadDays = 0))
        assertEquals(1, pending(listOf(sub()), d(2026, 11, 10), hour = 9, leadDays = 0).size)
        // Con otra hora (21:30)
        assertEquals(emptyList<Reminder>(), pending(listOf(sub()), d(2026, 11, 10), hour = 21, minute = 29, reminderMinutes = 21 * 60 + 30, leadDays = 0))
        assertEquals(1, pending(listOf(sub()), d(2026, 11, 10), hour = 21, minute = 30, reminderMinutes = 21 * 60 + 30, leadDays = 0).size)
    }

    @Test fun weeklyWithAWeekOfNoticeRemindsEachChargeOnce() {
        val weekly = sub(period = BillingPeriod.WEEKLY, start = d(2026, 11, 2))
        // Cobra cada lunes (2, 9, 16...): el 9 de noviembre toca avisar del cobro del 16 y también del del 9 (hoy, aún sin avisar)
        val reminders = pending(listOf(weekly), d(2026, 11, 9), leadDays = 7)
        assertEquals(listOf(d(2026, 11, 9), d(2026, 11, 16)), reminders.map { it.chargeDate })
        // Con los dos ya entregados no queda nada
        assertEquals(emptyList<Reminder>(), pending(listOf(weekly), d(2026, 11, 9), delivered = reminders.map { it.key }.toSet(), leadDays = 7))
    }

    @Test fun disabledPausedAndCanceledProduceNothing() {
        val day = d(2026, 11, 9)
        assertEquals(0, pending(listOf(sub(enabled = false)), day).size)
        val paused = sub(statuses = listOf(StatusChange(d(2026, 11, 1), SubscriptionStatus.PAUSED)))
        assertEquals(0, pending(listOf(paused), day).size)
        val canceled = sub(statuses = listOf(StatusChange(d(2026, 10, 1), SubscriptionStatus.CANCELED)))
        assertEquals(0, pending(listOf(canceled), day).size)
    }

    @Test fun resultsAreSortedByDateThenName() {
        val a = sub("Zeta").copy(id = 1)
        val b = sub("Alfa").copy(id = 2)
        assertEquals(listOf("Alfa", "Zeta"), pending(listOf(a, b), d(2026, 11, 9)).map { it.name })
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

    // --- Antelación global y avisos vigentes ---

    @Test fun theGlobalLeadAppliesToEverySubscription() {
        val a = sub("Alfa").copy(id = 1)
        val b = sub("Beta", start = d(2026, 1, 12)).copy(id = 2) // cobra el 12/11
        // Con 1 día de antelación y el día 9: solo toca el aviso de «Alfa» (cobra el 10)
        assertEquals(listOf("Alfa"), pending(listOf(a, b), d(2026, 11, 9), leadDays = 1).map { it.name })
        // Cambiar la antelación a 3 días cambia el aviso de TODAS a la vez: toca el de las dos
        assertEquals(listOf("Alfa", "Beta"), pending(listOf(a, b), d(2026, 11, 9), leadDays = 3).map { it.name })
    }

    @Test fun changingTheGlobalLeadGivesNewKeysSoTheNewReminderRings() {
        val before = pending(listOf(sub()), d(2026, 11, 9), leadDays = 1).single()
        // El aviso con otra antelación es otro aviso: aunque el anterior ya se entregó, el nuevo toca
        val after = pending(listOf(sub()), d(2026, 11, 9), delivered = setOf(before.key), leadDays = 5)
        assertEquals(1, after.size)
        assertEquals(false, after.single().key == before.key)
    }

    @Test fun dueListsEveryValidReminderEvenIfAlreadyDelivered() {
        val s = sub()
        val now = LocalDateTime.of(2026, 11, 9, 10, 0)
        assertEquals(1, ReminderPlanner.due(listOf(s), now, nineAm, 1).size)
        // Con la hora elegida aún por llegar (18:00) deja de ser vigente: se retira y volverá a tocar a las 18:00
        assertEquals(0, ReminderPlanner.due(listOf(s), now, 18 * 60, 1).size)
        // Pagado por adelantado: no es vigente
        assertEquals(0, ReminderPlanner.due(listOf(s.copy(paidThrough = d(2026, 11, 10))), now, nineAm, 1).size)
    }
}
