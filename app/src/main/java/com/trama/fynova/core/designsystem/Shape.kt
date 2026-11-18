package com.trama.fynova.core.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val FynovaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),   // chips, campos
    medium = RoundedCornerShape(16.dp),  // tarjetas de lista
    large = RoundedCornerShape(24.dp),   // tarjetas grandes
    extraLarge = RoundedCornerShape(32.dp),
)
