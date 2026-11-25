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

    private val nineAm = 9 * 60

    /** Revisión en el día [day] a las [hour]:[minute] con los avisos ya entregados [delivered]. */
    private fun pending(
        subs: List<Subscription>,
        day: LocalDate,
        hour: Int = 10,
        minute: Int = 0,
        delivered: Set<String> = emptySet(),
        reminderMinutes: Int = nineAm,
    ) = ReminderPlanner.pending(subs, day.atTime(hour, minute), reminderMinutes, delivered)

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
        assertEquals(emptyList<Reminder>(), pending(listOf(sub(daysBefore = 0)), d(2026, 11, 10), hour = 8))
        assertEquals(1, pending(listOf(sub(daysBefore = 0)), d(2026, 11, 10), hour = 9).size)
        // Con otra hora (21:30)
        assertEquals(emptyList<Reminder>(), pending(listOf(sub(daysBefore = 0)), d(2026, 11, 10), hour = 21, minute = 29, reminderMinutes = 21 * 60 + 30))
        assertEquals(1, pending(listOf(sub(daysBefore = 0)), d(2026, 11, 10), hour = 21, minute = 30, reminderMinutes = 21 * 60 + 30).size)
    }

    @Test fun weeklyWithAWeekOfNoticeRemindsEachChargeOnce() {
        val weekly = sub(period = BillingPeriod.WEEKLY, daysBefore = 7, start = d(2026, 11, 2))
        // Cobra cada lunes (2, 9, 16...): el 9 de noviembre toca avisar del cobro del 16 y también del del 9 (hoy, aún sin avisar)
        val reminders = pending(listOf(weekly), d(2026, 11, 9))
        assertEquals(listOf(d(2026, 11, 9), d(2026, 11, 16)), reminders.map { it.chargeDate })
        // Con los dos ya entregados no queda nada
        assertEquals(emptyList<Reminder>(), pending(listOf(weekly), d(2026, 11, 9), delivered = reminders.map { it.key }.toSet()))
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

    // --- Alarma exacta y avisos vigentes ---

    @Test fun nextMomentIsTheChargeDateMinusLeadAtTheChosenTime() {
        // Cobro el 10/11 con 3 días de antelación a las 9:00: el aviso toca el 7/11 a las 9:00
        val s = sub(daysBefore = 3)
        assertEquals(LocalDateTime.of(2026, 11, 7, 9, 0), ReminderPlanner.nextMoment(listOf(s), LocalDateTime.of(2026, 11, 1, 12, 0), nineAm, emptySet()))
        // Una vez pasado ese momento, el siguiente es el del cobro del mes siguiente
        assertEquals(LocalDateTime.of(2026, 12, 7, 9, 0), ReminderPlanner.nextMoment(listOf(s), LocalDateTime.of(2026, 11, 7, 9, 1), nineAm, emptySet()))
    }

    @Test fun nextMomentSkipsDeliveredDisabledPausedAndPrepaid() {
        val s = sub(daysBefore = 1)
        val key = "${s.id}:${d(2026, 11, 10).toEpochDay()}"
        // Con el del 10/11 ya entregado, el siguiente es el del 10/12 (aviso el 9/12)
        assertEquals(LocalDateTime.of(2026, 12, 9, 9, 0), ReminderPlanner.nextMoment(listOf(s), LocalDateTime.of(2026, 11, 1, 8, 0), nineAm, setOf(key)))
        assertEquals(null, ReminderPlanner.nextMoment(listOf(sub(enabled = false)), LocalDateTime.of(2026, 11, 1, 8, 0), nineAm, emptySet()))
        val paused = sub(statuses = listOf(StatusChange(d(2026, 11, 1), SubscriptionStatus.PAUSED)))
        assertEquals(null, ReminderPlanner.nextMoment(listOf(paused), LocalDateTime.of(2026, 11, 2, 8, 0), nineAm, emptySet()))
        // Pagado por adelantado hasta el 10/12: el primer aviso es el del 10/01 (el 9/01)
        val prepaid = s.copy(paidThrough = d(2026, 12, 10))
        assertEquals(LocalDateTime.of(2027, 1, 9, 9, 0), ReminderPlanner.nextMoment(listOf(prepaid), LocalDateTime.of(2026, 11, 1, 8, 0), nineAm, emptySet()))
    }

    @Test fun nextMomentFollowsTheTimeChosenAndTheFirstOfSeveralSubscriptions() {
        val early = sub("Primero", daysBefore = 1).copy(id = 1)
        val late = sub("Segundo", daysBefore = 5).copy(id = 2)
        // A las 21:30 el aviso de «Segundo» (5 días antes del 10/11 = 5/11) llega antes que el de «Primero» (9/11)
        assertEquals(LocalDateTime.of(2026, 11, 5, 21, 30), ReminderPlanner.nextMoment(listOf(early, late), LocalDateTime.of(2026, 11, 1, 8, 0), 21 * 60 + 30, emptySet()))
    }

    @Test fun dueListsEveryValidReminderEvenIfAlreadyDelivered() {
        val s = sub(daysBefore = 3)
        val now = LocalDateTime.of(2026, 11, 7, 10, 0)
        assertEquals(1, ReminderPlanner.due(listOf(s), now, nineAm).size)
        // Con la hora elegida aún por llegar (18:00) deja de ser vigente: se retira y volverá a tocar a las 18:00
        assertEquals(0, ReminderPlanner.due(listOf(s), now, 18 * 60).size)
        // Pagado por adelantado: no es vigente
        assertEquals(0, ReminderPlanner.due(listOf(s.copy(paidThrough = d(2026, 11, 10))), now, nineAm).size)
    }
}
