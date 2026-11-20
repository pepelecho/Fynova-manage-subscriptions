package com.trama.fynova.feature.addedit

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel as composeViewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.trama.fynova.FynovaApp
import com.trama.fynova.R
import com.trama.fynova.core.designsystem.contentWidth
import com.trama.fynova.core.designsystem.FynovaTheme
import com.trama.fynova.core.designsystem.components.FormRow
import com.trama.fynova.core.designsystem.components.FynovaCard
import com.trama.fynova.core.designsystem.components.FynovaHeader
import com.trama.fynova.core.designsystem.components.FynovaTextField
import com.trama.fynova.core.designsystem.components.HeaderIconButton
import com.trama.fynova.core.designsystem.components.LogoImage
import com.trama.fynova.core.designsystem.components.PillButton
import com.trama.fynova.core.designsystem.components.PillSelector
import com.trama.fynova.core.designsystem.CatalogCategory
import com.trama.fynova.core.designsystem.CatalogPaymentMethod
import com.trama.fynova.core.designsystem.PaymentMethodCatalog
import com.trama.fynova.core.designsystem.components.PillDropdown
import com.trama.fynova.core.designsystem.components.fynovaSwitchColors
import com.trama.fynova.core.designsystem.label
import com.trama.fynova.core.designsystem.icons.FynovaIcons
import com.trama.fynova.core.util.DateFormats
import com.trama.fynova.domain.model.BillingPeriod
import com.trama.fynova.feature.settings.ReminderDaysOptions
import com.trama.fynova.notifications.NOTIFICATION_PERMISSION
import com.trama.fynova.notifications.notificationPermissionMissing
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Currency
import java.util.Locale

/** Punto de entrada: crea el ViewModel y lo conecta con la pantalla. `subscriptionId == null` = alta. */
@Composable
fun AddEditRoute(subscriptionId: Long?, onBack: () -> Unit) {
    val container = (LocalContext.current.applicationContext as FynovaApp).container
    val vm: AddEditViewModel = composeViewModel(factory = viewModelFactory {
        initializer { AddEditViewModel(container, subscriptionId) }
    })
    val state by vm.uiState.collectAsState()
    LaunchedEffect(state.form.saved) { if (state.form.saved) onBack() }

    // Los avisos necesitan el permiso de notificaciones: se pide al empezar una suscripción nueva.
    val context = LocalContext.current
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (subscriptionId == null && notificationPermissionMissing(context)) notificationPermission.launch(NOTIFICATION_PERMISSION)
    }
    AddEditScreen(
        state = state,
        onBack = onBack,
        onName = vm::onNameChange,
        onProvider = vm::onProviderChange,
        onPrice = vm::onPriceChange,
        onPeriod = vm::onPeriodChange,
        onStartDate = vm::onStartDateChange,
        onEndDate = vm::onEndDateChange,
        onPaymentMethod = vm::onPaymentMethodChange,
        onCatalogPaymentMethod = vm::onCatalogPaymentMethodPicked,
        onRemoveLogo = vm::onLogoRemoved,
        onCategory = vm::onCategoryChange,
        onCatalogCategory = vm::onCatalogCategoryPicked,
        onNotes = vm::onNotesChange,
        onReminder = { enabled ->
            if (enabled && notificationPermissionMissing(context)) notificationPermission.launch(NOTIFICATION_PERMISSION)
            vm.onReminderChange(enabled)
        },
        onReminderDays = vm::onReminderDaysChange,
        onLogoPicked = vm::onLogoPicked,
        onSave = { vm.onSave() },
        onPriceScope = { vm.onSave(it) },
        onDismissPriceScope = vm::onDismissPriceScope,
    )
}

/** Opciones del desplegable de método de pago. */
private sealed interface PaymentChoice {
    data object None : PaymentChoice
    data class Catalog(val entry: CatalogPaymentMethod) : PaymentChoice
    data class Existing(val id: Long) : PaymentChoice
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditScreen(
    state: AddEditUiState,
    onBack: () -> Unit,
    onName: (String) -> Unit,
    onProvider: (String) -> Unit,
    onPrice: (String) -> Unit,
    onPeriod: (BillingPeriod) -> Unit,
    onStartDate: (LocalDate) -> Unit,
    onEndDate: (LocalDate?) -> Unit,
    onPaymentMethod: (Long?) -> Unit,
    onCatalogPaymentMethod: (CatalogPaymentMethod) -> Unit,
    onRemoveLogo: () -> Unit,
    onCategory: (Long?) -> Unit,
    onCatalogCategory: (CatalogCategory) -> Unit,
    onNotes: (String) -> Unit,
    onReminder: (Boolean) -> Unit,
    onReminderDays: (Int) -> Unit,
    onLogoPicked: (android.net.Uri) -> Unit,
    onSave: () -> Unit,
    onPriceScope: (com.trama.fynova.domain.usecase.PriceScope) -> Unit = {},
    onDismissPriceScope: () -> Unit = {},
) {
    val form = state.form
    if (form.askPriceScope) PriceScopeDialog(onPriceScope, onDismissPriceScope)
    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> uri?.let(onLogoPicked) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }
    val currencySymbol = remember(state.currencyCode) {
        Currency.getInstance(state.currencyCode).getSymbol(Locale.getDefault())
    }
    var showCustomPeriod by remember { mutableStateOf(false) }
    val periodOptions: List<Pair<String, BillingPeriod?>> = listOf(
        stringResource(R.string.period_weekly) to BillingPeriod.WEEKLY,
        stringResource(R.string.period_monthly) to BillingPeriod.MONTHLY,
        stringResource(R.string.period_quarterly) to BillingPeriod.QUARTERLY,
        stringResource(R.string.period_semiannual) to BillingPeriod.SEMIANNUAL,
        stringResource(R.string.period_yearly) to BillingPeriod.YEARLY,
        stringResource(R.string.period_custom_option) to null,
    )
    val noMethod = stringResource(R.string.form_no_payment_method)
    val noCategory = stringResource(R.string.form_no_category)

    Column(Modifier.fillMaxSize().imePadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        FynovaHeader(
            title = stringResource(if (state.isEditing) R.string.title_edit_subscription else R.string.title_add_subscription),
            leading = { HeaderIconButton(FynovaIcons.Back, stringResource(R.string.cd_back), onClick = onBack) },
        )
        if (!form.loaded) {
            Box(Modifier.weight(1f))
        } else Column(
            Modifier.weight(1f).contentWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Logotipo + nombre
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box {
                Box(
                    Modifier
                        .size(68.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(FynovaTheme.colors.accentContainer)
                        .clickable { logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    contentAlignment = Alignment.Center,
                ) {
                    if (form.logoPath != null) {
                        LogoImage(form.logoPath, stringResource(R.string.cd_choose_logo))
                    } else {
                        Icon(FynovaIcons.Add, stringResource(R.string.cd_choose_logo), tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                    }
                }
                // Quitar la foto ya elegida: botón redondo en la esquina (zona táctil de 48 dp alrededor del círculo visible).
                if (form.logoPath != null) {
                    Box(
                        Modifier.align(Alignment.TopEnd).offset(x = 14.dp, y = (-14).dp).size(48.dp).clickable(onClick = onRemoveLogo).testTag("remove_logo_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            Modifier.size(26.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surface).border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(FynovaIcons.Trash, stringResource(R.string.cd_remove_logo), tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(15.dp))
                        }
                    }
                }
                }
                FynovaTextField(
                    value = form.name,
                    onValueChange = onName,
                    hint = stringResource(R.string.form_name_hint),
                    isError = state.nameError,
                    modifier = Modifier.weight(1f).testTag("name_field"),
                )
            }
            if (state.nameError) ErrorText(stringResource(R.string.form_error_name))

            // Empresa / servicio con sugerencias de las ya usadas
            FynovaCard {
                Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Icon(FynovaIcons.Store, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.form_provider_title), style = MaterialTheme.typography.titleMedium)
                        FynovaTextField(
                            value = form.provider,
                            onValueChange = onProvider,
                            hint = stringResource(R.string.form_provider_hint),
                            modifier = Modifier.fillMaxWidth().testTag("provider_field"),
                        )
                        state.providerSuggestions.forEach { suggestion ->
                            PillButton(suggestion, onClick = { onProvider(suggestion) })
                        }
                    }
                }
            }

            // Precio
            FynovaCard {
                FormRow(FynovaIcons.Tag, stringResource(R.string.form_price)) {
                    FynovaTextField(
                        value = form.priceText,
                        onValueChange = onPrice,
                        hint = stringResource(R.string.form_price_hint),
                        suffix = currencySymbol,
                        isError = state.priceError,
                        textAlign = TextAlign.End,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.width(150.dp).testTag("price_field"),
                    )
                }
            }
            if (state.priceError) ErrorText(stringResource(R.string.form_error_price))

            FynovaCard {
                FormRow(FynovaIcons.Repeat, stringResource(R.string.form_period)) {
                    PillDropdown(
                        selectedLabel = form.period.label(),
                        options = periodOptions,
                        onSelect = { choice -> if (choice == null) showCustomPeriod = true else onPeriod(choice) },
                    )
                }
            }

            FynovaCard {
                FormRow(FynovaIcons.Calendar, stringResource(R.string.form_start_date)) {
                    PillSelector(DateFormats.short(form.startDate), onClick = { showDatePicker = true }, leadingIcon = FynovaIcons.Calendar, chevron = false)
                }
            }

            // Fecha de fin opcional: sin límite por defecto; si se pone, no habrá cobros después de ese día.
            FynovaCard {
                FormRow(FynovaIcons.Calendar, stringResource(R.string.form_end_date), subtitle = stringResource(R.string.form_end_date_hint)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        PillSelector(
                            form.endDate?.let { DateFormats.short(it) } ?: stringResource(R.string.form_end_date_none),
                            onClick = { showEndDatePicker = true },
                            leadingIcon = FynovaIcons.Calendar,
                            chevron = false,
                            modifier = Modifier.testTag("end_date_button"),
                        )
                        if (form.endDate != null) {
                            Box(Modifier.size(48.dp).clip(CircleShape).clickable { onEndDate(null) }.testTag("clear_end_date"), contentAlignment = Alignment.Center) {
                                Icon(FynovaIcons.Trash, stringResource(R.string.cd_clear_end_date), tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
            if (state.endDateError) ErrorText(stringResource(R.string.form_error_end_date))

            FynovaCard {
                FormRow(FynovaIcons.Card, stringResource(R.string.form_payment_method)) {
                    // Los 17 métodos del catálogo (PayPal el primero en elegirse por defecto), y detrás los que ya existían pero no son del catálogo.
                    val extras = state.paymentMethods.filter { PaymentMethodCatalog.find(it.key) == null }
                    PillDropdown(
                        selectedLabel = state.paymentMethods.firstOrNull { it.id == form.paymentMethodId }?.label() ?: noMethod,
                        options = listOf<Pair<String, PaymentChoice>>(noMethod to PaymentChoice.None) +
                            PaymentMethodCatalog.all.map { stringResource(it.nameRes) to PaymentChoice.Catalog(it) } +
                            extras.map { it.label() to PaymentChoice.Existing(it.id) },
                        onSelect = { choice ->
                            when (choice) {
                                PaymentChoice.None -> onPaymentMethod(null)
                                is PaymentChoice.Catalog -> onCatalogPaymentMethod(choice.entry)
                                is PaymentChoice.Existing -> onPaymentMethod(choice.id)
                            }
                        },
                        modifier = Modifier.testTag("payment_method_dropdown"),
                    )
                }
            }

            FynovaCard {
                FormRow(FynovaIcons.Layers, stringResource(R.string.form_category)) {
                    CategoryPicker(
                        categories = state.categories,
                        selectedId = form.categoryId,
                        onNone = { onCategory(null) },
                        onPickCatalog = onCatalogCategory,
                        onPickExisting = onCategory,
                    )
                }
            }

            FynovaCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Icon(FynovaIcons.Note, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
                        Text(stringResource(R.string.form_notes), style = MaterialTheme.typography.titleMedium)
                    }
                    FynovaTextField(
                        value = form.notes,
                        onValueChange = onNotes,
                        hint = stringResource(R.string.form_notes_hint),
                        singleLine = false,
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("notes_field"),
                    )
                    Text(
                        "${form.notes.length} / 250",
                        style = MaterialTheme.typography.bodyMedium,
                        color = FynovaTheme.colors.textSecondary,
                        textAlign = TextAlign.End,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            FynovaCard {
                FormRow(FynovaIcons.Bell, stringResource(R.string.form_reminder), subtitle = stringResource(R.string.form_reminder_subtitle)) {
                    Switch(checked = form.reminderEnabled, onCheckedChange = onReminder, modifier = Modifier.testTag("reminder_switch"), colors = fynovaSwitchColors())
                }
                if (form.reminderEnabled) {
                    FormRow(FynovaIcons.History, stringResource(R.string.reminder_lead_label), Modifier.testTag("reminder_days_row")) {
                        PillDropdown(
                            selectedLabel = ReminderDaysOptions.firstOrNull { it.first == form.reminderDaysBefore }?.let { stringResource(it.second) }
                                ?: stringResource(R.string.reminder_days_1),
                            options = ReminderDaysOptions.map { stringResource(it.second) to it.first },
                            onSelect = onReminderDays,
                        )
                    }
                }
            }
        }

        Box(Modifier.contentWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp)) {
            Button(
                onClick = onSave,
                enabled = form.loaded && !form.saving,
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier.fillMaxWidth().height(56.dp).testTag("save_button"),
            ) {
                Icon(FynovaIcons.Check, null, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(10.dp))
                Text(stringResource(R.string.form_save), style = MaterialTheme.typography.titleMedium)
            }
        }
    }

    if (showCustomPeriod) {
        CustomPeriodDialog(
            initial = form.period,
            onConfirm = { onPeriod(it); showCustomPeriod = false },
            onDismiss = { showCustomPeriod = false },
        )
    }

    if (showEndDatePicker) {
        val base = form.endDate ?: maxOf(form.startDate, LocalDate.now())
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = base.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
        DatePickerDialog(
            onDismissRequest = { showEndDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { onEndDate(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
                    showEndDatePicker = false
                }) { Text(stringResource(R.string.date_picker_ok)) }
            },
            dismissButton = { TextButton(onClick = { showEndDatePicker = false }) { Text(stringResource(R.string.date_picker_cancel)) } },
        ) { DatePicker(pickerState) }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = form.startDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { onStartDate(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
                    showDatePicker = false
                }) { Text(stringResource(R.string.date_picker_ok)) }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text(stringResource(R.string.date_picker_cancel)) } },
        ) { DatePicker(pickerState) }
    }
}

@Composable
private fun ErrorText(text: String) {
    Text(text, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(start = 8.dp))
}
