package com.trama.fynova.feature.history

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.trama.fynova.FynovaApp
import com.trama.fynova.R
import com.trama.fynova.core.designsystem.contentWidth
import com.trama.fynova.core.designsystem.FynovaTheme
import com.trama.fynova.core.designsystem.components.FynovaCard
import com.trama.fynova.core.designsystem.components.FynovaHeader
import com.trama.fynova.core.designsystem.components.HeaderIconButton
import com.trama.fynova.core.designsystem.components.SubscriptionAvatar
import com.trama.fynova.core.designsystem.icons.FynovaIcons
import com.trama.fynova.core.util.DateFormats
import com.trama.fynova.core.util.MoneyFormatter
import com.trama.fynova.di.AppContainer
import com.trama.fynova.domain.usecase.HistoryBuilder
import com.trama.fynova.domain.usecase.HistoryEvent
import com.trama.fynova.domain.usecase.HistoryKind
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.YearMonth

data class HistoryUiState(val loaded: Boolean = false, val events: List<HistoryEvent> = emptyList(), val currencyCode: String = "EUR")

class HistoryViewModel(container: AppContainer) : ViewModel() {
    val uiState: StateFlow<HistoryUiState> = combine(
        container.subscriptionsToday,
        container.settings.settings,
    ) { subs, settings ->
        HistoryUiState(true, HistoryBuilder.build(subs, LocalDate.now(container.clock)), settings.currencyCode)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistoryUiState())
}

@Composable
fun HistoryRoute(onBack: () -> Unit, onOpenSubscription: (Long) -> Unit) {
    val container = (LocalContext.current.applicationContext as FynovaApp).container
    val vm: HistoryViewModel = viewModel(factory = viewModelFactory { initializer { HistoryViewModel(container) } })
    val state by vm.uiState.collectAsState()
    HistoryScreen(state, onBack, onOpenSubscription)
}

@Composable
fun HistoryScreen(state: HistoryUiState, onBack: () -> Unit, onOpenSubscription: (Long) -> Unit) {
    val monthNames = stringArrayResource(R.array.months_full)
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        FynovaHeader(
            title = stringResource(R.string.title_history),
            leading = { HeaderIconButton(FynovaIcons.Back, stringResource(R.string.cd_back), onClick = onBack) },
        )
        if (state.loaded && state.events.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.history_empty), style = MaterialTheme.typography.bodyLarge, color = FynovaTheme.colors.textSecondary)
            }
        }
        val grouped = state.events.groupBy { YearMonth.from(it.date) }
        LazyColumn(Modifier.fillMaxHeight().contentWidth().testTag("history_list"), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            grouped.forEach { (month, events) ->
                item(key = "h-$month") {
                    Text(
                        "${monthNames[month.monthValue - 1]} ${month.year}",
                        style = MaterialTheme.typography.titleMedium,
                        color = FynovaTheme.colors.textSecondary,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                itemsIndexed(events, key = { index, it -> "$index-${it.subscriptionId}-${it.date}-${it.kind}" }) { _, event ->
                    EventRow(event, state.currencyCode) { onOpenSubscription(event.subscriptionId) }
                }
            }
        }
    }
}

@Composable
private fun EventRow(event: HistoryEvent, currencyCode: String, onClick: () -> Unit) {
    val kindLabel = stringResource(
        when (event.kind) {
            HistoryKind.CHARGE -> R.string.history_charge
            HistoryKind.PRICE_CHANGE -> R.string.history_price_change
            HistoryKind.PAUSED -> R.string.history_paused
            HistoryKind.CANCELED -> R.string.history_canceled
            HistoryKind.RESUMED -> R.string.history_resumed
            HistoryKind.PREPAYMENT -> R.string.history_prepayment
        }
    )
    FynovaCard(Modifier.clickable(onClick = onClick).testTag("history_row")) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SubscriptionAvatar(event.name, event.logoUri, size = 44.dp)
            Column(Modifier.weight(1f)) {
                Text(event.name, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                Text("$kindLabel · ${DateFormats.short(event.date)}", style = MaterialTheme.typography.bodyMedium, color = FynovaTheme.colors.textSecondary)
            }
            event.amountMinor?.let {
                Text(MoneyFormatter.format(it, currencyCode), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.End)
            }
        }
    }
}
