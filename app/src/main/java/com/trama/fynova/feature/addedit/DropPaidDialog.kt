package com.trama.fynova.feature.addedit

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.trama.fynova.R

/**
 * Cambiar la fecha de inicio o la periodicidad mueve todos los cobros, así que los meses marcados como pagados por adelantado
 * dejarían de coincidir con ellos: se avisa y, si se acepta, esa marca se quita (el historial anterior no cambia).
 */
@Composable
fun DropPaidDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("drop_paid_dialog"),
        title = { Text(stringResource(R.string.drop_paid_title)) },
        text = { Text(stringResource(R.string.drop_paid_body)) },
        confirmButton = { TextButton(onClick = onConfirm, modifier = Modifier.testTag("drop_paid_confirm")) { Text(stringResource(R.string.drop_paid_confirm)) } },
        dismissButton = { TextButton(onClick = onDismiss, modifier = Modifier.testTag("drop_paid_cancel")) { Text(stringResource(R.string.date_picker_cancel)) } },
    )
}
