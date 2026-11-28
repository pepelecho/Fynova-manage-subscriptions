package com.trama.fynova.domain.usecase

import com.trama.fynova.domain.calc.ChargeScheduler
import com.trama.fynova.domain.model.Subscription
import com.trama.fynova.domain.model.SubscriptionStatus
import java.time.LocalDate

enum class HistoryKind { CHARGE, PRICE_CHANGE, PAUSED, CANCELED, RESUMED, PREPAYMENT }

data class HistoryEvent(
    val date: LocalDate,
    val subscriptionId: Long,
    val name: String,
    val logoUri: String?,
    val kind: HistoryKind,
    /** Importe del cobro, o nuevo precio en un cambio de precio. */
    val amountMinor: Long?,
)

/** Reconstruye el pasado (cobros y cambios) a partir de los datos originales; nada se guarda aparte. */
object HistoryBuilder {
    fun build(subs: List<Subscription>, today: LocalDate): List<HistoryEvent> {
        val events = mutableListOf<HistoryEvent>()
        for (s in subs) {
            ChargeScheduler.chargesBetween(s, s.startDate, today)
                // Un cobro cubierto por un pago anticipado ya estÃ¡ representado por el pago (no se lista dos veces)
                .filter { !s.isCoveredByPrepayment(it.date) }
                .forEach {
                events += HistoryEvent(it.date, s.id, s.name, s.logoUri, HistoryKind.CHARGE, it.amountMinor)
            }
            // Un solo apunte por dÃ­a y suscripciÃ³n aunque se hayan registrado varios pagos ese dÃ­a
            s.prepayments.filter { it.paidOn <= today }.groupBy { it.paidOn }.forEach { (paidOn, sameDay) ->
                events += HistoryEvent(paidOn, s.id, s.name, s.logoUri, HistoryKind.PREPAYMENT, sameDay.sumOf { it.amountMinor })
            }
            s.priceHistory.filter { it.effectiveFrom > s.startDate && it.effectiveFrom <= today }.forEach {
                events += HistoryEvent(it.effectiveFrom, s.id, s.name, s.logoUri, HistoryKind.PRICE_CHANGE, it.priceMinor)
            }
            s.statusHistory.filter { it.effectiveFrom <= today }.forEach {
                val kind = when (it.status) {
                    SubscriptionStatus.PAUSED -> HistoryKind.PAUSED
                    SubscriptionStatus.CANCELED -> HistoryKind.CANCELED
                    SubscriptionStatus.ACTIVE -> HistoryKind.RESUMED
                }
                events += HistoryEvent(it.effectiveFrom, s.id, s.name, s.logoUri, kind, null)
            }
        }
        return events.sortedWith(compareByDescending<HistoryEvent> { it.date }.thenBy { it.kind.ordinal }.thenBy { it.name.lowercase() })
    }
}
