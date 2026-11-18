package com.trama.fynova.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs

private val AvatarColors = listOf(
    Color(0xFF0A3BE8), Color(0xFF7C3AED), Color(0xFF0EA5E9),
    Color(0xFF16A34A), Color(0xFFEA580C), Color(0xFFDB2777),
)

/** Imagen propia de la suscripción o, si no hay, su inicial sobre un color estable según el nombre. */
@Composable
fun SubscriptionAvatar(name: String, logoPath: String?, modifier: Modifier = Modifier, size: Dp = 48.dp) {
    Box(
        modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.28f))
            .background(AvatarColors[abs(name.trim().lowercase().hashCode()) % AvatarColors.size]),
        contentAlignment = Alignment.Center,
    ) {
        if (logoPath != null) {
            LogoImage(logoPath, null)
        } else {
            Text(
                name.trim().firstOrNull()?.uppercase() ?: "?",
                color = Color.White,
                fontSize = (size.value * 0.42f).sp,
            )
        }
    }
}
