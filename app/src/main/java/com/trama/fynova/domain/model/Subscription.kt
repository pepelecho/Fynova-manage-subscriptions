package com.trama.fynova.domain.model

import java.time.LocalDate

enum class SubscriptionStatus { ACTIVE, PAUSED, CANCELED }

/** Precio vigente a partir de [effectiveFrom]. */
data class PricePoint(val effectiveFrom: LocalDate, val priceMinor: Long)

/** Estado vigente a partir de [effectiveFrom]. */
data class StatusChange(val effectiveFrom: LocalDate, val status: SubscriptionStatus)

/**
 * Un pago anticipado («Marcar como pagado»): el usuario pagó de una vez los cobros desde [firstCharge] hasta [lastCharge] (ambos
 * incluidos). El dinero se contabiliza íntegro ([amountMinor]) en el mes de [paidOn], y esos cobros no vuelven a contarse en
 * su propio mes ni generan previsión.
 */
data class Prepayment(
    val paidOn: LocalDate,
    val firstCharge: LocalDate,
    val lastCharge: LocalDate,
    val amountMinor: Long,
)

/**
 * Suscripción tal y como la ve el dominio. Los importes están en céntimos.
 * El historial de precios y de estados permite reconstruir el pasado sin reescribirlo.
 */
data class Subscription(
    val id: Long,
    val name: String,
    val categoryId: Long?,
    val startDate: LocalDate,
    val period: BillingPeriod,
    val priceHistory: List<PricePoint>,
    val statusHistory: List<StatusChange> = emptyList(),
    val provider: String? = null,
    /** Imagen propia elegida por el usuario; null = se muestra la inicial sobre un color. */
    val logoUri: String? = null,
    val paymentMethodId: Long? = null,
    val notes: String = "",
    val reminderEnabled: Boolean = true,
    /** Último día en que puede haber un cobro; null = sin límite (por defecto). Pasada esta fecha cuenta como cancelada. */
    val endDate: LocalDate? = null,
    /** Último cobro que el usuario ya ha pagado por adelantado; null = ninguno. Los cobros hasta esa fecha cuentan como pagados. */
    val paidThrough: LocalDate? = null,
    /** Pagos anticipados registrados desde que se guarda su fecha e importe; las marcas antiguas solo tienen [paidThrough]. */
    val prepayments: List<Prepayment> = emptyList(),
) {
    init {
        require(priceHistory.isNotEmpty()) { "Debe haber al menos un precio" }
    }

    private val sortedPrices = priceHistory.sortedBy { it.effectiveFrom }
    private val sortedStatuses = statusHistory.sortedBy { it.effectiveFrom }

    /** Precio aplicable en [date]; antes del primer cambio se usa el primer precio. */
    fun priceOn(date: LocalDate): Long =
        (sortedPrices.lastOrNull { it.effectiveFrom <= date } ?: sortedPrices.first()).priceMinor

    /** ¿Está pagado por adelantado el cobro de [date]? */
    fun isPrepaid(date: LocalDate): Boolean = paidThrough != null && date <= paidThrough

    /** ¿Este cobro lo cubre un pago anticipado registrado? Entonces se contó en el mes del pago, no en el suyo. */
    fun isCoveredByPrepayment(date: LocalDate): Boolean = prepayments.any { date >= it.firstCharge && date <= it.lastCharge }

    /** ¿Ya ha pasado la fecha de fin en [date]? */
    fun hasEndedOn(date: LocalDate): Boolean = endDate != null && date > endDate

    /** Estado en [date]; sin cambios registrados es ACTIVE. Tras la fecha de fin cuenta como CANCELED. */
    fun statusOn(date: LocalDate): SubscriptionStatus =
        if (hasEndedOn(date)) SubscriptionStatus.CANCELED
        else sortedStatuses.lastOrNull { it.effectiveFrom <= date }?.status ?: SubscriptionStatus.ACTIVE

    /** Estado más reciente registrado (con independencia de la fecha de hoy). */
    val latestStatus: SubscriptionStatus
        get() = sortedStatuses.lastOrNull()?.status ?: SubscriptionStatus.ACTIVE

    /** ¿Genera cobros/gasto en [date]? */
    fun isActiveOn(date: LocalDate): Boolean = date >= startDate && statusOn(date) == SubscriptionStatus.ACTIVE
}
