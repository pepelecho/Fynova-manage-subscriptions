package com.trama.fynova.feature.addedit

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.trama.fynova.R
import com.trama.fynova.core.designsystem.CatalogCategory
import com.trama.fynova.core.designsystem.CategoryCatalog
import com.trama.fynova.core.designsystem.CategoryFamily
import com.trama.fynova.core.designsystem.components.FynovaTextField
import com.trama.fynova.core.designsystem.components.PillSelector
import com.trama.fynova.core.designsystem.displayName
import com.trama.fynova.core.designsystem.icons.FynovaIcons
import com.trama.fynova.core.designsystem.icons.LucideIcons
import com.trama.fynova.core.designsystem.label
import com.trama.fynova.domain.model.Category
import java.text.Normalizer

/** Fila de la lista del selector. */
private sealed interface PickerRow {
    data class Header(val title: String, val icon: ImageVector) : PickerRow
    data class Catalog(val entry: CatalogCategory, val name: String) : PickerRow
    data class Existing(val category: Category, val name: String) : PickerRow
}

private fun normalize(text: String): String =
    Normalizer.normalize(text, Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").lowercase()

/**
 * Selector de categoría: botón con la categoría actual que abre una hoja con buscador y las 70 categorías
 * agrupadas por familias. Las categorías antiguas o importadas que no son del catálogo salen al final, en «Otras».
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryPicker(
    categories: List<Category>,
    selectedId: Long?,
    onNone: () -> Unit,
    onPickCatalog: (CatalogCategory) -> Unit,
    onPickExisting: (Long) -> Unit,
) {
    val context = LocalContext.current
    var open by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    val selected = categories.firstOrNull { it.id == selectedId }
    val noCategory = stringResource(R.string.form_no_category)

    PillSelector(
        label = selected?.label() ?: noCategory,
        onClick = { query = ""; open = true },
        leadingIcon = selected?.let { LucideIcons.forKey(it.key) } ?: FynovaIcons.Grid,
        chevron = false,
        modifier = Modifier.testTag("category_picker"),
    )
    if (!open) return

    val otherTitle = stringResource(R.string.catfam_other)
    // Una sola lista con los nombres ya traducidos; se vuelve a calcular solo al cambiar la búsqueda o las categorías.
    val rows = remember(query, categories, context) {
        val q = normalize(query.trim())
        fun matches(name: String) = q.isEmpty() || normalize(name).contains(q)
        buildList {
            CategoryCatalog.families.forEach { family: CategoryFamily ->
                val familyName = context.getString(family.nameRes)
                val members = CategoryCatalog.all.filter { it.family == family }.map { it to context.getString(it.nameRes) }
                // Se filtra por el nombre de cada categoría; si ninguna coincide pero sí la familia («finanzas»), salen todas.
                val entries = members.filter { (_, name) -> matches(name) }.ifEmpty { if (matches(familyName)) members else emptyList() }
                if (entries.isNotEmpty()) {
                    add(PickerRow.Header(familyName, LucideIcons.forFamily(family.key)))
                    entries.forEach { (entry, name) -> add(PickerRow.Catalog(entry, name)) }
                }
            }
            val others = categories.filter { CategoryCatalog.find(it.key) == null }
                .map { it to it.displayName(context) }
                .filter { (_, name) -> matches(name) }
            if (others.isNotEmpty()) {
                add(PickerRow.Header(otherTitle, LucideIcons.forFamily("other")))
                others.forEach { (category, name) -> add(PickerRow.Existing(category, name)) }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = { open = false },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        dragHandle = null, // el asa de arrastre de Material mide 32 dp (menos de los 48 dp recomendados); la hoja se cierra tocando fuera o con atrás
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("category_sheet"),
    ) {
        FynovaTextField(
            value = query,
            onValueChange = { query = it },
            hint = stringResource(R.string.category_search_hint),
            modifier = Modifier.padding(horizontal = 16.dp).testTag("category_search"),
        )
        LazyColumn(Modifier.navigationBarsPadding().padding(top = 8.dp)) {
            if (query.isBlank()) {
                item(key = "none") {
                    OptionRow(noCategory, selectedId == null, icon = null, color = null, modifier = Modifier.testTag("category_none")) { onNone(); open = false }
                }
            }
            items(rows, key = { row ->
                when (row) {
                    is PickerRow.Header -> "h:${row.title}"
                    is PickerRow.Catalog -> "c:${row.entry.key}"
                    is PickerRow.Existing -> "e:${row.category.id}"
                }
            }) { row ->
                when (row) {
                    is PickerRow.Header -> Row(
                        Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 18.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(row.icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Text(row.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                    }
                    is PickerRow.Catalog -> OptionRow(
                        row.name,
                        selected?.key == row.entry.key,
                        LucideIcons.forKey(row.entry.key),
                        Color(row.entry.colorArgb),
                        Modifier.testTag("category_${row.entry.key}"),
                    ) { onPickCatalog(row.entry); open = false }
                    is PickerRow.Existing -> OptionRow(
                        row.name,
                        selectedId == row.category.id,
                        LucideIcons.forKey(row.category.key),
                        Color(row.category.colorArgb),
                        Modifier.testTag("category_id_${row.category.id}"),
                    ) { onPickExisting(row.category.id); open = false }
                }
            }
        }
    }
}

@Composable
private fun OptionRow(label: String, selected: Boolean, icon: ImageVector?, color: Color?, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Insignia redonda con el icono de la categoría en su color; «Sin categoría» deja el hueco vacío.
        Box(Modifier.size(34.dp).let { if (color != null) it.background(color.copy(alpha = 0.16f), CircleShape) else it }, contentAlignment = Alignment.Center) {
            if (icon != null && color != null) Icon(icon, null, tint = color, modifier = Modifier.size(20.dp))
        }
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        if (selected) Icon(FynovaIcons.Check, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
    }
}
