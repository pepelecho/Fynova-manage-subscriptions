package com.trama.fynova.domain.calc

import com.trama.fynova.domain.model.BillingPeriod
import com.trama.fynova.domain.model.PeriodUnit
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class RecurrenceCalculatorTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day)

    @Test fun monthlyFromEndOfMonthDoesNotDrift() {
        val dates = RecurrenceCalculator.occurrencesBetween(d(2026, 1, 31), BillingPeriod.MONTHLY, d(2026, 1, 1), d(2026, 4, 30))
        assertEquals(listOf(d(2026, 1, 31), d(2026, 2, 28), d(2026, 3, 31), d(2026, 4, 30)), dates)
    }

    @Test fun yearlyOnLeapDay() {
        val dates = RecurrenceCalculator.occurrencesBetween(d(2024, 2, 29), BillingPeriod.YEARLY, d(2024, 1, 1), d(2028, 12, 31))
        assertEquals(listOf(d(2024, 2, 29), d(2025, 2, 28), d(2026, 2, 28), d(2027, 2, 28), d(2028, 2, 29)), dates)
    }

    @Test fun weekly() {
        val dates = RecurrenceCalculator.occurrencesBetween(d(2026, 11, 2), BillingPeriod.WEEKLY, d(2026, 11, 10), d(2026, 11, 24))
        assertEquals(listOf(d(2026, 11, 16), d(2026, 11, 23)), dates)
    }

    @Test fun quarterly() {
        val dates = RecurrenceCalculator.occurrencesBetween(d(2026, 1, 15), BillingPeriod.QUARTERLY, d(2026, 1, 1), d(2026, 12, 31))
        assertEquals(listOf(d(2026, 1, 15), d(2026, 4, 15), d(2026, 7, 15), d(2026, 10, 15)), dates)
    }

    @Test fun rangeBoundsAreInclusive() {
        val dates = RecurrenceCalculator.occurrencesBetween(d(2026, 1, 10), BillingPeriod.MONTHLY, d(2026, 3, 10), d(2026, 4, 10))
        assertEquals(listOf(d(2026, 3, 10), d(2026, 4, 10)), dates)
    }

    @Test fun nothingBeforeStart() {
        val dates = RecurrenceCalculator.occurrencesBetween(d(2026, 6, 1), BillingPeriod.MONTHLY, d(2026, 1, 1), d(2026, 5, 31))
        assertEquals(emptyList<LocalDate>(), dates)
    }

    @Test fun customPeriodsInDaysWeeksMonthsAndYears() {
        val start = d(2026, 1, 31)
        assertEquals(listOf(d(2026, 1, 31), d(2026, 2, 10), d(2026, 2, 20), d(2026, 3, 2)), RecurrenceCalculator.occurrencesBetween(start, BillingPeriod(PeriodUnit.DAY, 10), d(2026, 1, 1), d(2026, 3, 5)))
        assertEquals(listOf(d(2026, 1, 31), d(2026, 2, 1), d(2026, 2, 2)), RecurrenceCalculator.occurrencesBetween(start, BillingPeriod(PeriodUnit.DAY), d(2026, 1, 1), d(2026, 2, 2)))
        assertEquals(listOf(d(2026, 1, 31), d(2026, 2, 14), d(2026, 2, 28)), RecurrenceCalculator.occurrencesBetween(start, BillingPeriod(PeriodUnit.WEEK, 2), d(2026, 1, 1), d(2026, 2, 28)))
        assertEquals(listOf(d(2026, 1, 31), d(2026, 3, 31)), RecurrenceCalculator.occurrencesBetween(start, BillingPeriod(PeriodUnit.MONTH, 2), d(2026, 1, 1), d(2026, 4, 30)))
        assertEquals(listOf(d(2026, 1, 31), d(2028, 1, 31)), RecurrenceCalculator.occurrencesBetween(start, BillingPeriod(PeriodUnit.YEAR, 2), d(2026, 1, 1), d(2029, 1, 1)))
    }

    @Test fun fastPathMatchesBruteForce() {
        val periods = listOf(BillingPeriod.WEEKLY, BillingPeriod.MONTHLY, BillingPeriod.QUARTERLY, BillingPeriod.YEARLY, BillingPeriod(PeriodUnit.DAY, 1), BillingPeriod(PeriodUnit.DAY, 45), BillingPeriod(PeriodUnit.WEEK, 3), BillingPeriod(PeriodUnit.MONTH, 18))
        for (start in listOf(d(2020, 1, 31), d(2024, 2, 29), d(2021, 12, 15))) {
            for (p in periods) {
                for (from in listOf(d(2022, 2, 28), d(2025, 3, 1), d(2026, 11, 18))) {
                    val expected = generateSequence(0L) { it + 1 }.map { RecurrenceCalculator.occurrence(start, p, it) }
                        .dropWhile { it < from }.take(3).toList()
                    val actual = RecurrenceCalculator.occurrencesFrom(start, p, from).take(3).toList()
                    assertEquals("$start $p $from", expected, actual)
                }
            }
        }
    }
}
