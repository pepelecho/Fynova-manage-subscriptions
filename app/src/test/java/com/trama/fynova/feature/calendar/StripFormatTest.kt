package com.trama.fynova.feature.calendar

import androidx.compose.ui.unit.sp
import com.trama.fynova.core.util.MoneyFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Las cifras de la tira de meses se pueden comprobar con una calculadora: siempre con céntimos, y la variación de encima de cada
 * barra es exactamente el importe de su barra menos el del mes anterior.
 */
class StripFormatTest {
    @Test fun amountsAlwaysKeepTheirCents() {
        listOf(5L, 99, 4530, 9999, 10000, 12652, 123553, 1_000_000).forEach { minor ->
            assertEquals(MoneyFormatter.format(minor, "EUR"), stripAmount(minor, "EUR"))
        }
    }

    @Test fun onlyFromOneHundredThousandTheCentsAreDropped() {
        assertEquals(MoneyFormatter.format(9_999_999, "EUR"), stripAmount(9_999_999, "EUR"))
        assertEquals(MoneyFormatter.formatWhole(10_000_000, "EUR"), stripAmount(10_000_000, "EUR"))
    }

    @Test fun theDeltaUsesTheSameFormatAsTheBars() {
        val bar = stripAmount(12652, "EUR")
        assertEquals("+$bar", deltaText(12652, "EUR"))
        assertEquals("−$bar", deltaText(-12652, "EUR"))
        assertEquals("", deltaText(0, "EUR"))
    }

    @Test fun theThreeFiguresOfTheExampleAddUpExactly() {
        // Este mes 126,52 €; el siguiente 49,89 € (variación −76,63 €): la resta se comprueba a simple vista
        val thisMonth = 12652L
        val next = 4989L
        assertEquals(-7663L, next - thisMonth)
        assertEquals("−" + stripAmount(7663, "EUR"), deltaText(next - thisMonth, "EUR"))
        assertEquals(MoneyFormatter.format(12652, "EUR"), stripAmount(thisMonth, "EUR"))
        assertEquals(MoneyFormatter.format(4989, "EUR"), stripAmount(next, "EUR"))
    }

    @Test fun longerFiguresShrinkTheLetterToFitTheColumn() {
        val short = stripFontSize(stripAmount(4989, "EUR"))
        val long = stripFontSize(stripAmount(123553, "EUR"))   // 1.235,53 €
        assertTrue(long.value < short.value)
        assertEquals(11.sp, stripFontSize("126,52 €"))
        assertEquals(8.sp, stripFontSize("+12.345,67 €"))
    }
}
