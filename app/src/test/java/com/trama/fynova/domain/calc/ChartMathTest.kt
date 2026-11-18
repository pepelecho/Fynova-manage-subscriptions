package com.trama.fynova.domain.calc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.YearMonth

class ChartMathTest {
    @Test fun axisScaleUsesNiceSteps() {
        val scale = AxisScale.forMax(9990, 100) // 99,90 €
        assertEquals(2000L, scale.stepMinor)
        assertEquals(10000L, scale.topMinor)
        assertEquals(listOf(0L, 2000, 4000, 6000, 8000, 10000), scale.ticks)
    }

    @Test fun axisScaleCoversMaxAndNeverUsesStepBelowOneUnit() {
        val small = AxisScale.forMax(250, 100) // 2,50 €
        assertTrue(small.topMinor >= 250)
        assertTrue(small.stepMinor >= 100)
        for (max in listOf(1L, 99, 100, 1234, 56789, 1_000_000)) {
            val s = AxisScale.forMax(max, 100)
            assertTrue("max=$max", s.topMinor >= max)
            assertTrue("max=$max", s.ticks.size <= 8)
        }
    }

    @Test fun axisScaleWithoutDecimals() {
        val s = AxisScale.forMax(1500, 1) // 1500 JPY
        assertTrue(s.topMinor >= 1500)
        assertEquals(0L, s.ticks.first())
    }

    @Test fun percentagesAlwaysSumTo100() {
        assertEquals(listOf(56, 29, 15), CategoryShares.percentages(listOf(4197, 2173, 1110)))
        assertEquals(100, CategoryShares.percentages(listOf(1, 1, 1)).sum())
        assertEquals(listOf(100), CategoryShares.percentages(listOf(555)))
        assertEquals(listOf(0, 0), CategoryShares.percentages(listOf(0, 0)))
    }

    @Test fun chartWindowSixMonthsHasThreeBackAndTwoAhead() {
        val months = ChartWindow.months(YearMonth.of(2026, 11), ChartRange.SIX, null)
        assertEquals(YearMonth.of(2026, 8), months.first())
        assertEquals(YearMonth.of(2027, 1), months.last())
        assertEquals(6, months.size)
    }

    @Test fun chartWindowTwelveAndAll() {
        val current = YearMonth.of(2026, 11)
        assertEquals(12, ChartWindow.months(current, ChartRange.TWELVE, null).size)
        val all = ChartWindow.months(current, ChartRange.ALL, YearMonth.of(2025, 6))
        assertEquals(YearMonth.of(2025, 6), all.first())
        assertEquals(YearMonth.of(2027, 1), all.last())
        // Sin historial antiguo, "Todo" no se queda más corto que 6 meses.
        assertEquals(6, ChartWindow.months(current, ChartRange.ALL, current).size)
    }
}
