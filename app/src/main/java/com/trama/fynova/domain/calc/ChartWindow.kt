package com.trama.fynova.domain.calc

import java.time.YearMonth

enum class ChartRange { SIX, TWELVE, ALL }

/**
 * Meses que dibuja el gráfico de evolución: siempre incluye 2 meses futuros tras el actual
 * (proyección de cobros ya programados) y, hacia atrás, 3 (6 meses), 9 (12 meses) o todo el historial.
 */
object ChartWindow {
    private const val MAX_MONTHS_BACK = 119

    fun months(current: YearMonth, range: ChartRange, earliest: YearMonth?): List<YearMonth> {
        val start = when (range) {
            ChartRange.SIX -> current.minusMonths(3)
            ChartRange.TWELVE -> current.minusMonths(9)
            ChartRange.ALL -> minOf(earliest ?: current, current.minusMonths(3)).let { maxOf(it, current.minusMonths(MAX_MONTHS_BACK.toLong())) }
        }
        val end = current.plusMonths(2)
        return generateSequence(start) { it.plusMonths(1) }.takeWhile { it <= end }.toList()
    }
}
