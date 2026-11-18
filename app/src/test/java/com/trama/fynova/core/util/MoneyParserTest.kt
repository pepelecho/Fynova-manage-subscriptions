package com.trama.fynova.core.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MoneyParserTest {
    @Test fun parsesCommaAndDot() {
        assertEquals(1050L, MoneyParser.parse("10,5", "EUR"))
        assertEquals(1050L, MoneyParser.parse("10.50", "EUR"))
        assertEquals(1000L, MoneyParser.parse("10", "EUR"))
        assertEquals(1000L, MoneyParser.parse("10,", "EUR"))
        assertEquals(5L, MoneyParser.parse("0,05", "EUR"))
    }

    @Test fun rejectsInvalidText() {
        assertNull(MoneyParser.parse("", "EUR"))
        assertNull(MoneyParser.parse("abc", "EUR"))
        assertNull(MoneyParser.parse("1,234", "EUR")) // 3 decimales
        assertNull(MoneyParser.parse("-5", "EUR"))
        assertNull(MoneyParser.parse("1.2.3", "EUR"))
    }

    @Test fun currencyWithoutDecimals() {
        assertEquals(1500L, MoneyParser.parse("1500", "JPY"))
        assertNull(MoneyParser.parse("15,5", "JPY"))
    }

    @Test fun sanitizeKeepsOnlyValidCharacters() {
        assertEquals("12,3", MoneyParser.sanitize("12a,3", "EUR"))
        assertEquals("12,34", MoneyParser.sanitize("12,3456", "EUR"))
        assertEquals("12,3", MoneyParser.sanitize("12,3,", "EUR"))
        assertEquals("5", MoneyParser.sanitize(",5", "EUR")) // el separador no puede ir primero
        assertEquals("12345", MoneyParser.sanitize("1234,5", "JPY")) // sin decimales no hay separador
    }

    @Test fun toInputTextRoundTrips() {
        assertEquals("10,99", MoneyParser.toInputText(1099, "EUR"))
        assertEquals("5", MoneyParser.toInputText(500, "EUR"))
        assertEquals("10,5", MoneyParser.toInputText(1050, "EUR"))
        assertEquals("0,05", MoneyParser.toInputText(5, "EUR"))
        for (v in listOf(1L, 99L, 1000L, 1099L, 123456L)) {
            assertEquals(v, MoneyParser.parse(MoneyParser.toInputText(v, "EUR"), "EUR"))
        }
    }
}
