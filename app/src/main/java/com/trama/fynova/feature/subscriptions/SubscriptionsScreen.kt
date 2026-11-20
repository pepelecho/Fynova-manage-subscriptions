package com.trama.fynova.feature.subscriptions

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.trama.fynova.FynovaApp
import com.trama.fynova.R
import com.trama.fynova.core.designsystem.TwoColumn
import com.trama.fynova.core.designsystem.contentWidth
import com.trama.fynova.core.designsystem.isLargeText
import com.trama.fynova.core.designsystem.FynovaTheme
import com.trama.fynova.core.designsystem.components.FynovaCard
import com.trama.fynova.core.designsystem.components.FynovaHeader
import com.trama.fynova.core.designsystem.components.FynovaTextField
import com.trama.fynova.core.designsystem.components.HeaderIconButton
import com.trama.fynova.core.designsystem.components.HeaderLogo
import com.trama.fynova.core.designsystem.components.StatusChip
import com.trama.fynova.core.designsystem.components.SubscriptionAvatar
import com.trama.fynova.core.designsystem.icons.FynovaIcons
import com.trama.fynova.core.designsystem.label
import com.trama.fynova.core.util.DateFormats
import com.trama.fynova.core.util.MoneyFormatter
import com.trama.fynova.domain.model.StatusFilter
import com.trama.fynova.domain.model.SubscriptionStatus

@Composable
fun SubscriptionsRoute(onOpen: (Long) -> Unit) {
    val container = (LocalContext.current.applicationContext as FynovaApp).container
    val vm: SubscriptionsViewModel = viewModel(factory = viewModelFactory { initializer { SubscriptionsViewModel(container) } })
    val state by vm.uiState.collectAsState()
    SubscriptionsScreen(state, vm::onFilter, vm::onQuery, vm::onSort, onOpen)
}

@Composable
fun SubscriptionsScreen(
    state: SubscriptionsUiState,
    onFilter: (StatusFilter) -> Unit,
    onQuery: (String) -> Unit,
    onSort: (SubscriptionSort) -> Unit,
    onOpen: (Long) -> Unit,
) {
    var searchVisible by remember { mutableStateOf(false) }
    var sortMenu by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        FynovaHeader(
            title = stringResource(R.string.nav_subscriptions),
            leading = { HeaderLogo() },
            actions = {
                HeaderIconButton(FynovaIcons.Search, stringResource(R.string.cd_search), Modifier.testTag("search_button")) {
                    searchVisible = !searchVisible
                    if (!searchVisible) onQuery("")
                }
                Box {
                    HeaderIconButton(FynovaIcons.Tune, stringResource(R.string.cd_filters), onClick = { sortMenu = true })
                    DropdownMenu(sortMenu, onDismissRequest = { sortMenu = false }) {
                        listOf(
                            SubscriptionSort.NEXT_CHARGE to R.string.sort_next_charge,
                            SubscriptionSort.NAME_ASC to R.string.sort_name_asc,
                            SubscriptionSort.NAME_DESC to R.string.sort_name_desc,
                            SubscriptionSort.PRICE_ASC to R.string.sort_price_asc,
                            SubscriptionSort.PRICE_DESC to R.string.sort_price_desc,
                        ).forEach { (sort, label) ->
                            DropdownMenuItem(
                                text = { Text(stringResource(label), color = if (sort == state.sort) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface) },
                                onClick = { sortMenu = false; onSort(sort) },
                            )
                        }
                    }
                }
            },
        )

        val listState = androidx.compose.foundation.lazy.rememberLazyListState()
        com.trama.fynova.core.navigation.ScrollToTopOnTabReselect("subscriptions") { listState.animateScrollToItem(0) }
        LazyColumn(
            Modifier.fillMaxHeight().contentWidth().testTag("subscription_list"),
            state = listState,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { SummaryCard(state) }
            if (searchVisible) {
                item {
                    FynovaTextField(
                        value = state.query,
                        onValueChange = onQuery,
                        hint = stringResource(R.string.search_hint),
                        modifier = Modifier.fillMaxWidth().testTag("search_field"),
                    )
                }
            }
            item {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChips(state, onFilter)
                }
            }
            if (state.items.isEmpty() && state.loaded) {
                item { EmptyState(hasAny = state.hasAny) }
            }
            items(state.items, key = { it.id }) { item ->
                SubscriptionRow(item, state.currencyCode, onClick = { onOpen(item.id) })
            }
        }
    }
}

@Composable
private fun FilterChips(state: SubscriptionsUiState, onFilter: (StatusFilter) -> Unit) {
    listOf(
        StatusFilter.ALL to R.string.filter_all,
        StatusFilter.ACTIVE to R.string.filter_active,
        StatusFilter.PAUSED to R.string.filter_paused,
        StatusFilter.CANCELED to R.string.filter_canceled,
    ).forEach { (filter, label) ->
        StatusChip(
            label = stringResource(label, state.counts.getValue(filter)),
            selected = state.filter == filter,
            onClick = { onFilter(filter) },
        )
    }
}

@Composable
private fun SummaryCard(state: SubscriptionsUiState) {
    FynovaCard {
        TwoColumn(Modifier.padding(horizontal = 20.dp, vertical = 18.dp), first = { m -> Column(m) {
                Text(stringResource(R.string.subs_monthly_spend), style = MaterialTheme.typography.bodyMedium, color = FynovaTheme.colors.textSecondary)
                Text(MoneyFormatter.format(state.monthlyMinor, state.currencyCode), style = MaterialTheme.typography.displaySmall)
            } }, second = { m -> Column(m, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(FynovaIcons.Layers, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                    Text(pluralStringResource(R.plurals.subs_count, state.activeCount, state.activeCount), style = MaterialTheme.typography.labelLarge)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(FynovaIcons.Calendar, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                    Column {
                        Text(stringResource(R.string.home_annual_estimated), style = MaterialTheme.typography.labelMedium, color = FynovaTheme.colors.textSecondary)
                        Text(
                            MoneyFormatter.format(state.annualMinor, state.currencyCode),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            } })
    }
}

@Composable
private fun SubscriptionRow(item: SubscriptionItem, currencyCode: String, onClick: () -> Unit) {
    val large = isLargeText()
    FynovaCard(Modifier.clickable(onClick = onClick).testTag("subscription_row")) {
        val priceBlock: @Composable (Alignment.Horizontal) -> Unit = { align ->
            Column(horizontalAlignment = align, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    MoneyFormatter.format(item.priceMinor, currencyCode),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                val chipText = item.nextCharge?.let { DateFormats.short(it) }
                    ?: item.status.takeIf { it != SubscriptionStatus.ACTIVE }?.label()
                if (chipText != null) {
                    Text(
                        chipText,
                        style = MaterialTheme.typography.labelMedium,
                        color = FynovaTheme.colors.textSecondary,
                        modifier = Modifier
                            .background(FynovaTheme.colors.accentContainer, RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }
        }
        if (large) {
            // Con letra muy grande el precio y la fecha pasan debajo del nombre (si no, el nombre se partía letra a letra).
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    SubscriptionAvatar(item.name, item.logoPath, size = 52.dp)
                    Column(Modifier.weight(1f)) {
                        Text(item.name, style = MaterialTheme.typography.titleMedium, maxLines = 3)
                        Text(item.period.label(), style = MaterialTheme.typography.bodyMedium, color = FynovaTheme.colors.textSecondary)
                    }
                    Icon(FynovaIcons.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
                }
                priceBlock(Alignment.Start)
            }
        } else {
            Row(Modifier.padding(horizontal = 14.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                SubscriptionAvatar(item.name, item.logoPath, size = 52.dp)
                Column(Modifier.weight(1f)) {
                    Text(item.name, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                    Text(item.period.label(), style = MaterialTheme.typography.bodyMedium, color = FynovaTheme.colors.textSecondary)
                }
                priceBlock(Alignment.End)
                Icon(FynovaIcons.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
            }
        }
    }
}

@Composable
private fun EmptyState(hasAny: Boolean) {
    Column(Modifier.fillMaxWidth().padding(vertical = 48.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            stringResource(if (hasAny) R.string.subs_no_results else R.string.subs_empty_title),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        if (!hasAny) {
            Text(stringResource(R.string.subs_empty_body), style = MaterialTheme.typography.bodyMedium, color = FynovaTheme.colors.textSecondary, textAlign = TextAlign.Center)
        }
    }
}
