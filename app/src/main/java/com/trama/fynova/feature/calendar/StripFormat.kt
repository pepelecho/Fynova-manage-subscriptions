package com.trama.fynova.feature.calendar

import com.trama.fynova.core.util.MoneyFormatter

/**
 * Importe corto de la tira de meses: con decimales por debajo de 100 y sin decimales a partir de 100, para que quepa en la columna.
 * Lo usan tanto el importe de la barra como la variación de encima, de modo que siempre se leen igual.
 */
internal fun stripAmount(minor: Long, currencyCode: String): String {
    val unit = MoneyFormatter.minorUnit(currencyCode)
    return if (minor >= 100 * unit) MoneyFormatter.formatWhole(minor, currencyCode) else MoneyFormatter.format(minor, currencyCode)
}

/** Variación con el mes anterior («+127 €», «−45,30 €»), con el mismo formato que [stripAmount]; vacío si no cambia. */
internal fun deltaText(delta: Long, currencyCode: String): String = when {
    delta > 0 -> "+" + stripAmount(delta, currencyCode)
    delta < 0 -> "−" + stripAmount(-delta, currencyCode)
    else -> ""
}
