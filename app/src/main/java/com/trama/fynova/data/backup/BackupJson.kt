package com.trama.fynova.data.backup

import com.trama.fynova.domain.model.AppSettings
import com.trama.fynova.domain.model.BillingPeriod
import com.trama.fynova.domain.model.Category
import com.trama.fynova.domain.model.PaymentMethod
import com.trama.fynova.domain.model.PeriodUnit
import com.trama.fynova.domain.model.Prepayment
import com.trama.fynova.domain.model.PricePoint
import com.trama.fynova.domain.model.StatusChange
import com.trama.fynova.domain.model.Subscription
import com.trama.fynova.domain.model.SubscriptionStatus
import com.trama.fynova.domain.model.ThemeMode
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.Base64
import java.util.Currency

/**
 * Formato de copia de seguridad, versión 1: un JSON con todo (suscripciones con su historial,
 * categorías, métodos de pago, ajustes e imágenes de logo en Base64).
 * Los identificadores de la copia solo sirven para relacionar unas entradas con otras.
 */
object BackupJson {
    const val CURRENT_VERSION = 1
    private const val APP = "fynova"

    fun encode(file: BackupFile): String {
        val settings = file.settings
        return JSONObject()
            .put("app", APP)
            .put("version", file.version)
            .put("exportedAt", file.exportedAt.toString())
            .put(
                "settings",
                JSONObject()
                    .put("themeMode", settings.themeMode.name)
                    .put("primaryColor", settings.primaryColorArgb ?: JSONObject.NULL)
                    .put("currency", settings.currencyCode)
                    .put("firstDayOfWeek", settings.firstDayOfWeek.name)
                    .put("remindersEnabled", settings.remindersEnabled)
                    .put("defaultReminderDays", settings.reminderDaysBefore)
                    .put("upcomingDays", settings.upcomingDays)
                    .put("reminderMinutes", settings.reminderMinutes),
            )
            .put("categories", JSONArray(file.categories.map { c ->
                JSONObject().put("id", c.id).put("name", c.name).put("colorArgb", c.colorArgb).put("isDefault", c.isDefault).put("key", c.key ?: JSONObject.NULL)
            }))
            .put("paymentMethods", JSONArray(file.paymentMethods.map { m -> JSONObject().put("id", m.id).put("name", m.name).put("key", m.key ?: JSONObject.NULL) }))
            .put("subscriptions", JSONArray(file.subscriptions.map(::encodeSubscription)))
            .toString(2)
    }

    private fun encodeSubscription(item: BackupSubscription): JSONObject {
        val s = item.subscription
        return JSONObject()
            .put("name", s.name)
            .put("provider", s.provider ?: JSONObject.NULL)
            .put("startDate", s.startDate.toString())
            .put("periodUnit", s.period.unit.name)
            .put("periodCount", s.period.count)
            .put("categoryId", s.categoryId ?: JSONObject.NULL)
            .put("paymentMethodId", s.paymentMethodId ?: JSONObject.NULL)
            .put("notes", s.notes)
            .put("reminderEnabled", s.reminderEnabled)
            .put("endDate", s.endDate?.toString() ?: JSONObject.NULL)
            .put("paidThrough", s.paidThrough?.toString() ?: JSONObject.NULL)
            .put("prepayments", JSONArray(s.prepayments.map { JSONObject().put("paidOn", it.paidOn.toString()).put("first", it.firstCharge.toString()).put("last", it.lastCharge.toString()).put("amountMinor", it.amountMinor) }))
            .put("prices", JSONArray(s.priceHistory.map { JSONObject().put("from", it.effectiveFrom.toString()).put("priceMinor", it.priceMinor) }))
            .put("statuses", JSONArray(s.statusHistory.map { JSONObject().put("from", it.effectiveFrom.toString()).put("status", it.status.name) }))
            .put("logoPng", item.logoPng?.let { Base64.getEncoder().encodeToString(it) } ?: JSONObject.NULL)
    }

    /** Lee y valida una copia. Cualquier fallo se convierte en [BackupFormatException]. */
    fun decode(text: String): BackupFile {
        try {
            val root = JSONObject(text)
            if (root.optString("app") != APP) throw BackupFormatException(BackupError.NOT_A_BACKUP)
            val version = root.getInt("version")
            if (version > CURRENT_VERSION) throw BackupFormatException(BackupError.NEWER_VERSION)
            if (version < 1) throw BackupFormatException(BackupError.INVALID_VERSION)

            val categories = root.getJSONArray("categories").objects().map {
                Category(it.getLong("id"), it.getString("name"), it.getLong("colorArgb"), it.optBoolean("isDefault", false), optKey(it))
            }
            val methods = root.getJSONArray("paymentMethods").objects().map { PaymentMethod(it.getLong("id"), it.getString("name"), optKey(it)) }
            if (categories.map { it.id }.distinct().size != categories.size || methods.map { it.id }.distinct().size != methods.size) {
                throw BackupFormatException(BackupError.DUPLICATE_IDS)
            }
            val categoryIds = categories.map { it.id }.toSet()
            val methodIds = methods.map { it.id }.toSet()
            val subscriptions = root.getJSONArray("subscriptions").objects().map { decodeSubscription(it, categoryIds, methodIds) }

            return BackupFile(
                version = version,
                exportedAt = LocalDateTime.parse(root.getString("exportedAt")),
                settings = decodeSettings(root.getJSONObject("settings")),
                categories = categories,
                paymentMethods = methods,
                subscriptions = subscriptions,
            )
        } catch (e: BackupFormatException) {
            throw e
        } catch (e: Exception) { // JSONException, IllegalArgumentException (enums), DateTimeParseException…
            throw BackupFormatException(BackupError.DAMAGED, e)
        }
    }

    private fun decodeSettings(o: JSONObject): AppSettings {
        val currency = o.getString("currency")
        Currency.getInstance(currency) // lanza si el código no existe
        return AppSettings(
            themeMode = ThemeMode.valueOf(o.getString("themeMode")),
            primaryColorArgb = if (o.isNull("primaryColor")) null else o.getLong("primaryColor"),
            currencyCode = currency,
            firstDayOfWeek = DayOfWeek.valueOf(o.getString("firstDayOfWeek")),
            remindersEnabled = o.getBoolean("remindersEnabled"),
            reminderDaysBefore = o.getInt("defaultReminderDays"),
            // Copias de versiones anteriores no traen estos dos ajustes: se usan los valores por defecto.
            upcomingDays = o.optInt("upcomingDays", 15).takeIf { it in 1..365 } ?: 15,
            reminderMinutes = o.optInt("reminderMinutes", 540).takeIf { it in 0..1439 } ?: 540,
        )
    }

    private fun decodeSubscription(o: JSONObject, categoryIds: Set<Long>, methodIds: Set<Long>): BackupSubscription {
        val prices = o.getJSONArray("prices").objects().map { PricePoint(LocalDate.parse(it.getString("from")), it.getLong("priceMinor")) }
        if (prices.isEmpty() || prices.any { it.priceMinor < 0 }) throw BackupFormatException(BackupError.INVALID_PRICE)
        val categoryId = if (o.isNull("categoryId")) null else o.getLong("categoryId")
        val methodId = if (o.isNull("paymentMethodId")) null else o.getLong("paymentMethodId")
        val subscription = Subscription(
            id = 0,
            name = o.getString("name").also { if (it.isBlank()) throw BackupFormatException(BackupError.MISSING_NAME) },
            categoryId = categoryId?.takeIf { it in categoryIds },
            startDate = LocalDate.parse(o.getString("startDate")),
            period = BillingPeriod(PeriodUnit.valueOf(o.getString("periodUnit")), o.getInt("periodCount")),
            priceHistory = prices,
            statusHistory = o.getJSONArray("statuses").objects().map {
                StatusChange(LocalDate.parse(it.getString("from")), SubscriptionStatus.valueOf(it.getString("status")))
            },
            provider = if (o.isNull("provider")) null else o.getString("provider"),
            paymentMethodId = methodId?.takeIf { it in methodIds },
            notes = o.optString("notes", ""),
            reminderEnabled = o.optBoolean("reminderEnabled", true),
            // Opcional: las copias anteriores no la traen (sin límite)
            endDate = if (o.isNull("endDate")) null else LocalDate.parse(o.getString("endDate")),
            paidThrough = if (o.isNull("paidThrough")) null else LocalDate.parse(o.getString("paidThrough")),
            // Las copias anteriores no traen pagos anticipados registrados: quedan vacíos (no se reconstruyen)
            prepayments = o.optJSONArray("prepayments")?.let { array ->
                (0 until array.length()).map { i ->
                    val p = array.getJSONObject(i)
                    Prepayment(LocalDate.parse(p.getString("paidOn")), LocalDate.parse(p.getString("first")), LocalDate.parse(p.getString("last")), p.getLong("amountMinor"))
                }
            }.orEmpty(),
        )
        val logo = if (o.isNull("logoPng")) null else Base64.getDecoder().decode(o.getString("logoPng"))
        return BackupSubscription(subscription, logo)
    }

    private fun JSONArray.objects(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }

    /** Clave de catálogo opcional (las copias anteriores no la tienen). */
    private fun optKey(o: JSONObject): String? = if (o.isNull("key")) null else o.optString("key").ifBlank { null }
}
