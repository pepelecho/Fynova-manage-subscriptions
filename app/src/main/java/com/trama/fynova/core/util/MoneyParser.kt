package com.trama.fynova.core.util

import java.math.BigDecimal
import java.util.Currency

/** Lectura y escritura del importe tal y como lo teclea el usuario ("10,99"). */
object MoneyParser {
    private const val MAX_INTEGER_DIGITS = 9

    private fun fractionDigits(currencyCode: String) = Currency.getInstance(currencyCode).defaultFractionDigits

    /** Filtra lo que escribe el usuario: solo cifras y un separador, con los decimales de la moneda. */
    fun sanitize(raw: String, currencyCode: String): String {
        val fd = fractionDigits(currencyCode)
        val out = StringBuilder()
        var separatorAt = -1
        for (c in raw) {
            when {
                c.isDigit() -> {
                    val decimals = if (separatorAt < 0) 0 else out.length - separatorAt - 1
                    val integers = if (separatorAt < 0) out.length else separatorAt
                    if (separatorAt >= 0 && decimals < fd) out.append(c)
                    else if (separatorAt < 0 && integers < MAX_INTEGER_DIGITS) out.append(c)
                }
                (c == ',' || c == '.') && separatorAt < 0 && fd > 0 && out.isNotEmpty() -> {
                    separatorAt = out.length
                    out.append(',')
                }
            }
        }
        return out.toString()
    }

    /** Importe en céntimos, o null si el texto está vacío o no es un número válido. */
    fun parse(text: String, currencyCode: String): Long? {
        val fd = fractionDigits(currencyCode)
        val normalized = text.trim().replace(',', '.').removeSuffix(".")
        if (normalized.isEmpty() || !Regex("""\d+(\.\d+)?""").matches(normalized)) return null
        val decimals = normalized.substringAfter('.', "").length
        if (decimals > fd || normalized.substringBefore('.').length > MAX_INTEGER_DIGITS) return null
        return BigDecimal(normalized).movePointRight(fd).longValueExact()
    }

    /** Importe en céntimos escrito como en el campo: "10,99", "5" o "0,05". */
    fun toInputText(minor: Long, currencyCode: String): String {
        val fd = fractionDigits(currencyCode)
        if (fd == 0) return minor.toString()
        val s = BigDecimal(minor).movePointLeft(fd).toPlainString().replace('.', ',')
        return s.removeSuffix(",00").let { if (it.endsWith("0") && it.contains(',')) it.trimEnd('0') else it }
    }
}
