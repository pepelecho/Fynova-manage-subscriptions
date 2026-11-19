package com.trama.fynova.domain.model

import java.time.DayOfWeek

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Preferencias del usuario. Los valores por defecto son los de una instalación nueva. */
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** Color principal ARGB elegido por el usuario; null = azul de Fynova. */
    val primaryColorArgb: Long? = null,
    /** Código ISO 4217. Solo cambia el formato mostrado: no hay conversión de divisas. */
    val currencyCode: String = "EUR",
    val firstDayOfWeek: DayOfWeek = DayOfWeek.MONDAY,
    val remindersEnabled: Boolean = true,
    val defaultReminderDaysBefore: Int = 1,
    /** Idioma elegido en la app ("es", "pt-PT"…); null = el del sistema. Copia para código sin pantalla (avisos). */
    val languageTag: String? = null,
    /** Los próximos cobros que muestran Inicio y Calendario son los de los próximos N días. */
    val upcomingDays: Int = 15,
    /** Hora del aviso de cobro, en minutos desde la medianoche (540 = 9:00). */
    val reminderMinutes: Int = 540,
)
