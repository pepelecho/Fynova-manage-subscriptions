package com.trama.fynova.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.trama.fynova.FynovaApp
import com.trama.fynova.domain.repository.SettingsRepository
import com.trama.fynova.domain.usecase.ReminderTiming
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Programa una alarma diaria a la hora de aviso elegida en Ajustes (la misma para todas las suscripciones). Al sonar se revisan
 * los avisos y se programa la del día siguiente; si cambia la hora, la antelación o el interruptor de recordatorios, se vuelve a
 * programar, así no quedan alarmas con horas antiguas.
 *
 * Es una alarma «inexacta» que Android sí entrega con el móvil en reposo (`setAndAllowWhileIdle`): no necesita ningún permiso
 * especial; puede llegar con unos minutos de retraso. La revisión diaria de [ReminderWorker], la de al abrir la app y la de tras
 * reiniciar el móvil sirven de red de seguridad: un aviso que no llegó a su hora sale en cuanto se revisa.
 */
class ReminderAlarms(
    private val context: Context,
    private val settings: SettingsRepository,
    private val clock: Clock,
) {
    private val alarmManager get() = context.getSystemService(AlarmManager::class.java)

    private fun pendingIntent(): PendingIntent =
        PendingIntent.getBroadcast(
            context, REQUEST_CODE,
            Intent(context, ReminderReceiver::class.java).setAction(ReminderReceiver.ACTION_ALARM),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    /** Programa la próxima alarma a la hora de aviso, o la cancela si los recordatorios están desactivados. */
    suspend fun reschedule() {
        val current = settings.settings.first()
        if (!current.remindersEnabled) {
            // cancel() del PendingIntent además de la alarma: así no queda ni rastro de una alarma antigua
            pendingIntent().also { alarmManager.cancel(it) }.cancel()
            return
        }
        val now = LocalDateTime.now(clock)
        val at = now.plus(ReminderTiming.delayUntilNext(now, current.reminderMinutes))
            .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        runCatching { alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pendingIntent()) }
    }

    companion object {
        private const val REQUEST_CODE = 4711
    }
}

/**
 * Recibe la alarma del aviso y los cambios del sistema que obligan a recalcular (reinicio, cambio de hora o de zona horaria,
 * actualización de la app): en todos los casos se revisan los avisos y se reprograma la siguiente alarma.
 */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val container = (context.applicationContext as FynovaApp).container
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                container.runReminderCycle()
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_ALARM = "com.trama.fynova.REMINDER_ALARM"
    }
}
