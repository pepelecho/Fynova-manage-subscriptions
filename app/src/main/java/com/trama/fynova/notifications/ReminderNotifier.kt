package com.trama.fynova.notifications

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.trama.fynova.MainActivity
import com.trama.fynova.R
import com.trama.fynova.core.util.DateFormats
import com.trama.fynova.core.util.MoneyFormatter
import com.trama.fynova.domain.usecase.Reminder
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Crea el canal y muestra los avisos de cobro como notificaciones locales. */
class ReminderNotifier(private val context: Context) {

    /** Si Android (o el usuario) tiene las notificaciones de la app desactivadas, no se muestra nada. */
    fun canNotify(): Boolean = NotificationManagerCompat.from(context).areNotificationsEnabled()

    /** Muestra los avisos y devuelve las claves de los que Android ha aceptado (los demás se reintentarán en la próxima revisión). */
    @SuppressLint("MissingPermission") // se comprueba con canNotify()
    fun show(reminders: List<Reminder>, currencyCode: String, today: LocalDate): Set<String> {
        if (reminders.isEmpty() || !canNotify()) return emptySet()
        val posted = mutableSetOf<String>()
        val manager = NotificationManagerCompat.from(context)
        val locale = context.resources.configuration.locales[0]
        val openApp = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        if (silentForTests) {
            // El canal silencioso solo existe mientras corren las pruebas automáticas; el usuario nunca lo ve.
            manager.createNotificationChannel(
                NotificationChannel(SILENT_CHANNEL_ID, "tests", NotificationManager.IMPORTANCE_MIN).apply {
                    setSound(null, null)
                    enableVibration(false)
                },
            )
        }
        reminders.forEach { reminder ->
            val days = ChronoUnit.DAYS.between(today, reminder.chargeDate).toInt()
            val title = when (days) {
                0 -> context.getString(R.string.reminder_title_today, reminder.name)
                1 -> context.getString(R.string.reminder_title_tomorrow, reminder.name)
                else -> context.getString(R.string.reminder_title_days, reminder.name, days)
            }
            val body = context.getString(
                R.string.reminder_body,
                MoneyFormatter.format(reminder.amountMinor, currencyCode, locale),
                DateFormats.short(reminder.chargeDate, locale),
            )
            val notification = NotificationCompat.Builder(context, if (silentForTests) SILENT_CHANNEL_ID else CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_fynova)
                .setContentTitle(title)
                .setContentText(body)
                .setContentIntent(openApp)
                .setAutoCancel(true)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .build()
            // Misma etiqueta e id para la misma suscripción y fecha: repetir el aviso lo sustituye, no lo duplica.
            // La etiqueta lleva la clave del aviso para poder retirarlo si deja de ser vigente.
            runCatching { manager.notify(TAG_PREFIX + reminder.key, reminder.key.hashCode(), notification) }.onSuccess { posted += reminder.key }
        }
        return posted
    }

    /** Retira de la barra los avisos que ya no son vigentes (suscripción borrada o cambiada, pagada, pausada…) y los de versiones anteriores sin etiqueta. */
    fun cancelStale(validKeys: Set<String>) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        runCatching {
            manager.activeNotifications.forEach { active ->
                val key = active.tag?.takeIf { it.startsWith(TAG_PREFIX) }?.removePrefix(TAG_PREFIX)
                if (key == null || key !in validKeys) manager.cancel(active.tag, active.id)
            }
        }
    }

    companion object {
        /**
         * Solo para las pruebas automáticas en el móvil: los avisos se publican en un canal sin sonido ni vibración ni aviso
         * emergente, para que las pruebas no suenen en el teléfono del desarrollador. En la app normal siempre es false.
         */
        @Volatile var silentForTests: Boolean = false
        const val SILENT_CHANNEL_ID = "reminders_silent_tests"
        private const val TAG_PREFIX = "reminder:"

        /** El sonido de un canal no se puede cambiar una vez creado: al quitar el tono propio se creó un canal nuevo con el sonido por defecto. */
        const val CHANNEL_ID = "reminders_v7"
        private val OLD_CHANNEL_IDS = listOf("reminders", "reminders_v2", "reminders_v3", "reminders_v4", "reminders_v5", "reminders_v6")

        fun createChannel(context: Context) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.reminder_channel_name),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = context.getString(R.string.reminder_channel_description)
                // Sin sonido propio: se usa el de notificaciones del móvil, que el usuario cambia en los ajustes del canal.
            }
            val manager = context.getSystemService(NotificationManager::class.java)
            OLD_CHANNEL_IDS.forEach(manager::deleteNotificationChannel)
            manager.createNotificationChannel(channel)
        }
    }
}
