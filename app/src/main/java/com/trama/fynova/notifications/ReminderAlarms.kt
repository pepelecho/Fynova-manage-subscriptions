package com.trama.fynova.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.trama.fynova.FynovaApp
import com.trama.fynova.domain.repository.SettingsRepository
import com.trama.fynova.domain.repository.SubscriptionRepository
import com.trama.fynova.domain.usecase.ReminderPlanner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Programa una alarma EXACTA para el próximo aviso pendiente (fecha del cobro - antelación, a la hora elegida), de modo que la
 * notificación suene en su momento aunque la app esté cerrada o el móvil en reposo. Siempre hay como mucho una alarma: la del
 * aviso más próximo; al sonar se revisan los avisos y se programa la siguiente. Si cambia algo (suscripciones, hora, recordatorios)
 * se vuelve a calcular, así no quedan alarmas de fechas u horas antiguas.
 *
 * Desde Android 12 las alarmas exactas requieren el permiso «Alarmas y recordatorios» (Ajustes de la app lo explica y lo pide).
 * Sin él se usa una alarma inexacta (puede retrasarse unos minutos) y la revisión diaria de [ReminderWorker] sigue de red de seguridad.
 */
class ReminderAlarms(
    private val context: Context,
    private val settings: SettingsRepository,
    private val subscriptions: SubscriptionRepository,
    private val clock: Clock,
) {
    private val alarmManager get() = context.getSystemService(AlarmManager::class.java)

    private fun pendingIntent(flags: Int = PendingIntent.FLAG_UPDATE_CURRENT): PendingIntent =
        PendingIntent.getBroadcast(
            context, REQUEST_CODE,
            Intent(context, ReminderReceiver::class.java).setAction(ReminderReceiver.ACTION_ALARM),
            flags or PendingIntent.FLAG_IMMUTABLE,
        )

    /** ¿Puede la app programar alarmas exactas? (siempre en Android 11 o menos; en 12+ lo decide el usuario). */
    fun canScheduleExact(): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

    /** Recalcula la próxima alarma. Sin avisos pendientes (o con recordatorios desactivados) la cancela. */
    suspend fun reschedule() {
        val current = settings.settings.first()
        val next = if (!current.remindersEnabled) null else ReminderPlanner.nextMoment(
            subscriptions.observeAll().first(), LocalDateTime.now(clock), current.reminderMinutes, settings.deliveredReminders(),
        )
        if (next == null) {
            // cancel() del PendingIntent además de la alarma: así no queda ni rastro de una alarma antigua
            pendingIntent().also { alarmManager.cancel(it) }.cancel()
            return
        }
        val at = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val pending = pendingIntent()
        runCatching {
            if (canScheduleExact()) alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
            else alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
        }.onFailure { // el permiso pudo retirarse justo ahora: se usa la versión inexacta
            runCatching { alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending) }
        }
    }

    companion object {
        private const val REQUEST_CODE = 4711
    }
}

/**
 * Recibe la alarma del aviso y los cambios del sistema que obligan a recalcular (reinicio, cambio de hora o de zona horaria,
 * actualización de la app, permiso de alarmas exactas): en todos los casos se revisan los avisos y se reprograma la siguiente alarma.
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
