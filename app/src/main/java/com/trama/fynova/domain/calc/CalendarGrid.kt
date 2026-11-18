package com.trama.fynova.domain.calc

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/** Estructura de la cuadrícula mensual del calendario. */
object CalendarGrid {
    /** Los siete días empezando por [first]. */
    fun weekOrder(first: DayOfWeek): List<DayOfWeek> = (0L..6L).map { first.plus(it) }

    /** Semanas del mes (filas de 7); `null` = hueco de otro mes. */
    fun weeks(month: YearMonth, first: DayOfWeek): List<List<LocalDate?>> {
        val lead = (month.atDay(1).dayOfWeek.value - first.value + 7) % 7
        val days: List<LocalDate?> = List(lead) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
        val padded = days + List((7 - days.size % 7) % 7) { null }
        return padded.chunked(7)
    }
}
