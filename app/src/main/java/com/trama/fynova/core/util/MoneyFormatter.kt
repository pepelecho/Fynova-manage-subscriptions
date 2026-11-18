package com.trama.fynova.core.util

import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

/**
 * Formatea importes en céntimos con la moneda elegida en Configuración.
 * Solo cambia el símbolo y el formato: no hay conversión de divisas.
 * El idioma de la interfaz es el español, así que el formato numérico es el de España.
 */
object MoneyFormatter {
    private val Spanish: Locale = Locale.forLanguageTag("es-ES")

    fun format(minor: Long, currencyCode: String, locale: Locale = Spanish): String {
        val currency = Currency.getInstance(currencyCode)
        val formatter = NumberFormat.getCurrencyInstance(locale).apply { this.currency = currency }
        return formatter.format(BigDecimal(minor).movePointLeft(currency.defaultFractionDigits))
    }

    /** Sin decimales ("120 €"), para etiquetas de ejes. */
    fun formatWhole(minor: Long, currencyCode: String, locale: Locale = Spanish): String {
        val currency = Currency.getInstance(currencyCode)
        val formatter = NumberFormat.getCurrencyInstance(locale).apply {
            this.currency = currency
            maximumFractionDigits = 0
            minimumFractionDigits = 0
        }
        return formatter.format(BigDecimal(minor).movePointLeft(currency.defaultFractionDigits))
    }

    /** Céntimos por unidad mayor de la moneda (100 para el euro, 1 para el yen). */
    fun minorUnit(currencyCode: String): Long {
        var unit = 1L
        repeat(Currency.getInstance(currencyCode).defaultFractionDigits) { unit *= 10 }
        return unit
    }
}
