package com.trama.fynova.domain.usecase

import com.trama.fynova.domain.calc.ChargeScheduler
import com.trama.fynova.domain.model.Subscription
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** Un aviso que debe mostrarse hoy: la suscripción [name] se cobra el [chargeDate]. */
data class Reminder(
    val subscriptionId: Long,
    val name: String,
    val chargeDate: LocalDate,
    val amountMinor: Long,
    val daysBefore: Int,
)

object ReminderPlanner {
    /**
     * Avisos que corresponden a [today]: los cobros cuya fecha es hoy + la antelación de su suscripción.
     * Como cada día se revisa una sola vez, cada aviso se genera una única vez. Respeta pausas y cancelaciones,
     * porque parte de los cobros reales calculados.
     */
    fun dueOn(subs: List<Subscription>, today: LocalDate): List<Reminder> =
        subs.filter { it.reminderEnabled }
            .flatMap { sub ->
                val chargeDay = today.plusDays(sub.reminderDaysBefore.toLong())
                ChargeScheduler.chargesBetween(sub, chargeDay, chargeDay)
                    .map { Reminder(sub.id, sub.name, it.date, it.amountMinor, sub.reminderDaysBefore) }
            }
            .sortedWith(compareBy({ it.chargeDate }, { it.name.lowercase() }))
}

object ReminderTiming {
    /** Hora local por defecto del aviso (9:00), en minutos desde la medianoche. */
    const val DEFAULT_MINUTES = 9 * 60

    /**
     * Tiempo hasta la próxima revisión a la hora [minutesOfDay] (siempre posterior a [now]: si ya es esa hora en punto
     * o ha pasado, la de mañana).
     */
    fun delayUntilNext(now: LocalDateTime, minutesOfDay: Int = DEFAULT_MINUTES): Duration {
        var next = now.toLocalDate().atTime(LocalTime.of(minutesOfDay / 60, minutesOfDay % 60))
        if (!next.isAfter(now)) next = next.plusDays(1)
        return Duration.between(now, next)
    }
}
