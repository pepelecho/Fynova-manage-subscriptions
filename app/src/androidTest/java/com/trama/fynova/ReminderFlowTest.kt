package com.trama.fynova

import android.app.NotificationManager
import android.content.Context
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.ListenableWorker
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.TestListenableWorkerBuilder
import com.trama.fynova.domain.model.BillingPeriod
import com.trama.fynova.domain.model.PricePoint
import com.trama.fynova.domain.model.Subscription
import com.trama.fynova.notifications.ReminderScheduler
import com.trama.fynova.notifications.ReminderWorker
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/** Avisos de cobro: worker real, notificaciones reales y el selector de antelación. */
@RunWith(AndroidJUnit4::class)
class ReminderFlowTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private val context get() = rule.activity.applicationContext
    private val container get() = (rule.activity.application as FynovaApp).container
    private val notifications get() = context.getSystemService(NotificationManager::class.java)

    // La app puede estar aún arrancando justo tras instalar: se espera a que exista la interfaz antes de empezar.
    @Before fun appIsUp() {
        // Tras una prueba larga la pantalla puede haberse apagado: se enciende y se quita el bloqueo para que haya interfaz
        val automation = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().uiAutomation
        automation.executeShellCommand("input keyevent KEYCODE_WAKEUP").close()
        automation.executeShellCommand("wm dismiss-keyguard").close()
        rule.waitUntil(10_000) { runCatching { rule.onAllNodesWithTag("home_list").fetchSemanticsNodes(); true }.getOrDefault(false) }
    }

    @Before fun setUp() = runBlocking {
        container.subscriptions.deleteAll()
        container.settings.setRemindersEnabled(true)
        container.settings.setDefaultReminderDays(1)
        container.settings.setReminderMinutes(0) // 00:00: el momento del aviso de hoy ya ha llegado a cualquier hora del día
        container.settings.replaceDeliveredReminders(emptySet())
        notifications.cancelAll()
    }

    @After fun tearDown() = runBlocking {
        container.subscriptions.deleteAll()
        container.settings.setRemindersEnabled(true)
        container.settings.setDefaultReminderDays(1)
        notifications.cancelAll()
    }

    /** Suscripción cuyo primer cobro es mañana: con 1 día de antelación toca avisar hoy. */
    private fun seedChargeTomorrow(reminderEnabled: Boolean = true) = runBlocking {
        val tomorrow = LocalDate.now().plusDays(1)
        container.subscriptions.save(
            Subscription(0, "Netflix", null, tomorrow, BillingPeriod.MONTHLY, listOf(PricePoint(tomorrow, 1399)), reminderEnabled = reminderEnabled, reminderDaysBefore = 1)
        )
    }

    private fun runWorker(): ListenableWorker.Result =
        runBlocking { TestListenableWorkerBuilder<ReminderWorker>(context).build().doWork() }

    @Test fun workerPostsANotificationForAChargeTomorrow() {
        seedChargeTomorrow()
        assertEquals(ListenableWorker.Result.success(), runWorker())
        val shown = notifications.activeNotifications.map { it.notification.extras.getString("android.title") }
        assertTrue("avisos: $shown", shown.contains("Netflix se cobra mañana"))
    }

    private fun titles() = notifications.activeNotifications.map { it.notification.extras.getString("android.title") }

    @Test fun theSameReminderNeverRingsTwice() {
        seedChargeTomorrow()
        runWorker()
        runBlocking { container.reminderChecker.check() }
        runWorker()
        assertEquals(1, titles().count { it == "Netflix se cobra mañana" })
        // Aunque se borren los avisos de la barra, una nueva revisión no los vuelve a crear
        notifications.cancelAll()
        runBlocking { container.reminderChecker.check() }
        assertEquals(0, notifications.activeNotifications.size)
    }

    @Test fun movingTheChargeToALaterDateAfterItRangRemindsAgainForTheNewDateOnly() {
        seedChargeTomorrow()
        runBlocking { container.reminderChecker.check() }
        assertEquals(1, titles().count { it == "Netflix se cobra mañana" })
        notifications.cancelAll()

        // El usuario cambia la fecha: ahora cobra dentro de 2 días y quiere 3 días de antelación (el aviso ya toca)
        val later = LocalDate.now().plusDays(2)
        val saved = runBlocking { container.subscriptions.observeAll().first() }.single()
        runBlocking {
            container.subscriptions.save(saved.copy(startDate = later, priceHistory = listOf(PricePoint(later, 1399)), reminderDaysBefore = 3))
            container.reminderChecker.check()
        }
        rule.waitUntil(5_000) { titles() == listOf("Netflix se cobra en 2 días") }
        runBlocking { container.reminderChecker.check() }
        assertEquals(1, notifications.activeNotifications.size)
    }

    /** Copia con una suscripción cuyo cobro cae dentro de [days] días y que avisa con [lead] días de antelación (la hora de aviso es 00:00). */
    private fun backupWithNetflix(days: Long, lead: Int): com.trama.fynova.data.backup.BackupFile {
        val charge = LocalDate.now().plusDays(days)
        val sub = Subscription(0, "Netflix", null, charge, BillingPeriod.MONTHLY, listOf(PricePoint(charge, 1399)), reminderEnabled = true, reminderDaysBefore = lead)
        return com.trama.fynova.data.backup.BackupFile(
            version = com.trama.fynova.data.backup.BackupJson.CURRENT_VERSION,
            exportedAt = java.time.LocalDateTime.now(),
            settings = com.trama.fynova.domain.model.AppSettings().copy(remindersEnabled = true, reminderMinutes = 0),
            categories = emptyList(),
            paymentMethods = emptyList(),
            subscriptions = listOf(com.trama.fynova.data.backup.BackupSubscription(sub, null)),
        )
    }

    @Test fun aSubscriptionRestoredFromABackupRemindsLikeANewOne() {
        // El caso real: Netflix cobra dentro de 5 días y avisa 5 días antes; llega de una copia de seguridad
        runBlocking { container.backup.restore(backupWithNetflix(days = 5, lead = 5)) }
        runBlocking { container.runReminderCycle() }
        rule.waitUntil(10_000) { titles().contains("Netflix se cobra en 5 días") }
        assertEquals(1, titles().count { it == "Netflix se cobra en 5 días" })
    }

    @Test fun aSubscriptionImportedFromABackupRemindsLikeANewOne() {
        val file = backupWithNetflix(days = 5, lead = 5)
        runBlocking { container.backup.mergeImport(file) }
        runBlocking { container.runReminderCycle() }
        rule.waitUntil(10_000) { titles().contains("Netflix se cobra en 5 días") }
    }

    @Test fun changingTheLeadTimeAfterTheOldReminderRangMakesTheNewOneRing() {
        // Cobra dentro de 5 días con 1 de antelación: aún no toca. Se restaura así y no suena nada.
        runBlocking { container.backup.restore(backupWithNetflix(days = 5, lead = 1)) }
        runBlocking { container.runReminderCycle() }
        assertEquals(0, notifications.activeNotifications.size)
        // El usuario la cambia a «5 días antes»: ahora el aviso toca hoy y debe sonar
        val saved = runBlocking { container.subscriptions.observeAll().first() }.single()
        runBlocking { container.subscriptions.save(saved.copy(reminderDaysBefore = 5)) }
        runBlocking { container.runReminderCycle() }
        rule.waitUntil(10_000) { titles().contains("Netflix se cobra en 5 días") }
        // Y si luego vuelve a cambiar la antelación, el aviso antiguo se retira y no queda residual
        runBlocking { container.subscriptions.save(saved.copy(reminderDaysBefore = 1)) }
        runBlocking { container.runReminderCycle() }
        assertEquals(0, notifications.activeNotifications.size)
    }

    @Test fun workerStaysSilentWhenRemindersAreOffGlobally() {
        seedChargeTomorrow()
        runBlocking { container.settings.setRemindersEnabled(false) }
        runWorker()
        assertEquals(0, notifications.activeNotifications.size)
    }

    @Test fun workerStaysSilentForSubscriptionWithoutReminder() {
        seedChargeTomorrow(reminderEnabled = false)
        runWorker()
        assertEquals(0, notifications.activeNotifications.size)
    }

    @Test fun togglingRemindersSchedulesAndCancelsTheDailyWork() {
        val work = WorkManager.getInstance(context)
        fun states() = work.getWorkInfosForUniqueWork(ReminderScheduler.WORK_NAME).get().map { it.state }

        rule.waitUntil(10_000) { states().any { it == WorkInfo.State.ENQUEUED } }
        runBlocking { container.settings.setRemindersEnabled(false) }
        rule.waitUntil(10_000) { states().none { it == WorkInfo.State.ENQUEUED } }
        runBlocking { container.settings.setRemindersEnabled(true) }
        rule.waitUntil(10_000) { states().any { it == WorkInfo.State.ENQUEUED } }
    }

    @Test fun leadTimeChoiceInTheFormIsStoredOnTheSubscription() {
        rule.onNodeWithText("Añadir").performClick()
        rule.onNodeWithTag("name_field").performTextInput("Spotify")
        rule.onNodeWithTag("price_field").performTextInput("10,99")
        rule.onNodeWithTag("reminder_days_row").performScrollTo()
        rule.onNodeWithText("1 día antes").performClick()
        rule.onNodeWithText("3 días antes").performClick()
        rule.onNodeWithTag("save_button").performClick()

        rule.waitUntil(5_000) { runBlocking { container.subscriptions.observeAll().first().isNotEmpty() } }
        assertEquals(3, runBlocking { container.subscriptions.observeAll().first() }.single().reminderDaysBefore)
    }

    @Test fun defaultLeadTimeInSettingsIsSaved() {
        rule.onNodeWithText("Configuración").performClick()
        rule.waitUntil(5_000) { rule.onAllNodesWithTag("setting_reminder_days").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithTag("setting_reminder_days").performScrollTo()
        rule.onNodeWithText("1 día antes").performClick()
        rule.onNodeWithText("2 días antes").performClick()
        rule.waitUntil(5_000) { runBlocking { container.settings.settings.first() }.defaultReminderDaysBefore == 2 }
    }

    // --- Sin residuos, reintentos y alarma exacta ---

    private fun cycle() = runBlocking { container.runReminderCycle() }

    @Test fun deletingTheSubscriptionRemovesItsNotificationFromTheTray() {
        seedChargeTomorrow()
        cycle()
        assertEquals(1, titles().count { it == "Netflix se cobra mañana" })
        runBlocking { container.subscriptions.deleteAll() }
        cycle()
        assertEquals(0, notifications.activeNotifications.size)
    }

    @Test fun pausingOrMarkingAsPaidRemovesTheNotification() {
        seedChargeTomorrow()
        cycle()
        assertEquals(1, notifications.activeNotifications.size)
        val sub = runBlocking { container.subscriptions.observeAll().first() }.single()
        runBlocking { container.subscriptions.save(sub.copy(paidThrough = LocalDate.now().plusDays(1))) }
        cycle()
        assertEquals(0, notifications.activeNotifications.size)
    }

    @Test fun movingTheTimeLaterRetiresTheNotificationAndItRingsAgainAtTheNewTime() {
        // Solo tiene sentido si queda margen hasta las 23:59
        if (java.time.LocalTime.now().isAfter(java.time.LocalTime.of(23, 55))) return
        seedChargeTomorrow()
        runBlocking { container.settings.setDefaultReminderDays(1) }
        val saved = runBlocking { container.subscriptions.observeAll().first() }.single()
        // Antelación 0 y cobro hoy: el aviso toca hoy a la hora elegida
        val today = LocalDate.now()
        runBlocking { container.subscriptions.save(saved.copy(startDate = today, priceHistory = listOf(PricePoint(today, 1399)), reminderDaysBefore = 0)) }
        cycle()
        assertEquals(1, notifications.activeNotifications.size)
        // El usuario retrasa la hora a las 23:59: el aviso de las 00:00 ya no corresponde y se retira
        runBlocking { container.settings.setReminderMinutes(23 * 60 + 59) }
        cycle()
        assertEquals(0, notifications.activeNotifications.size)
        // Si vuelve a una hora ya pasada, suena de nuevo (el aviso nuevo es el de la hora nueva)
        runBlocking { container.settings.setReminderMinutes(0) }
        cycle()
        assertEquals(1, notifications.activeNotifications.size)
    }

    @Test fun aFailedDeliveryIsRetriedAndNotMarkedAsDelivered() {
        seedChargeTomorrow()
        // La propia app revisa tras guardar (a los ~0,8 s): se espera a que termine y se deja todo como al principio
        Thread.sleep(2_500)
        notifications.cancelAll()
        runBlocking { container.settings.replaceDeliveredReminders(emptySet()) }
        var attempts = 0
        val failing = com.trama.fynova.notifications.ReminderChecker(container.settings, container.subscriptions, container.clock, cancelStale = {}) { _, _, _ ->
            attempts++
            emptySet() // Android no aceptó mostrarlo
        }
        runBlocking { failing.check() }
        runBlocking { failing.check() }
        assertEquals(2, attempts) // se reintenta en cada revisión
        assertEquals(emptySet<String>(), runBlocking { container.settings.deliveredReminders() })
        // Y cuando ya funciona, se muestra una sola vez
        cycle()
        assertEquals(1, titles().count { it == "Netflix se cobra mañana" })
    }

    private fun alarmPendingIntent() = android.app.PendingIntent.getBroadcast(
        context, 4711,
        android.content.Intent(context, com.trama.fynova.notifications.ReminderReceiver::class.java).setAction(com.trama.fynova.notifications.ReminderReceiver.ACTION_ALARM),
        android.app.PendingIntent.FLAG_NO_CREATE or android.app.PendingIntent.FLAG_IMMUTABLE,
    )

    @Test fun anAlarmIsScheduledForTheNextPendingReminderAndRemovedWhenThereIsNone() {
        // Cobro dentro de 10 días con 1 de antelación: queda un aviso futuro
        runBlocking {
            val later = LocalDate.now().plusDays(10)
            container.subscriptions.save(Subscription(0, "Netflix", null, later, BillingPeriod.MONTHLY, listOf(PricePoint(later, 1399)), reminderDaysBefore = 1))
        }
        runBlocking { container.reminderAlarms.reschedule() }
        assertTrue("debería haber una alarma programada", alarmPendingIntent() != null)
        // Sin suscripciones no hay nada que avisar: la alarma se cancela
        runBlocking { container.subscriptions.deleteAll() }
        runBlocking { container.reminderAlarms.reschedule() }
        assertEquals(null, alarmPendingIntent())
        // Recordatorios desactivados: tampoco
        runBlocking {
            val later = LocalDate.now().plusDays(10)
            container.subscriptions.save(Subscription(0, "Netflix", null, later, BillingPeriod.MONTHLY, listOf(PricePoint(later, 1399)), reminderDaysBefore = 1))
            container.settings.setRemindersEnabled(false)
            container.reminderAlarms.reschedule()
        }
        assertEquals(null, alarmPendingIntent())
    }

    @Test fun theReceiverRunsTheCycleAndShowsWhatIsDue() {
        seedChargeTomorrow()
        context.sendBroadcast(
            android.content.Intent(context, com.trama.fynova.notifications.ReminderReceiver::class.java)
                .setAction(com.trama.fynova.notifications.ReminderReceiver.ACTION_ALARM).setPackage(context.packageName),
        )
        rule.waitUntil(10_000) { titles().contains("Netflix se cobra mañana") }
    }

    @Test fun theAlarmRingsAtTheChosenMinuteWithTheAppInTheBackground() {
        // Hora elegida: el minuto siguiente (si estamos a punto de cambiar de día, no se prueba)
        val target = java.time.LocalTime.now().plusMinutes(1)
        if (target.isBefore(java.time.LocalTime.of(0, 1)) || target.isAfter(java.time.LocalTime.of(23, 58))) return
        runBlocking {
            // Cobro dentro de 3 días con 3 de antelación: el aviso toca hoy, al minuto elegido
            val charge = LocalDate.now().plusDays(3)
            container.subscriptions.save(Subscription(0, "Netflix", null, charge, BillingPeriod.MONTHLY, listOf(PricePoint(charge, 1399)), reminderDaysBefore = 3))
            container.settings.setReminderMinutes(target.hour * 60 + target.minute)
        }
        rule.runOnUiThread { rule.activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
        cycle() // programa la alarma del minuto elegido; aún no toca
        assertEquals(0, notifications.activeNotifications.size)
        // Se deja que la alarma exacta haga sonar el aviso sin ninguna otra revisión
        rule.waitUntil(100_000) { titles().contains("Netflix se cobra en 3 días") }
    }
}
