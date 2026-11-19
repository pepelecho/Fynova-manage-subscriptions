package com.trama.fynova.data.backup

import com.trama.fynova.domain.model.BillingPeriod
import com.trama.fynova.domain.model.Category
import com.trama.fynova.domain.model.PaymentMethod
import com.trama.fynova.domain.model.PeriodUnit
import com.trama.fynova.domain.model.Subscription
import com.trama.fynova.domain.model.SubscriptionStatus
import java.math.BigDecimal
import java.time.LocalDate
import java.util.Currency

/**
 * Exporta las suscripciones a CSV para abrirlas en una hoja de cálculo (solo lectura).
 * Formato pensado para Excel en español: separador `;`, decimales con coma y BOM UTF-8.
 */
object CsvExporter {
    const val BOM = "﻿"
    private val header = listOf(
        "Nombre", "Empresa", "Precio", "Periodicidad", "Inicio", "Estado",
        "Categoría", "Método de pago", "Notas", "Recordatorio", "Días de aviso",
    )

    fun encode(
        subs: List<Subscription>,
        categories: List<Category>,
        methods: List<PaymentMethod>,
        currencyCode: String,
        today: LocalDate,
    ): String {
        val digits = Currency.getInstance(currencyCode).defaultFractionDigits
        val lines = mutableListOf(header.joinToString(";"))
        subs.sortedBy { it.name.lowercase() }.forEach { s ->
            val price = BigDecimal(s.priceOn(today)).movePointLeft(digits).setScale(digits).toPlainString().replace('.', ',')
            lines += listOf(
                s.name,
                s.provider.orEmpty(),
                price,
                periodLabel(s.period),
                s.startDate.toString(),
                statusLabel(s.statusOn(today)),
                categories.firstOrNull { it.id == s.categoryId }?.name.orEmpty(),
                methods.firstOrNull { it.id == s.paymentMethodId }?.name.orEmpty(),
                s.notes,
                if (s.reminderEnabled) "Sí" else "No",
                s.reminderDaysBefore.toString(),
            ).joinToString(";") { escape(it) }
        }
        return BOM + lines.joinToString("\r\n") + "\r\n"
    }

    private fun escape(value: String): String =
        if (value.any { it == ';' || it == '"' || it == '\n' || it == '\r' }) "\"" + value.replace("\"", "\"\"") + "\"" else value

    private fun periodLabel(p: BillingPeriod): String = when (p) {
        BillingPeriod.WEEKLY -> "Semanal"
        BillingPeriod.MONTHLY -> "Mensual"
        BillingPeriod.QUARTERLY -> "Trimestral"
        BillingPeriod.SEMIANNUAL -> "Semestral"
        BillingPeriod.YEARLY -> "Anual"
        else -> if (p.count == 1) {
            "Cada " + when (p.unit) {
                PeriodUnit.DAY -> "día"
                PeriodUnit.WEEK -> "semana"
                PeriodUnit.MONTH -> "mes"
                PeriodUnit.YEAR -> "año"
            }
        } else {
            "Cada ${p.count} " + when (p.unit) {
                PeriodUnit.DAY -> "días"
                PeriodUnit.WEEK -> "semanas"
                PeriodUnit.MONTH -> "meses"
                PeriodUnit.YEAR -> "años"
            }
        }
    }

    private fun statusLabel(s: SubscriptionStatus): String = when (s) {
        SubscriptionStatus.ACTIVE -> "Activa"
        SubscriptionStatus.PAUSED -> "Pausada"
        SubscriptionStatus.CANCELED -> "Cancelada"
    }
}
