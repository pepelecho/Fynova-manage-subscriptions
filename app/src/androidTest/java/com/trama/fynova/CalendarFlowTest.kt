package com.trama.fynova

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.printToString
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.trama.fynova.domain.model.BillingPeriod
import com.trama.fynova.domain.model.PricePoint
import com.trama.fynova.domain.model.Subscription
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/** Calendario con cobros calculados a partir de las suscripciones reales. */
@RunWith(AndroidJUnit4::class)
class CalendarFlowTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    @Before fun uiIsUp() = rule.waitForUi()

    private val container get() = (rule.activity.application as FynovaApp).container
    private val today = LocalDate.now()

    /** Suscripción mensual cuyo día de cobro coincide con hoy (empezó hace 2 meses). */
    @Before fun seed() = runBlocking {
        container.subscriptions.deleteAll()
        val start = today.minusMonths(2)
        container.subscriptions.save(Subscription(0, "Netflix", null, start, BillingPeriod.MONTHLY, listOf(PricePoint(start, 1399))))
        Unit
    }

    @After fun clean() = runBlocking { container.subscriptions.deleteAll() }

    private fun openCalendar() {
        rule.onNodeWithText("Calendario").performClick()
        rule.waitUntil(5_000) { rule.onAllNodesWithTag("month_summary").fetchSemanticsNodes().isNotEmpty() }
    }

    @Test fun todayIsSelectedAndShowsItsCharges() {
        openCalendar()
        rule.onNodeWithTag("month_summary").assertTextContains("Este mes", substring = true)
        rule.onNodeWithTag("month_summary").assertTextContains("1 suscripción", substring = true)
        rule.onNodeWithTag("month_summary").assertTextContains("13,99", substring = true)
        // Al pulsar un día con cobros se abre un cuadro flotante con sus suscripciones
        rule.onNodeWithTag("day_$today").performClick()
        rule.onNodeWithTag("day_dialog").assertIsDisplayed()
        rule.onNode(hasText("Netflix") and hasAnyAncestor(hasTestTag("day_dialog"))).assertIsDisplayed()
        rule.onNodeWithTag("day_dialog_close").performClick()
        rule.onAllNodesWithTag("day_dialog").assertCountEquals(0)
    }

    @Test fun cellsShowMiniIconsAndAPlusCircleWithThreeOrMore() {
        runBlocking {
            val start = today.minusMonths(2)
            container.subscriptions.save(Subscription(0, "Spotify", null, start, BillingPeriod.MONTHLY, listOf(PricePoint(start, 1099))))
            container.subscriptions.save(Subscription(0, "Disney", null, start, BillingPeriod.MONTHLY, listOf(PricePoint(start, 899))))
            container.subscriptions.save(Subscription(0, "Gimnasio", null, start, BillingPeriod.MONTHLY, listOf(PricePoint(start, 3000))))
        }
        openCalendar()
        // 4 cobros hoy: se ven dos iconos y un círculo «+2»
        rule.onNode(hasText("+2") and hasAnyAncestor(hasTestTag("day_$today")), useUnmergedTree = true).assertExists()
        rule.onNodeWithTag("day_$today").performClick()
        rule.onNodeWithTag("day_dialog").assertIsDisplayed()
        rule.onAllNodesWithTag("charge_line").assertCountEquals(4) // todas, también las que no caben en la celda
    }

    @Test fun monthBarsScrollOnTheirOwnAndOnlyTappingOneMovesTheCalendar() {
        openCalendar()
        rule.onNodeWithTag("calendar_list").performScrollToNode(hasTestTag("month_strip"))
        // Deslizar las barras hasta un mes lejano no cambia el mes del calendario
        val far = java.time.YearMonth.from(today).plusMonths(20)
        rule.onNodeWithTag("month_strip").performScrollToNode(hasTestTag("strip_$far"))
        rule.onNodeWithTag("month_summary").assertTextContains("Este mes", substring = true)
        // Pulsar una barra sí mueve el calendario a ese mes
        rule.onNodeWithTag("strip_$far").performClick()
        rule.onNode(hasTestTag("month_summary") and !hasText("Este mes", substring = true)).assertExists()
    }

    @Test fun tappingAMonthBarDoesNotMoveTheStripOnScreen() {
        openCalendar()
        rule.onNodeWithTag("calendar_list").performScrollToNode(hasTestTag("month_strip"))
        rule.waitForIdle()
        fun top() = rule.onNodeWithTag("month_strip").fetchSemanticsNode().boundsInRoot.top
        val start = top()
        val tops = mutableListOf(start)
        for (back in 1L..3L) {
            rule.onNodeWithTag("strip_${java.time.YearMonth.now().minusMonths(back)}").performClick()
            rule.waitForIdle()
            Thread.sleep(300)
            rule.waitForIdle()
            tops += top()
        }
        org.junit.Assert.assertTrue("La tira se movió: $tops", tops.all { kotlin.math.abs(it - start) < 2f })
    }

    @Test fun seeAllOpensTheListFromTheTop() {
        openCalendar()
        rule.onNodeWithTag("calendar_list").performScrollToNode(hasText("Ver todos"))
        rule.onNodeWithText("Ver todos").performClick()
        rule.waitForIdle()
        // La vista de lista empieza arriba: se ve el selector Calendario/Lista
        try { rule.onNodeWithTag("mode_list").assertIsDisplayed() } catch (e: AssertionError) { throw AssertionError(e.message + " | " + rule.onNodeWithTag("calendar_list").printToString(3000)) }
    }

    @Test fun tappingADayWithoutChargesDoesNotOpenTheDialog() {
        openCalendar()
        // Un día del mes actual sin cobro (el cobro cae en el día de hoy).
        val empty = if (today.dayOfMonth == 1) today.plusDays(1) else today.withDayOfMonth(1)
        rule.onNodeWithTag("day_$empty").performClick()
        rule.onAllNodesWithTag("day_dialog").assertCountEquals(0)
    }

    @Test fun monthNavigationAndListMode() {
        openCalendar()
        rule.onNodeWithTag("next_month").performClick()
        rule.onNodeWithTag("month_summary").assertTextContains("13,99", substring = true)
        rule.onNodeWithTag("mode_list").performClick()
        rule.onAllNodesWithTag("charge_line").assertCountEquals(1)

        // Hace 3 meses la suscripción aún no existía.
        repeat(4) { rule.onNodeWithTag("prev_month").performClick() }
        rule.onNodeWithText("Sin cobros este mes").assertIsDisplayed()
    }

    @Test fun monthPickerJumpsToChosenMonth() {
        openCalendar()
        rule.onNodeWithTag("month_title").performClick()
        rule.onNodeWithTag("pick_month_1").performClick()
        rule.onNodeWithTag("month_title").assertTextContains("Enero", substring = true)
    }

    @Test fun todayButtonReturnsToCurrentMonth() {
        openCalendar()
        rule.onNodeWithTag("next_month").performClick()
        rule.onNodeWithTag("today_chip").performClick()
        rule.onNodeWithTag("month_summary").assertTextContains("Este mes", substring = true)
    }

    @Test fun swipingTheGridChangesMonth() {
        openCalendar()
        rule.onNodeWithTag("month_grid").performTouchInput { swipeLeft() }
        rule.onNodeWithTag("month_summary").assertTextContains("13,99", substring = true) // mes siguiente: ya no es "Este mes"
        rule.onNodeWithTag("today_chip").performClick()
        rule.onNodeWithTag("month_summary").assertTextContains("Este mes", substring = true)
        rule.onNodeWithTag("month_grid").performTouchInput { swipeRight() }
        rule.onNode(hasTestTag("month_summary") and !hasText("Este mes", substring = true)).assertExists()
    }
}
