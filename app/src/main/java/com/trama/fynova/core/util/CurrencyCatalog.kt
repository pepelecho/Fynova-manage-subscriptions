package com.trama.fynova.core.util

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.Collator
import java.util.Currency
import java.util.Locale

/**
 * Catálogo de divisas: las divisas de curso legal del estándar ISO 4217 (sin metales, fondos, unidades de cuenta
 * ni monedas históricas). Los códigos son los de la tabla oficial; los nombres NO se guardan aquí: salen del
 * sistema en el idioma de la app ([name]), así que están traducidos a cualquier idioma sin añadir textos.
 */
object CurrencyCatalog {
    private val ACTIVE: List<String> = (
        "AED AFN ALL AMD AOA ARS AUD AWG AZN BAM BBD BDT BHD BIF BMD BND BOB BRL BSD BTN BWP BYN BZD CAD CDF CHF CLP CNY " +
            "COP CRC CUP CVE CZK DJF DKK DOP DZD EGP ERN ETB EUR FJD FKP GBP GEL GHS GIP GMD GNF GTQ GYD HKD HNL HTG HUF " +
            "IDR ILS INR IQD IRR ISK JMD JOD JPY KES KGS KHR KMF KPW KRW KWD KYD KZT LAK LBP LKR LRD LSL LYD MAD MDL MGA " +
            "MKD MMK MNT MOP MRU MUR MVR MWK MXN MYR MZN NAD NGN NIO NOK NPR NZD OMR PAB PEN PGK PHP PKR PLN PYG QAR RON " +
            "RSD RUB RWF SAR SBD SCR SDG SEK SGD SHP SLE SOS SRD SSP STN SVC SYP SZL THB TJS TMT TND TOP TRY TTD TWD TZS " +
            "UAH UGX USD UYU UZS VES VND VUV WST XAF XCD XCG XOF XPF YER ZAR ZMW ZWG"
        ).split(" ")

    /** Las más habituales, en este orden: salen primero en el selector. */
    val popular: List<String> = (
        "EUR USD GBP CHF JPY CNY CAD AUD NZD INR BRL MXN ARS CLP COP PEN UYU KRW SGD HKD TWD THB IDR MYR PHP VND AED SAR " +
            "QAR TRY RUB UAH PLN CZK HUF RON SEK NOK DKK ISK ZAR EGP MAD NGN KES GHS"
        ).split(" ")

    /** Códigos de la lista que el sistema reconoce (una versión antigua de Android podría no conocer alguna reciente). */
    val all: List<String> = ACTIVE.filter { code -> runCatching { Currency.getInstance(code) }.isSuccess }

    fun isSupported(code: String): Boolean = code in all

    /** Nombre en el idioma indicado, con la primera letra en mayúscula («Euro», «Dólar estadounidense»…). */
    fun name(code: String, locale: Locale = Locale.getDefault()): String =
        Currency.getInstance(code).getDisplayName(locale).replaceFirstChar { it.titlecase(locale) }

    fun symbol(code: String, locale: Locale = Locale.getDefault()): String = Currency.getInstance(code).getSymbol(locale)

    /** Decimales de la divisa (0 para el yen, 2 para el euro, 3 para el dinar kuwaití). */
    fun digits(code: String): Int = Currency.getInstance(code).defaultFractionDigits

    /** Todas las divisas ordenadas por su nombre en el idioma indicado. */
    fun sortedByName(locale: Locale = Locale.getDefault()): List<String> {
        val collator = Collator.getInstance(locale)
        return all.sortedWith { a, b -> collator.compare(name(a, locale), name(b, locale)) }
    }
}

/**
 * Los importes se guardan en la unidad menor de la divisa (céntimos, o yenes enteros en el yen). Al cambiar
 * de divisa se conserva el NÚMERO (13,99 € pasan a 14 ¥ y 13,990 KD), así que hay que reescalar lo guardado.
 */
object MoneyScale {
    fun rescale(minor: Long, fromDigits: Int, toDigits: Int): Long {
        if (fromDigits == toDigits) return minor
        val scaled = BigDecimal(minor).movePointRight(toDigits - fromDigits).setScale(0, RoundingMode.HALF_UP).toLong()
        // Un importe positivo nunca se queda en 0 al pasar a una divisa con menos decimales.
        return if (minor > 0 && scaled == 0L) 1 else scaled
    }
}
