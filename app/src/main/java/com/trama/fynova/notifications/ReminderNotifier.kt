package com.trama.fynova.notifications

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.net.Uri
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

    @SuppressLint("MissingPermission") // se comprueba con canNotify()
    fun show(reminders: List<Reminder>, currencyCode: String, today: LocalDate) {
        if (reminders.isEmpty() || !canNotify()) return
        val manager = NotificationManagerCompat.from(context)
        val locale = context.resources.configuration.locales[0]
        val openApp = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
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
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_fynova)
                .setContentTitle(title)
                .setContentText(body)
                .setContentIntent(openApp)
                .setAutoCancel(true)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .build()
            // Mismo id para la misma suscripción y fecha: repetir el aviso lo sustituye, no lo duplica.
            manager.notify("${reminder.subscriptionId}:${reminder.chargeDate}".hashCode(), notification)
        }
    }

    /** Muestra ahora un aviso de ejemplo para que el usuario vea cómo serán los reales. */
    fun showTest(currencyCode: String, sampleName: String) {
        val today = LocalDate.now()
        show(listOf(Reminder(-1, sampleName, today.plusDays(1), 1399, 1)), currencyCode, today)
    }

    companion object {
        /** El sonido de un canal no se puede cambiar una vez creado: cada vez que cambia el tono propio se crea un canal nuevo. */
        const val CHANNEL_ID = "reminders_v6"
        private val OLD_CHANNEL_IDS = listOf("reminders", "reminders_v2", "reminders_v3", "reminders_v4", "reminders_v5")

        fun createChannel(context: Context) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.reminder_channel_name),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = context.getString(R.string.reminder_channel_description)
                // Tono propio de Fynova (res/raw/reminder_chime.wav, ver NOTICE.md); el usuario puede cambiarlo en los ajustes del canal.
                setSound(
                    Uri.parse("android.resource://${context.packageName}/${R.raw.reminder_chime}"),
                    AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build(),
                )
            }
            val manager = context.getSystemService(NotificationManager::class.java)
            OLD_CHANNEL_IDS.forEach(manager::deleteNotificationChannel)
            manager.createNotificationChannel(channel)
        }
    }
}
