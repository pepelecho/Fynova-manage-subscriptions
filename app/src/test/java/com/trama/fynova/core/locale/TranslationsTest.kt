package com.trama.fynova.core.locale

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Comprueba que todos los idiomas tienen exactamente los mismos textos que el idioma por defecto (inglés):
 * ni faltan traducciones ni sobran, las listas tienen la misma longitud, los plurales tienen "one" y "other"
 * y cada texto conserva sus marcadores (%1$s, %2$d…). Así una fase nueva no puede dejar textos sin traducir.
 */
class TranslationsTest {
    private data class Resources(
        val strings: Map<String, String>,
        val untranslatable: Set<String>,
        val plurals: Map<String, Map<String, String>>,
        val arrays: Map<String, List<String>>,
    )

    private val resDir: File = listOf(File("src/main/res"), File("app/src/main/res")).first { it.isDirectory }
    private val languages = listOf("es", "fr", "de", "it", "pt")

    private fun load(folder: String): Resources {
        val file = File(resDir, "$folder/strings.xml")
        require(file.isFile) { "Falta $file" }
        val root = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).documentElement
        val strings = mutableMapOf<String, String>()
        val untranslatable = mutableSetOf<String>()
        val plurals = mutableMapOf<String, Map<String, String>>()
        val arrays = mutableMapOf<String, List<String>>()
        val nodes = root.childNodes
        for (i in 0 until nodes.length) {
            val e = nodes.item(i) as? Element ?: continue
            val name = e.getAttribute("name")
            when (e.tagName) {
                "string" -> if (e.getAttribute("translatable") == "false") untranslatable += name else strings[name] = e.textContent
                "plurals" -> {
                    val items = e.getElementsByTagName("item")
                    plurals[name] = (0 until items.length).associate { (items.item(it) as Element).getAttribute("quantity") to items.item(it).textContent }
                }
                "string-array" -> {
                    val items = e.getElementsByTagName("item")
                    arrays[name] = (0 until items.length).map { items.item(it).textContent }
                }
            }
        }
        return Resources(strings, untranslatable, plurals, arrays)
    }

    private fun placeholders(text: String) = Regex("%(\\d+\\$)?[sd]").findAll(text).map { it.value }.sorted().toList()

    private val base = load("values")

    @Test fun everyLanguageHasExactlyTheSameKeysAsTheDefault() {
        for (lang in languages) {
            val res = load("values-$lang")
            assertEquals("textos que faltan o sobran en $lang", base.strings.keys.sorted(), res.strings.keys.sorted())
            assertEquals("plurales en $lang", base.plurals.keys.sorted(), res.plurals.keys.sorted())
            assertEquals("listas en $lang", base.arrays.keys.sorted(), res.arrays.keys.sorted())
        }
    }

    @Test fun untranslatableTextsAreOnlyDefinedOnce() {
        for (lang in languages) {
            val res = load("values-$lang")
            assertTrue("$lang redefine textos que no se traducen: ${res.untranslatable}", res.untranslatable.isEmpty())
            assertTrue("$lang traduce algo marcado como no traducible", res.strings.keys.none { it in base.untranslatable })
        }
    }

    @Test fun placeholdersAreKeptInEveryTranslation() {
        for (lang in languages) {
            val res = load("values-$lang")
            for ((key, english) in base.strings) {
                assertEquals("marcadores de '$key' en $lang", placeholders(english), placeholders(res.strings.getValue(key)))
            }
            for ((key, quantities) in base.plurals) {
                for ((q, english) in quantities) {
                    val translated = res.plurals.getValue(key)[q] ?: continue
                    assertEquals("marcadores de plural '$key'/$q en $lang", placeholders(english), placeholders(translated))
                }
            }
        }
    }

    @Test fun listsHaveTheSameLengthAndPluralsAreComplete() {
        for (lang in languages) {
            val res = load("values-$lang")
            for ((key, items) in base.arrays) assertEquals("longitud de la lista '$key' en $lang", items.size, res.arrays.getValue(key).size)
            for ((key, quantities) in res.plurals) assertTrue("plural '$key' en $lang necesita one y other", quantities.keys.containsAll(listOf("one", "other")))
        }
    }

    @Test fun noTextIsEmpty() {
        for (lang in listOf("") + languages) {
            val res = load(if (lang.isEmpty()) "values" else "values-$lang")
            assertTrue("textos vacíos en '$lang'", res.strings.values.none { it.isBlank() })
            assertTrue("elementos de lista vacíos en '$lang'", res.arrays.values.flatten().none { it.isBlank() })
        }
    }
}
