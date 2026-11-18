package com.trama.fynova.domain.calc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

class CalendarGridTest {
    private val nov2026 = YearMonth.of(2026, 11) // el 1 de noviembre de 2026 es domingo

    @Test fun weekOrderStartsAtChosenDay() {
        assertEquals(DayOfWeek.MONDAY, CalendarGrid.weekOrder(DayOfWeek.MONDAY).first())
        assertEquals(DayOfWeek.SUNDAY, CalendarGrid.weekOrder(DayOfWeek.MONDAY).last())
        assertEquals(DayOfWeek.SUNDAY, CalendarGrid.weekOrder(DayOfWeek.SUNDAY).first())
        assertEquals(7, CalendarGrid.weekOrder(DayOfWeek.SATURDAY).distinct().size)
    }

    @Test fun mondayFirstNeedsSixLeadingBlanksWhenMonthStartsOnSunday() {
        val weeks = CalendarGrid.weeks(nov2026, DayOfWeek.MONDAY)
        assertEquals(6, weeks.size)
        assertEquals(List(6) { null } + LocalDate.of(2026, 11, 1), weeks[0])
        assertEquals(LocalDate.of(2026, 11, 30), weeks.last().first())
        assertNull(weeks.last()[1])
    }

    @Test fun sundayFirstStartsInFirstColumn() {
        val weeks = CalendarGrid.weeks(nov2026, DayOfWeek.SUNDAY)
        assertEquals(5, weeks.size)
        assertEquals(LocalDate.of(2026, 11, 1), weeks[0][0])
        assertEquals(LocalDate.of(2026, 11, 30), weeks[4][1])
    }

    @Test fun everyDayAppearsExactlyOnceAndRowsHaveSevenCells() {
        for (first in DayOfWeek.entries) {
            for (month in listOf(YearMonth.of(2026, 2), YearMonth.of(2024, 2), nov2026, YearMonth.of(2026, 3))) {
                val weeks = CalendarGrid.weeks(month, first)
                assertEquals(true, weeks.all { it.size == 7 })
                val days = weeks.flatten().filterNotNull()
                assertEquals((1..month.lengthOfMonth()).map { month.atDay(it) }, days)
            }
        }
    }
}
