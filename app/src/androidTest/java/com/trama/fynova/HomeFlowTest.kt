package com.trama.fynova

import androidx.compose.ui.test.assertContentDescriptionContains
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.unit.height
import org.junit.Assert.assertEquals
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.trama.fynova.core.designsystem.CategoryCatalog
import com.trama.fynova.core.designsystem.displayName
import com.trama.fynova.domain.model.BillingPeriod
import com.trama.fynova.domain.model.PricePoint
import com.trama.fynova.domain.model.StatusChange
import com.trama.fynova.domain.model.Subscription
import com.trama.fynova.domain.model.SubscriptionStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/** Inicio calculado con datos reales: resumen, categorías, próximos cobros, accesos rápidos e historial. */
@RunWith(AndroidJUnit4::class)
class HomeFlowTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    @Before fun uiIsUp() = rule.waitForUi()

    private val container get() = (rule.activity.application as FynovaApp).container
    private val today = LocalDate.now()
    private lateinit var categoryNames: List<String>

    private fun sub(name: String, price: Long, period: BillingPeriod, categoryId: Long?, statuses: List<StatusChange> = emptyList()): Subscription {
        val start = today.minusMonths(3)
        return Subscription(0, name, categoryId, start, period, listOf(PricePoint(start, price)), statuses)
    }

    private fun seed() = runBlocking {
        container.settings.setUpcomingDays(365) // la ventana por defecto (15 días) no abarcaría los tres cobros de la prueba
        container.subscriptions.deleteAll()
        // Las categorías del catálogo se crean al usarlas; aquí se usan dos como lo haría el selector.
        val categories = listOf("streaming", "productivity_office").map { key ->
            val id = with(CategoryCatalog) { container.categories.findOrCreate(CategoryCatalog.find(key)!!.toCategory()) }
            container.categories.observeAll().first().first { it.id == id }
        }
        // El nombre que ve el usuario sale de la clave y se traduce; se compara con el texto del idioma actual.
        categoryNames = categories.map { it.displayName(rule.activity) }
        container.subscriptions.save(sub("Netflix", 1399, BillingPeriod.MONTHLY, categories[0].id))
        container.subscriptions.save(sub("Spotify", 1099, BillingPeriod.MONTHLY, categories[0].id))
        container.subscriptions.save(sub("Google One", 2999, BillingPeriod.YEARLY, categories[1].id))
        container.subscriptions.save(sub("Disney+", 899, BillingPeriod.MONTHLY, null, listOf(StatusChange(today.minusDays(10), SubscriptionStatus.PAUSED))))
        Unit
    }

    @Before fun clean() = runBlocking { container.subscriptions.deleteAll() }
    @After fun cleanUp() = runBlocking { container.subscriptions.deleteAll(); container.settings.setUpcomingDays(15) }

    @Test fun emptyStateInvitesToAddFirstSubscription() {
        rule.onNodeWithText("Empieza añadiendo tu primera suscripción").assertIsDisplayed()
        rule.onNodeWithTag("home_add_button").performClick()
        rule.onNodeWithTag("name_field").assertIsDisplayed()
    }

    @Test fun summaryAndChartsReflectRealCharges() {
        seed()
        rule.waitUntil(5_000) { rule.onAllNodesWithTag("monthly_total").fetchSemanticsNodes().isNotEmpty() }
        // Gasto mensual total = cobros reales de este mes: 13,99 + 10,99 (la anual no cae este mes; la pausada no cuenta).
        rule.onNodeWithTag("monthly_total").assertIsDisplayed()
        rule.onNodeWithTag("monthly_total").assertTextContains("24,98", substring = true)
        // Los dos cobros de hoy ya cuentan como pagados y no queda nada pendiente
        rule.onNodeWithTag("paid_tag").assertTextContains("24,98", substring = true)
        rule.onNodeWithTag("pending_tag").assertTextContains("0,00", substring = true)
        // Gasto anual estimado: todos los cobros de los próximos 12 meses
        rule.onNodeWithText("329,75", substring = true).assertIsDisplayed()
        rule.onNodeWithText("Evolución del gasto").assertIsDisplayed()

        rule.onNodeWithTag("home_list").performScrollToNode(hasText(categoryNames[0]))
        rule.onNodeWithText(categoryNames[0]).assertIsDisplayed()
        rule.onNodeWithTag("home_list").performScrollToNode(hasTestTag("upcoming_row"))
        rule.onAllNodesWithTag("upcoming_row").assertCountEquals(3)
    }

    @Test fun quickTilesOpenFilteredListAndHistory() {
        seed()
        rule.waitUntil(5_000) { rule.onAllNodesWithTag("tile_paused").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithTag("tile_paused").performClick()
        rule.waitUntil(5_000) { rule.onAllNodesWithTag("subscription_row").fetchSemanticsNodes().isNotEmpty() }
        rule.onAllNodesWithTag("subscription_row").assertCountEquals(1)
        rule.onNodeWithText("Disney+").assertIsDisplayed()

        rule.onNodeWithText("Inicio").performClick()
        rule.waitUntil(5_000) { rule.onAllNodesWithTag("tile_history").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithTag("tile_history").performClick()
        rule.waitUntil(5_000) { rule.onAllNodesWithTag("history_row").fetchSemanticsNodes().isNotEmpty() }
    }

    @Test fun bellTogglesRemindersAndHistoryTileHasTheSameHeightAsTheOthers() {
        seed()
        rule.waitUntil(5_000) { rule.onAllNodesWithTag("bell_button").fetchSemanticsNodes().isNotEmpty() }
        fun enabled() = runBlocking { container.settings.settings.first() }.remindersEnabled
        assertEquals(true, enabled())
        rule.onNodeWithTag("bell_button").assertContentDescriptionContains("Recordatorios activados", substring = true)
        rule.onNodeWithTag("bell_button").performClick()
        rule.waitUntil(5_000) { !enabled() }
        rule.onNodeWithTag("bell_button").assertContentDescriptionContains("Recordatorios desactivados", substring = true)
        rule.onNodeWithTag("bell_button").performClick()
        rule.waitUntil(5_000) { enabled() }

        rule.waitUntil(5_000) { rule.onAllNodesWithTag("tile_paused").fetchSemanticsNodes().isNotEmpty() }
        val height = rule.onNodeWithTag("tile_paused").getUnclippedBoundsInRoot().height
        rule.onNodeWithTag("tile_active").assertHeightIsEqualTo(height)
        rule.onNodeWithTag("tile_history").assertHeightIsEqualTo(height)
    }

    @Test fun seeAllOpensTheCalendarInListView() {
        seed()
        rule.waitUntil(5_000) { rule.onAllNodesWithTag("monthly_total").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithTag("home_list").performScrollToNode(hasText("Ver todos"))
        rule.onNodeWithText("Ver todos").performClick()
        rule.waitUntil(5_000) { rule.onAllNodesWithTag("charge_line").fetchSemanticsNodes().isNotEmpty() }
    }
}
