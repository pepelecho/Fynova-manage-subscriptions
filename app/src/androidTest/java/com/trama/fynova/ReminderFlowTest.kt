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
        rule.waitUntil(10_000) { runCatching { rule.onAllNodesWithTag("home_list").fetchSemanticsNodes(); true }.getOrDefault(false) }
    }

    @Before fun setUp() = runBlocking {
        container.subscriptions.deleteAll()
        container.settings.setRemindersEnabled(true)
        container.settings.setDefaultReminderDays(1)
        container.settings.setReminderMinutes(0) // 00:00: el momento del aviso de hoy ya ha llegado a cualquier hora del día
        container.settings.replaceDeliveredReminders(emptySet())
        container.settings.setReminderBaselineDone(true)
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

    @Test fun firstCheckAfterInstallOnlyMarksOverdueRemindersWithoutRinging() {
        runBlocking { container.settings.setReminderBaselineDone(false) }
        seedChargeTomorrow()
        runBlocking { container.reminderChecker.check() }
        assertEquals(0, notifications.activeNotifications.size)
        assertEquals(true, runBlocking { container.settings.reminderBaselineDone() })
        // Y ya no avisa después de lo que marcó
        runBlocking { container.reminderChecker.check() }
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
}
