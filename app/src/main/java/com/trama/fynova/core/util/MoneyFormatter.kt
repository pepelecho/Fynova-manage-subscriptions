package com.trama.fynova.core.util

import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

/**
 * Formatea importes en céntimos con la moneda elegida en Configuración.
 * Solo cambia el símbolo y el formato: no hay conversión de divisas.
 * El formato numérico sigue el idioma de la app (coma o punto decimal, posición del símbolo…).
 */
object MoneyFormatter {

    fun format(minor: Long, currencyCode: String, locale: Locale = Locale.getDefault()): String {
        val currency = Currency.getInstance(currencyCode)
        val formatter = NumberFormat.getCurrencyInstance(locale).apply { this.currency = currency 
            // Los decimales son los de la moneda (el yen no lleva), con independencia de la moneda por defecto del idioma
            minimumFractionDigits = currency.defaultFractionDigits
            maximumFractionDigits = currency.defaultFractionDigits
        }
        return formatter.format(BigDecimal(minor).movePointLeft(currency.defaultFractionDigits))
    }

    /** Sin decimales ("120 €"), para etiquetas de ejes. */
    fun formatWhole(minor: Long, currencyCode: String, locale: Locale = Locale.getDefault()): String {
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
