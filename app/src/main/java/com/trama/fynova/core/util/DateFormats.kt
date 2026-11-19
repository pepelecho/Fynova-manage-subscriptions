package com.trama.fynova.core.util

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

object DateFormats {
    /** Fecha corta en el formato habitual del idioma: "17 nov 2026", "Nov 17, 2026", "17.11.2026"… */
    fun short(date: LocalDate, locale: Locale = Locale.getDefault()): String =
        DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale).format(date)

    /** Fecha completa para lectores de pantalla: "jueves, 19 de noviembre de 2026". */
    fun full(date: LocalDate, locale: Locale = Locale.getDefault()): String =
        DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale).format(date)
}
