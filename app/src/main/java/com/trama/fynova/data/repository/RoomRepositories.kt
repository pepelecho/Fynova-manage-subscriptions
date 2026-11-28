package com.trama.fynova.data.repository

import com.trama.fynova.data.local.CategoryDao
import com.trama.fynova.data.local.PaymentMethodDao
import com.trama.fynova.data.local.SubscriptionDao
import com.trama.fynova.data.local.toDomain
import com.trama.fynova.data.local.toEntity
import com.trama.fynova.data.local.toPrepaymentEntities
import com.trama.fynova.data.local.toPriceEntities
import com.trama.fynova.data.local.toStatusEntities
import com.trama.fynova.domain.model.Category
import com.trama.fynova.domain.model.PaymentMethod
import com.trama.fynova.domain.model.Subscription
import com.trama.fynova.domain.repository.CategoryRepository
import com.trama.fynova.domain.repository.PaymentMethodRepository
import com.trama.fynova.domain.repository.SubscriptionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomSubscriptionRepository(private val dao: SubscriptionDao) : SubscriptionRepository {
    override fun observeAll(): Flow<List<Subscription>> = dao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observe(id: Long): Flow<Subscription?> = dao.observe(id).map { it?.toDomain() }

    override suspend fun save(subscription: Subscription): Long =
        dao.upsert(subscription.toEntity(), subscription.toPriceEntities(), subscription.toStatusEntities(), subscription.toPrepaymentEntities())

    override suspend fun delete(id: Long) = dao.delete(id)

    override suspend fun deleteAll() = dao.deleteAll()

    override suspend fun rescalePrices(fromDigits: Int, toDigits: Int) {
        if (fromDigits == toDigits) return
        var factor = 1L
        repeat(kotlin.math.abs(toDigits - fromDigits)) { factor *= 10 }
        if (toDigits > fromDigits) {
            dao.multiplyPrices(factor)
            dao.multiplyPrepayments(factor)
        } else {
            dao.dividePrices(factor, factor / 2)
            dao.dividePrepayments(factor, factor / 2)
        }
    }
}

class RoomCategoryRepository(private val dao: CategoryDao) : CategoryRepository {
    override fun observeAll(): Flow<List<Category>> = dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun save(category: Category): Long =
        if (category.id == 0L) dao.insert(category.toEntity()) else category.id.also { dao.update(category.toEntity()) }

    override suspend fun findOrCreate(template: Category): Long =
        template.key?.let { dao.findByKey(it)?.id } ?: dao.insert(template.copy(id = 0).toEntity())

    override suspend fun delete(id: Long) = dao.delete(id)
}

class RoomPaymentMethodRepository(private val dao: PaymentMethodDao) : PaymentMethodRepository {
    override fun observeAll(): Flow<List<PaymentMethod>> = dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun save(method: PaymentMethod): Long =
        if (method.id == 0L) dao.insert(method.toEntity()) else method.id.also { dao.update(method.toEntity()) }

    override suspend fun findOrCreate(template: PaymentMethod): Long =
        template.key?.let { dao.findByKey(it)?.id } ?: dao.insert(template.copy(id = 0).toEntity())

    override suspend fun delete(id: Long) = dao.delete(id)
}
