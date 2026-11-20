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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.trama.fynova.R
import com.trama.fynova.core.designsystem.FynovaTheme
import com.trama.fynova.domain.usecase.PriceScope

/** Al cambiar el precio de una suscripción con cobros pasados: pregunta a qué pagos se aplica. */
@Composable
fun PriceScopeDialog(onChoose: (PriceScope) -> Unit, onDismiss: () -> Unit) {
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
                Option(R.string.price_scope_upcoming, R.string.price_scope_upcoming_hint, "price_scope_upcoming") { onChoose(PriceScope.UPCOMING) }
                Option(R.string.price_scope_past, R.string.price_scope_past_hint, "price_scope_past") { onChoose(PriceScope.PAST) }
                Option(R.string.price_scope_all, R.string.price_scope_all_hint, "price_scope_all") { onChoose(PriceScope.ALL) }
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End).padding(end = 8.dp).testTag("price_scope_cancel")) {
                    Text(stringResource(R.string.date_picker_cancel))
                }
            }
        }
    }
}

@Composable
private fun Option(title: Int, hint: Int, tag: String, onClick: () -> Unit) {
    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 22.dp, vertical = 12.dp).testTag(tag), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(stringResource(title), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        Text(stringResource(hint), style = MaterialTheme.typography.bodySmall, color = FynovaTheme.colors.textSecondary)
    }
}
