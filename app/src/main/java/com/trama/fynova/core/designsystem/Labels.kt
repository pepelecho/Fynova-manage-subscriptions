package com.trama.fynova.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.trama.fynova.R
import com.trama.fynova.domain.model.BillingPeriod
import com.trama.fynova.domain.model.SubscriptionStatus

/** Textos de la interfaz para tipos del dominio. */
@Composable
fun BillingPeriod.label(): String = stringResource(
    when (this) {
        BillingPeriod.WEEKLY -> R.string.period_weekly
        BillingPeriod.MONTHLY -> R.string.period_monthly
        BillingPeriod.QUARTERLY -> R.string.period_quarterly
        BillingPeriod.SEMIANNUAL -> R.string.period_semiannual
        BillingPeriod.YEARLY -> R.string.period_yearly
        else -> R.string.period_custom
    }
)

@Composable
fun SubscriptionStatus.label(): String = stringResource(
    when (this) {
        SubscriptionStatus.ACTIVE -> R.string.status_active
        SubscriptionStatus.PAUSED -> R.string.status_paused
        SubscriptionStatus.CANCELED -> R.string.status_canceled
    }
)
