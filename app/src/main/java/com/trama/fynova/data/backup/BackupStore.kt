package com.trama.fynova.data.backup

import androidx.room.withTransaction
import com.trama.fynova.data.local.FynovaDatabase
import com.trama.fynova.data.local.toEntity
import com.trama.fynova.data.local.toPriceEntities
import com.trama.fynova.data.local.toStatusEntities
import com.trama.fynova.domain.model.Category
import com.trama.fynova.domain.model.PaymentMethod
import com.trama.fynova.domain.model.Subscription

/** Escrituras de restauración en una sola transacción: o se reemplaza todo, o no cambia nada. */
class BackupStore(private val db: FynovaDatabase) {

    /**
     * Sustituye todos los datos. Categorías y métodos conservan los identificadores de la copia
     * (las suscripciones los referencian); las suscripciones reciben identificadores nuevos.
     */
    suspend fun replaceAll(categories: List<Category>, methods: List<PaymentMethod>, subscriptions: List<Subscription>) {
        db.withTransaction {
            val subs = db.subscriptionDao()
            subs.deleteAll()
            db.categoryDao().deleteAll()
            db.paymentMethodDao().deleteAll()
            categories.forEach { db.categoryDao().insert(it.toEntity()) }
            methods.forEach { db.paymentMethodDao().insert(it.toEntity()) }
            subscriptions.forEach { s ->
                val fresh = s.copy(id = 0)
                subs.upsert(fresh.toEntity(), fresh.toPriceEntities(), fresh.toStatusEntities())
            }
        }
    }
}
