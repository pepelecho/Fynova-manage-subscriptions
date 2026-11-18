package com.trama.fynova.core.designsystem.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.trama.fynova.R
import com.trama.fynova.core.designsystem.FynovaTheme

/** Cuerpo temporal de las pantallas que aún no se han construido. Se retira fase a fase. */
@Composable
fun ComingSoon(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(stringResource(R.string.coming_soon), style = MaterialTheme.typography.bodyLarge, color = FynovaTheme.colors.textSecondary)
    }
}
