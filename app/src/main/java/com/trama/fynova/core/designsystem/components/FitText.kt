package com.trama.fynova.core.designsystem.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle

/**
 * Texto de una sola línea que reduce su letra hasta caber en el ancho disponible (hasta [minScale] del tamaño original).
 * Pensado para importes grandes, como 12.000,58 €, que no deben partirse en dos líneas.
 */
@Composable
fun FitText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    minScale: Float = 0.45f,
) {
    var scale by remember(text, style) { mutableFloatStateOf(1f) }
    Text(
        text,
        style = style.copy(fontSize = style.fontSize * scale),
        color = color,
        maxLines = 1,
        softWrap = false,
        modifier = modifier,
        onTextLayout = { if (it.didOverflowWidth && scale > minScale) scale = (scale * 0.92f).coerceAtLeast(minScale) },
    )
}
