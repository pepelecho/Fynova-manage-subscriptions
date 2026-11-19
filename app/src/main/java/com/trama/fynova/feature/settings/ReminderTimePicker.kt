package com.trama.fynova.feature.settings

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.trama.fynova.R
import com.trama.fynova.core.designsystem.components.PillSelector
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** Hora del aviso en el formato del idioma y del móvil («9:00», «09:00», «9:00 AM»). */
@Composable
fun rememberTimeLabel(minutes: Int): String {
    val locale = LocalConfiguration.current.locales[0]
    return remember(minutes, locale) {
        LocalTime.of(minutes / 60, minutes % 60).format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale))
    }
}

/** Botón con la hora actual que abre un reloj para elegir otra. [minutes] son minutos desde la medianoche. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderTimePicker(minutes: Int, onChange: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    PillSelector(rememberTimeLabel(minutes), onClick = { open = true }, chevron = false, modifier = Modifier.testTag("reminder_time_button"))
    if (!open) return
    val context = LocalContext.current
    val state = rememberTimePickerState(initialHour = minutes / 60, initialMinute = minutes % 60, is24Hour = DateFormat.is24HourFormat(context))
    AlertDialog(
        onDismissRequest = { open = false },
        title = { Text(stringResource(R.string.reminder_time_label)) },
        text = { Column(Modifier.padding(top = 8.dp)) { TimePicker(state) } },
        confirmButton = {
            TextButton(onClick = { onChange(state.hour * 60 + state.minute); open = false }, modifier = Modifier.testTag("reminder_time_confirm")) {
                Text(stringResource(R.string.date_picker_ok))
            }
        },
        dismissButton = { TextButton(onClick = { open = false }) { Text(stringResource(R.string.date_picker_cancel)) } },
        modifier = Modifier.testTag("reminder_time_dialog"),
    )
}
