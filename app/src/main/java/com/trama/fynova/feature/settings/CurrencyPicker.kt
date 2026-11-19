package com.trama.fynova.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.trama.fynova.R
import com.trama.fynova.core.designsystem.FynovaTheme
import com.trama.fynova.core.designsystem.components.FynovaTextField
import com.trama.fynova.core.designsystem.components.PillSelector
import com.trama.fynova.core.designsystem.icons.FynovaIcons
import com.trama.fynova.core.util.CurrencyCatalog
import java.text.Normalizer
import java.util.Locale

private sealed interface CurrencyRow {
    data class Header(val title: String) : CurrencyRow
    data class Item(val code: String, val name: String, val section: String) : CurrencyRow
}

private fun normalize(text: String): String =
    Normalizer.normalize(text, Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").lowercase()

/**
 * Selector de divisa: botón con la divisa actual que abre una hoja con buscador (por nombre o por código),
 * las más habituales arriba y después todas las divisas ISO 4217 por orden alfabético en el idioma de la app.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CurrencyPicker(selected: String, onSelect: (String) -> Unit) {
    val locale: Locale = LocalConfiguration.current.locales[0]
    var open by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    // El nombre se recorta si es largo (Dírham de los Emiratos Árabes Unidos) y las siglas siempre se ven.
    val known = CurrencyCatalog.isSupported(selected)
    PillSelector(
        label = if (known) CurrencyCatalog.name(selected, locale) else selected,
        suffix = if (known) "($selected)" else null,
        onClick = { query = ""; open = true },
        chevron = false,
        modifier = Modifier.testTag("currency_picker"),
    )
    if (!open) return

    val popularTitle = stringResource(R.string.currency_section_popular)
    val allTitle = stringResource(R.string.currency_section_all)
    val names = remember(locale) { CurrencyCatalog.all.associateWith { CurrencyCatalog.name(it, locale) } }
    val sorted = remember(locale) { CurrencyCatalog.sortedByName(locale) }
    val rows = remember(query, locale, popularTitle, allTitle) {
        val q = normalize(query.trim())
        fun matches(code: String) = q.isEmpty() || normalize(code).contains(q) || normalize(names.getValue(code)).contains(q)
        buildList {
            if (q.isEmpty()) {
                add(CurrencyRow.Header(popularTitle))
                CurrencyCatalog.popular.filter { it in names }.forEach { add(CurrencyRow.Item(it, names.getValue(it), "popular")) }
                add(CurrencyRow.Header(allTitle))
                sorted.forEach { add(CurrencyRow.Item(it, names.getValue(it), "all")) }
            } else {
                sorted.filter(::matches).forEach { add(CurrencyRow.Item(it, names.getValue(it), "all")) }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = { open = false },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        dragHandle = null, // el asa de arrastre de Material mide 32 dp (menos de los 48 dp recomendados); la hoja se cierra tocando fuera o con atrás
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("currency_sheet"),
    ) {
        FynovaTextField(
            value = query,
            onValueChange = { query = it },
            hint = stringResource(R.string.currency_search_hint),
            modifier = Modifier.padding(horizontal = 16.dp).testTag("currency_search"),
        )
        LazyColumn(Modifier.navigationBarsPadding().padding(top = 8.dp)) {
            items(rows, key = { row ->
                when (row) {
                    is CurrencyRow.Header -> "h:${row.title}"
                    is CurrencyRow.Item -> "${row.section}:${row.code}"
                }
            }) { row ->
                when (row) {
                    is CurrencyRow.Header -> Text(
                        row.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
                    )
                    is CurrencyRow.Item -> Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(row.code); open = false }
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                            .testTag("currency_${row.section}_${row.code}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            Modifier.width(54.dp).background(FynovaTheme.colors.accentContainer, RoundedCornerShape(10.dp)).padding(vertical = 7.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(row.code, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }
                        Text(row.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        if (row.code == selected) Icon(FynovaIcons.Check, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                    }
                }
            }
        }
    }
}
