package com.trama.fynova.domain.calc

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToLong

/** Escala "bonita" para el eje de un gráfico: pasos de 1, 2, 2,5, 5 o 10 por potencias de diez. */
data class AxisScale(val stepMinor: Long, val topMinor: Long) {
    val ticks: List<Long> get() = generateSequence(0L) { it + stepMinor }.takeWhile { it <= topMinor }.toList()

    companion object {
        /**
         * @param maxMinor valor máximo a representar, en céntimos
         * @param minorUnit céntimos por unidad (100 para el euro, 1 para el yen)
         */
        fun forMax(maxMinor: Long, minorUnit: Long, targetTicks: Int = 5): AxisScale {
            val minStep = minorUnit * 1L // al menos 1 unidad mayor entre marcas
            if (maxMinor <= 0) return AxisScale(minStep * 10, minStep * 10)
            val raw = maxMinor.toDouble() / minorUnit / targetTicks
            val magnitude = 10.0.pow(floor(log10(raw)))
            val stepMajor = listOf(1.0, 2.0, 2.5, 5.0, 10.0).map { it * magnitude }.first { it >= raw }
            val stepMinor = maxOf(minStep, (stepMajor * minorUnit).roundToLong())
            val top = ceil(maxMinor.toDouble() / stepMinor).toLong() * stepMinor
            return AxisScale(stepMinor, top)
        }
    }
}
