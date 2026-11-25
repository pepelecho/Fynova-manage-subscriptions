package com.trama.fynova.domain.usecase

import com.trama.fynova.domain.calc.ChargeScheduler
import com.trama.fynova.domain.model.Subscription
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** Un aviso que debe mostrarse: la suscripción [name] se cobra el [chargeDate]. */
data class Reminder(
    val subscriptionId: Long,
    val name: String,
    val chargeDate: LocalDate,
    val amountMinor: Long,
    val daysBefore: Int,
) {
    /**
     * Identifica el aviso de ESE cobro de ESA suscripción con ESA antelación: se avisa una sola vez por clave, aunque se revise
     * muchas veces. La antelación forma parte de la clave: si el usuario la cambia, el aviso nuevo (otro momento) sí suena.
     */
    val key: String get() = keyOf(subscriptionId, chargeDate, daysBefore)

    companion object {
        fun keyOf(subscriptionId: Long, chargeDate: LocalDate, daysBefore: Int): String =
            "$subscriptionId:${chargeDate.toEpochDay()}:$daysBefore"
    }
}

object ReminderPlanner {
    /**
     * Avisos pendientes de mostrar en el momento [now]. Un cobro tiene su aviso cuando llega el día "cobro - antelación"
     * a la hora elegida ([reminderMinutes]); si ese momento ya pasó pero el cobro aún no ha llegado (el móvil estaba apagado,
     * o se acaba de crear o cambiar la suscripción), el aviso sale en cuanto se revisa. Los ya entregados ([delivered],
     * por claves de [Reminder.key]) no se repiten: cambiar la fecha de un cobro ya avisado genera un aviso nuevo para la fecha
     * nueva, pero no vuelve a avisar de la que ya sonó. Respeta pausas y cancelaciones, porque parte de los cobros reales.
     */
    fun pending(subs: List<Subscription>, now: LocalDateTime, reminderMinutes: Int, delivered: Set<String>): List<Reminder> =
        due(subs, now, reminderMinutes).filter { it.key !in delivered }

    /**
     * Avisos que «tocan» ya en [now] (su momento ha llegado y el cobro aún no ha pasado), tanto si ya se entregaron como si no.
     * Es la lista de avisos válidos: cualquier notificación de la barra que no esté aquí es residual (suscripción borrada,
     * fecha o hora cambiada, pausada, cancelada, ya pagada…) y se retira.
     */
    fun due(subs: List<Subscription>, now: LocalDateTime, reminderMinutes: Int): List<Reminder> {
        val today = now.toLocalDate()
        val timeReached = !now.toLocalTime().isBefore(LocalTime.of(reminderMinutes / 60, reminderMinutes % 60))
        return subs.filter { it.reminderEnabled }
            .flatMap { sub ->
                val lead = sub.reminderDaysBefore.toLong()
                ChargeScheduler.chargesBetween(sub, today, today.plusDays(lead)).mapNotNull { charge ->
                    val reminderDay = charge.date.minusDays(lead)
                    val isDue = reminderDay.isBefore(today) || (reminderDay == today && timeReached)
                    // Un cobro que el usuario ya marcó como pagado no necesita aviso
                    if (isDue && !sub.isPrepaid(charge.date)) Reminder(sub.id, sub.name, charge.date, charge.amountMinor, sub.reminderDaysBefore) else null
                }
            }
            .sortedWith(compareBy({ it.chargeDate }, { it.name.lowercase() }))
    }

    /** Hasta dónde se mira hacia delante para programar la próxima alarma; más allá, la revisión diaria la recoge. */
    private const val HORIZON_DAYS = 400L

    /**
     * El próximo instante en que un aviso aún no entregado pasa a tocar (fecha del cobro - antelación, a la hora elegida),
     * o null si no hay ninguno. Es lo que se programa como alarma exacta.
     */
    fun nextMoment(subs: List<Subscription>, now: LocalDateTime, reminderMinutes: Int, delivered: Set<String>): LocalDateTime? {
        val today = now.toLocalDate()
        val time = LocalTime.of(reminderMinutes / 60, reminderMinutes % 60)
        return subs.filter { it.reminderEnabled }
            .flatMap { sub ->
                val lead = sub.reminderDaysBefore.toLong()
                ChargeScheduler.chargesBetween(sub, today, today.plusDays(lead + HORIZON_DAYS))
                    .filter { !sub.isPrepaid(it.date) }
                    .map { charge -> Triple(charge, charge.date.minusDays(lead).atTime(time), sub.reminderDaysBefore) }
            }
            .filter { (charge, moment, lead) -> moment.isAfter(now) && Reminder.keyOf(charge.subscriptionId, charge.date, lead) !in delivered }
            .minOfOrNull { it.second }
    }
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
