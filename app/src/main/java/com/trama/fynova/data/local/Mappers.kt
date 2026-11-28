package com.trama.fynova.data.local

import com.trama.fynova.domain.model.BillingPeriod
import com.trama.fynova.domain.model.Category
import com.trama.fynova.domain.model.PaymentMethod
import com.trama.fynova.domain.model.PeriodUnit
import com.trama.fynova.domain.model.Prepayment
import com.trama.fynova.domain.model.PricePoint
import com.trama.fynova.domain.model.StatusChange
import com.trama.fynova.domain.model.Subscription
import com.trama.fynova.domain.model.SubscriptionStatus
import java.time.LocalDate

fun SubscriptionWithHistory.toDomain(): Subscription = Subscription(
    id = subscription.id,
    name = subscription.name,
    categoryId = subscription.categoryId,
    startDate = LocalDate.ofEpochDay(subscription.startEpochDay),
    period = BillingPeriod(PeriodUnit.valueOf(subscription.periodUnit), subscription.periodCount),
    priceHistory = prices.map { PricePoint(LocalDate.ofEpochDay(it.effectiveEpochDay), it.priceMinor) },
    statusHistory = statuses.map { StatusChange(LocalDate.ofEpochDay(it.effectiveEpochDay), SubscriptionStatus.valueOf(it.status)) },
    provider = subscription.provider,
    logoUri = subscription.logoUri,
    paymentMethodId = subscription.paymentMethodId,
    notes = subscription.notes,
    reminderEnabled = subscription.reminderEnabled,
    endDate = subscription.endEpochDay?.let(LocalDate::ofEpochDay),
    paidThrough = subscription.paidThroughEpochDay?.let(LocalDate::ofEpochDay),
    prepayments = prepayments.map {
        Prepayment(LocalDate.ofEpochDay(it.paidOnEpochDay), LocalDate.ofEpochDay(it.firstChargeEpochDay), LocalDate.ofEpochDay(it.lastChargeEpochDay), it.amountMinor)
    },
)

fun Subscription.toEntity(): SubscriptionEntity = SubscriptionEntity(
    id = id,
    name = name,
    provider = provider,
    logoUri = logoUri,
    startEpochDay = startDate.toEpochDay(),
    periodUnit = period.unit.name,
    periodCount = period.count,
    categoryId = categoryId,
    paymentMethodId = paymentMethodId,
    notes = notes,
    reminderEnabled = reminderEnabled,
    endEpochDay = endDate?.toEpochDay(),
    paidThroughEpochDay = paidThrough?.toEpochDay(),
)

fun Subscription.toPriceEntities(): List<PriceChangeEntity> =
    priceHistory.map { PriceChangeEntity(subscriptionId = id, effectiveEpochDay = it.effectiveFrom.toEpochDay(), priceMinor = it.priceMinor) }

fun Subscription.toPrepaymentEntities(): List<PrepaymentEntity> =
    prepayments.map {
        PrepaymentEntity(
            subscriptionId = id, paidOnEpochDay = it.paidOn.toEpochDay(), firstChargeEpochDay = it.firstCharge.toEpochDay(),
            lastChargeEpochDay = it.lastCharge.toEpochDay(), amountMinor = it.amountMinor,
        )
    }

fun Subscription.toStatusEntities(): List<StatusChangeEntity> =
    statusHistory.map { StatusChangeEntity(subscriptionId = id, effectiveEpochDay = it.effectiveFrom.toEpochDay(), status = it.status.name) }

fun CategoryEntity.toDomain() = Category(id, name, colorArgb, isDefault, key)
fun Category.toEntity() = CategoryEntity(id, name, colorArgb, isDefault, key)
fun PaymentMethodEntity.toDomain() = PaymentMethod(id, name, key)
fun PaymentMethod.toEntity() = PaymentMethodEntity(id, name, key)
