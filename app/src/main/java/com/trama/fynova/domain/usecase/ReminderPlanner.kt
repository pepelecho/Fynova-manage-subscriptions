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
     * muchas veces. La antelación (única para toda la app) forma parte de la clave: si el usuario la cambia en Ajustes, el aviso
     * nuevo (otro momento) sí suena para todas las suscripciones.
     */
    val key: String get() = keyOf(subscriptionId, chargeDate, daysBefore)

    companion object {
        fun keyOf(subscriptionId: Long, chargeDate: LocalDate, daysBefore: Int): String =
            "$subscriptionId:${chargeDate.toEpochDay()}:$daysBefore"
    }
}

/**
 * Los avisos se rigen por dos ajustes únicos de la app: [leadDays] (cuántos días antes del cobro) y [reminderMinutes] (a qué
 * hora). Cada suscripción solo decide si avisa o no ([Subscription.reminderEnabled]).
 */
object ReminderPlanner {
    /**
     * Avisos pendientes de mostrar en el momento [now]. Un cobro tiene su aviso cuando llega el día "cobro - antelación"
     * a la hora elegida; si ese momento ya pasó pero el cobro aún no ha llegado (el móvil estaba apagado, o se acaba de crear,
     * importar o cambiar la suscripción, o se ha cambiado la antelación), el aviso sale en cuanto se revisa. Los ya entregados
     * ([delivered], por claves de [Reminder.key]) no se repiten. Respeta pausas y cancelaciones, porque parte de los cobros reales.
     */
    fun pending(subs: List<Subscription>, now: LocalDateTime, reminderMinutes: Int, leadDays: Int, delivered: Set<String>): List<Reminder> =
        due(subs, now, reminderMinutes, leadDays).filter { it.key !in delivered }

    /**
     * Avisos que «tocan» ya en [now] (su momento ha llegado y el cobro aún no ha pasado), tanto si ya se entregaron como si no.
     * Es la lista de avisos válidos: cualquier notificación de la barra que no esté aquí es residual (suscripción borrada,
     * fecha, hora o antelación cambiadas, pausada, cancelada, ya pagada…) y se retira.
     */
    fun due(subs: List<Subscription>, now: LocalDateTime, reminderMinutes: Int, leadDays: Int): List<Reminder> {
        val today = now.toLocalDate()
        val lead = leadDays.toLong()
        val timeReached = !now.toLocalTime().isBefore(LocalTime.of(reminderMinutes / 60, reminderMinutes % 60))
        return subs.filter { it.reminderEnabled }
            .flatMap { sub ->
                ChargeScheduler.chargesBetween(sub, today, today.plusDays(lead)).mapNotNull { charge ->
                    val reminderDay = charge.date.minusDays(lead)
                    val isDue = reminderDay.isBefore(today) || (reminderDay == today && timeReached)
                    // Un cobro que el usuario ya marcó como pagado no necesita aviso
                    if (isDue && !sub.isPrepaid(charge.date)) Reminder(sub.id, sub.name, charge.date, charge.amountMinor, leadDays) else null
                }
            }
            .sortedWith(compareBy({ it.chargeDate }, { it.name.lowercase() }))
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
