package com.trama.fynova.data.backup

import android.content.Context
import com.trama.fynova.R
import com.trama.fynova.core.designsystem.displayName
import com.trama.fynova.domain.model.BillingPeriod
import com.trama.fynova.domain.model.Category
import com.trama.fynova.domain.model.PaymentMethod
import com.trama.fynova.domain.model.PeriodUnit
import com.trama.fynova.domain.model.SubscriptionStatus

/** Textos del CSV tomados de los recursos de la app, en el idioma del [context]. */
class AndroidCsvLabels(private val context: Context) : CsvLabels {
    override val headers: List<String> get() = context.resources.getStringArray(R.array.csv_headers).toList()
    override val yes: String get() = context.getString(R.string.answer_yes)
    override val no: String get() = context.getString(R.string.answer_no)

    override fun period(p: BillingPeriod): String = when (p) {
        BillingPeriod.WEEKLY -> context.getString(R.string.period_weekly)
        BillingPeriod.MONTHLY -> context.getString(R.string.period_monthly)
        BillingPeriod.QUARTERLY -> context.getString(R.string.period_quarterly)
        BillingPeriod.SEMIANNUAL -> context.getString(R.string.period_semiannual)
        BillingPeriod.YEARLY -> context.getString(R.string.period_yearly)
        else -> context.resources.getQuantityString(
            when (p.unit) {
                PeriodUnit.DAY -> R.plurals.period_every_day
                PeriodUnit.WEEK -> R.plurals.period_every_week
                PeriodUnit.MONTH -> R.plurals.period_every_month
                PeriodUnit.YEAR -> R.plurals.period_every_year
            },
            p.count, p.count,
        )
    }

    override fun status(s: SubscriptionStatus): String = context.getString(
        when (s) {
            SubscriptionStatus.ACTIVE -> R.string.status_active
            SubscriptionStatus.PAUSED -> R.string.status_paused
            SubscriptionStatus.CANCELED -> R.string.status_canceled
        }
    )

    override fun category(c: Category): String = c.displayName(context)
    override fun method(m: PaymentMethod): String = m.displayName(context)
}
