package com.trama.fynova.core.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class MoneyFormatterTest {
    private val es: Locale = Locale.forLanguageTag("es-ES")

    // Según la versión de ICU/JDK el separador entre cifra y símbolo es NBSP o NNBSP.
    private fun norm(s: String) = s.replace(' ', ' ').replace(' ', ' ')

    @Test fun formatsEuroWithSpanishConventions() {
        assertEquals("74,80 €", norm(MoneyFormatter.format(7480, "EUR", es)))
    }

    @Test fun keepsSmallAmounts() {
        assertEquals("0,05 €", norm(MoneyFormatter.format(5, "EUR", es)))
    }

    @Test fun wholeAmountsForAxisLabels() {
        assertEquals("120 €", norm(MoneyFormatter.formatWhole(12000, "EUR", es)))
        assertEquals(100L, MoneyFormatter.minorUnit("EUR"))
        assertEquals(1L, MoneyFormatter.minorUnit("JPY"))
    }

    @Test fun followsTheLanguageOfTheApp() {
        assertEquals("€74.80", norm(MoneyFormatter.format(7480, "EUR", Locale.forLanguageTag("en-US"))))
        assertEquals("74,80 €", norm(MoneyFormatter.format(7480, "EUR", Locale.forLanguageTag("fr-FR"))))
        assertEquals("74,80 €", norm(MoneyFormatter.format(7480, "EUR", Locale.forLanguageTag("de-DE"))))
    }

    @Test fun groupsThousands() {
        assertEquals("1.234,56 €", norm(MoneyFormatter.format(123456, "EUR", es)))
    }
}
