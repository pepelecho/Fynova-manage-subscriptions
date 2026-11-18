package com.trama.fynova.core.util

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateFormats {
    private val Spanish: Locale = Locale.forLanguageTag("es-ES")
    private val short = DateTimeFormatter.ofPattern("d MMM yyyy", Spanish)

    /** "17 nov 2026" (sin el punto de la abreviatura que añaden algunos JDK). */
    fun short(date: LocalDate): String = short.format(date).replace(".", "")
}
