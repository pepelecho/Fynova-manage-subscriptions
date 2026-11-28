package com.trama.fynova.data.local

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

// Las fechas se guardan como "epoch day" (Long) y los importes en céntimos (Long).

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val colorArgb: Long,
    val isDefault: Boolean,
    /** Clave estable de las categorías iniciales (se traducen al mostrarlas); null si la creó el usuario. */
    @ColumnInfo(name = "catalog_key") val key: String? = null,
)

@Entity(tableName = "payment_methods")
data class PaymentMethodEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    @ColumnInfo(name = "catalog_key") val key: String? = null,
)

@Entity(
    tableName = "subscriptions",
    foreignKeys = [
        ForeignKey(CategoryEntity::class, ["id"], ["categoryId"], onDelete = ForeignKey.SET_NULL),
        ForeignKey(PaymentMethodEntity::class, ["id"], ["paymentMethodId"], onDelete = ForeignKey.SET_NULL),
    ],
    indices = [Index("categoryId"), Index("paymentMethodId")],
)
data class SubscriptionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val provider: String?,
    val logoUri: String?,
    val startEpochDay: Long,
    val periodUnit: String,
    val periodCount: Int,
    val categoryId: Long?,
    val paymentMethodId: Long?,
    val notes: String,
    val reminderEnabled: Boolean,
    /** Sin uso desde que la antelación es global (Ajustes); se conserva la columna para no tocar la base de datos. */
    val reminderDaysBefore: Int = 1,
    /** Último día con cobros (epoch day); null = sin límite. */
    val endEpochDay: Long? = null,
    /** Último cobro pagado por adelantado (epoch day); null = ninguno. */
    val paidThroughEpochDay: Long? = null,
)

@Entity(
    tableName = "price_changes",
    foreignKeys = [ForeignKey(SubscriptionEntity::class, ["id"], ["subscriptionId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("subscriptionId")],
)
data class PriceChangeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subscriptionId: Long,
    val effectiveEpochDay: Long,
    val priceMinor: Long,
)

@Entity(
    tableName = "status_changes",
    foreignKeys = [ForeignKey(SubscriptionEntity::class, ["id"], ["subscriptionId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("subscriptionId")],
)
data class StatusChangeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subscriptionId: Long,
    val effectiveEpochDay: Long,
    val status: String,
)

@Entity(
    tableName = "prepayments",
    foreignKeys = [ForeignKey(SubscriptionEntity::class, ["id"], ["subscriptionId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("subscriptionId")],
)
data class PrepaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subscriptionId: Long,
    val paidOnEpochDay: Long,
    val firstChargeEpochDay: Long,
    val lastChargeEpochDay: Long,
    val amountMinor: Long,
)

/** Suscripción con su historial, leída en una sola consulta. */
data class SubscriptionWithHistory(
    @Embedded val subscription: SubscriptionEntity,
    @Relation(parentColumn = "id", entityColumn = "subscriptionId") val prices: List<PriceChangeEntity>,
    @Relation(parentColumn = "id", entityColumn = "subscriptionId") val statuses: List<StatusChangeEntity>,
    @Relation(parentColumn = "id", entityColumn = "subscriptionId") val prepayments: List<PrepaymentEntity>,
)
