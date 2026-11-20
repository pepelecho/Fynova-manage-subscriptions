package com.trama.fynova.data

import com.trama.fynova.data.backup.BackupFile
import com.trama.fynova.data.backup.BackupError
import com.trama.fynova.data.backup.BackupFormatException
import com.trama.fynova.data.backup.BackupJson
import com.trama.fynova.data.backup.BackupMerge
import com.trama.fynova.data.backup.BackupSubscription
import com.trama.fynova.data.backup.CsvExporter
import com.trama.fynova.domain.model.AppSettings
import com.trama.fynova.domain.model.BillingPeriod
import com.trama.fynova.domain.model.Category
import com.trama.fynova.domain.model.PaymentMethod
import com.trama.fynova.domain.model.PeriodUnit
import com.trama.fynova.domain.model.PricePoint
import com.trama.fynova.domain.model.StatusChange
import com.trama.fynova.domain.model.Subscription
import com.trama.fynova.domain.model.SubscriptionStatus
import com.trama.fynova.domain.model.ThemeMode
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime

class BackupFormatTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day)

    private val categories = listOf(Category(7, "Entretenimiento", 0xFF1D4ED8, true), Category(9, "Hogar", 0xFFA5C0FA, false))
    private val methods = listOf(PaymentMethod(3, "PayPal"))

    private fun sub(name: String = "Netflix", start: LocalDate = d(2026, 1, 12), price: Long = 1399, categoryId: Long? = 7) = Subscription(
        id = 0,
        name = name,
        categoryId = categoryId,
        startDate = start,
        period = BillingPeriod.QUARTERLY,
        priceHistory = listOf(PricePoint(start, price), PricePoint(d(2026, 6, 1), price + 200)),
        statusHistory = listOf(StatusChange(d(2026, 9, 1), SubscriptionStatus.PAUSED)),
        provider = "Netflix; \"Inc.\"",
        paymentMethodId = 3,
        notes = "Línea 1\nLínea 2",
        reminderEnabled = false,
        reminderDaysBefore = 3,
    )

    private fun file(vararg subs: BackupSubscription) = BackupFile(
        version = 1,
        exportedAt = LocalDateTime.of(2026, 11, 18, 22, 0, 5),
        settings = AppSettings(ThemeMode.DARK, 0xFFDB2777, "USD", DayOfWeek.SUNDAY, false, 3),
        categories = categories,
        paymentMethods = methods,
        subscriptions = subs.toList(),
    )

    @Test fun jsonRoundTripPreservesEverythingIncludingLogoBytes() {
        val original = file(BackupSubscription(sub(), byteArrayOf(1, 2, 3, 120, -5)), BackupSubscription(sub("Spotify", categoryId = null), null))
        val restored = BackupJson.decode(BackupJson.encode(original))
        assertEquals(original, restored)
        assertArrayEquals(byteArrayOf(1, 2, 3, 120, -5), restored.subscriptions[0].logoPng)
    }

    @Test fun catalogCategoryKeysSurviveBackupAndAppearInTheCsv() {
        val catalog = listOf(
            Category(11, "Streaming platforms", 0xFF7C3AED, true, "streaming"),
            Category(12, "Gyms & sports centers", 0xFFDB2777, true, "gyms_sports_centers"),
            Category(13, "Mi categoría", 0xFF111111, false), // propia: sin clave
        )
        val original = file(BackupSubscription(sub(categoryId = 11), null), BackupSubscription(sub("Smart-Fit", categoryId = 13), null)).copy(categories = catalog)
        val restored = BackupJson.decode(BackupJson.encode(original))
        assertEquals(listOf("streaming", "gyms_sports_centers", null), restored.categories.map { it.key })
        assertEquals(original, restored)
        val csv = CsvExporter.encode(original.subscriptions.map { it.subscription.copy(notes = "") }, catalog, methods, "EUR", d(2026, 11, 18), SpanishCsvLabels).lines()
        assertTrue(csv[0].endsWith(";Código de categoría"))
        assertTrue(csv[1], csv[1].endsWith(";3;streaming"))
        assertTrue(csv[2], csv[2].endsWith(";3;")) // Smart-Fit usa una categoría propia: clave vacía
    }

    @Test fun newSettingsSurviveBackupAndOldBackupsGetDefaults() {
        val custom = file().copy(settings = file().settings.copy(upcomingDays = 60, reminderMinutes = 20 * 60 + 15))
        val restored = BackupJson.decode(BackupJson.encode(custom))
        assertEquals(60, restored.settings.upcomingDays)
        assertEquals(1215, restored.settings.reminderMinutes)
        // Una copia de una versión anterior no trae estos ajustes
        val old = org.json.JSONObject(BackupJson.encode(file())).also {
            it.getJSONObject("settings").remove("upcomingDays")
            it.getJSONObject("settings").remove("reminderMinutes")
        }.toString()
        assertTrue(!old.contains("upcomingDays") && !old.contains("reminderMinutes"))
        val fromOld = BackupJson.decode(old)
        assertEquals(15, fromOld.settings.upcomingDays)
        assertEquals(540, fromOld.settings.reminderMinutes)
    }

    @Test fun endDateSurvivesBackupAndShowsInCsvAndOldBackupsHaveNone() {
        val withEnd = sub().copy(endDate = d(2026, 12, 31), notes = "")
        val restored = BackupJson.decode(BackupJson.encode(file(BackupSubscription(withEnd, null))))
        assertEquals(d(2026, 12, 31), restored.subscriptions.single().subscription.endDate)
        val csv = CsvExporter.encode(listOf(withEnd), categories, methods, "EUR", d(2026, 11, 18), SpanishCsvLabels).lines()
        assertTrue(csv[0].contains(";Inicio;Fin;Estado;"))
        assertTrue(csv[1], csv[1].contains(";2026-01-12;2026-12-31;"))
        // Una copia anterior no trae la fecha de fin: sin límite
        val old = org.json.JSONObject(BackupJson.encode(file(BackupSubscription(withEnd, null)))).also {
            it.getJSONArray("subscriptions").getJSONObject(0).remove("endDate")
        }.toString()
        assertNull(BackupJson.decode(old).subscriptions.single().subscription.endDate)
    }

    @Test fun paidThroughSurvivesBackupAndOldBackupsHaveNone() {
        val prepaid = sub().copy(paidThrough = d(2027, 1, 25), notes = "")
        val restored = BackupJson.decode(BackupJson.encode(file(BackupSubscription(prepaid, null))))
        assertEquals(d(2027, 1, 25), restored.subscriptions.single().subscription.paidThrough)
        val old = org.json.JSONObject(BackupJson.encode(file(BackupSubscription(prepaid, null)))).also {
            it.getJSONArray("subscriptions").getJSONObject(0).remove("paidThrough")
        }.toString()
        assertNull(BackupJson.decode(old).subscriptions.single().subscription.paidThrough)
    }

    @Test fun customDayPeriodSurvivesBackupAndShowsInCsv() {
        val custom = sub().copy(period = BillingPeriod(PeriodUnit.DAY, 10))
        val restored = BackupJson.decode(BackupJson.encode(file(BackupSubscription(custom, null))))
        assertEquals(BillingPeriod(PeriodUnit.DAY, 10), restored.subscriptions.single().subscription.period)
        val csv = CsvExporter.encode(listOf(custom), categories, methods, "EUR", d(2026, 11, 18), SpanishCsvLabels)
        assertTrue(csv, csv.contains(";Cada 10 días;"))
        assertTrue(CsvExporter.encode(listOf(custom.copy(period = BillingPeriod(PeriodUnit.DAY))), categories, methods, "EUR", d(2026, 11, 18), SpanishCsvLabels).contains(";Cada día;"))
    }

    @Test fun unknownCategoryReferenceBecomesNone() {
        val json = BackupJson.encode(file(BackupSubscription(sub(categoryId = 7), null))).replace("\"categoryId\": 7", "\"categoryId\": 99")
        assertEquals(null, BackupJson.decode(json).subscriptions.single().subscription.categoryId)
    }

    @Test fun rejectsFilesThatAreNotFynovaBackups() {
        for (bad in listOf("", "no es json", "{}", "{\"app\":\"otra\",\"version\":1}", "[1,2,3]")) {
            try {
                BackupJson.decode(bad)
                fail("debería rechazar: $bad")
            } catch (_: BackupFormatException) {
            }
        }
    }

    @Test fun rejectsNewerVersionsWithAHelpfulMessage() {
        val json = BackupJson.encode(file()).replace("\"version\": 1", "\"version\": 99")
        try {
            BackupJson.decode(json)
            fail()
        } catch (e: BackupFormatException) {
            assertEquals(BackupError.NEWER_VERSION, e.reason)
        }
    }

    @Test fun rejectsCorruptedFieldsInsteadOfCrashing() {
        val good = BackupJson.encode(file(BackupSubscription(sub(), null)))
        for (bad in listOf(
            good.replace("QUARTERLY", "MONTHLY").replace("\"periodUnit\": \"MONTH\"", "\"periodUnit\": \"DECADE\""),
            good.replace("2026-01-12", "no-es-fecha"),
            good.replace("\"currency\": \"USD\"", "\"currency\": \"XXXX\""),
            good.replace("\"theme", "\"tema"),
        )) {
            try {
                BackupJson.decode(bad)
                fail("debería rechazar un archivo dañado")
            } catch (_: BackupFormatException) {
            }
        }
    }

    @Test fun csvUsesSemicolonsQuotesAndSpanishDecimals() {
        val csv = CsvExporter.encode(listOf(sub()), categories, methods, "EUR", d(2026, 11, 18), SpanishCsvLabels)
        assertEquals(0xFEFF, csv[0].code) // BOM real de UTF-8 para que Excel abra bien los acentos
        assertTrue(csv.startsWith(CsvExporter.BOM + "Nombre;Empresa;Precio;"))
        val row = csv.lines()[1]
        // Precio vigente hoy (15,99 tras la subida), periodicidad, estado a fecha de hoy y campos con comillas escapadas.
        assertTrue(row, row.startsWith("Netflix;\"Netflix; \"\"Inc.\"\"\";15,99;Trimestral;2026-01-12;;Pausada;Entretenimiento;PayPal;"))
        assertTrue(csv.contains("\"Línea 1\nLínea 2\";No;3"))
    }

    @Test fun mergePlanSkipsDuplicatesAgainstExistingAndWithinTheFile() {
        val existing = listOf(sub("Netflix"))
        val incoming = listOf(
            BackupSubscription(sub("netflix "), null), // mismo nombre (sin distinguir mayúsculas ni espacios) y datos
            BackupSubscription(sub("Spotify"), null),
            BackupSubscription(sub("Spotify"), null), // repetida en el propio archivo
            BackupSubscription(sub("Netflix", start = d(2025, 5, 5)), null), // otra fecha de inicio: es distinta
        )
        val plan = BackupMerge.plan(existing, incoming)
        assertEquals(2, plan.toAdd.size)
        assertEquals(2, plan.skipped)
        assertEquals(listOf("Spotify", "Netflix"), plan.toAdd.map { it.subscription.name })
    }
}
