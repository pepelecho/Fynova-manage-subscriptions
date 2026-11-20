package com.trama.fynova.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.trama.fynova.R
import com.trama.fynova.core.designsystem.FynovaTheme

/** Etiqueta verde «Pagado» para un cobro que el usuario ya ha marcado como pagado por adelantado. */
@Composable
fun PaidTag(modifier: Modifier = Modifier) {
    Text(
        stringResource(R.string.tag_paid),
        style = MaterialTheme.typography.labelSmall,
        color = FynovaTheme.colors.positive,
        modifier = modifier.testTag("paid_badge").clip(RoundedCornerShape(8.dp)).background(FynovaTheme.colors.positiveContainer).padding(horizontal = 7.dp, vertical = 2.dp),
    )
}
