package com.trama.fynova.core.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class CurrencyCatalogTest {
    private val languages = listOf("es", "en", "fr", "de", "it", "pt-PT").map(Locale::forLanguageTag)

    @Test fun listIsLargeWithoutDuplicatesAndEveryCodeIsValid() {
        val all = CurrencyCatalog.all
        assertTrue("solo ${all.size} divisas", all.size > 140)
        assertEquals(all.size, all.toSet().size)
        assertTrue(all.all { Regex("[A-Z]{3}").matches(it) })
        // Sin metales, fondos, unidades de cuenta ni monedas históricas.
        val excluded = listOf("XAU", "XAG", "XPT", "XPD", "XDR", "XXX", "XTS", "CLF", "USN", "CHE", "CHW", "UYI", "BOV", "MXV", "COU", "DEM", "FRF", "HRK", "BYR", "VEF")
        assertTrue(excluded.none { it in all })
    }

    @Test fun popularCurrenciesAreAllInTheCatalogInTheRequestedOrder() {
        val popular = CurrencyCatalog.popular
        assertEquals(46, popular.size)
        assertEquals(46, popular.toSet().size)
        assertTrue(popular.all { it in CurrencyCatalog.all })
        assertEquals(listOf("EUR", "USD", "GBP", "CHF", "JPY"), popular.take(5))
        assertEquals("GHS", popular.last())
    }

    @Test fun namesComeInEveryLanguageOfTheApp() {
        for (locale in languages) {
            for (code in CurrencyCatalog.all) assertTrue("$code en $locale", CurrencyCatalog.name(code, locale).isNotBlank())
        }
        assertEquals("Euro", CurrencyCatalog.name("EUR", Locale.forLanguageTag("es")))
        assertEquals("Dólar estadounidense", CurrencyCatalog.name("USD", Locale.forLanguageTag("es")))
        assertEquals("US Dollar", CurrencyCatalog.name("USD", Locale.ENGLISH))
    }

    @Test fun fractionDigitsAreSupportedByMoneyHandling() {
        assertTrue(CurrencyCatalog.all.all { CurrencyCatalog.digits(it) in 0..3 })
        assertEquals(0, CurrencyCatalog.digits("JPY"))
        assertEquals(2, CurrencyCatalog.digits("EUR"))
        assertEquals(3, CurrencyCatalog.digits("KWD"))
    }

    @Test fun sortedByNameFollowsTheLanguage() {
        val sorted = CurrencyCatalog.sortedByName(Locale.forLanguageTag("es"))
        assertEquals(CurrencyCatalog.all.size, sorted.size)
        val names = sorted.map { CurrencyCatalog.name(it, Locale.forLanguageTag("es")) }
        assertTrue(names.first().startsWith("A"))
    }

    @Test fun switchingCurrencyKeepsTheNumber() {
        // 13,99 € -> 14 ¥ -> 13,990 KD, y la vuelta a euros
        assertEquals(1399L, MoneyScale.rescale(1399, 2, 2))
        assertEquals(14L, MoneyScale.rescale(1399, 2, 0))
        assertEquals(13990L, MoneyScale.rescale(1399, 2, 3))
        assertEquals(1400L, MoneyScale.rescale(14, 0, 2))
        assertEquals(1500L, MoneyScale.rescale(1500, 0, 0))
        assertEquals(150000L, MoneyScale.rescale(1500, 0, 2))
        // Redondea al más cercano y un importe positivo nunca se queda en 0
        assertEquals(15L, MoneyScale.rescale(1450, 2, 0))
        assertEquals(1L, MoneyScale.rescale(30, 2, 0))
        assertEquals(0L, MoneyScale.rescale(0, 2, 0))
    }
}
