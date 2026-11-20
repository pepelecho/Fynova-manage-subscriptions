package com.trama.fynova.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.unit.dp
import com.trama.fynova.R
import com.trama.fynova.core.designsystem.FynovaTheme
import java.time.LocalDate

/** Fila de un cobro: bloque de fecha, imagen, nombre y periodicidad, e importe en azul. */
@Composable
fun UpcomingChargeRow(
    date: LocalDate,
    name: String,
    logoPath: String?,
    periodLabel: String,
    amountText: String,
    modifier: Modifier = Modifier,
    paid: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DateBlock(date)
        SubscriptionAvatar(name, logoPath, size = 44.dp)
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.titleMedium, maxLines = 1)
            Text(periodLabel, style = MaterialTheme.typography.bodyMedium, color = FynovaTheme.colors.textSecondary)
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(amountText, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            if (paid) PaidTag()
        }
    }
}

/** Bloque "Jue / 12 / Nov". */
@Composable
fun DateBlock(date: LocalDate, modifier: Modifier = Modifier) {
    val months = stringArrayResource(R.array.months_short)
    val weekdays = stringArrayResource(R.array.weekdays_short)
    Column(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(FynovaTheme.colors.accentContainer)
            .size(width = 44.dp, height = 56.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(weekdays[date.dayOfWeek.value - 1], style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        Text("${date.dayOfMonth}", style = MaterialTheme.typography.titleMedium)
        Text(months[date.monthValue - 1], style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
    }
}
