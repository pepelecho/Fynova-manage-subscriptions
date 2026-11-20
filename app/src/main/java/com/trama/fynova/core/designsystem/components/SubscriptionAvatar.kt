package com.trama.fynova.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import kotlin.math.abs

private val AvatarColors = listOf(
    Color(0xFF0A3BE8), Color(0xFF7C3AED), Color(0xFF0EA5E9),
    Color(0xFF16A34A), Color(0xFFEA580C), Color(0xFFDB2777),
)

/**
 * Estilo de texto para letras o números dentro de un círculo: sin el relleno extra de la fuente y con la línea tan alta
 * como el texto, centrado de verdad (con el estilo normal el texto queda más abajo de lo que debe).
 */
fun centeredLabelStyle(fontSize: TextUnit, fontWeight: FontWeight? = null): TextStyle = TextStyle(
    fontSize = fontSize,
    fontWeight = fontWeight,
    lineHeight = fontSize,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = LineHeightStyle(alignment = LineHeightStyle.Alignment.Center, trim = LineHeightStyle.Trim.Both),
)

/** Imagen propia de la suscripción o, si no hay, su inicial sobre un color estable según el nombre. */
@Composable
fun SubscriptionAvatar(name: String, logoPath: String?, modifier: Modifier = Modifier, size: Dp = 48.dp, circular: Boolean = false) {
    Box(
        modifier
            .size(size)
            .clip(if (circular) CircleShape else RoundedCornerShape(size * 0.28f))
            .background(AvatarColors[abs(name.trim().lowercase().hashCode()) % AvatarColors.size]),
        contentAlignment = Alignment.Center,
    ) {
        // Si el archivo del logo no existe (p. ej. tras restaurar la copia automática de Android) se muestra la inicial.
        val hasLogo = remember(logoPath) { logoPath != null && java.io.File(logoPath).exists() }
        if (logoPath != null && hasLogo) {
            LogoImage(logoPath, null)
        } else {
            val fontSize = (size.value * 0.42f).sp
            Text(
                name.trim().firstOrNull()?.uppercase() ?: "?",
                color = Color.White,
                style = centeredLabelStyle(fontSize),
            )
        }
    }
}
