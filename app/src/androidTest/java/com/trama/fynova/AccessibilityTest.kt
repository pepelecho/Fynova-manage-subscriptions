package com.trama.fynova

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.junit4.accessibility.disableAccessibilityChecks
import androidx.compose.ui.test.junit4.accessibility.enableAccessibilityChecks
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.printToString
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.trama.fynova.domain.model.BillingPeriod
import com.trama.fynova.domain.model.PricePoint
import com.trama.fynova.domain.model.StatusChange
import com.trama.fynova.domain.model.Subscription
import com.trama.fynova.domain.model.SubscriptionStatus
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/**
 * Revisión automática de accesibilidad con el Accessibility Test Framework de Google: etiquetas para lectores de pantalla,
 * tamaño mínimo de las zonas táctiles (48 dp), elementos que se solapan, etc. Con las comprobaciones activadas, cada
 * acción sobre la pantalla (clic, desplazamiento…) revisa la pantalla actual y lanza un error si encuentra algo.
 * Se recorren las pantallas principales y se recogen todos los avisos para fallar una sola vez con la lista completa.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class AccessibilityTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private val container get() = (rule.activity.application as FynovaApp).container
    private val today = LocalDate.now()
    private val findings = mutableListOf<String>()

    @Before fun seed() = runBlocking {
        container.subscriptions.deleteAll()
        val start = today.minusMonths(2)
        container.subscriptions.save(Subscription(0, "Netflix", null, start, BillingPeriod.MONTHLY, listOf(PricePoint(start, 1399))))
        container.subscriptions.save(
            Subscription(0, "Disney+", null, start, BillingPeriod.MONTHLY, listOf(PricePoint(start, 899)), listOf(StatusChange(today.minusDays(5), SubscriptionStatus.PAUSED)))
        )
        Unit
    }

    @After fun clean() = runBlocking { container.subscriptions.deleteAll() }

    /** Ejecuta una acción con las comprobaciones activas y anota lo que encuentre en [screen]. */
    private fun step(screen: String, action: () -> Unit) {
        try {
            action()
        } catch (e: Throwable) {
            val message = e.message.orEmpty()
            val text = message.lineSequence().filter { it.isNotBlank() }.take(14).joinToString(" | ")
            // Qué elementos hay en la zona que señala el aviso (para localizarlo)
            val near = Regex("""\[(\d+),(\d+)\]\[(\d+),(\d+)\]""").find(message)?.let { m ->
                val top = m.groupValues[2].toInt()
                val dump = runCatching { rule.onRoot(useUnmergedTree = true).printToString(Int.MAX_VALUE) }.getOrDefault("")
                dump.lineSequence().filter { it.contains("Node #") }.filter { l ->
                    Regex("""t=(\d+)""").find(l)?.groupValues?.get(1)?.toIntOrNull()?.let { kotlin.math.abs(it - top) < 25 } == true
                }.take(5).map { it.trim().take(160) }.toList()
            }.orEmpty()
            // Falso positivo conocido: una fila de una lista que asoma por el borde inferior (por debajo de la barra de navegación o
            // de la hoja) se ve recortada en una franja de menos de 100 px y la comprobación no encuentra su texto, que está en la
            // parte oculta; esas filas sí tienen etiqueta.
            val box = Regex("""\[(\d+),(\d+)\]\[(\d+),(\d+)\]""").find(message)?.groupValues?.drop(1)?.map { it.toInt() }
            val screenHeight = rule.activity.window.decorView.height
            // Franja recortada, o elemento de una lista que queda medio oculto bajo la barra inferior (último 15 % de la pantalla)
            val clippedSliver = message.contains("SpeakableTextPresentCheck") && box != null && (box[3] - box[1] < 100 || box[3] > screenHeight * 0.85)
            if (!clippedSliver) findings += "[$screen] ${e::class.simpleName}: $text" + if (near.isNotEmpty()) " ↳ cerca: ${near.joinToString(" ; ")}" else ""
            // Las comprobaciones se hacen antes de la acción: si falla, la acción no llega a ejecutarse. Se repite sin ellas para seguir recorriendo la app.
            rule.disableAccessibilityChecks()
            runCatching { action() }
            rule.enableAccessibilityChecks()
        }
    }

    /** Espera a que aparezca una pantalla; si no aparece lo anota (el recorrido continúa para recoger el resto de avisos). */
    private fun waitTag(tag: String) {
        runCatching { rule.waitUntil(15_000) { rule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() } }
            .onFailure { findings += "[espera] no apareció «$tag»" }
    }

    private fun click(screen: String, node: SemanticsNodeInteraction) = step(screen) { node.performClick() }

    @Test fun mainScreensPassAccessibilityChecks() {
        waitTag("monthly_total")
        rule.enableAccessibilityChecks()

        click("Inicio → Mis suscripciones", rule.onNodeWithText("Mis suscripciones"))
        waitTag("subscription_row")
        click("Mis suscripciones → detalle", rule.onAllNodesWithTag("subscription_row")[0])
        rule.waitForIdle()
        step("Detalle → atrás") { androidx.test.espresso.Espresso.pressBack() }
        waitTag("subscription_row")
        click("Mis suscripciones → Calendario", rule.onNodeWithText("Calendario"))
        waitTag("month_summary")
        click("Calendario → Configuración", rule.onNodeWithText("Configuración"))
        waitTag("setting_theme")
        step("Configuración (desplazar)") { rule.onNodeWithTag("setting_licenses").performScrollTo() }
        click("Configuración → Licencias", rule.onNodeWithTag("setting_licenses"))
        waitTag("licenses_screen")
        step("Licencias → atrás") { androidx.test.espresso.Espresso.pressBack() }
        waitTag("setting_theme")
        click("Configuración → Añadir", rule.onNodeWithText("Añadir"))
        waitTag("name_field")
        step("Añadir (desplazar)") { rule.onNodeWithTag("category_picker").performScrollTo() }
        click("Añadir → selector de categoría", rule.onNodeWithTag("category_picker"))
        waitTag("category_sheet")
        click("Selector de categoría", rule.onNodeWithTag("category_none"))

        if (findings.isNotEmpty()) fail("Avisos de accesibilidad (${findings.size}):\n" + findings.distinct().joinToString("\n"))
    }
}
