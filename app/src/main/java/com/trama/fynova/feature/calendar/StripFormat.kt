package com.trama.fynova.feature.calendar

import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.trama.fynova.core.util.MoneyFormatter

/** Desde este importe (100.000 en monedas de 2 decimales) los céntimos se omiten para que la cifra quepa en la columna. */
private const val WHOLE_FROM_UNITS = 100_000L

/**
 * Importe de la tira de meses, siempre con céntimos (p. ej. «126,52 €», «1.235,53 €»), de modo que las cuentas se puedan comprobar:
 * variación = mes − mes anterior. Solo a partir de 100.000 se omiten los céntimos. La cifra cabe en la columna reduciendo la letra
 * ([stripFontSize]), no quitando datos.
 */
internal fun stripAmount(minor: Long, currencyCode: String): String {
    val unit = MoneyFormatter.minorUnit(currencyCode)
    return if (minor >= WHOLE_FROM_UNITS * unit) MoneyFormatter.formatWhole(minor, currencyCode) else MoneyFormatter.format(minor, currencyCode)
}

/** Variación con el mes anterior («+126,52 €», «−76,63 €»), con el mismo formato que [stripAmount]; vacío si no cambia. */
internal fun deltaText(delta: Long, currencyCode: String): String = when {
    delta > 0 -> "+" + stripAmount(delta, currencyCode)
    delta < 0 -> "−" + stripAmount(-delta, currencyCode)
    else -> ""
}

/** Tamaño de letra para que [text] quepa en una columna de la tira: baja un punto o dos cuando la cifra es larga. */
internal fun stripFontSize(text: String): TextUnit = when {
    text.length <= 8 -> 11.sp
    text.length == 9 -> 10.sp
    text.length == 10 -> 9.sp
    else -> 8.sp
}
