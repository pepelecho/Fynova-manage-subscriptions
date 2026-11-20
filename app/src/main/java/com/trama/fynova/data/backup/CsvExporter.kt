package com.trama.fynova.data.backup

import com.trama.fynova.domain.model.BillingPeriod
import com.trama.fynova.domain.model.Category
import com.trama.fynova.domain.model.PaymentMethod
import com.trama.fynova.domain.model.Subscription
import com.trama.fynova.domain.model.SubscriptionStatus
import java.math.BigDecimal
import java.time.LocalDate
import java.util.Currency

/** Textos del CSV en el idioma del usuario (los aporta la capa Android; los tests usan una versión fija). */
interface CsvLabels {
    val headers: List<String>
    val yes: String
    val no: String
    fun period(p: BillingPeriod): String
    fun status(s: SubscriptionStatus): String
    fun category(c: Category): String
    fun method(m: PaymentMethod): String
}

/**
 * Exporta las suscripciones a CSV para abrirlas en una hoja de cálculo (solo lectura).
 * Formato pensado para Excel: separador `;`, decimales con coma y BOM UTF-8.
 * Los textos (cabeceras, periodicidad, estado…) salen en el idioma elegido en la app. La última columna lleva
 * la clave estable de la categoría (p. ej. `streaming`), igual en todos los idiomas, para reconocerla al reutilizar el archivo.
 */
object CsvExporter {
    const val BOM = "\uFEFF"

    fun encode(
        subs: List<Subscription>,
        categories: List<Category>,
        methods: List<PaymentMethod>,
        currencyCode: String,
        today: LocalDate,
        labels: CsvLabels,
    ): String {
        val digits = Currency.getInstance(currencyCode).defaultFractionDigits
        val lines = mutableListOf(labels.headers.joinToString(";"))
        subs.sortedBy { it.name.lowercase() }.forEach { s ->
            val price = BigDecimal(s.priceOn(today)).movePointLeft(digits).setScale(digits).toPlainString().replace('.', ',')
            lines += listOf(
                s.name,
                s.provider.orEmpty(),
                price,
                labels.period(s.period),
                s.startDate.toString(),
                s.endDate?.toString().orEmpty(),
                labels.status(s.statusOn(today)),
                categories.firstOrNull { it.id == s.categoryId }?.let(labels::category).orEmpty(),
                methods.firstOrNull { it.id == s.paymentMethodId }?.let(labels::method).orEmpty(),
                s.notes,
                if (s.reminderEnabled) labels.yes else labels.no,
                s.reminderDaysBefore.toString(),
                categories.firstOrNull { it.id == s.categoryId }?.key.orEmpty(),
            ).joinToString(";") { escape(it) }
        }
        return BOM + lines.joinToString("\r\n") + "\r\n"
    }

    private fun escape(value: String): String =
        if (value.any { it == ';' || it == '"' || it == '\n' || it == '\r' }) "\"" + value.replace("\"", "\"\"") + "\"" else value
}
