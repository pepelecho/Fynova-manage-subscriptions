package com.trama.fynova.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trama.fynova.core.designsystem.FynovaTheme

/** Chip de filtro: relleno azul cuando está seleccionado. */
@Composable
fun StatusChip(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Text(
        label,
        style = MaterialTheme.typography.labelLarge,
        fontSize = 13.sp,
        color = if (selected) MaterialTheme.colorScheme.onPrimary else FynovaTheme.colors.textSecondary,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) MaterialTheme.colorScheme.primary else FynovaTheme.colors.accentContainer)
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 11.dp),
    )
}
