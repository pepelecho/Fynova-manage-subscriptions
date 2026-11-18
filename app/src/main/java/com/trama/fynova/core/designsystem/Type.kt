package com.trama.fynova.core.designsystem

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// TODO(Fase 0b): sustituir por la fuente de las capturas, empaquetada en res/font (la app es offline).
private val FynovaFont = FontFamily.Default

val FynovaTypography = Typography(
    displaySmall = TextStyle(fontFamily = FynovaFont, fontWeight = FontWeight.Bold, fontSize = 34.sp, lineHeight = 40.sp),    // importe grande
    headlineSmall = TextStyle(fontFamily = FynovaFont, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 28.sp),   // título de cabecera
    titleLarge = TextStyle(fontFamily = FynovaFont, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 26.sp),      // título de tarjeta
    titleMedium = TextStyle(fontFamily = FynovaFont, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp), // nombre de suscripción
    bodyLarge = TextStyle(fontFamily = FynovaFont, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = FynovaFont, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontFamily = FynovaFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = FynovaFont, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = FynovaFont, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp),
)
