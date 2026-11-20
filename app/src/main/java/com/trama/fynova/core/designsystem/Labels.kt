package com.trama.fynova.core.designsystem

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.trama.fynova.R
import com.trama.fynova.domain.model.BillingPeriod
import com.trama.fynova.domain.model.Category
import com.trama.fynova.domain.model.PaymentMethod
import com.trama.fynova.domain.model.PeriodUnit
import com.trama.fynova.domain.model.SubscriptionStatus

/** Textos de la interfaz para tipos del dominio. */
@Composable
fun BillingPeriod.label(): String = when (this) {
    BillingPeriod.WEEKLY -> stringResource(R.string.period_weekly)
    BillingPeriod.MONTHLY -> stringResource(R.string.period_monthly)
    BillingPeriod.QUARTERLY -> stringResource(R.string.period_quarterly)
    BillingPeriod.SEMIANNUAL -> stringResource(R.string.period_semiannual)
    BillingPeriod.YEARLY -> stringResource(R.string.period_yearly)
    else -> everyLabel()
}

/** "Cada día", "Cada 10 días", "Cada 2 semanas"…: la forma general de cualquier periodicidad. */
@Composable
fun BillingPeriod.everyLabel(): String = pluralStringResource(
    when (unit) {
        PeriodUnit.DAY -> R.plurals.period_every_day
        PeriodUnit.WEEK -> R.plurals.period_every_week
        PeriodUnit.MONTH -> R.plurals.period_every_month
        PeriodUnit.YEAR -> R.plurals.period_every_year
    },
    count,
    count,
)

@Composable
fun SubscriptionStatus.label(): String = stringResource(
    when (this) {
        SubscriptionStatus.ACTIVE -> R.string.status_active
        SubscriptionStatus.PAUSED -> R.string.status_paused
        SubscriptionStatus.CANCELED -> R.string.status_canceled
    }
)

/** Nombre traducible de las categorías iniciales; null si la categoría la creó el usuario. */
@StringRes
fun categoryNameRes(key: String?): Int? = CategoryCatalog.find(key)?.nameRes ?: when (key) {
    // Categorías de las primeras versiones: ya no se ofrecen, pero se siguen mostrando traducidas a quien las usó.
    "entertainment" -> R.string.cat_entertainment
    "productivity" -> R.string.cat_productivity
    "home" -> R.string.cat_home
    else -> null
}

/** Nombre traducible de los métodos de pago iniciales ("PayPal" es una marca y no se traduce). */
@StringRes
fun paymentMethodNameRes(key: String?): Int? = PaymentMethodCatalog.find(key)?.nameRes ?: when (key) {
    "card" -> R.string.pm_card // «Tarjeta» de las primeras versiones, antes de separar crédito y débito
    else -> null
}

@Composable
fun Category.label(): String = categoryNameRes(key)?.let { stringResource(it) } ?: name

@Composable
fun PaymentMethod.label(): String = paymentMethodNameRes(key)?.let { stringResource(it) } ?: name

fun Category.displayName(context: Context): String = categoryNameRes(key)?.let(context::getString) ?: name

fun PaymentMethod.displayName(context: Context): String = paymentMethodNameRes(key)?.let(context::getString) ?: name
