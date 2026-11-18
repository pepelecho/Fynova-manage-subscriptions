package com.trama.fynova.feature.settings

import androidx.annotation.StringRes
import com.trama.fynova.R
import java.time.DayOfWeek

/** Color principal elegible. `argb == null` es el azul de Fynova (el del diseño). */
data class ColorOption(@StringRes val name: Int, val argb: Long?, val preview: Long)

val ColorOptions = listOf(
    ColorOption(R.string.color_fynova_blue, null, 0xFF0A3BE8),
    ColorOption(R.string.color_indigo, 0xFF4F46E5, 0xFF4F46E5),
    ColorOption(R.string.color_violet, 0xFF7C3AED, 0xFF7C3AED),
    ColorOption(R.string.color_teal, 0xFF0D9488, 0xFF0D9488),
    ColorOption(R.string.color_green, 0xFF16A34A, 0xFF16A34A),
    ColorOption(R.string.color_orange, 0xFFEA580C, 0xFFEA580C),
    ColorOption(R.string.color_pink, 0xFFDB2777, 0xFFDB2777),
    ColorOption(R.string.color_red, 0xFFDC2626, 0xFFDC2626),
)

/**
 * Monedas ofrecidas. Todas tienen 2 decimales: cambiar de moneda solo cambia el símbolo
 * (no hay conversión), y con otra cantidad de decimales los importes guardados se leerían mal.
 */
data class CurrencyOption(val code: String, @StringRes val name: Int)

val CurrencyOptions = listOf(
    CurrencyOption("EUR", R.string.currency_eur),
    CurrencyOption("USD", R.string.currency_usd),
    CurrencyOption("GBP", R.string.currency_gbp),
    CurrencyOption("CHF", R.string.currency_chf),
    CurrencyOption("MXN", R.string.currency_mxn),
    CurrencyOption("ARS", R.string.currency_ars),
    CurrencyOption("COP", R.string.currency_cop),
    CurrencyOption("PEN", R.string.currency_pen),
    CurrencyOption("UYU", R.string.currency_uyu),
)

val FirstDayOptions = listOf(
    DayOfWeek.MONDAY to R.string.day_monday,
    DayOfWeek.SUNDAY to R.string.day_sunday,
    DayOfWeek.SATURDAY to R.string.day_saturday,
)

/** Antelaciones del aviso: días antes del cobro. */
val ReminderDaysOptions = listOf(
    0 to R.string.reminder_days_0,
    1 to R.string.reminder_days_1,
    2 to R.string.reminder_days_2,
    3 to R.string.reminder_days_3,
    7 to R.string.reminder_days_7,
)
