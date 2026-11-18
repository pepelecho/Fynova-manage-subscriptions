package com.trama.fynova.domain.calc

/** Reparto porcentual en enteros que siempre suma 100 (método del mayor resto). */
object CategoryShares {
    fun percentages(amounts: List<Long>): List<Int> {
        val total = amounts.sum()
        if (total <= 0) return amounts.map { 0 }
        val exact = amounts.map { it * 100.0 / total }
        val result = exact.map { it.toInt() }.toMutableList()
        var missing = 100 - result.sum()
        exact.indices.sortedByDescending { exact[it] - result[it] }.forEach { i ->
            if (missing > 0) { result[i]++; missing-- }
        }
        return result
    }
}
