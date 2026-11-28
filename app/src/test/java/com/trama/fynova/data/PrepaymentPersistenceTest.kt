package com.trama.fynova.data

import com.trama.fynova.data.backup.BackupFile
import com.trama.fynova.data.backup.BackupJson
import com.trama.fynova.data.backup.BackupSubscription
import com.trama.fynova.data.local.FynovaDatabase
import com.trama.fynova.data.local.PrepaymentEntity
import com.trama.fynova.data.local.SubscriptionEntity
import com.trama.fynova.data.local.SubscriptionWithHistory
import com.trama.fynova.data.local.toDomain
import com.trama.fynova.data.local.toPrepaymentEntities
import com.trama.fynova.data.local.toPriceEntities
import com.trama.fynova.domain.model.AppSettings
import com.trama.fynova.domain.model.BillingPeriod
import com.trama.fynova.domain.model.Prepayment
import com.trama.fynova.domain.model.PricePoint
import com.trama.fynova.domain.model.Subscription
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime

/** Los pagos anticipados se guardan, se copian y migran sin perder fecha, cobros cubiertos ni importe. */
class PrepaymentPersistenceTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day)
    private val payment = Prepayment(paidOn = d(2026, 11, 20), firstCharge = d(2026, 11, 30), lastCharge = d(2027, 1, 30), amountMinor = 4497)
    private val sub = Subscription(
        3, "Netflix", null, d(2026, 8, 30), BillingPeriod.MONTHLY, listOf(PricePoint(d(2026, 8, 30), 1499)),
        paidThrough = d(2027, 1, 30), prepayments = listOf(payment),
    )

    private fun file(vararg subs: Subscription) = BackupFile(
        version = BackupJson.CURRENT_VERSION,
        exportedAt = LocalDateTime.of(2026, 11, 20, 10, 0, 0),
        settings = AppSettings(),
        categories = emptyList(),
        paymentMethods = emptyList(),
        subscriptions = subs.map { BackupSubscription(it, null) },
    )

    @Test fun backupKeepsThePrepayments() {
        val restored = BackupJson.decode(BackupJson.encode(file(sub))).subscriptions.single().subscription
        assertEquals(listOf(payment), restored.prepayments)
        assertEquals(d(2027, 1, 30), restored.paidThrough)
    }

    @Test fun oldBackupsWithoutPrepaymentsRestoreWithNoneAndKeepTheirMark() {
        val old = JSONObject(BackupJson.encode(file(sub))).also {
            it.getJSONArray("subscriptions").getJSONObject(0).remove("prepayments")
        }.toString()
        val restored = BackupJson.decode(old).subscriptions.single().subscription
        assertEquals(emptyList<Prepayment>(), restored.prepayments)
        assertEquals(d(2027, 1, 30), restored.paidThrough) // la marca antigua se conserva tal cual, sin reconstruir nada
    }

    @Test fun databaseMappingRoundTripsThePrepayments() {
        val entities = sub.toPrepaymentEntities()
        assertEquals(
            listOf(PrepaymentEntity(0, 3, payment.paidOn.toEpochDay(), payment.firstCharge.toEpochDay(), payment.lastCharge.toEpochDay(), 4497)),
            entities,
        )
        val parent = SubscriptionEntity(
            id = 3, name = "Netflix", provider = null, logoUri = null, startEpochDay = d(2026, 8, 30).toEpochDay(), periodUnit = "MONTH", periodCount = 1,
            categoryId = null, paymentMethodId = null, notes = "", reminderEnabled = true, reminderDaysBefore = 1,
            paidThroughEpochDay = d(2027, 1, 30).toEpochDay(),
        )
        val back = SubscriptionWithHistory(parent, sub.toPriceEntities(), emptyList(), entities).toDomain()
        assertEquals(listOf(payment), back.prepayments)
    }

    @Test fun migrationFourToFiveCreatesExactlyWhatTheExportedSchemaDescribes() {
        // Lee el esquema exportado por Room (versión 5) y lo compara con lo que ejecuta la migración
        val schema = File("schemas/com.trama.fynova.data.local.FynovaDatabase/5.json").takeIf { it.isFile }
            ?: File("app/schemas/com.trama.fynova.data.local.FynovaDatabase/5.json")
        assertTrue("falta el esquema 5: ${schema.absolutePath}", schema.isFile)
        val entities = JSONObject(schema.readText()).getJSONObject("database").getJSONArray("entities")
        val table = (0 until entities.length()).map { entities.getJSONObject(it) }.first { it.getString("tableName") == "prepayments" }
        val expected = mutableListOf(table.getString("createSql").replace("\${TABLE_NAME}", "prepayments"))
        val indices = table.getJSONArray("indices")
        (0 until indices.length()).forEach { expected += indices.getJSONObject(it).getString("createSql").replace("\${TABLE_NAME}", "prepayments") }
        assertEquals(expected, FynovaDatabase.MIGRATION_4_5_SQL)
    }
}
