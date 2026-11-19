package com.trama.fynova.core.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/** Ningún rol de color de Material debe quedarse con el valor lavanda/rosado por defecto. */
class ThemeSchemesTest {
    private val blue = Color(0xFF0A3BE8)
    private val container = Color(0xFFEAF0FF)

    private fun roles(s: ColorScheme) = mapOf(
        "surface" to s.surface, "surfaceVariant" to s.surfaceVariant, "background" to s.background,
        "surfaceBright" to s.surfaceBright, "surfaceDim" to s.surfaceDim,
        "surfaceContainerLow" to s.surfaceContainerLow, // surfaceContainerLowest se omite: en claro es blanco puro en ambos
        "surfaceContainer" to s.surfaceContainer, "surfaceContainerHigh" to s.surfaceContainerHigh,
        "surfaceContainerHighest" to s.surfaceContainerHighest,
        "secondary" to s.secondary, "secondaryContainer" to s.secondaryContainer,
        "tertiary" to s.tertiary, "tertiaryContainer" to s.tertiaryContainer,
        "inverseSurface" to s.inverseSurface, "inversePrimary" to s.inversePrimary,
        "outline" to s.outline, "outlineVariant" to s.outlineVariant,
        "errorContainer" to s.errorContainer, "surfaceTint" to s.surfaceTint,
    )

    private fun assertNoMaterialDefaults(ours: ColorScheme, baseline: ColorScheme) {
        val b = roles(baseline)
        roles(ours).forEach { (name, color) -> assertNotEquals("rol $name sigue con el color por defecto de Material", b.getValue(name), color) }
    }

    @Test fun lightSchemeHasNoLavenderDefaults() = assertNoMaterialDefaults(lightScheme(blue, container), lightColorScheme())

    @Test fun darkSchemeHasNoLavenderDefaults() = assertNoMaterialDefaults(darkScheme(blue, container), darkColorScheme())

    @Test fun menusAndDialogsAreWhiteInTheLightTheme() {
        val s = lightScheme(blue, container)
        assertEquals(FynovaPalette.Surface, s.surfaceContainer)     // menús desplegables
        assertEquals(FynovaPalette.Surface, s.surfaceContainerHigh) // diálogos y selector de fecha
    }

    @Test fun chosenPrimaryColorReachesSecondaryRoles() {
        val pink = Color(0xFFDB2777)
        val s = lightScheme(pink, container)
        assertEquals(pink, s.primary)
        assertEquals(pink, s.secondary)
        assertEquals(pink, s.tertiary)
    }
}
