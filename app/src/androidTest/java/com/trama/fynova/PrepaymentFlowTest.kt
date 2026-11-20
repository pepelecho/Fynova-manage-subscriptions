package com.trama.fynova

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.trama.fynova.domain.model.BillingPeriod
import com.trama.fynova.domain.model.PricePoint
import com.trama.fynova.domain.model.Subscription
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/** «Marcar como pagado»: diálogo con meses, resumen de lo que se marca y marca visible en Detalle. */
@RunWith(AndroidJUnit4::class)
class PrepaymentFlowTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private val container get() = (rule.activity.application as FynovaApp).container
    private val today = LocalDate.now()

    @Before fun seed() = runBlocking {
        rule.waitForUi()
        container.subscriptions.deleteAll()
        val start = today.minusMonths(2).plusDays(3)
        container.subscriptions.save(Subscription(0, "Netflix", null, start, BillingPeriod.MONTHLY, listOf(PricePoint(start, 1399))))
        Unit
    }

    @After fun clean() = runBlocking { container.subscriptions.deleteAll() }

    /** Captura de la pantalla real (incluidos los diálogos) para revisar el diseño. */
    private fun screenshot(name: String) {
        val bitmap = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot() ?: return
        val dir = java.io.File(rule.activity.getExternalFilesDir(null), "previews").also { it.mkdirs() }
        java.io.File(dir, "$name.png").outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun stored() = runBlocking { container.subscriptions.observeAll().first().single() }

    private fun openDetail() {
        rule.onNodeWithText("Mis suscripciones").performClick()
        rule.waitUntil(5_000) { rule.onAllNodesWithTag("subscription_row").fetchSemanticsNodes().isNotEmpty() }
        rule.onAllNodesWithTag("subscription_row")[0].performClick()
        rule.waitUntil(5_000) { rule.onAllNodesWithTag("mark_paid_button").fetchSemanticsNodes().isNotEmpty() }
    }

    @Test fun markingThreeMonthsStoresThePaidThroughDateAndCanBeRemoved() {
        openDetail()
        rule.onNodeWithTag("mark_paid_button").performClick()
        rule.onNodeWithTag("prepay_dialog").assertIsDisplayed()
        rule.onNodeWithTag("prepay_quick_3").performClick()
        rule.onNodeWithTag("prepay_months").assertTextContains("3", substring = true)
        rule.onNodeWithTag("prepay_summary").assertTextContains("3", substring = true)
        screenshot("prepay_dialog")
        rule.onNodeWithTag("prepay_confirm").performClick()
        rule.waitUntil(5_000) { stored().paidThrough != null }
        val through = stored().paidThrough!!
        assertEquals(true, through > today)
        // En Detalle aparece «Pagado hasta» y la opción de quitar la marca
        rule.onNodeWithText("Pagado hasta").assertIsDisplayed()
        rule.onNodeWithTag("clear_paid_button").performClick()
        rule.waitUntil(5_000) { stored().paidThrough == null }
        assertNull(stored().paidThrough)
    }

    @Test fun plusAndMinusChangeTheMonthsAndCancelStoresNothing() {
        openDetail()
        rule.onNodeWithTag("mark_paid_button").performClick()
        rule.onNodeWithTag("prepay_plus").performClick()
        rule.onNodeWithTag("prepay_plus").performClick()
        rule.onNodeWithTag("prepay_months").assertTextContains("3", substring = true)
        rule.onNodeWithTag("prepay_minus").performClick()
        rule.onNodeWithTag("prepay_months").assertTextContains("2", substring = true)
        rule.onNodeWithTag("prepay_cancel").performClick()
        assertNull(stored().paidThrough)
        assertNotNull(stored())
    }
}
