package com.trama.fynova

import androidx.compose.ui.test.assertIsDisplayed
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
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/** Al cambiar el precio de una suscripción con pagos pasados, la app pregunta a qué pagos se aplica. */
@RunWith(AndroidJUnit4::class)
class EditPriceScopeTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private val container get() = (rule.activity.application as FynovaApp).container
    private val today = LocalDate.now()
    private val start = today.minusMonths(2)

    @Before fun seed() = runBlocking {
        rule.waitForUi()
        container.subscriptions.deleteAll()
        container.subscriptions.save(Subscription(0, "Netflix", null, start, BillingPeriod.MONTHLY, listOf(PricePoint(start, 499))))
        Unit
    }

    @After fun clean() = runBlocking { container.subscriptions.deleteAll() }

    private fun openEditAndChangePrice() {
        rule.onNodeWithText("Mis suscripciones").performClick()
        rule.waitUntil(5_000) { rule.onAllNodesWithTag("subscription_row").fetchSemanticsNodes().isNotEmpty() }
        rule.onAllNodesWithTag("subscription_row")[0].performClick()
        rule.waitUntil(5_000) { rule.onAllNodesWithTag("edit_button").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithTag("edit_button").performClick()
        rule.waitUntil(5_000) { rule.onAllNodesWithTag("price_field").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithTag("price_field").performTextReplacement("6,98")
        rule.onNodeWithTag("save_button").performClick()
        rule.onNodeWithTag("price_scope_dialog").assertIsDisplayed()
    }

    private fun stored() = runBlocking { container.subscriptions.observeAll().first().single() }

    @Test fun choosingAllChargesReplacesThePriceEverywhere() {
        openEditAndChangePrice()
        rule.onNodeWithTag("price_scope_all").performClick()
        rule.waitUntil(5_000) { stored().priceOn(start) == 698L }
        assertEquals(698L, stored().priceOn(today.plusMonths(1)))
    }

    @Test fun choosingUpcomingKeepsPastChargesAtTheOldPrice() {
        openEditAndChangePrice()
        rule.onNodeWithTag("price_scope_upcoming").performClick()
        rule.waitUntil(5_000) { stored().priceOn(today) == 698L }
        assertEquals(499L, stored().priceOn(start))
    }

    @Test fun cancellingTheQuestionSavesNothing() {
        openEditAndChangePrice()
        rule.onNodeWithTag("price_scope_cancel").performClick()
        assertEquals(499L, stored().priceOn(today))
    }
}
