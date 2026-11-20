package com.trama.fynova.data

import com.trama.fynova.data.backup.CsvLabels
import com.trama.fynova.domain.model.BillingPeriod
import com.trama.fynova.domain.model.Category
import com.trama.fynova.domain.model.PaymentMethod
import com.trama.fynova.domain.model.PeriodUnit
import com.trama.fynova.domain.model.SubscriptionStatus

/** Etiquetas fijas en español para probar el exportador CSV sin depender de recursos de Android. */
object SpanishCsvLabels : CsvLabels {
    override val headers = listOf(
        "Nombre", "Empresa", "Precio", "Periodicidad", "Inicio", "Fin", "Estado",
        "Categoría", "Método de pago", "Notas", "Recordatorio", "Días de aviso", "Código de categoría",
    )
    override val yes = "Sí"
    override val no = "No"

    override fun period(p: BillingPeriod): String = when (p) {
        BillingPeriod.WEEKLY -> "Semanal"
        BillingPeriod.MONTHLY -> "Mensual"
        BillingPeriod.QUARTERLY -> "Trimestral"
        BillingPeriod.SEMIANNUAL -> "Semestral"
        BillingPeriod.YEARLY -> "Anual"
        else -> if (p.count == 1) "Cada " + unit(p.unit, false) else "Cada ${p.count} " + unit(p.unit, true)
    }

    private fun unit(u: PeriodUnit, plural: Boolean) = when (u) {
        PeriodUnit.DAY -> if (plural) "días" else "día"
        PeriodUnit.WEEK -> if (plural) "semanas" else "semana"
        PeriodUnit.MONTH -> if (plural) "meses" else "mes"
        PeriodUnit.YEAR -> if (plural) "años" else "año"
    }

    override fun status(s: SubscriptionStatus) = when (s) {
        SubscriptionStatus.ACTIVE -> "Activa"
        SubscriptionStatus.PAUSED -> "Pausada"
        SubscriptionStatus.CANCELED -> "Cancelada"
    }

    override fun category(c: Category) = c.name
    override fun method(m: PaymentMethod) = m.name
}
