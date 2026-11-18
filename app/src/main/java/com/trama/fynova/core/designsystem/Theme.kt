package com.trama.fynova.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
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

/** Con el azul de Fynova se usan los valores exactos del diseño; con otro color se derivan de él. */
private fun lightExtras(primary: Color?): FynovaColors =
    if (primary == null) LightExtras else LightExtras.copy(
        headerGradient = Brush.horizontalGradient(listOf(lerp(primary, Color.Black, 0.25f), lerp(primary, Color.Black, 0.40f))),
        accentContainer = lerp(primary, Color.White, 0.90f),
    )

private fun darkExtras(primary: Color?): FynovaColors =
    if (primary == null) DarkExtras else DarkExtras.copy(
        headerGradient = Brush.horizontalGradient(listOf(lerp(primary, Color.Black, 0.55f), lerp(primary, Color.Black, 0.75f))),
        accentContainer = lerp(primary, P.DarkBackground, 0.80f),
    )

private val LocalFynovaColors = staticCompositionLocalOf { LightExtras }

private fun lightScheme(primary: Color, container: Color) = lightColorScheme(
    primary = primary,
    onPrimary = Color.White,
    primaryContainer = container,
    onPrimaryContainer = primary,
    background = P.Background,
    onBackground = P.TextPrimary,
    surface = P.Surface,
    onSurface = P.TextPrimary,
    onSurfaceVariant = P.TextSecondary,
    surfaceVariant = container,
    outline = P.Outline,
    error = P.Negative,
)

private fun darkScheme(primary: Color, container: Color) = darkColorScheme(
    primary = primary,
    onPrimary = Color(0xFF0B1020),
    primaryContainer = container,
    onPrimaryContainer = primary,
    background = P.DarkBackground,
    onBackground = P.DarkTextPrimary,
    surface = P.DarkSurface,
    onSurface = P.DarkTextPrimary,
    onSurfaceVariant = P.DarkTextSecondary,
    surfaceVariant = container,
    outline = P.DarkOutline,
    error = Color(0xFFF87171),
)

/**
 * Tema de Fynova. No usa color dinámico de Android: la identidad visual es fija
 * y el usuario solo cambia el color principal, del que se derivan cabeceras y fondos suaves.
 */
@Composable
fun FynovaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    primary: Color? = null,
    content: @Composable () -> Unit,
) {
    val extras = if (darkTheme) darkExtras(primary) else lightExtras(primary)
    // En oscuro se aclara un poco el color elegido para mantener el contraste sobre fondos oscuros.
    val effectivePrimary = if (darkTheme) primary?.let { lerp(it, Color.White, 0.25f) } ?: P.DarkPrimary else primary ?: P.Blue600
    val scheme = if (darkTheme) darkScheme(effectivePrimary, extras.accentContainer) else lightScheme(effectivePrimary, extras.accentContainer)
    CompositionLocalProvider(LocalFynovaColors provides extras) {
        MaterialTheme(colorScheme = scheme, typography = FynovaTypography, shapes = FynovaShapes, content = content)
    }
}

object FynovaTheme {
    val colors: FynovaColors
        @Composable @ReadOnlyComposable get() = LocalFynovaColors.current
}
