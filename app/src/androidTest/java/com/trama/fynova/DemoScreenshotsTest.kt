package com.trama.fynova

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.trama.fynova.core.locale.AppLanguage
import com.trama.fynova.data.backup.BackupJson
import com.trama.fynova.domain.model.ThemeMode
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

/**
 * Genera las capturas del README a partir de una copia de seguridad de demostración (assets/demo.json de la APK de pruebas, que
 * NO se sube a Git). Se ejecuta con una instalación aparte (`-PdemoId`, id de aplicación «.demo») para no tocar los datos reales:
 * restaura la copia, pone la app en inglés y tema claro, recorre las pantallas y guarda un PNG de cada una (solo el contenido de
 * la app: sin barra de estado ni notificaciones) en `Android/data/<id>/files/screens`.
 * Sin ese archivo la prueba se omite.
 */
@RunWith(AndroidJUnit4::class)
class DemoScreenshotsTest {
    @get:Rule val rule = createEmptyComposeRule()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val outDir by lazy { File(instrumentation.targetContext.getExternalFilesDir(null), "screens").apply { deleteRecursively(); mkdirs() } }

    private fun shot(name: String) {
        rule.waitForIdle()
        Thread.sleep(900) // deja terminar las animaciones (gráficos, transiciones)
        val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        FileOutputStream(File(outDir, "$name.png")).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun clickText(text: String) {
        rule.waitUntil(8_000) { rule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
        rule.onAllNodesWithText(text)[0].performClick()
        rule.waitForIdle()
    }

    private fun clickTag(tag: String) {
        rule.waitUntil(8_000) { rule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithTag(tag).performClick()
        rule.waitForIdle()
    }

    @Test fun tourTheApp() {
        val json = try {
            instrumentation.context.assets.open("demo.json").bufferedReader().use { it.readText() }
        } catch (e: IOException) {
            null
        }
        assumeTrue("sin assets/demo.json no hay nada que fotografiar", json != null)
        val container = (instrumentation.targetContext.applicationContext as FynovaApp).container
        runBlocking {
            container.backup.restore(BackupJson.decode(json!!))
            container.settings.setThemeMode(ThemeMode.LIGHT)
            container.settings.setLanguageTag(AppLanguage.ENGLISH.tag)
        }
        instrumentation.runOnMainSync { AppLanguage.apply(AppLanguage.ENGLISH) }

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            fun back() { scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }; rule.waitForIdle(); Thread.sleep(500) }
            rule.waitForIdle()
            rule.waitUntil(15_000) { rule.onAllNodesWithTag("monthly_total").fetchSemanticsNodes().isNotEmpty() }

            shot("01-home")
            rule.onNodeWithTag("home_list").performTouchInput { swipeUp() }
            shot("02-home-categories")

            clickText("Subscriptions")
            rule.waitUntil(8_000) { rule.onAllNodesWithTag("subscription_row").fetchSemanticsNodes().isNotEmpty() }
            shot("03-subscriptions")

            clickText("Claude AI")
            rule.waitUntil(8_000) { rule.onAllNodesWithTag("edit_button").fetchSemanticsNodes().isNotEmpty() }
            shot("04-detail")
            back()

            clickText("Calendar")
            rule.waitUntil(8_000) { rule.onAllNodesWithTag("month_grid").fetchSemanticsNodes().isNotEmpty() }
            shot("05-calendar")
            clickTag("mode_list")
            shot("06-calendar-list")

            clickText("Home")
            rule.onNodeWithTag("home_list").performTouchInput { swipeDown() }
            rule.waitForIdle()
            clickText("History")
            rule.waitUntil(8_000) { rule.onAllNodesWithTag("history_row").fetchSemanticsNodes().isNotEmpty() }
            shot("07-history")
            back()

            clickText("Settings")
            shot("08-settings")

            runBlocking { container.settings.setRemindersEnabled(false) } // que la demo no avise a nadie cuando termine
        }
    }
}
