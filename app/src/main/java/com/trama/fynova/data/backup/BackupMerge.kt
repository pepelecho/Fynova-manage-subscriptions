package com.trama.fynova.data.backup

import com.trama.fynova.domain.model.Subscription

/** Decide qué suscripciones de una copia se añaden al importar sin borrar nada. */
object BackupMerge {
    data class Plan(val toAdd: List<BackupSubscription>, val skipped: Int) {
        val result get() = MergeResult(toAdd.size, skipped)
    }

    /**
     * Una suscripción se considera repetida si ya existe otra con el mismo nombre, fecha de inicio,
     * periodicidad y precio inicial. También se descartan repeticiones dentro del propio archivo.
     */
    fun plan(existing: List<Subscription>, incoming: List<BackupSubscription>): Plan {
        val seen = existing.map(::key).toMutableSet()
        val toAdd = mutableListOf<BackupSubscription>()
        var skipped = 0
        incoming.forEach { item ->
            if (seen.add(key(item.subscription))) toAdd += item else skipped++
        }
        return Plan(toAdd, skipped)
    }

    private fun key(s: Subscription): String {
        val firstPrice = s.priceHistory.minByOrNull { it.effectiveFrom }?.priceMinor
        return "${s.name.trim().lowercase()}|${s.startDate}|${s.period.unit}|${s.period.count}|$firstPrice"
    }
}
