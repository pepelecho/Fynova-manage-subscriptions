package com.trama.fynova.core.designsystem.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.trama.fynova.core.designsystem.FynovaTheme
import com.trama.fynova.core.designsystem.isLargeText
import com.trama.fynova.core.designsystem.icons.FynovaIcons

private val CardShape = RoundedCornerShape(22.dp)
private val PillShape = RoundedCornerShape(14.dp)

/** Tarjeta blanca con esquinas redondeadas y sombra suave. */
@Composable
fun FynovaCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .shadow(6.dp, CardShape, ambientColor = Color(0x1A0A3BE8), spotColor = Color(0x1A0A3BE8))
            .background(MaterialTheme.colorScheme.surface, CardShape),
        content = content,
    )
}

/** Fila de formulario: icono azul, título y contenido a la derecha. */
@Composable
fun FormRow(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: @Composable () -> Unit = {},
) {
    val titleBlock: @Composable (Modifier) -> Unit = { m ->
        Column(m) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = FynovaTheme.colors.textSecondary)
            }
        }
    }
    if (isLargeText()) {
        // Con letra muy grande el control (selector, interruptor) pasa debajo del título en vez de robarle el sitio.
        Column(
            modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
                titleBlock(Modifier.weight(1f))
            }
            Box(Modifier.fillMaxWidth().padding(start = 40.dp), contentAlignment = Alignment.CenterEnd) { trailing() }
        }
    } else {
        Row(
            modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
            titleBlock(Modifier.weight(1f))
            trailing()
        }
    }
}

/**
 * Aspecto único de todos los selectores (desplegables, fecha, categoría, divisa): píldora con icono opcional y texto. La flecha
 * solo la llevan los desplegables de lista corta; los que abren una hoja o un diálogo (categoría, divisa, fecha) van sin ella.
 * Si el texto es largo se recorta con «…» para no robarle el sitio al título de la fila; el [suffix] (por ejemplo las siglas
 * de una divisa) no se recorta nunca. El ancho máximo es la mitad de la pantalla.
 */
@Composable
fun PillSelector(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    suffix: String? = null,
    leadingIcon: ImageVector? = null,
    chevron: Boolean = true,
) {
    val maxWidth = (LocalConfiguration.current.screenWidthDp * 0.5f).dp
    Row(
        modifier
            .widthIn(max = maxWidth)
            .background(FynovaTheme.colors.accentContainer, PillShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (leadingIcon != null) {
            Icon(leadingIcon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        }
        Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
        if (suffix != null) Text(suffix, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        if (chevron) Icon(FynovaIcons.ChevronDown, null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp))
    }
}

/** Selector desplegable con forma de píldora, como en el diseño. */
@Composable
fun <T> PillDropdown(
    selectedLabel: String,
    options: List<Pair<String, T>>,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier) {
        PillSelector(selectedLabel, onClick = { expanded = true }, leadingIcon = leadingIcon)
        DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
            options.forEach { (label, value) ->
                DropdownMenuItem(text = { Text(label) }, onClick = { expanded = false; onSelect(value) })
            }
        }
    }
}

/** Botón con forma de píldora para abrir selectores (fecha). */
@Composable
fun PillButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, leadingIcon: ImageVector? = null) {
    Row(
        modifier
            .background(FynovaTheme.colors.accentContainer, PillShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (leadingIcon != null) {
            Icon(leadingIcon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        }
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

/** Campo de texto con borde suave y marcador, sin los rellenos de Material. */
@Composable
fun FynovaTextField(
    value: String,
    onValueChange: (String) -> Unit,
    hint: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1,
    isError: Boolean = false,
    textAlign: TextAlign = TextAlign.Start,
    suffix: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
) {
    val borderColor = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = singleLine,
        minLines = minLines,
        keyboardOptions = keyboardOptions,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface, textAlign = textAlign),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        // Con el campo vacío el lector de pantalla lee el texto de ayuda como etiqueta; con texto escrito lee lo escrito.
        modifier = modifier.semantics { if (value.isEmpty()) contentDescription = hint },
        decorationBox = { inner ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(FynovaTheme.colors.accentContainer.copy(alpha = 0.35f), PillShape)
                    .border(BorderStroke(1.dp, borderColor), PillShape)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        Text(
                            hint,
                            style = MaterialTheme.typography.bodyLarge,
                            color = FynovaTheme.colors.textSecondary.copy(alpha = 0.7f),
                            textAlign = textAlign,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    inner()
                }
                if (suffix != null) {
                    Text(" $suffix", style = MaterialTheme.typography.bodyLarge, color = FynovaTheme.colors.textSecondary)
                }
            }
        },
    )
}

/**
 * Colores de los interruptores: apagado se distingue bien (círculo oscuro sobre pista clara y con borde), no el gris pálido
 * por defecto, que casi no se veía.
 */
@Composable
fun fynovaSwitchColors(): SwitchColors = SwitchDefaults.colors(
    checkedThumbColor = Color.White,
    checkedTrackColor = MaterialTheme.colorScheme.primary,
    checkedBorderColor = MaterialTheme.colorScheme.primary,
    uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
    uncheckedTrackColor = FynovaTheme.colors.accentContainer,
    uncheckedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
)
