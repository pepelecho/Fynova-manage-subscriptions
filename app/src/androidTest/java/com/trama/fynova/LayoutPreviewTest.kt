package com.trama.fynova

import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.trama.fynova.core.designsystem.FynovaTheme
import com.trama.fynova.core.navigation.FynovaRoot
import com.trama.fynova.domain.model.BillingPeriod
import com.trama.fynova.domain.model.PricePoint
import com.trama.fynova.domain.model.StatusChange
import com.trama.fynova.domain.model.Subscription
import com.trama.fynova.domain.model.SubscriptionStatus
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDate

/**
 * Herramienta de revisión visual: dibuja las pantallas de la app con el tamaño y la letra de una tablet, de un móvil
 * pequeño o con letra grande, sin tocar los ajustes del teléfono (se simula el tamaño con la densidad y la configuración
 * que ve Compose) y guarda capturas en `Android/data/com.trama.fynova/files/previews`. No comprueba nada: sirve para mirar.
 * Se lanza a mano: `-Pandroid.testInstrumentationRunnerArguments.class=com.trama.fynova.LayoutPreviewTest`.
 */
@RunWith(AndroidJUnit4::class)
class LayoutPreviewTest {
    @get:Rule val rule = createComposeRule()

    private val app get() = ApplicationProvider.getApplicationContext<FynovaApp>()
    private val container get() = app.container

    @Before fun seed() = runBlocking {
        container.subscriptions.deleteAll()
        val start = LocalDate.now().minusMonths(3)
        fun sub(name: String, price: Long, period: BillingPeriod, statuses: List<StatusChange> = emptyList()) =
            Subscription(0, name, null, start, period, listOf(PricePoint(start, price)), statuses, provider = "$name Inc.")
        container.subscriptions.save(sub("Netflix", 1399, BillingPeriod.MONTHLY))
        container.subscriptions.save(sub("Spotify", 1099, BillingPeriod.MONTHLY))
        container.subscriptions.save(sub("Google One", 2999, BillingPeriod.YEARLY))
        // Un cobro que aún no ha llegado este mes (aparece como «pendiente» en Inicio)
        val later = LocalDate.now().withDayOfMonth(LocalDate.now().lengthOfMonth()).minusMonths(2)
        container.subscriptions.save(Subscription(0, "Gimnasio", null, later, BillingPeriod.MONTHLY, listOf(PricePoint(later, 3500))))
        container.subscriptions.save(sub("Disney+", 899, BillingPeriod.MONTHLY, listOf(StatusChange(LocalDate.now().minusDays(10), SubscriptionStatus.PAUSED))))
        Unit
    }

    @After fun clean() = runBlocking { container.subscriptions.deleteAll() }

    private fun render(label: String, widthDp: Int, heightDp: Int, fontScale: Float) {
        // Se reduce la densidad para que quepa en la pantalla real el tamaño de tablet pedido.
        val density = minOf(1000f / widthDp, 2100f / heightDp)
        rule.setContent {
            val config = Configuration(LocalConfiguration.current).apply {
                screenWidthDp = widthDp; screenHeightDp = heightDp; smallestScreenWidthDp = minOf(widthDp, heightDp)
            }
            CompositionLocalProvider(LocalDensity provides Density(density, fontScale), LocalConfiguration provides config) {
                Box(Modifier.requiredSize(widthDp.dp, heightDp.dp)) { FynovaTheme { FynovaRoot() } }
            }
        }
        rule.waitUntil(10_000) { rule.onAllNodesWithTag("monthly_total").fetchSemanticsNodes().isNotEmpty() }
        shot(label, "1_inicio")
        rule.onNodeWithText("Mis suscripciones").performClick(); rule.waitForIdle(); shot(label, "2_suscripciones")
        rule.onNodeWithText("Calendario").performClick(); rule.waitForIdle(); shot(label, "3_calendario")
        rule.onNodeWithText("Configuración").performClick(); rule.waitForIdle(); shot(label, "4_ajustes")
        rule.onNodeWithText("Añadir").performClick(); rule.waitForIdle(); shot(label, "5_anadir")
    }

    private fun shot(label: String, name: String) {
        val dir = File(app.getExternalFilesDir(null), "previews").apply { mkdirs() }
        val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        File(dir, "${label}_$name.png").outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 90, it) }
    }

    @Test fun phone() = render("phone", 411, 891, 1f)
    @Test fun phoneSmallLargeFont() = render("phone_font2", 360, 740, 2f)
    @Test fun tabletPortrait() = render("tablet_portrait", 800, 1280, 1f)
    @Test fun tabletLandscape() = render("tablet_landscape", 1280, 800, 1f)
    @Test fun tabletLargeFont() = render("tablet_font15", 800, 1280, 1.5f)
}
