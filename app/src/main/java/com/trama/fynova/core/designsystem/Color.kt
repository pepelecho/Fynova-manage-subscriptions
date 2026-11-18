package com.trama.fynova.core.designsystem

import androidx.compose.ui.graphics.Color

/**
 * Tokens de color de Fynova, extraídos de las capturas de referencia.
 * Los valores son una primera aproximación y se afinarán al construir cada pantalla.
 */
object FynovaPalette {
    // Marca (tema claro)
    val Blue600 = Color(0xFF0A3BE8)      // azul principal: importes, botones, iconos
    val Blue800 = Color(0xFF0B2FB3)      // inicio del degradado de cabecera
    val Blue900 = Color(0xFF0A2A9E)      // fin del degradado de cabecera
    val Blue50 = Color(0xFFEAF0FF)       // chips y fondos de iconos
    val Blue100 = Color(0xFFDCE6FF)

    // Neutros claros
    val Background = Color(0xFFF6F8FD)
    val Surface = Color(0xFFFFFFFF)
    val TextPrimary = Color(0xFF0F172A)
    val TextSecondary = Color(0xFF64748B) // gris azulado
    val Outline = Color(0xFFE2E8F5)

    // Semánticos
    val Positive = Color(0xFF16A34A)
    val PositiveContainer = Color(0xFFDDF5E6)
    val Negative = Color(0xFFDC2626)

    // Neutros oscuros (diseño propio, las capturas solo muestran el tema claro)
    val DarkBackground = Color(0xFF0B1020)
    val DarkSurface = Color(0xFF151B30)
    val DarkTextPrimary = Color(0xFFF1F5FF)
    val DarkTextSecondary = Color(0xFF9AA7C7)
    val DarkOutline = Color(0xFF28304D)
    val DarkPrimary = Color(0xFF6C8CFF)
    val DarkPrimaryContainer = Color(0xFF1E2A5A)
}
