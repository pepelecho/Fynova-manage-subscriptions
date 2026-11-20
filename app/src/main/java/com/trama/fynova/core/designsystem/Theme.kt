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
    /** Gastos pendientes de cobro (ámbar): etiquetas y franja de la barra del mes actual. */
    val pending: Color,
    val pendingContainer: Color,
    val onPendingContainer: Color,
)

private val LightExtras = FynovaColors(
    headerGradient = Brush.horizontalGradient(listOf(P.Blue800, P.Blue900)),
    accentContainer = P.Blue50,
    textSecondary = P.TextSecondary,
    positive = P.Positive,
    positiveContainer = P.PositiveContainer,
    pending = Color(0xFFF59E0B),
    pendingContainer = Color(0xFFFEF0D0),
    onPendingContainer = Color(0xFFB45309),
)

private val DarkExtras = FynovaColors(
    headerGradient = Brush.horizontalGradient(listOf(P.DarkPrimaryContainer, P.DarkBackground)),
    accentContainer = P.DarkPrimaryContainer,
    textSecondary = P.DarkTextSecondary,
    positive = P.Positive,
    positiveContainer = Color(0xFF123524),
    pending = Color(0xFFF59E0B),
    pendingContainer = Color(0xFF3A2A0A),
    onPendingContainer = Color(0xFFFBBF24),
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

/**
 * Esquemas de color completos. Material usa muchos más roles que los básicos (menús, diálogos, selector de
 * fecha, interruptores, avisos…); los que no se definen toman los valores lavanda/rosados de Material, que
 * no encajan con Fynova. Aquí se definen todos con la paleta de la app.
 */
internal fun lightScheme(primary: Color, container: Color) = lightColorScheme(
    primary = primary,
    onPrimary = Color.White,
    primaryContainer = container,
    onPrimaryContainer = primary,
    secondary = primary,
    onSecondary = Color.White,
    secondaryContainer = container,
    onSecondaryContainer = primary,
    tertiary = primary,
    onTertiary = Color.White,
    tertiaryContainer = container,
    onTertiaryContainer = primary,
    background = P.Background,
    onBackground = P.TextPrimary,
    surface = P.Surface,
    onSurface = P.TextPrimary,
    surfaceVariant = container,
    onSurfaceVariant = P.TextSecondary,
    surfaceTint = Color.Transparent, // sin velo de color al elevar superficies
    inverseSurface = P.TextPrimary,
    inverseOnSurface = Color.White,
    inversePrimary = lerp(primary, Color.White, 0.55f),
    error = P.Negative,
    onError = Color.White,
    errorContainer = Color(0xFFFDE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
    outline = P.Outline,
    outlineVariant = P.Outline,
    scrim = Color.Black,
    surfaceBright = P.Surface,
    surfaceDim = Color(0xFFE6EAF5),
    surfaceContainerLowest = P.Surface,
    surfaceContainerLow = P.Background,
    surfaceContainer = P.Surface,        // menús desplegables
    surfaceContainerHigh = P.Surface,    // diálogos y selector de fecha
    surfaceContainerHighest = container, // pista de interruptores, campos
)

internal fun darkScheme(primary: Color, container: Color) = darkColorScheme(
    primary = primary,
    onPrimary = Color(0xFF0B1020),
    primaryContainer = container,
    onPrimaryContainer = primary,
    secondary = primary,
    onSecondary = Color(0xFF0B1020),
    secondaryContainer = container,
    onSecondaryContainer = primary,
    tertiary = primary,
    onTertiary = Color(0xFF0B1020),
    tertiaryContainer = container,
    onTertiaryContainer = primary,
    background = P.DarkBackground,
    onBackground = P.DarkTextPrimary,
    surface = P.DarkSurface,
    onSurface = P.DarkTextPrimary,
    surfaceVariant = container,
    onSurfaceVariant = P.DarkTextSecondary,
    surfaceTint = Color.Transparent,
    inverseSurface = P.DarkTextPrimary,
    inverseOnSurface = P.DarkBackground,
    inversePrimary = lerp(primary, Color.Black, 0.4f),
    error = Color(0xFFF87171),
    onError = Color(0xFF3B0A0A),
    errorContainer = Color(0xFF5B1A1A),
    onErrorContainer = Color(0xFFFECACA),
    outline = P.DarkOutline,
    outlineVariant = P.DarkOutline,
    scrim = Color.Black,
    surfaceBright = Color(0xFF262F52),
    surfaceDim = P.DarkBackground,
    surfaceContainerLowest = Color(0xFF070B16),
    surfaceContainerLow = P.DarkBackground,
    surfaceContainer = P.DarkSurface,
    surfaceContainerHigh = Color(0xFF1B2340),
    surfaceContainerHighest = Color(0xFF232C4D),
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
