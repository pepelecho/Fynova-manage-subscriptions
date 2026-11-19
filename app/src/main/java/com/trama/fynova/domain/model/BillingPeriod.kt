package com.trama.fynova.domain.model

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

enum class PeriodUnit { DAY, WEEK, MONTH, YEAR }

/** Periodicidad de cobro: cada [count] unidades de [unit] (p. ej. MONTH x3 = trimestral). */
data class BillingPeriod(val unit: PeriodUnit, val count: Int = 1) {
    init {
        require(count >= 1) { "count debe ser >= 1" }
    }

    /** Importe (en céntimos, exacto) que equivale a un año. */
    fun annualAmount(priceMinor: Long): BigDecimal {
        val perYear = when (unit) {
            PeriodUnit.DAY -> 365 // aproximación: un año = 365 días
            PeriodUnit.WEEK -> 52
            PeriodUnit.MONTH -> 12
            PeriodUnit.YEAR -> 1
        }
        return BigDecimal(priceMinor).multiply(BigDecimal(perYear)).divide(BigDecimal(count), MathContext.DECIMAL128)
    }

    /** Importe (en céntimos, exacto) que equivale a un mes. */
    fun monthlyAmount(priceMinor: Long): BigDecimal =
        annualAmount(priceMinor).divide(BigDecimal(12), MathContext.DECIMAL128)

    companion object {
        val WEEKLY = BillingPeriod(PeriodUnit.WEEK)
        val MONTHLY = BillingPeriod(PeriodUnit.MONTH)
        val QUARTERLY = BillingPeriod(PeriodUnit.MONTH, 3)
        val SEMIANNUAL = BillingPeriod(PeriodUnit.MONTH, 6)
        val YEARLY = BillingPeriod(PeriodUnit.YEAR)

        /** Periodicidades predefinidas; cualquier otra combinación es "personalizada". */
        val PRESETS = listOf(WEEKLY, MONTHLY, QUARTERLY, SEMIANNUAL, YEARLY)
    }
}

/** Redondea un importe exacto en céntimos al céntimo más cercano. */
fun BigDecimal.toMinorRounded(): Long = setScale(0, RoundingMode.HALF_UP).longValueExact()
