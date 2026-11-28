package com.trama.fynova.feature.calendar

import com.trama.fynova.core.util.MoneyFormatter
import org.junit.Assert.assertEquals
import org.junit.Test

/** La variación de encima de cada barra se lee igual que el importe de la barra: nunca «+126,52» arriba y «127 €» abajo. */
class StripFormatTest {
    @Test fun theDeltaUsesTheSameFormatAsTheBarAmount() {
        // Primer mes a cero y el siguiente con 126,52 €: la variación es la propia cifra de la barra
        val bar = stripAmount(12652, "EUR")
        assertEquals("+$bar", deltaText(12652, "EUR"))
        assertEquals("−$bar", deltaText(-12652, "EUR"))
    }

    @Test fun belowOneHundredBothKeepTwoDecimalsAndFromOneHundredBothDropThem() {
        listOf(5L, 99, 4530, 9999, 10000, 12652, 123456).forEach { minor ->
            assertEquals("+${stripAmount(minor, "EUR")}", deltaText(minor, "EUR"))
        }
        // Por debajo de 100: con decimales; desde 100: sin ellos
        assertEquals(MoneyFormatter.format(4530, "EUR"), stripAmount(4530, "EUR"))
        assertEquals(MoneyFormatter.formatWhole(12652, "EUR"), stripAmount(12652, "EUR"))
        assertEquals(MoneyFormatter.formatWhole(10000, "EUR"), stripAmount(10000, "EUR"))
        assertEquals(MoneyFormatter.format(9999, "EUR"), stripAmount(9999, "EUR"))
    }

    @Test fun noChangeShowsNothing() {
        assertEquals("", deltaText(0, "EUR"))
    }
}
