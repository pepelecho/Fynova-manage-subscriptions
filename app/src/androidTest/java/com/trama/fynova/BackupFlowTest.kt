package com.trama.fynova

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.trama.fynova.data.backup.BackupFormatException
import com.trama.fynova.core.designsystem.CategoryCatalog
import com.trama.fynova.domain.model.BillingPeriod
import com.trama.fynova.domain.model.PricePoint
import com.trama.fynova.domain.model.StatusChange
import com.trama.fynova.domain.model.Subscription
import com.trama.fynova.domain.model.SubscriptionStatus
import com.trama.fynova.domain.model.ThemeMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.LocalDate

/** Copia de seguridad, restauración, importación, CSV y restablecer con archivos reales. */
@RunWith(AndroidJUnit4::class)
class BackupFlowTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    @Before fun uiIsUp() = rule.waitForUi()

    private val container get() = (rule.activity.application as FynovaApp).container
    private val file get() = File(rule.activity.cacheDir, "test-backup.json")
    private val uri get() = Uri.fromFile(file)
    private val today = LocalDate.now()

    private fun pngBytes(): ByteArray {
        val bitmap = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888).apply { eraseColor(0xFFDB2777.toInt()) }
        return ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
    }

    private fun sub(name: String, price: Long, logo: String? = null, categoryId: Long? = null, statuses: List<StatusChange> = emptyList()): Subscription {
        val start = today.minusMonths(2)
        return Subscription(0, name, categoryId, start, BillingPeriod.MONTHLY, listOf(PricePoint(start, price)), statuses, logoUri = logo, provider = "$name Inc.")
    }

    private fun subs() = runBlocking { container.subscriptions.observeAll().first() }

    @Before fun setUp() = runBlocking {
        container.subscriptions.deleteAll()
        container.settings.setCurrency("EUR")
        container.settings.setThemeMode(ThemeMode.SYSTEM)
    }

    @After fun tearDown() = runBlocking {
        container.subscriptions.deleteAll()
        container.settings.setCurrency("EUR")
        container.settings.setThemeMode(ThemeMode.SYSTEM)
        file.delete()
        Unit
    }

    @Test fun backupAndRestoreRoundTripIncludingLogoAndSettings() = runBlocking {
        val categoryId = with(CategoryCatalog) { container.categories.findOrCreate(CategoryCatalog.find("streaming")!!.toCategory()) }
        val logoPath = container.logos.saveBytes(pngBytes())
        container.subscriptions.save(sub("Netflix", 1399, logo = logoPath, categoryId = categoryId))
        container.subscriptions.save(sub("Spotify", 1099, statuses = listOf(StatusChange(today.minusDays(5), SubscriptionStatus.PAUSED))))
        container.settings.setCurrency("USD")
        container.settings.setThemeMode(ThemeMode.DARK)

        container.backup.createBackup(uri)

        // Se estropea todo después de la copia…
        container.subscriptions.deleteAll()
        container.settings.setCurrency("EUR")
        container.settings.setThemeMode(ThemeMode.LIGHT)
        assertTrue(subs().isEmpty())

        // …y la restauración lo devuelve.
        container.backup.restore(container.backup.readBackup(uri))
        val restored = subs().associateBy { it.name }
        assertEquals(setOf("Netflix", "Spotify"), restored.keys)
        assertEquals(1399L, restored.getValue("Netflix").priceHistory.single().priceMinor)
        assertEquals(categoryId, restored.getValue("Netflix").categoryId)
        assertEquals(SubscriptionStatus.PAUSED, restored.getValue("Spotify").statusOn(today))
        val settings = container.settings.settings.first()
        assertEquals("USD", settings.currencyCode)
        assertEquals(ThemeMode.DARK, settings.themeMode)
        val newLogo = restored.getValue("Netflix").logoUri
        assertNotNull(newLogo)
        assertArrayEquals(pngBytes(), File(newLogo!!).readBytes())
    }

    @Test fun invalidFileIsRejectedAndNothingChanges() = runBlocking {
        container.subscriptions.save(sub("Netflix", 1399))
        file.writeText("esto no es una copia de Fynova")
        try {
            container.backup.readBackup(uri)
            fail("debería rechazar el archivo")
        } catch (_: BackupFormatException) {
        }
        assertEquals(listOf("Netflix"), subs().map { it.name })
    }

    @Test fun importAddsOnlyNewSubscriptions() = runBlocking {
        container.subscriptions.save(sub("Netflix", 1399))
        container.subscriptions.save(sub("Spotify", 1099))
        container.backup.createBackup(uri)
        container.subscriptions.deleteAll()
        container.subscriptions.save(sub("Netflix", 1399)) // ya existe: se omite

        val backup = container.backup.readBackup(uri)
        val preview = container.backup.previewMerge(backup)
        assertEquals(1, preview.added)
        assertEquals(1, preview.skipped)

        val result = container.backup.mergeImport(backup)
        assertEquals(preview, result)
        assertEquals(listOf("Netflix", "Spotify"), subs().map { it.name }.sorted())
        assertEquals(0, container.backup.mergeImport(backup).added) // una segunda importación no duplica
        assertEquals(2, subs().size)
    }

    @Test fun csvExportContainsHeaderAndRows() = runBlocking {
        container.subscriptions.save(sub("Netflix", 1399))
        container.backup.exportCsv(uri)
        val text = file.readText()
        assertTrue(text.startsWith("﻿Nombre;Empresa;Precio;"))
        assertTrue(text.contains("Netflix;Netflix Inc.;13,99;Mensual;"))
    }

    @Test fun backupAndImportScreensAreReachableFromSettings() {
        rule.onNodeWithText("Configuración").performClick()
        rule.waitUntil(5_000) { rule.onAllNodesWithTag("setting_backup").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithTag("setting_backup").performScrollTo().performClick()
        rule.onNodeWithTag("backup_create").assertIsDisplayed()
        rule.onNodeWithTag("backup_restore").assertIsDisplayed()
        androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().runOnMainSync { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitUntil(5_000) { rule.onAllNodesWithTag("setting_import_export").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithTag("setting_import_export").performScrollTo().performClick()
        rule.onNodeWithTag("export_csv").assertIsDisplayed()
        rule.onNodeWithTag("import_file").assertIsDisplayed()
    }

    @Test fun resetDeletesSubscriptionsButKeepsCatalogsAndSettings() {
        runBlocking {
            container.subscriptions.save(sub("Netflix", 1399))
            container.settings.setCurrency("USD")
        }
        val categoriesBefore = runBlocking { container.categories.observeAll().first().size }
        rule.onNodeWithText("Configuración").performClick()
        rule.waitUntil(5_000) { rule.onAllNodesWithTag("setting_reset").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithTag("setting_reset").performScrollTo().performClick()
        rule.onNodeWithTag("confirm_reset").performClick()
        rule.waitUntil(5_000) { subs().isEmpty() }
        assertEquals(categoriesBefore, runBlocking { container.categories.observeAll().first().size })
        assertEquals("USD", runBlocking { container.settings.settings.first().currencyCode })
    }
}
