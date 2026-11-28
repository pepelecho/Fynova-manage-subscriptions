package com.trama.fynova.core.designsystem.charts

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trama.fynova.core.designsystem.FynovaTheme
import com.trama.fynova.core.util.MoneyFormatter
import com.trama.fynova.domain.calc.AxisScale

/** [pendingMinor] es la parte de [amountMinor] que aún no se ha cobrado: se dibuja como franja superior de otro color. */
data class BarPoint(val label: String, val amountMinor: Long, val isCurrent: Boolean, val pendingMinor: Long = 0)

private val AxisWidth = 52.dp
private val ChartHeight = 220.dp
private val BottomLabelsHeight = 26.dp
private val TopPadding = 26.dp
private val MinBarSlot = 46.dp
private const val ALWAYS_LABEL_MAX_BARS = 7

/**
 * Gráfico de barras con eje de importes fijo a la izquierda y barras desplazables si hay muchas.
 * El mes actual va en azul sólido; al tocar otra barra se resalta y muestra su importe.
 */
@Composable
fun SpendingBarChart(
    bars: List<BarPoint>,
    currencyCode: String,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val measurer = rememberTextMeasurer()
    val primary = MaterialTheme.colorScheme.primary
    val barIdle = primary.copy(alpha = 0.25f)
    val grid = MaterialTheme.colorScheme.outline
    val textColor = FynovaTheme.colors.textSecondary
    val strongText = MaterialTheme.colorScheme.onSurface
    val pendingColor = FynovaTheme.colors.pending
    val scale = remember(bars, currencyCode) {
        AxisScale.forMax(bars.maxOfOrNull { it.amountMinor } ?: 0L, MoneyFormatter.minorUnit(currencyCode))
    }
    val axisStyle = TextStyle(color = textColor, fontSize = 12.sp)
    val labelStyle = TextStyle(color = strongText, fontSize = 12.sp)
    val summary = bars.joinToString(", ") { "${it.label}: ${MoneyFormatter.format(it.amountMinor, currencyCode)}" }

    BoxWithConstraints(modifier.fillMaxWidth().semantics { contentDescription = summary }) {
        val plotAvailable = maxWidth - AxisWidth
        val density = LocalDensity.current
        // Cada barra es tan ancha como su etiqueta de importe más larga (p. ej. 12.000,58 €), para que las etiquetas no se pisen;
        // si no caben en pantalla, el gráfico se desplaza.
        val slotWidth = remember(bars, currencyCode, density) {
            val widest = bars.maxOfOrNull { measurer.measure(MoneyFormatter.format(it.amountMinor, currencyCode), labelStyle.copy(fontSize = 11.sp)).size.width } ?: 0
            maxOf(MinBarSlot, with(density) { widest.toDp() } + 8.dp)
        }
        val plotWidth = maxOf(plotAvailable, slotWidth * bars.size)
        val scroll = rememberScrollState()
        // Con scroll, deja visible el mes actual (o el seleccionado) al abrir.
        LaunchedEffect(bars.size, plotWidth) {
            if (plotWidth > plotAvailable && bars.isNotEmpty()) {
                snapshotFlow { scroll.maxValue }.filter { it > 0 }.first() // espera a que haya medida
                val slotPx = with(density) { (plotWidth / bars.size).toPx() }
                val viewportPx = with(density) { plotAvailable.toPx() }
                val focus = bars.indexOfFirst { it.isCurrent }.coerceAtLeast(0)
                scroll.scrollTo(((focus + 0.5f) * slotPx - viewportPx / 2f).toInt().coerceIn(0, scroll.maxValue))
            }
        }
        Row(Modifier.height(ChartHeight + BottomLabelsHeight)) {
            Canvas(Modifier.width(AxisWidth).height(ChartHeight + BottomLabelsHeight)) {
                drawAxisLabels(measurer, scale, currencyCode, axisStyle, ChartHeight.toPx(), TopPadding.toPx())
            }
            Box(Modifier.width(plotAvailable).horizontalScroll(scroll)) {
                Canvas(
                    Modifier
                        .width(plotWidth)
                        .height(ChartHeight + BottomLabelsHeight)
                        .pointerInput(bars.size) {
                            detectTapGestures { offset -> onSelect((offset.x / (size.width / bars.size)).toInt().coerceIn(0, bars.lastIndex)) }
                        },
                ) {
                    drawPlot(
                        measurer, bars, scale, currencyCode, selectedIndex,
                        primary, barIdle, grid, textColor, labelStyle, axisStyle, pendingColor,
                        ChartHeight.toPx(), TopPadding.toPx(), BottomLabelsHeight.toPx(),
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawAxisLabels(
    measurer: TextMeasurer, scale: AxisScale, currencyCode: String, style: TextStyle, chartHeight: Float, topPad: Float,
) {
    val plotHeight = chartHeight - topPad
    scale.ticks.forEach { tick ->
        val y = chartHeight - plotHeight * tick / scale.topMinor
        val text = measurer.measure(MoneyFormatter.formatWhole(tick, currencyCode), style)
        drawText(text, topLeft = Offset(size.width - text.size.width - 6.dp.toPx(), y - text.size.height / 2f))
    }
}

private fun DrawScope.drawPlot(
    measurer: TextMeasurer, bars: List<BarPoint>, scale: AxisScale, currencyCode: String, selectedIndex: Int,
    primary: Color, idle: Color, grid: Color, textColor: Color, labelStyle: TextStyle, axisStyle: TextStyle, pendingColor: Color,
    chartHeight: Float, topPad: Float, bottomLabels: Float,
) {
    val plotHeight = chartHeight - topPad
    // Líneas de la cuadrícula
    scale.ticks.forEach { tick ->
        val y = chartHeight - plotHeight * tick / scale.topMinor
        drawLine(grid, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
    }
    val slot = size.width / bars.size
    val barWidth = minOf(slot * 0.62f, 40.dp.toPx())
    val radius = CornerRadius(8.dp.toPx())
    bars.forEachIndexed { i, bar ->
        val cx = slot * i + slot / 2f
        val h = plotHeight * bar.amountMinor / scale.topMinor
        val highlighted = bar.isCurrent || i == selectedIndex
        val color = if (bar.isCurrent) primary else if (i == selectedIndex) primary.copy(alpha = 0.55f) else idle
        if (h > 0f) {
            val path = Path().apply {
                addRoundRect(
                    androidx.compose.ui.geometry.RoundRect(
                        cx - barWidth / 2, chartHeight - h, cx + barWidth / 2, chartHeight,
                        topLeftCornerRadius = radius, topRightCornerRadius = radius,
                    )
                )
            }
            if (bar.pendingMinor in 1 until bar.amountMinor) {
                // Mes actual: franja superior (pendiente) sobre la parte ya cobrada, que va con la parte superior recta.
                drawPath(path, pendingColor)
                val paidH = plotHeight * (bar.amountMinor - bar.pendingMinor) / scale.topMinor
                drawRect(color, Offset(cx - barWidth / 2, chartHeight - paidH), Size(barWidth, paidH))
                val pendingH = h - paidH
                // Importe pendiente dentro de la franja: solo si cabe entera (en ancho y alto); si no, se reduce la letra y, si sigue sin
                // caber, no se dibuja (el importe ya está en la etiqueta «Pendiente» de arriba). Así nunca queda cortado por los bordes.
                val pendingText = MoneyFormatter.format(bar.pendingMinor, currencyCode)
                for (size in listOf(10.sp, 9.sp, 8.sp)) {
                    val t = measurer.measure(pendingText, labelStyle.copy(fontSize = size, color = Color.White))
                    if (t.size.width <= barWidth - 4.dp.toPx() && t.size.height + 4.dp.toPx() <= pendingH) {
                        drawText(t, topLeft = Offset(cx - t.size.width / 2f, chartHeight - h + (pendingH - t.size.height) / 2f))
                        break
                    }
                }
            } else if (bar.pendingMinor > 0) {
                drawPath(path, pendingColor) // todo el mes está pendiente
            } else {
                drawPath(path, color)
            }
        }
        // Importe encima: siempre con pocas barras; con muchas, solo la destacada.
        // El ancho de cada barra ya se ajusta a su etiqueta más larga, así que todas las etiquetas caben sin pisarse.
        if (bar.amountMinor > 0) {
            val text = measurer.measure(MoneyFormatter.format(bar.amountMinor, currencyCode), labelStyle.copy(fontSize = 11.sp))
            val x = (cx - text.size.width / 2f).coerceIn(0f, size.width - text.size.width)
            drawText(text, topLeft = Offset(x, chartHeight - h - text.size.height - 4.dp.toPx()))
        }
        // Mes debajo
        val month = measurer.measure(bar.label, axisStyle.copy(color = if (bar.isCurrent) primary else textColor))
        drawText(month, topLeft = Offset(cx - month.size.width / 2f, chartHeight + 6.dp.toPx()))
    }
}
