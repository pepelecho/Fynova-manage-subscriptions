package com.trama.fynova.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.trama.fynova.core.designsystem.FynovaPalette as P

/** Colores propios de Fynova que no tienen equivalente directo en Material. */
@Immutable
data class FynovaColors(
    val headerGradient: Brush,
    val accentContainer: Color,
    val textSecondary: Color,
    val positive: Color,
    val positiveContainer: Color,
)

private val LightExtras = FynovaColors(
    headerGradient = Brush.horizontalGradient(listOf(P.Blue800, P.Blue900)),
    accentContainer = P.Blue50,
    textSecondary = P.TextSecondary,
    positive = P.Positive,
    positiveContainer = P.PositiveContainer,
)

private val DarkExtras = FynovaColors(
    headerGradient = Brush.horizontalGradient(listOf(P.DarkPrimaryContainer, P.DarkBackground)),
    accentContainer = P.DarkPrimaryContainer,
    textSecondary = P.DarkTextSecondary,
    positive = P.Positive,
    positiveContainer = Color(0xFF123524),
)

private val LocalFynovaColors = staticCompositionLocalOf { LightExtras }

private fun lightScheme(primary: Color) = lightColorScheme(
    primary = primary,
    onPrimary = Color.White,
    primaryContainer = P.Blue50,
    onPrimaryContainer = primary,
    background = P.Background,
    onBackground = P.TextPrimary,
    surface = P.Surface,
    onSurface = P.TextPrimary,
    onSurfaceVariant = P.TextSecondary,
    surfaceVariant = P.Blue50,
    outline = P.Outline,
    error = P.Negative,
)

private fun darkScheme(primary: Color) = darkColorScheme(
    primary = primary,
    onPrimary = Color(0xFF0B1020),
    primaryContainer = P.DarkPrimaryContainer,
    onPrimaryContainer = primary,
    background = P.DarkBackground,
    onBackground = P.DarkTextPrimary,
    surface = P.DarkSurface,
    onSurface = P.DarkTextPrimary,
    onSurfaceVariant = P.DarkTextSecondary,
    surfaceVariant = P.DarkPrimaryContainer,
    outline = P.DarkOutline,
    error = Color(0xFFF87171),
)

/**
 * Tema de Fynova. No usa color dinámico de Android: la identidad visual es fija
 * y el usuario solo cambia el color principal (se conectará a Configuración en la Fase 8).
 */
@Composable
fun FynovaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    primary: Color? = null,
    content: @Composable () -> Unit,
) {
    val scheme = if (darkTheme) darkScheme(primary ?: P.DarkPrimary) else lightScheme(primary ?: P.Blue600)
    CompositionLocalProvider(LocalFynovaColors provides if (darkTheme) DarkExtras else LightExtras) {
        MaterialTheme(colorScheme = scheme, typography = FynovaTypography, shapes = FynovaShapes, content = content)
    }
}

object FynovaTheme {
    val colors: FynovaColors
        @Composable @ReadOnlyComposable get() = LocalFynovaColors.current
}
