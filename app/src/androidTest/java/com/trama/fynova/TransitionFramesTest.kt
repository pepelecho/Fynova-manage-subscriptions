package com.trama.fynova

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.trama.fynova.domain.model.BillingPeriod
import com.trama.fynova.domain.model.PricePoint
import com.trama.fynova.domain.model.Subscription
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDate

/**
 * Revisión visual de las transiciones: durante cada cambio de pantalla se toman capturas seguidas y se guardan juntas en una
 * tira (en el almacenamiento de la app) para ver si hay destellos, saltos o solapamientos. No comprueba nada automáticamente.
 */
@RunWith(AndroidJUnit4::class)
class TransitionFramesTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private val container get() = (rule.activity.application as FynovaApp).container
    private val automation get() = InstrumentationRegistry.getInstrumentation().uiAutomation

    @Before fun seed() = runBlocking {
        rule.waitForUi()
        container.subscriptions.deleteAll()
        val start = LocalDate.now().minusMonths(2)
        container.subscriptions.save(Subscription(0, "Netflix", null, start, BillingPeriod.MONTHLY, listOf(PricePoint(start, 1399))))
        Unit
    }

    @After fun clean() = runBlocking { container.subscriptions.deleteAll() }

    /**
     * Ejecuta [action] con el reloj de animaciones de las pruebas parado y lo avanza a pasos de 45 ms, capturando la pantalla
     * real en cada paso: así se ven los fotogramas de la transición (si no, la prueba la salta de golpe).
     */
    private fun strip(name: String, steps: Int = 7, action: () -> Unit) {
        rule.mainClock.autoAdvance = false
        val frames = mutableListOf<Bitmap>()
        try {
            action()
            repeat(steps) {
                rule.mainClock.advanceTimeBy(45)
                Thread.sleep(160)
                automation.takeScreenshot()?.let { frames += it }
            }
        } finally {
            rule.mainClock.autoAdvance = true
        }
        rule.waitForIdle()
        if (frames.isEmpty()) return
        val w = frames[0].width / 3
        val h = frames[0].height / 3
        val out = Bitmap.createBitmap(w * frames.size + 4 * (frames.size - 1), h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(android.graphics.Color.MAGENTA)
        frames.forEachIndexed { i, b -> canvas.drawBitmap(Bitmap.createScaledBitmap(b, w, h, true), (i * (w + 4)).toFloat(), 0f, null) }
        val dir = File(rule.activity.getExternalFilesDir(null), "previews").also { it.mkdirs() }
        File(dir, "$name.png").outputStream().use { out.compress(Bitmap.CompressFormat.PNG, 90, it) }
    }

    @Test fun captureTransitions() {
        strip("trans_1_tab_to_tab") { rule.onNodeWithText("Calendario").performClick() }
        strip("trans_2_tab_to_tab_back") { rule.onNodeWithText("Mis suscripciones").performClick() }
        rule.waitUntil(5_000) { rule.onAllNodesWithTag("subscription_row").fetchSemanticsNodes().isNotEmpty() }
        strip("trans_3_tab_to_detail") { rule.onAllNodesWithTag("subscription_row")[0].performClick() }
        strip("trans_4_detail_back") { Espresso.pressBack() }
        strip("trans_5_tab_to_add") { rule.onNodeWithText("Añadir").performClick() }
        strip("trans_6_add_back") { Espresso.pressBack() }
    }
}
