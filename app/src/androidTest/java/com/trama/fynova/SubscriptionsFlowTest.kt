package com.trama.fynova

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.trama.fynova.domain.model.BillingPeriod
import com.trama.fynova.domain.model.PricePoint
import com.trama.fynova.domain.model.StatusChange
import com.trama.fynova.domain.model.Subscription
import com.trama.fynova.domain.model.SubscriptionStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/** Mis suscripciones con datos reales de la base de datos: resumen, filtros, búsqueda, detalle y borrado. */
@RunWith(AndroidJUnit4::class)
class SubscriptionsFlowTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    @Before fun uiIsUp() = rule.waitForUi()

    private val container get() = (rule.activity.application as FynovaApp).container
    private val today = LocalDate.now()

    private fun sub(name: String, price: Long, period: BillingPeriod, statuses: List<StatusChange> = emptyList()): Subscription {
        val start = today.minusMonths(3)
        return Subscription(0, name, null, start, period, listOf(PricePoint(start, price)), statuses, provider = "$name Inc.")
    }

    @Before fun seed() = runBlocking {
        container.subscriptions.deleteAll()
        container.subscriptions.save(sub("Netflix", 1399, BillingPeriod.MONTHLY))
        container.subscriptions.save(sub("Spotify", 1099, BillingPeriod.MONTHLY))
        container.subscriptions.save(sub("Google One", 2999, BillingPeriod.YEARLY))
        container.subscriptions.save(sub("Disney+", 899, BillingPeriod.MONTHLY, listOf(StatusChange(today.minusDays(10), SubscriptionStatus.PAUSED))))
        Unit
    }

    @After fun clean() = runBlocking { container.subscriptions.deleteAll() }

    private fun rows() = rule.onAllNodesWithTag("subscription_row")

    private fun openList() {
        rule.onNodeWithText("Mis suscripciones").performClick()
        rule.waitUntil(5_000) { rows().fetchSemanticsNodes().isNotEmpty() }
    }

    private fun namesInOrder() = (0 until rows().fetchSemanticsNodes().size).map { i ->
        listOf("Netflix", "Spotify", "Google One", "Disney+").first { name -> runCatching { rows()[i].assertTextContains(name, substring = true) }.isSuccess }
    }

    private fun sortBy(option: String) {
        rule.onNodeWithContentDescription("Filtros").performClick()
        rule.onNodeWithText(option).performClick()
        rule.waitForIdle()
    }

    @Test fun sortOptionsOrderTheListByNameAndPriceBothWays() {
        openList()
        sortBy("Nombre (A-Z)")
        assertEquals(listOf("Disney+", "Google One", "Netflix", "Spotify"), namesInOrder())
        sortBy("Nombre (Z-A)")
        assertEquals(listOf("Spotify", "Netflix", "Google One", "Disney+"), namesInOrder())
        // Precio en equivalente mensual: Google One (anual) 2,50 < Disney+ 8,99 < Spotify 10,99 < Netflix 13,99
        sortBy("Precio (menor a mayor)")
        assertEquals(listOf("Google One", "Disney+", "Spotify", "Netflix"), namesInOrder())
        sortBy("Precio (mayor a menor)")
        assertEquals(listOf("Netflix", "Spotify", "Disney+", "Google One"), namesInOrder())
        sortBy("Próximo cobro")
        assertEquals(4, namesInOrder().size)
    }

    @Test fun summaryShowsPaidThisMonthAndRealYearlyTotal() {
        openList()
        rows().assertCountEquals(4)
        // «Gastado este mes»: lo cobrado hasta hoy (13,99 + 10,99); la pausada no cuenta ni la anual, que no cae este mes.
        rule.onNodeWithText("Gastado este mes").assertIsDisplayed()
        rule.onNodeWithText("24,98", substring = true).assertIsDisplayed()
        // Gasto anual estimado: todos los cobros de los próximos 12 meses (12 x 13,99 + 12 x 10,99 + 29,99)
        rule.onNodeWithText("329,75", substring = true).assertIsDisplayed()
        rule.onNodeWithText("3 suscripciones").assertIsDisplayed()
        rule.onNodeWithText("Todas (4)").assertIsDisplayed()
        rule.onNodeWithText("Activas (3)").assertIsDisplayed()
        rule.onNodeWithText("Pausadas (1)").assertIsDisplayed()
    }

    @Test fun filterAndSearchNarrowTheList() {
        openList()
        rule.onNodeWithText("Pausadas (1)").performClick()
        rows().assertCountEquals(1)
        rule.onNodeWithText("Disney+").assertIsDisplayed()

        rule.onNodeWithText("Todas (4)").performClick()
        rule.onNodeWithTag("search_button").performClick()
        rule.onNodeWithTag("search_field").performTextInput("spot")
        rows().assertCountEquals(1)
        rule.onNodeWithText("Spotify").assertIsDisplayed()
    }

    @Test fun detailAllowsPausingAndDeleting() {
        openList()
        rule.onNodeWithTag("search_button").performClick()
        rule.onNodeWithTag("search_field").performTextInput("netflix")
        rows()[0].performClick()

        rule.onNodeWithTag("pause_button").performClick()
        rule.waitUntil(5_000) { rule.onAllNodesWithTag("resume_button").fetchSemanticsNodes().isNotEmpty() }
        val paused = runBlocking { container.subscriptions.observeAll().first() }.single { it.name == "Netflix" }
        assertEquals(SubscriptionStatus.PAUSED, paused.statusOn(today))

        rule.onNodeWithTag("delete_button").performClick()
        rule.onNodeWithTag("confirm_delete").performClick()
        rule.waitUntil(5_000) { rule.onAllNodes(hasTestTag("subscription_list")).fetchSemanticsNodes().isNotEmpty() }
        val names = runBlocking { container.subscriptions.observeAll().first() }.map { it.name }
        assertEquals(listOf("Disney+", "Google One", "Spotify"), names.sorted())
    }
}
