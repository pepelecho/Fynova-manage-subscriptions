package com.trama.fynova

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.trama.fynova.domain.model.BillingPeriod
import com.trama.fynova.domain.model.PricePoint
import com.trama.fynova.domain.model.Subscription
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/** «Duplicar»: abre el formulario con los datos de la suscripción y crea una copia nueva sin tocar la original. */
@RunWith(AndroidJUnit4::class)
class DuplicateFlowTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private val container get() = (rule.activity.application as FynovaApp).container
    private val today = LocalDate.now()
    private val promoEnd = today.plusMonths(3)

    @Before fun seed() = runBlocking {
        rule.waitForUi()
        container.subscriptions.deleteAll()
        val start = today.minusMonths(1)
        container.subscriptions.save(
            Subscription(0, "Netflix", null, start, BillingPeriod.MONTHLY, listOf(PricePoint(start, 299)), notes = "Oferta", endDate = promoEnd),
        )
        Unit
    }

    @After fun clean() = runBlocking { container.subscriptions.deleteAll() }

    private fun all() = runBlocking { container.subscriptions.observeAll().first() }

    /** Captura de la pantalla real para revisar el diseño. */
    private fun screenshot(name: String) {
        Thread.sleep(400)
        val bitmap = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot() ?: return
        val dir = java.io.File(rule.activity.getExternalFilesDir(null), "previews").also { it.mkdirs() }
        java.io.File(dir, "$name.png").outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 90, it) }
    }

    private fun openDetailAndDuplicate() {
        rule.onNodeWithText("Mis suscripciones").performClick()
        rule.waitUntil(5_000) { rule.onAllNodesWithTag("subscription_row").fetchSemanticsNodes().isNotEmpty() }
        rule.onAllNodesWithTag("subscription_row")[0].performClick()
        rule.waitUntil(5_000) { rule.onAllNodesWithTag("duplicate_button").fetchSemanticsNodes().isNotEmpty() }
        screenshot("dup_1_detail")
        rule.onNodeWithTag("duplicate_button").performClick()
        rule.waitUntil(5_000) { rule.onAllNodesWithTag("name_field").fetchSemanticsNodes().isNotEmpty() }
        screenshot("dup_2_form")
    }

    @Test fun duplicateOpensThePrefilledFormAndSavingCreatesACopy() {
        openDetailAndDuplicate()
        // Datos copiados: nombre con sufijo, precio vigente y notas; la copia empieza donde acaba la original y no tiene fin
        rule.onNodeWithTag("name_field").assertTextContains("Netflix (copia)", substring = true)
        rule.onNodeWithTag("price_field").assertTextContains("2,99", substring = true)
        rule.onNodeWithTag("save_button").performClick()
        rule.waitUntil(5_000) { all().size == 2 }
        val copy = all().first { it.name == "Netflix (copia)" }
        val original = all().first { it.name == "Netflix" }
        assertEquals(promoEnd.plusDays(1), copy.startDate)
        assertNull(copy.endDate)
        assertEquals(299L, copy.priceOn(copy.startDate))
        assertEquals("Oferta", copy.notes)
        assertEquals(promoEnd, original.endDate) // la original no cambia
        // Tras guardar se abre el detalle de la copia
        rule.waitUntil(5_000) { rule.onAllNodesWithTag("duplicate_button").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Netflix (copia)", substring = true).assertIsDisplayed()
    }

    @Test fun editingTheCopyPriceMakesAPromoThenFullPricePair() {
        openDetailAndDuplicate()
        rule.onNodeWithTag("name_field").performTextReplacement("Netflix")
        rule.onNodeWithTag("price_field").performTextReplacement("9,99")
        rule.onNodeWithTag("save_button").performClick()
        rule.waitUntil(5_000) { all().size == 2 }
        val full = all().first { it.id != all().minOf { s -> s.id } }
        assertEquals(999L, full.priceOn(full.startDate))
        assertEquals(promoEnd.plusDays(1), full.startDate)
    }

    @Test fun cancellingTheDuplicateCreatesNothing() {
        openDetailAndDuplicate()
        androidx.test.espresso.Espresso.pressBack()
        rule.waitUntil(5_000) { rule.onAllNodesWithTag("duplicate_button").fetchSemanticsNodes().isNotEmpty() }
        assertEquals(1, all().size)
    }
}
