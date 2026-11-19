package com.trama.fynova.core.designsystem

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** El catálogo de categorías no puede perder claves ni desincronizarse de sus traducciones. */
class CategoryCatalogTest {
    private val resDir = listOf(File("src/main/res"), File("app/src/main/res")).first { it.isDirectory }

    private fun strings(folder: String): Map<String, String> {
        val root = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File(resDir, "$folder/strings.xml")).documentElement
        val nodes = root.getElementsByTagName("string")
        return (0 until nodes.length).associate { (nodes.item(it) as Element).getAttribute("name") to nodes.item(it).textContent }
    }

    @Test fun hasSeventyCategoriesInTenFamilies() {
        assertEquals(70, CategoryCatalog.all.size)
        assertEquals(10, CategoryCatalog.families.size)
        assertEquals(CategoryCatalog.families.toSet(), CategoryCatalog.all.map { it.family }.toSet())
    }

    @Test fun keysAreUniqueStableIdentifiers() {
        val keys = CategoryCatalog.all.map { it.key }
        assertEquals(keys.size, keys.toSet().size)
        assertTrue(keys.all { Regex("[a-z]+(_[a-z]+)*").matches(it) })
        // Las claves se guardan en copias de seguridad de los usuarios: estas no deben cambiar nunca.
        assertTrue(keys.containsAll(listOf("electricity", "streaming", "gyms_sports_centers", "hotels_lodging", "travel_tourism")))
        // Las categorías de las primeras versiones siguen siendo válidas pero no forman parte del catálogo.
        assertTrue(listOf("entertainment", "productivity", "home").none { it in keys })
    }

    @Test fun colorsAreOpaqueAndDifferentWithinEachFamily() {
        CategoryCatalog.all.forEach { assertEquals(it.key, 0xFFL, it.colorArgb ushr 24) }
        CategoryCatalog.all.groupBy { it.family }.values.forEach { group ->
            assertEquals(group.size, group.map { it.colorArgb }.toSet().size)
        }
    }

    @Test fun englishFallbackNamesMatchTheDefaultStrings() {
        val english = strings("values")
        CategoryCatalog.all.forEach { assertEquals("nombre en inglés de ${it.key}", english["cat_${it.key}"], it.englishName) }
    }

    @Test fun everyLanguageTranslatesEveryCategoryAndFamily() {
        val keys = CategoryCatalog.all.map { "cat_${it.key}" } + CategoryCatalog.families.map { "catfam_${it.key}" } + "catfam_other"
        for (folder in listOf("values", "values-es", "values-fr", "values-de", "values-it", "values-pt")) {
            val s = strings(folder)
            keys.forEach { assertTrue("$folder no traduce $it", !s[it].isNullOrBlank()) }
        }
    }

    @Test fun everyCategoryAndFamilyHasAnIconThatParses() {
        val ids = com.trama.fynova.core.designsystem.icons.LucideIcons.ids
        assertTrue(ids.containsAll(CategoryCatalog.all.map { it.key }))
        assertTrue(ids.containsAll(CategoryCatalog.families.map { "fam_${it.key}" } + listOf("fam_other", "generic")))
        // Construir cada icono comprueba que sus trazados se interpretan sin error.
        CategoryCatalog.all.forEach { assertTrue(it.key, com.trama.fynova.core.designsystem.icons.LucideIcons.forKey(it.key).defaultWidth.value == 24f) }
        CategoryCatalog.families.forEach { com.trama.fynova.core.designsystem.icons.LucideIcons.forFamily(it.key) }
        assertEquals("generic", ids.single { it == "generic" })
    }

    @Test fun legacyCategoriesStillHaveTranslatedNames() {
        listOf("entertainment", "productivity", "home").forEach { assertTrue(categoryNameRes(it) != null) }
        assertEquals(null, categoryNameRes("custom_user_category"))
    }
}
