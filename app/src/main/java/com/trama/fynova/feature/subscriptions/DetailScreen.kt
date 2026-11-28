package com.trama.fynova.feature.subscriptions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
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
import com.trama.fynova.core.designsystem.label
import com.trama.fynova.core.util.DateFormats
import com.trama.fynova.core.util.MoneyFormatter
import com.trama.fynova.domain.model.Subscription
import com.trama.fynova.domain.model.SubscriptionStatus

@Composable
fun DetailRoute(id: Long, onBack: () -> Unit, onEdit: (Long) -> Unit, onDuplicate: (Long) -> Unit = {}) {
    val container = (LocalContext.current.applicationContext as FynovaApp).container
    val vm: DetailViewModel = viewModel(key = "detail-$id", factory = viewModelFactory { initializer { DetailViewModel(container, id) } })
    val state by vm.uiState.collectAsState()
    // Si la suscripción desaparece (se acaba de borrar) volvemos a la lista.
    LaunchedEffect(state.loaded, state.subscription == null) { if (state.loaded && state.subscription == null) onBack() }
    DetailScreen(state, onBack, { onEdit(id) }, vm::setStatus, vm::delete, vm::markPaid, vm::clearPaid, { onDuplicate(id) })
}

@Composable
fun DetailScreen(
    state: DetailUiState,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onStatus: (SubscriptionStatus) -> Unit,
    onDelete: () -> Unit,
    onMarkPaid: (Int) -> Unit = {},
    onClearPaid: () -> Unit = {},
    onDuplicate: () -> Unit = {},
) {
    var confirmDelete by remember { mutableStateOf(false) }
    var showPrepay by remember { mutableStateOf(false) }
    val sub = state.subscription

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        FynovaHeader(
            title = stringResource(R.string.title_detail),
            leading = { HeaderIconButton(FynovaIcons.Back, stringResource(R.string.cd_back), onClick = onBack) },
            actions = {
                HeaderIconButton(FynovaIcons.Edit, stringResource(R.string.cd_edit), Modifier.testTag("edit_button"), onClick = onEdit)
                HeaderIconButton(FynovaIcons.Copy, stringResource(R.string.cd_duplicate), Modifier.testTag("duplicate_button"), onClick = onDuplicate)
                HeaderIconButton(FynovaIcons.Trash, stringResource(R.string.cd_delete), Modifier.testTag("delete_button")) { confirmDelete = true }
            },
        )
        if (sub != null) {
            Column(
                Modifier.weight(1f).contentWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Hero(sub, state)
                InfoCard(sub, state)
                if (sub.priceHistory.size > 1) PriceHistoryCard(sub, state.currencyCode)
                if (state.status == SubscriptionStatus.ACTIVE && state.nextCharge != null) PrepaymentActions(state, onClear = onClearPaid) { showPrepay = true }
                StatusActions(state.status, onStatus)
            }
        }
    }

    if (showPrepay && sub != null) {
        PrepaymentDialog(sub, state.today, state.currencyCode, state.coverage, onConfirm = { showPrepay = false; onMarkPaid(it) }, onDismiss = { showPrepay = false })
    }

    if (confirmDelete && sub != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.detail_delete_title)) },
            text = { Text(stringResource(R.string.detail_delete_body, sub.name)) },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDelete() }, modifier = Modifier.testTag("confirm_delete")) {
                    Text(stringResource(R.string.detail_delete_confirm), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.detail_delete_dismiss)) } },
        )
    }
}

@Composable
private fun Hero(sub: Subscription, state: DetailUiState) {
    FynovaCard {
        Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SubscriptionAvatar(sub.name, sub.logoUri, size = 72.dp)
            Text(sub.name, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            sub.provider?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = FynovaTheme.colors.textSecondary) }
            Text(MoneyFormatter.format(state.priceMinor, state.currencyCode), style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary)
            Text("${sub.period.label()} · ${state.status.label()}", style = MaterialTheme.typography.labelLarge, color = FynovaTheme.colors.textSecondary)
        }
    }
}

@Composable
private fun InfoCard(sub: Subscription, state: DetailUiState) {
    FynovaCard {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            InfoRow(stringResource(R.string.detail_next_charge), state.nextCharge?.let { DateFormats.short(it) } ?: stringResource(R.string.detail_no_next_charge))
            sub.paidThrough?.takeIf { it >= state.today }?.let { InfoRow(stringResource(R.string.prepay_paid_through), DateFormats.short(it)) }
            InfoRow(stringResource(R.string.form_start_date), DateFormats.short(sub.startDate))
            sub.endDate?.let { InfoRow(stringResource(R.string.detail_end_date), DateFormats.short(it)) }
            InfoRow(stringResource(R.string.detail_monthly_equivalent), MoneyFormatter.format(state.monthlyMinor, state.currencyCode))
            InfoRow(stringResource(R.string.detail_annual_equivalent), MoneyFormatter.format(state.annualMinor, state.currencyCode))
            InfoRow(stringResource(R.string.form_payment_method), state.paymentMethod?.label() ?: stringResource(R.string.form_no_payment_method))
            InfoRow(stringResource(R.string.form_category), state.category?.label() ?: stringResource(R.string.form_no_category))
            InfoRow(stringResource(R.string.form_reminder), stringResource(if (sub.reminderEnabled) R.string.detail_reminder_on else R.string.detail_reminder_off))
            if (sub.notes.isNotBlank()) InfoRow(stringResource(R.string.form_notes), sub.notes)
        }
    }
}

@Composable
private fun PriceHistoryCard(sub: Subscription, currencyCode: String) {
    FynovaCard {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(stringResource(R.string.detail_price_history), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 4.dp))
            sub.priceHistory.sortedByDescending { it.effectiveFrom }.forEach {
                InfoRow(DateFormats.short(it.effectiveFrom), MoneyFormatter.format(it.priceMinor, currencyCode))
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = FynovaTheme.colors.textSecondary, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.End, modifier = Modifier.weight(1.2f))
    }
}

/** «Marcar como pagado» (abre el diálogo) y, si ya hay cobros pagados por adelantado, quitar esa marca. */
@Composable
private fun PrepaymentActions(state: DetailUiState, onClear: () -> Unit, onOpen: () -> Unit) {
    val shape = RoundedCornerShape(28.dp)
    val active = state.coverage != null
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Button(onOpen, Modifier.fillMaxWidth().height(52.dp).testTag("mark_paid_button"), shape = shape) {
            Icon(FynovaIcons.Check, null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            // Con meses ya pagados el botón lleva a editarlos (mismo icono)
            Text(stringResource(if (active) R.string.detail_edit_payment else R.string.detail_mark_paid))
        }
        if (active) TextButton(onClear, Modifier.fillMaxWidth().testTag("clear_paid_button")) { Text(stringResource(R.string.prepay_clear)) }
    }
}

@Composable
private fun StatusActions(status: SubscriptionStatus, onStatus: (SubscriptionStatus) -> Unit) {
    val shape = RoundedCornerShape(28.dp)
    Column(Modifier.fillMaxWidth().navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        when (status) {
            SubscriptionStatus.ACTIVE -> {
                OutlinedButton({ onStatus(SubscriptionStatus.PAUSED) }, Modifier.fillMaxWidth().height(52.dp).testTag("pause_button"), shape = shape) {
                    Text(stringResource(R.string.detail_pause))
                }
                CancelButton(shape, onStatus)
            }
            SubscriptionStatus.PAUSED -> {
                Button({ onStatus(SubscriptionStatus.ACTIVE) }, Modifier.fillMaxWidth().height(52.dp).testTag("resume_button"), shape = shape) {
                    Text(stringResource(R.string.detail_resume))
                }
                CancelButton(shape, onStatus)
            }
            SubscriptionStatus.CANCELED -> {
                Button({ onStatus(SubscriptionStatus.ACTIVE) }, Modifier.fillMaxWidth().height(52.dp).testTag("reactivate_button"), shape = shape) {
                    Text(stringResource(R.string.detail_reactivate))
                }
            }
        }
    }
}

@Composable
private fun CancelButton(shape: RoundedCornerShape, onStatus: (SubscriptionStatus) -> Unit) {
    TextButton(
        { onStatus(SubscriptionStatus.CANCELED) },
        Modifier.fillMaxWidth().height(52.dp).testTag("cancel_button"),
        shape = shape,
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
    ) { Text(stringResource(R.string.detail_cancel_subscription)) }
}
