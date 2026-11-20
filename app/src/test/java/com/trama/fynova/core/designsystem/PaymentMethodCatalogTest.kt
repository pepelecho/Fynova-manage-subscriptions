package com.trama.fynova.core.designsystem

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class PaymentMethodCatalogTest {
    private val resDir = listOf(File("src/main/res"), File("app/src/main/res")).first { it.isDirectory }

    private fun strings(folder: String): Map<String, String> {
        val root = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File(resDir, "$folder/strings.xml")).documentElement
        val nodes = root.getElementsByTagName("string")
        return (0 until nodes.length).associate { (nodes.item(it) as Element).getAttribute("name") to nodes.item(it).textContent }
    }

    @Test fun hasTheSeventeenRequestedMethodsInOrderWithPayPalAsDefault() {
        assertEquals(
            listOf(
                "cash", "credit_card", "debit_card", "paypal", "google_pay", "apple_pay", "stripe", "bank_transfer", "crypto",
                "mobile_payment", "alipay", "wechat", "bizum", "sepa", "klarna", "venmo", "interac",
            ),
            PaymentMethodCatalog.all.map { it.key },
        )
        assertEquals("paypal", PaymentMethodCatalog.DEFAULT_KEY)
        assertTrue(PaymentMethodCatalog.find(PaymentMethodCatalog.DEFAULT_KEY) != null)
    }

    @Test fun keysAreUniqueAndFallbackNamesMatchTheDefaultStrings() {
        assertEquals(PaymentMethodCatalog.all.size, PaymentMethodCatalog.all.map { it.key }.toSet().size)
        val english = strings("values")
        PaymentMethodCatalog.all.forEach { assertEquals("nombre en inglés de ${it.key}", english["pm_${it.key}"], it.englishName) }
    }

    @Test fun everyLanguageTranslatesEveryMethod() {
        for (folder in listOf("values", "values-es", "values-fr", "values-de", "values-it", "values-pt")) {
            val s = strings(folder)
            PaymentMethodCatalog.all.forEach { assertTrue("$folder no traduce pm_${it.key}", !s["pm_${it.key}"].isNullOrBlank()) }
        }
    }

    @Test fun legacyCardKeyStillHasAName() {
        assertTrue(paymentMethodNameRes("card") != null)
        assertEquals(null, paymentMethodNameRes("my_custom_method"))
    }
}
