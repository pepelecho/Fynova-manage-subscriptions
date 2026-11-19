package com.trama.fynova.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp

/** Ancho máximo del contenido: en tablets y pantallas anchas la columna de contenido se centra en vez de estirarse. */
val ContentMaxWidth = 720.dp

/** Limita el ancho del contenido a [ContentMaxWidth]; el contenedor debe centrar a sus hijos (`horizontalAlignment = CenterHorizontally`). */
fun Modifier.contentWidth(): Modifier = widthIn(max = ContentMaxWidth).fillMaxWidth()

/** Tamaño de letra a partir del cual las filas de varias columnas pasan a apilarse (el usuario ha ampliado mucho el texto). */
const val LARGE_TEXT_SCALE = 1.3f

@Composable
fun isLargeText(): Boolean = LocalDensity.current.fontScale > LARGE_TEXT_SCALE

/**
 * Limita cuánto crece la letra dentro de [content]. Se usa en los elementos de "estructura" (cabeceras, barra inferior,
 * selectores de vista), donde un texto al 200 % ya no cabe y taparía la pantalla; el contenido sí sigue creciendo entero.
 */
@Composable
fun LimitFontScale(max: Float = LARGE_TEXT_SCALE, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    if (density.fontScale <= max) content()
    else CompositionLocalProvider(LocalDensity provides Density(density.density, max)) { content() }
}

/**
 * Dos bloques lado a lado (el primero ocupa [firstWeight] del ancho y el segundo [secondWeight]); con letra muy grande
 * se apilan uno encima del otro, a todo el ancho, para que ningún texto se parta en columnas de una letra.
 */
@Composable
fun TwoColumn(
    modifier: Modifier = Modifier,
    firstWeight: Float = 1f,
    secondWeight: Float = 1f,
    first: @Composable (Modifier) -> Unit,
    second: @Composable (Modifier) -> Unit,
) {
    if (isLargeText()) {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            first(Modifier.fillMaxWidth())
            second(Modifier.fillMaxWidth())
        }
    } else {
        Row(modifier, verticalAlignment = Alignment.CenterVertically) {
            first(Modifier.weight(firstWeight))
            second(Modifier.weight(secondWeight))
        }
    }
}
