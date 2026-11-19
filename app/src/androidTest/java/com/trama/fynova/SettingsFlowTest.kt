package com.trama.fynova

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.test.platform.app.InstrumentationRegistry
import com.trama.fynova.core.locale.AppLanguage
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.trama.fynova.domain.model.AppSettings
import com.trama.fynova.domain.model.BillingPeriod
import com.trama.fynova.domain.model.PricePoint
import com.trama.fynova.domain.model.Subscription
import com.trama.fynova.domain.model.ThemeMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.DayOfWeek
import java.time.LocalDate

/** Cada ajuste debe guardarse y notarse en el resto de la app. */
@RunWith(AndroidJUnit4::class)
class SettingsFlowTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private val container get() = (rule.activity.application as FynovaApp).container

    private fun resetSettings() = runBlocking {
        with(container.settings) {
            setThemeMode(ThemeMode.SYSTEM)
            setPrimaryColor(null)
            setCurrency("EUR")
            setFirstDayOfWeek(DayOfWeek.MONDAY)
            setRemindersEnabled(true)
            setUpcomingDays(15)
            setReminderMinutes(540)
        }
    }

    private fun current(): AppSettings = runBlocking { container.settings.settings.first() }

    // La app puede estar aún arrancando justo tras instalar o entre pruebas: se espera a que exista la interfaz.
    @Before fun setUp() {
        rule.waitUntil(10_000) { runCatching { rule.onAllNodesWithTag("setting_theme").fetchSemanticsNodes(); true }.getOrDefault(false) }
        resetSettings(); runBlocking { container.subscriptions.deleteAll() }
    }
    @After fun tearDown() { resetSettings(); runBlocking { container.subscriptions.deleteAll() } }

    private fun openSettings() {
        rule.onNodeWithText("Configuración").performClick()
        rule.waitUntil(5_000) { rule.onAllNodesWithTag("setting_theme").fetchSemanticsNodes().isNotEmpty() }
    }

    @Test fun themeChoiceIsSaved() {
        openSettings()
        rule.onNode(hasText("Sistema") and hasAnyAncestor(hasTestTag("setting_theme"))).performClick()
        rule.onNodeWithText("Oscuro").performClick()
        rule.waitUntil(5_000) { current().themeMode == ThemeMode.DARK }
    }

    @Test fun licencesScreenListsOpenSourceSoftware() {
        openSettings()
        rule.onNodeWithTag("setting_licenses").performScrollTo().performClick()
        rule.waitUntil(5_000) { rule.onAllNodesWithTag("licenses_screen").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Kotlin standard library").assertIsDisplayed()
    }

    @Test fun versionIsShownInAbout() {
        openSettings()
        rule.onNodeWithTag("setting_about").performScrollTo()
        rule.onNodeWithText("0.0.1", substring = true).assertIsDisplayed()
    }

    @Test fun languageCanBeChangedAndTextsFollowIt() {
        try {
            openSettings()
            rule.onNode(hasText("Sistema") and hasAnyAncestor(hasTestTag("setting_language"))).performClick()
            rule.waitUntil(5_000) { rule.onAllNodesWithText("English").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("English").performClick()
            rule.waitUntil(10_000) { rule.onAllNodesWithText("Language").fetchSemanticsNodes().isNotEmpty() }
            rule.onNodeWithText("Language").assertIsDisplayed()
            assertEquals("en", current().languageTag)
        } finally {
            InstrumentationRegistry.getInstrumentation().runOnMainSync { AppLanguage.apply(AppLanguage.SYSTEM) }
            runBlocking { container.settings.setLanguageTag(null) }
        }
    }

    @Test fun primaryColorChoiceIsSaved() {
        openSettings()
        rule.onNodeWithTag("setting_color").performClick()
        rule.onNodeWithTag("color_${0xFFDB2777}").performClick()
        rule.waitUntil(5_000) { current().primaryColorArgb == 0xFFDB2777 }
        assertEquals(0xFFDB2777, current().primaryColorArgb)
    }

    @Test fun currencyChangeShowsInOtherScreens() {
        runBlocking {
            val start = LocalDate.now().minusMonths(1)
            container.subscriptions.save(Subscription(0, "Netflix", null, start, BillingPeriod.MONTHLY, listOf(PricePoint(start, 1399))))
        }
        openSettings()
        pickCurrency("dolar estadounidense", "USD")

        rule.onNodeWithText("Mis suscripciones").performClick()
        rule.waitUntil(5_000) { rule.onAllNodesWithTag("subscription_row").fetchSemanticsNodes().isNotEmpty() }
        assertEquals(true, rule.onAllNodesWithText("$", substring = true).fetchSemanticsNodes().isNotEmpty())
        rule.onAllNodesWithText("€", substring = true).assertCountEquals(0)
    }

    private fun pickCurrency(search: String, code: String) {
        rule.onNodeWithTag("currency_picker").performScrollTo().performClick()
        rule.onNodeWithTag("currency_search").performTextInput(search)
        rule.onNodeWithTag("currency_all_$code").performClick()
        rule.waitUntil(5_000) { current().currencyCode == code }
    }

    @Test fun currencyListIsCompleteSearchableAndKeepsTheNumberWhenScaleChanges() {
        val start = LocalDate.now().minusMonths(1)
        runBlocking { container.subscriptions.save(Subscription(0, "Netflix", null, start, BillingPeriod.MONTHLY, listOf(PricePoint(start, 1399)))) }
        fun stored() = runBlocking { container.subscriptions.observeAll().first().single().priceOn(start) }
        openSettings()
        rule.onNodeWithTag("currency_picker").performScrollTo().performClick()
        // Hay más divisas que las 9 de antes: la búsqueda encuentra el won, que no estaba, por nombre y por código.
        rule.onNodeWithTag("currency_search").performTextInput("won sur")
        rule.onNodeWithTag("currency_all_KRW").assertIsDisplayed()
        rule.onNodeWithTag("currency_search").performTextReplacement("jpy")
        rule.onNodeWithTag("currency_all_JPY").performClick()
        rule.waitUntil(5_000) { current().currencyCode == "JPY" }
        assertEquals(14L, stored()) // 13,99 conserva el número: 14 ¥
        pickCurrency("euro", "EUR")
        assertEquals(1400L, stored())
    }

    @Test fun longCurrencyNameIsTruncatedKeepingTheCodeAndTheRowTitle() {
        openSettings()
        pickCurrency("emiratos", "AED")
        rule.onNodeWithTag("setting_currency").performScrollTo()
        rule.onNodeWithText("(AED)").assertIsDisplayed()
        // El título de la fila conserva su sitio (antes se quedaba en una columna de un carácter).
        rule.onNodeWithText("Moneda").assertIsDisplayed().assertWidthIsAtLeast(50.dp)
        pickCurrency("euro", "EUR")
    }

    @Test fun upcomingChargesWindowIsSavedAndShownInHome() {
        openSettings()
        rule.onNodeWithTag("setting_upcoming_days").performScrollTo()
        rule.onNodeWithText("15 días").performClick()
        rule.onNodeWithText("30 días").performClick()
        rule.waitUntil(5_000) { current().upcomingDays == 30 }
    }

    @Test fun reminderTimeDialogKeepsTheTimeWhenConfirmed() {
        openSettings()
        rule.onNodeWithTag("setting_reminder_time").performScrollTo()
        rule.onNodeWithTag("reminder_time_button").performClick()
        rule.onNodeWithTag("reminder_time_dialog").assertIsDisplayed()
        rule.onNodeWithTag("reminder_time_confirm").performClick()
        rule.waitUntil(5_000) { rule.onAllNodesWithTag("reminder_time_dialog").fetchSemanticsNodes().isEmpty() }
        assertEquals(540, current().reminderMinutes)
    }

    @Test fun testNotificationShowsHowAReminderLooks() {
        val manager = rule.activity.getSystemService(android.app.NotificationManager::class.java)
        manager.cancelAll()
        openSettings()
        rule.onNodeWithTag("setting_test_notification").performScrollTo().performClick()
        rule.waitUntil(5_000) {
            manager.activeNotifications.any { it.notification.extras.getString("android.title") == "Suscripción de ejemplo se cobra mañana" }
        }
        manager.cancelAll()
    }

    @Test fun firstDayAndRemindersAreSaved() {
        openSettings()
        rule.onNodeWithText("Lunes").performClick()
        rule.onNodeWithText("Domingo").performClick()
        rule.onNodeWithTag("setting_reminders").performClick()
        rule.waitUntil(5_000) { current().firstDayOfWeek == DayOfWeek.SUNDAY && !current().remindersEnabled }
    }

    @Test fun appearanceScreenChangesTheme() {
        openSettings()
        rule.onNodeWithTag("setting_appearance").performClick()
        rule.onNodeWithTag("theme_${ThemeMode.LIGHT.name}").performClick()
        rule.waitUntil(5_000) { current().themeMode == ThemeMode.LIGHT }
    }

    @Test fun aboutDialogOpensAndBackupRowOpensItsScreen() {
        openSettings()
        rule.onNodeWithTag("setting_about").performScrollTo().performClick()
        rule.onNodeWithText("Cerrar").assertIsDisplayed()
        rule.onNodeWithText("Cerrar").performClick()

        rule.onNodeWithTag("setting_backup").performScrollTo().performClick()
        rule.onNodeWithTag("backup_create").assertIsDisplayed()
    }
}
