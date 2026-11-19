package com.trama.fynova.notifications

import android.content.Context
import android.os.Build
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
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

/** Revisión diaria: muestra los avisos de cobro que tocan hoy con los datos de ese momento. */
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
        return Result.success()
    }
}

/** Programa (o cancela) la revisión diaria a las 9:00. WorkManager la conserva tras reiniciar el móvil. */
class ReminderScheduler(private val context: Context) {
    fun sync(remindersEnabled: Boolean) {
        val work = WorkManager.getInstance(context)
        if (!remindersEnabled) {
            work.cancelUniqueWork(WORK_NAME)
            return
        }
        val delay = ReminderTiming.delayUntilNext(LocalDateTime.now())
        val request = PeriodicWorkRequestBuilder<ReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(delay.toMillis(), TimeUnit.MILLISECONDS)
            .build()
        // KEEP: abrir la app no reinicia la cuenta atrás de una revisión ya programada.
        work.enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    companion object {
        const val WORK_NAME = "daily_reminders"
    }
}
