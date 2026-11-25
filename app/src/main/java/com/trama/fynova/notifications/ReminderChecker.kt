package com.trama.fynova.notifications

import com.trama.fynova.domain.model.AppSettings
import com.trama.fynova.domain.repository.SettingsRepository
import com.trama.fynova.domain.repository.SubscriptionRepository
import com.trama.fynova.domain.usecase.Reminder
import com.trama.fynova.domain.usecase.ReminderPlanner
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Revisa qué avisos de cobro toca mostrar y los muestra. Se ejecuta en el momento exacto de cada aviso (alarma), a la hora
 * elegida cada día (ReminderWorker, como red de seguridad), al abrir la app, tras reiniciar el móvil y cada vez que cambian
 * las suscripciones o la hora: así un aviso cuyo momento ya pasó (móvil apagado, suscripción nueva o con la fecha cambiada)
 * sale enseguida, y uno que ya sonó no vuelve a sonar.
 *
 * Reglas:
 *  - Cada aviso tiene una clave (suscripción + fecha de cobro + antelación). Solo se marca como entregado cuando Android ha aceptado
 *    mostrarlo: si falla (notificaciones bloqueadas, error…) se reintenta en la siguiente revisión, mientras el cobro no pase.
 *  - Un único hilo a la vez ([Mutex]): la alarma, el trabajo programado y la revisión al abrir la app no avisan de lo mismo a la vez.
 *  - Sin residuos: las claves de «entregado» que ya no corresponden a un aviso vigente se olvidan (así, si cambia la fecha o la
 *    hora, el aviso vuelve a tocar en su nuevo momento y no antes ni dos veces), y las notificaciones de la barra que ya no
 *    son vigentes (suscripción borrada, fecha cambiada, pausada, pagada…) se retiran.
 *  - Las suscripciones que llegan de una copia de seguridad (restaurar o importar) avisan igual que las nuevas: si su aviso ya
 *    toca y el cobro aún no ha pasado, sale en la primera revisión.
 *  - Con los recordatorios desactivados también se marcan como entregados, para no acumular avisos que saldrían todos juntos
 *    al volver a activarlos.
 */
class ReminderChecker(
    private val settings: SettingsRepository,
    private val subscriptions: SubscriptionRepository,
    private val clock: Clock,
    /** Retira de la barra las notificaciones cuya clave no esté en el conjunto de avisos vigentes. */
    private val cancelStale: suspend (validKeys: Set<String>) -> Unit,
    /** Muestra los avisos y devuelve las claves de los que Android aceptó mostrar. */
    private val show: suspend (reminders: List<Reminder>, settings: AppSettings, today: LocalDate) -> Set<String>,
) {
    private val mutex = Mutex()

    suspend fun check() = mutex.withLock {
        val current = settings.settings.first()
        val now = LocalDateTime.now(clock)
        val subs = subscriptions.observeAll().first()
        val delivered = settings.deliveredReminders()
        val due = ReminderPlanner.due(subs, now, current.reminderMinutes, current.reminderDaysBefore)
        val dueKeys = due.map { it.key }.toSet()
        val pending = due.filter { it.key !in delivered }
        // Con los recordatorios desactivados no suena nada, pero se anotan como entregados (ver arriba)
        val silent = !current.remindersEnabled

        // Lo que ya no es un aviso vigente desaparece de la barra y de la memoria de «entregados»
        cancelStale(if (current.remindersEnabled) dueKeys else emptySet())
        val stillValid = delivered.intersect(dueKeys)

        if (silent) {
            val updated = stillValid + pending.map { it.key }
            if (updated != delivered) settings.replaceDeliveredReminders(updated)
        } else {
            val posted = if (pending.isEmpty()) emptySet() else runCatching { show(pending, current, now.toLocalDate()) }.getOrDefault(emptySet())
            val updated = stillValid + posted
            if (updated != delivered) settings.replaceDeliveredReminders(updated)
        }
    }
}
