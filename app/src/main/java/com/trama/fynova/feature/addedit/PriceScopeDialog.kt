package com.trama.fynova.feature.addedit

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.trama.fynova.R
import com.trama.fynova.core.designsystem.FynovaTheme
import com.trama.fynova.core.util.MoneyFormatter
import com.trama.fynova.domain.usecase.PriceScope

/** Al cambiar el precio de una suscripción con cobros pasados: pregunta a qué pagos se aplica. */
@Composable
fun PriceScopeDialog(info: PriceScopeInfo, currencyCode: String, onChoose: (PriceScope) -> Unit, onDismiss: () -> Unit) {
    val oldPrice = MoneyFormatter.format(info.oldMinor, currencyCode)
    val newPrice = MoneyFormatter.format(info.newMinor, currencyCode)
    val impact = info.impact
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(26.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth().testTag("price_scope_dialog")) {
            Column(Modifier.padding(top = 22.dp, bottom = 8.dp)) {
                Text(stringResource(R.string.price_scope_title), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 22.dp))
                Text(
                    stringResource(R.string.price_scope_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = FynovaTheme.colors.textSecondary,
                    modifier = Modifier.padding(start = 22.dp, end = 22.dp, top = 6.dp, bottom = 10.dp),
                )
                Option(stringResource(R.string.price_scope_upcoming), stringResource(R.string.price_scope_upcoming_hint, oldPrice), "price_scope_upcoming") { onChoose(PriceScope.UPCOMING) }
                if (impact != null) {
                    val old = MoneyFormatter.format(impact.oldMinor, currencyCode)
                    val new = MoneyFormatter.format(impact.newMinor, currencyCode)
                    val hint = if (info.monthly) pluralStringResource(R.plurals.price_scope_with_prepaid_months, impact.charges, impact.charges, old, new)
                    else pluralStringResource(R.plurals.price_scope_with_prepaid_charges, impact.charges, impact.charges, old, new)
                    Option(stringResource(R.string.price_scope_with_prepaid), hint, "price_scope_with_prepaid") { onChoose(PriceScope.WITH_PREPAID) }
                }
                Option(stringResource(R.string.price_scope_all), stringResource(R.string.price_scope_all_hint, newPrice), "price_scope_all") { onChoose(PriceScope.ALL) }
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End).padding(end = 8.dp).testTag("price_scope_cancel")) {
                    Text(stringResource(R.string.date_picker_cancel))
                }
            }
        }
    }
}

@Composable
private fun Option(title: String, hint: String, tag: String, onClick: () -> Unit) {
    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 22.dp, vertical = 12.dp).testTag(tag), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        Text(hint, style = MaterialTheme.typography.bodySmall, color = FynovaTheme.colors.textSecondary)
    }
}
