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
 * Revisa qué avisos de cobro toca mostrar y los muestra. Se ejecuta a la hora elegida (ReminderWorker), al abrir la app y
 * cada vez que cambian las suscripciones o la hora: así un aviso cuyo momento ya pasó (móvil apagado, suscripción nueva
 * o con la fecha cambiada) sale enseguida, y uno que ya sonó no vuelve a sonar.
 *
 * Reglas para no repetir avisos:
 *  - Cada aviso tiene una clave (suscripción + fecha de cobro) que se guarda ANTES de mostrarlo.
 *  - Un único hilo a la vez ([Mutex]): el trabajo programado y la revisión al abrir la app no pueden avisar de lo mismo a la vez.
 *  - La primera revisión tras instalar o actualizar (o tras restaurar/importar una copia) solo marca lo atrasado sin avisar:
 *    de eso ya se avisó antes, o no interesa un aluvión de avisos antiguos.
 *  - Con los recordatorios desactivados también se marcan como entregados, para no acumular avisos que saldrían todos juntos
 *    al volver a activarlos.
 */
class ReminderChecker(
    private val settings: SettingsRepository,
    private val subscriptions: SubscriptionRepository,
    private val clock: Clock,
    private val show: suspend (reminders: List<Reminder>, settings: AppSettings, today: LocalDate) -> Unit,
) {
    private val mutex = Mutex()

    suspend fun check() = mutex.withLock {
        val current = settings.settings.first()
        val now = LocalDateTime.now(clock)
        val subs = subscriptions.observeAll().first()
        val delivered = settings.deliveredReminders()
        val pending = ReminderPlanner.pending(subs, now, current.reminderMinutes, delivered)
        val silent = !settings.reminderBaselineDone() || !current.remindersEnabled

        // Se limpian las claves de cobros que pasaron hace más de un mes para que la lista no crezca sin límite.
        val keepFrom = now.toLocalDate().minusDays(30).toEpochDay()
        val kept = delivered.filter { key -> key.substringAfterLast(':').toLongOrNull()?.let { it >= keepFrom } ?: false }.toSet()
        val updated = kept + pending.map { it.key }
        if (updated != delivered) settings.replaceDeliveredReminders(updated) // primero se marca...
        settings.setReminderBaselineDone(true)
        if (!silent && pending.isNotEmpty()) show(pending, current, now.toLocalDate()) // ...y después se muestra
    }
}
