package com.trama.fynova.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
abstract class SubscriptionDao {
    @Transaction
    @Query("SELECT * FROM subscriptions ORDER BY name COLLATE NOCASE")
    abstract fun observeAll(): Flow<List<SubscriptionWithHistory>>

    @Transaction
    @Query("SELECT * FROM subscriptions WHERE id = :id")
    abstract fun observe(id: Long): Flow<SubscriptionWithHistory?>

    @Insert
    protected abstract suspend fun insert(entity: SubscriptionEntity): Long

    @Update
    protected abstract suspend fun update(entity: SubscriptionEntity)

    @Insert
    protected abstract suspend fun insertPrices(prices: List<PriceChangeEntity>)

    @Insert
    protected abstract suspend fun insertStatuses(statuses: List<StatusChangeEntity>)

    @Query("DELETE FROM price_changes WHERE subscriptionId = :id")
    protected abstract suspend fun deletePrices(id: Long)

    @Query("DELETE FROM status_changes WHERE subscriptionId = :id")
    protected abstract suspend fun deleteStatuses(id: Long)

    /**
     * Guarda la suscripción y reemplaza su historial en una única transacción.
     * No se usa REPLACE: con claves foráneas borraría el historial en cascada.
     */
    @Transaction
    open suspend fun upsert(
        entity: SubscriptionEntity,
        prices: List<PriceChangeEntity>,
        statuses: List<StatusChangeEntity>,
    ): Long {
        val id = if (entity.id == 0L) {
            insert(entity)
        } else {
            update(entity)
            deletePrices(entity.id)
            deleteStatuses(entity.id)
            entity.id
        }
        insertPrices(prices.map { it.copy(id = 0, subscriptionId = id) })
        insertStatuses(statuses.map { it.copy(id = 0, subscriptionId = id) })
        return id
    }

    @Query("DELETE FROM subscriptions WHERE id = :id")
    abstract suspend fun delete(id: Long)

    @Query("DELETE FROM subscriptions")
    abstract suspend fun deleteAll()
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY isDefault DESC, name COLLATE NOCASE")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE catalog_key = :key LIMIT 1")
    suspend fun findByKey(key: String): CategoryEntity?

    @Insert
    suspend fun insert(entity: CategoryEntity): Long

    @Update
    suspend fun update(entity: CategoryEntity)

    @Query("DELETE FROM categories")
    suspend fun deleteAll()

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface PaymentMethodDao {
    @Query("SELECT * FROM payment_methods ORDER BY id")
    fun observeAll(): Flow<List<PaymentMethodEntity>>

    @Insert
    suspend fun insert(entity: PaymentMethodEntity): Long

    @Update
    suspend fun update(entity: PaymentMethodEntity)

    @Query("DELETE FROM payment_methods")
    suspend fun deleteAll()

    @Query("DELETE FROM payment_methods WHERE id = :id")
    suspend fun delete(id: Long)
}
