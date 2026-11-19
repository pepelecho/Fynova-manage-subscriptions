package com.trama.fynova.notifications

import android.content.Context
import android.os.Build
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.trama.fynova.FynovaApp
import com.trama.fynova.core.locale.LocalizedContext
import com.trama.fynova.domain.usecase.ReminderPlanner
import com.trama.fynova.domain.usecase.ReminderTiming
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/**
 * Revisión diaria a la hora elegida por el usuario: muestra los avisos de cobro que tocan hoy con los datos de ese
 * momento y deja programada la del día siguiente (así la hora es exacta cada día y no se desliza como en un trabajo periódico).
 */
class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val container = (applicationContext as FynovaApp).container
        val settings = container.settings.settings.first()
        if (!settings.remindersEnabled) return Result.success()
        val today = LocalDate.now(container.clock)
        val due = ReminderPlanner.dueOn(container.subscriptions.observeAll().first(), today)
        // Android 13 y superiores aplican el idioma de la app a todo el proceso; en versiones anteriores se usa la copia guardada.
        val localized = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) LocalizedContext.wrap(applicationContext, settings.languageTag) else applicationContext
        ReminderNotifier(localized).show(due, settings.currencyCode, today)
        // La siguiente revisión se encadena a esta: no la cancela ni la duplica.
        container.reminderScheduler.scheduleNext(settings.reminderMinutes, ExistingWorkPolicy.APPEND_OR_REPLACE)
        return Result.success()
    }
}

/** Programa (o cancela) la revisión diaria a la hora elegida. WorkManager la conserva tras reiniciar el móvil. */
class ReminderScheduler(private val context: Context) {
    /**
     * Deja la revisión programada. Con [replace] se cambia la hora de una ya programada (el usuario la modificó);
     * si no, se conserva la que hay para que abrir la app no reinicie la cuenta atrás.
     */
    fun sync(remindersEnabled: Boolean, minutesOfDay: Int, replace: Boolean) {
        val work = WorkManager.getInstance(context)
        work.cancelUniqueWork(LEGACY_WORK_NAME) // versión anterior: trabajo periódico fijo a las 9:00
        if (!remindersEnabled) {
            work.cancelUniqueWork(WORK_NAME)
            return
        }
        scheduleNext(minutesOfDay, if (replace) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP)
    }

    fun scheduleNext(minutesOfDay: Int, policy: ExistingWorkPolicy) {
        val delay = ReminderTiming.delayUntilNext(LocalDateTime.now(), minutesOfDay)
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delay.toMillis(), TimeUnit.MILLISECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, policy, request)
    }

    companion object {
        const val WORK_NAME = "reminders_next"
        private const val LEGACY_WORK_NAME = "daily_reminders"
    }
}
