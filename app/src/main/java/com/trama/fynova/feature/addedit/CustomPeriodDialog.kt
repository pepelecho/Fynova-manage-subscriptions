package com.trama.fynova.feature.addedit

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.trama.fynova.R
import com.trama.fynova.core.designsystem.FynovaTheme
import com.trama.fynova.core.designsystem.components.FynovaTextField
import com.trama.fynova.core.designsystem.everyLabel
import com.trama.fynova.domain.model.BillingPeriod
import com.trama.fynova.domain.model.PeriodUnit

private const val MAX_FREQUENCY = 999

/**
 * Cuadro "Frecuencia" de la periodicidad personalizada: un número y, debajo, la unidad
 * (Día, Semana, Mes o Año). Debajo se resume el resultado ("Se cobra cada 2 meses").
 */
@Composable
fun CustomPeriodDialog(initial: BillingPeriod, onConfirm: (BillingPeriod) -> Unit, onDismiss: () -> Unit) {
    var countText by remember { mutableStateOf(initial.count.toString()) }
    var unit by remember { mutableStateOf(initial.unit) }
    val count = countText.toIntOrNull()
    val valid = count != null && count in 1..MAX_FREQUENCY
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.custom_period_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                FynovaTextField(
                    value = countText,
                    onValueChange = { countText = it.filter(Char::isDigit).take(3) },
                    hint = stringResource(R.string.custom_period_hint),
                    isError = !valid,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().focusRequester(focus).testTag("custom_period_count"),
                )
                Column {
                    PeriodUnit.entries.forEach { option ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { unit = option }
                                .padding(vertical = 2.dp)
                                .testTag("unit_${option.name}"),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = unit == option, onClick = null, modifier = Modifier.padding(end = 12.dp, start = 4.dp, top = 8.dp, bottom = 8.dp))
                            Text(stringResource(unitLabel(option)), style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
                if (valid) {
                    Text(
                        stringResource(R.string.custom_period_summary, BillingPeriod(unit, count!!).everyLabel().replaceFirstChar { it.lowercase() }),
                        style = MaterialTheme.typography.bodyMedium,
                        color = FynovaTheme.colors.textSecondary,
                    )
                } else {
                    Text(stringResource(R.string.custom_period_error), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(BillingPeriod(unit, count!!)) }, enabled = valid, modifier = Modifier.testTag("custom_period_confirm")) {
                Text(stringResource(R.string.date_picker_ok))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.date_picker_cancel)) } },
    )
}

private fun unitLabel(unit: PeriodUnit): Int = when (unit) {
    PeriodUnit.DAY -> R.string.unit_day
    PeriodUnit.WEEK -> R.string.unit_week
    PeriodUnit.MONTH -> R.string.unit_month
    PeriodUnit.YEAR -> R.string.unit_year
}
