package com.trama.fynova

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Recorre el formulario real de punta a punta sobre la base de datos de la app. */
@RunWith(AndroidJUnit4::class)
class AddSubscriptionFlowTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private val container get() = (rule.activity.application as FynovaApp).container

    // Es la primera clase que se ejecuta tras instalar: la app aún puede estar arrancando.
    @Before fun appIsUp() {
        rule.waitUntil(10_000) { runCatching { rule.onAllNodesWithTagCount("name_field"); true }.getOrDefault(false) }
        rule.waitForIdle()
    }

    @Before fun clean() = runBlocking { container.subscriptions.deleteAll() }
    @After fun cleanUp() = runBlocking { container.subscriptions.deleteAll() }

    private fun openForm() {
        rule.onNodeWithText("Añadir").performClick()
        rule.onNodeWithTag("name_field").assertIsDisplayed()
    }

    @Test fun savingEmptyFormShowsValidationErrorsAndStoresNothing() {
        openForm()
        rule.onNodeWithTag("save_button").performClick()
        rule.onNodeWithText("Escribe un nombre").assertIsDisplayed()
        rule.onNodeWithText("Introduce un precio mayor que 0").assertIsDisplayed()
        assertEquals(0, runBlocking { container.subscriptions.observeAll().first().size })
    }

    @Test fun filledFormIsPersistedWithPriceAndHistory() {
        openForm()
        rule.onNodeWithTag("name_field").performTextInput("Netflix")
        rule.onNodeWithTag("provider_field").performTextInput("Netflix Inc.")
        rule.onNodeWithTag("price_field").performTextInput("13,99")
        rule.onNodeWithTag("save_button").performClick()

        rule.waitUntil(5_000) { runBlocking { container.subscriptions.observeAll().first().isNotEmpty() } }
        val saved = runBlocking { container.subscriptions.observeAll().first() }.single()
        assertEquals("Netflix", saved.name)
        assertEquals("Netflix Inc.", saved.provider)
        assertEquals(1399L, saved.priceOn(saved.startDate))
        assertEquals(1, saved.priceHistory.size)
        // Tras guardar se vuelve a la pantalla anterior (sin formulario).
        rule.waitUntil(5_000) { rule.onAllNodesWithTagCount("name_field") == 0 }
    }

    @Test fun customBillingPeriodFromTheFrequencyDialogIsStored() {
        openForm()
        rule.onNodeWithTag("name_field").performTextInput("Gimnasio")
        rule.onNodeWithTag("price_field").performTextInput("30")
        rule.onNodeWithText("Mensual").performClick()
        rule.onNodeWithText("Personalizado").performClick()
        rule.onNodeWithText("Frecuencia").assertIsDisplayed()
        rule.onNodeWithTag("custom_period_count").performTextReplacement("10")
        rule.onNodeWithTag("unit_DAY").performClick()
        rule.onNodeWithText("Se cobra cada 10 días").assertIsDisplayed()
        rule.onNodeWithTag("custom_period_confirm").performClick()
        rule.onNodeWithText("Cada 10 días").assertIsDisplayed()
        rule.onNodeWithTag("save_button").performClick()

        rule.waitUntil(5_000) { runBlocking { container.subscriptions.observeAll().first().isNotEmpty() } }
        val saved = runBlocking { container.subscriptions.observeAll().first() }.single()
        assertEquals(com.trama.fynova.domain.model.BillingPeriod(com.trama.fynova.domain.model.PeriodUnit.DAY, 10), saved.period)
    }

    @Test fun categoryIsChosenFromTheSearchableCatalogAndStored() {
        openForm()
        rule.onNodeWithTag("name_field").performTextInput("Smart-Fit")
        rule.onNodeWithTag("price_field").performTextInput("29,90")
        rule.onNodeWithTag("category_picker").performScrollTo().performClick()
        rule.onNodeWithTag("category_search").performTextInput("gimnas")
        rule.onNodeWithTag("category_gyms_sports_centers").performClick()
        // La hoja se cierra con una animación: hasta que desaparece, un toque iría a ella y no al botón de guardar.
        rule.waitUntil(5_000) { rule.onAllNodesWithTagCount("category_sheet") == 0 }
        rule.onNodeWithText("Gimnasios y centros deportivos").assertIsDisplayed()
        rule.onNodeWithTag("save_button").performClick()

        rule.waitUntil(5_000) { runBlocking { container.subscriptions.observeAll().first().isNotEmpty() } }
        val saved = runBlocking { container.subscriptions.observeAll().first() }.single()
        val category = runBlocking { container.categories.observeAll().first() }.single { it.id == saved.categoryId }
        assertEquals("gyms_sports_centers", category.key)
        assertEquals("Gyms & sports centers", category.name)
    }

    private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.onAllNodesWithTagCount(tag: String) =
        onAllNodes(androidx.compose.ui.test.hasTestTag(tag)).fetchSemanticsNodes().size
}
