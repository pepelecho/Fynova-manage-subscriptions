package com.trama.fynova.feature.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.trama.fynova.FynovaApp
import com.trama.fynova.R
import com.trama.fynova.core.designsystem.contentWidth
import com.trama.fynova.core.designsystem.FynovaTheme
import com.trama.fynova.core.locale.AppLanguage
import com.trama.fynova.core.designsystem.components.FormRow
import com.trama.fynova.core.designsystem.components.FynovaCard
import com.trama.fynova.core.designsystem.components.FynovaHeader
import com.trama.fynova.core.designsystem.components.HeaderIconButton
import com.trama.fynova.core.designsystem.components.HeaderLogo
import com.trama.fynova.core.designsystem.components.PillDropdown
import com.trama.fynova.core.designsystem.components.fynovaSwitchColors
import com.trama.fynova.core.designsystem.icons.FynovaIcons
import com.trama.fynova.core.designsystem.icons.LucideIcons
import com.trama.fynova.domain.model.AppSettings
import com.trama.fynova.domain.model.ThemeMode
import com.trama.fynova.notifications.NOTIFICATION_PERMISSION
import com.trama.fynova.notifications.ReminderNotifier
import com.trama.fynova.notifications.notificationPermissionMissing
import kotlinx.coroutines.launch
import java.time.DayOfWeek

@Composable
fun SettingsRoute(onOpenAppearance: () -> Unit, onOpenBackup: () -> Unit, onOpenImportExport: () -> Unit, onOpenLicenses: () -> Unit) {
    val container = (LocalContext.current.applicationContext as FynovaApp).container
    val vm: SettingsViewModel = viewModel(factory = viewModelFactory { initializer { SettingsViewModel(container) } })
    val settings by vm.settings.collectAsState()
    SettingsScreen(
        settings = settings,
        onTheme = vm::setThemeMode,
        onColor = vm::setPrimaryColor,
        onCurrency = vm::setCurrency,
        onFirstDay = vm::setFirstDay,
        onReminders = vm::setRemindersEnabled,
        onDefaultDays = vm::setDefaultReminderDays,
        onUpcomingDays = vm::setUpcomingDays,
        onReminderMinutes = vm::setReminderMinutes,
        onOpenAppearance = onOpenAppearance,
        onLanguage = { AppLanguage.apply(it); vm.setLanguageTag(it.tag) },
        onOpenBackup = onOpenBackup,
        onOpenImportExport = onOpenImportExport,
        onOpenLicenses = onOpenLicenses,
        onResetData = vm::resetData,
    )
}

@Composable
fun SettingsScreen(
    settings: AppSettings?,
    onTheme: (ThemeMode) -> Unit,
    onColor: (Long?) -> Unit,
    onCurrency: (String) -> Unit,
    onFirstDay: (DayOfWeek) -> Unit,
    onReminders: (Boolean) -> Unit,
    onDefaultDays: (Int) -> Unit,
    onUpcomingDays: (Int) -> Unit,
    onReminderMinutes: (Int) -> Unit,
    onOpenAppearance: () -> Unit,
    onLanguage: (AppLanguage) -> Unit,
    onOpenBackup: () -> Unit,
    onOpenImportExport: () -> Unit,
    onOpenLicenses: () -> Unit,
    onResetData: () -> Unit,
) {
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var colorDialog by remember { mutableStateOf(false) }
    var aboutDialog by remember { mutableStateOf(false) }
    var resetDialog by remember { mutableStateOf(false) }
    val resetDone = stringResource(R.string.msg_reset_done)
    val rateUnavailable = stringResource(R.string.settings_rate_unavailable)
    val version = remember { appVersion(context) }
    val notifier = remember { ReminderNotifier(context) }
    var notificationsBlocked by remember { mutableStateOf(!notifier.canNotify()) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { notificationsBlocked = !notifier.canNotify() }
    val notificationSettingsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { notificationsBlocked = !notifier.canNotify() }
    val alarms = remember { (context.applicationContext as com.trama.fynova.FynovaApp).container.reminderAlarms }
    var exactBlocked by remember { mutableStateOf(!alarms.canScheduleExact()) }
    val exactLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { exactBlocked = !alarms.canScheduleExact() }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            FynovaHeader(
                title = stringResource(R.string.nav_settings),
                leading = { HeaderLogo() },
            )
            if (settings == null) return@Column
            val scroll = rememberScrollState()
            com.trama.fynova.core.navigation.ScrollToTopOnTabReselect("settings") { scroll.animateScrollTo(0) }
            Column(
                Modifier.weight(1f).contentWidth().verticalScroll(scroll).padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SectionTitle(R.string.settings_section_personalization)
                FynovaCard {
                    FormRow(
                        FynovaIcons.Palette, stringResource(R.string.settings_appearance),
                        Modifier.clickable(onClick = onOpenAppearance).testTag("setting_appearance"),
                        subtitle = stringResource(R.string.settings_appearance_subtitle),
                    ) { Chevron() }
                    RowDivider()
                    FormRow(FynovaIcons.Moon, stringResource(R.string.settings_theme), Modifier.testTag("setting_theme")) {
                        PillDropdown(
                            selectedLabel = stringResource(themeLabel(settings.themeMode)),
                            options = ThemeMode.entries.map { stringResource(themeLabel(it)) to it },
                            onSelect = onTheme,
                        )
                    }
                    RowDivider()
                    FormRow(FynovaIcons.Drop, stringResource(R.string.settings_primary_color), Modifier.clickable { colorDialog = true }.testTag("setting_color")) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(Modifier.size(28.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
                            Chevron()
                        }
                    }
                }

                SectionTitle(R.string.settings_section_preferences)
                FynovaCard {
                    var language by remember { mutableStateOf(AppLanguage.current()) }
                    FormRow(FynovaIcons.Globe, stringResource(R.string.settings_language), Modifier.testTag("setting_language")) {
                        PillDropdown(
                            selectedLabel = stringResource(language.nameRes),
                            options = AppLanguage.entries.map { stringResource(it.nameRes) to it },
                            onSelect = { language = it; onLanguage(it) },
                        )
                    }
                    RowDivider()
                    FormRow(FynovaIcons.Coins, stringResource(R.string.settings_currency), Modifier.testTag("setting_currency")) {
                        CurrencyPicker(selected = settings.currencyCode, onSelect = onCurrency)
                    }
                    RowDivider()
                    FormRow(FynovaIcons.Calendar, stringResource(R.string.settings_first_day), Modifier.testTag("setting_first_day")) {
                        PillDropdown(
                            selectedLabel = FirstDayOptions.firstOrNull { it.first == settings.firstDayOfWeek }?.let { stringResource(it.second) } ?: "",
                            options = FirstDayOptions.map { stringResource(it.second) to it.first },
                            onSelect = onFirstDay,
                        )
                    }
                    RowDivider()
                    FormRow(LucideIcons.forKey("ui_upcoming"), stringResource(R.string.upcoming_window_label), Modifier.testTag("setting_upcoming_days")) {
                        PillDropdown(
                            selectedLabel = pluralStringResource(R.plurals.days_count, settings.upcomingDays, settings.upcomingDays),
                            options = UpcomingDaysOptions.map { pluralStringResource(R.plurals.days_count, it, it) to it },
                            onSelect = onUpcomingDays,
                        )
                    }
                    RowDivider()
                    FormRow(FynovaIcons.Bell, stringResource(R.string.settings_reminders), subtitle = stringResource(R.string.settings_reminders_subtitle)) {
                        Switch(
                            settings.remindersEnabled,
                            { enabled ->
                                if (enabled && notificationPermissionMissing(context)) permissionLauncher.launch(NOTIFICATION_PERMISSION)
                                onReminders(enabled)
                            },
                            Modifier.testTag("setting_reminders"),
                            colors = fynovaSwitchColors(),
                        )
                    }
                    if (settings.remindersEnabled) {
                        RowDivider()
                        FormRow(FynovaIcons.Calendar, stringResource(R.string.reminder_lead_label), Modifier.testTag("setting_reminder_days")) {
                            PillDropdown(
                                selectedLabel = ReminderDaysOptions.firstOrNull { it.first == settings.defaultReminderDaysBefore }
                                    ?.let { stringResource(it.second) } ?: stringResource(R.string.reminder_days_1),
                                options = ReminderDaysOptions.map { stringResource(it.second) to it.first },
                                onSelect = onDefaultDays,
                            )
                        }
                        RowDivider()
                        FormRow(LucideIcons.forKey("ui_clock"), stringResource(R.string.reminder_time_label), Modifier.testTag("setting_reminder_time")) {
                            ReminderTimePicker(settings.reminderMinutes, onReminderMinutes)
                        }
                    }
                }
                if (settings.remindersEnabled && notificationsBlocked) {
                    FynovaCard(Modifier.testTag("notifications_blocked")) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(stringResource(R.string.reminder_blocked_title), style = MaterialTheme.typography.titleMedium)
                            Text(stringResource(R.string.reminder_blocked_body), style = MaterialTheme.typography.bodyMedium, color = FynovaTheme.colors.textSecondary)
                            TextButton(onClick = {
                                notificationSettingsLauncher.launch(
                                    Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                        .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName),
                                )
                            }) { Text(stringResource(R.string.reminder_blocked_button)) }
                        }
                    }
                }

                if (settings.remindersEnabled && !notificationsBlocked && exactBlocked) {
                    FynovaCard(Modifier.testTag("exact_alarm_blocked")) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(stringResource(R.string.reminder_exact_title), style = MaterialTheme.typography.titleMedium)
                            Text(stringResource(R.string.reminder_exact_body), style = MaterialTheme.typography.bodyMedium, color = FynovaTheme.colors.textSecondary)
                            TextButton(onClick = {
                                runCatching {
                                    exactLauncher.launch(
                                        Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, android.net.Uri.parse("package:${context.packageName}")),
                                    )
                                }
                            }) { Text(stringResource(R.string.reminder_blocked_button)) }
                        }
                    }
                }

                SectionTitle(R.string.settings_section_data)
                FynovaCard {
                    FormRow(FynovaIcons.CloudUp, stringResource(R.string.settings_backup), Modifier.clickable(onClick = onOpenBackup).testTag("setting_backup"), subtitle = stringResource(R.string.settings_backup_subtitle)) { Chevron() }
                    RowDivider()
                    FormRow(FynovaIcons.Download, stringResource(R.string.settings_import_export), Modifier.clickable(onClick = onOpenImportExport).testTag("setting_import_export"), subtitle = stringResource(R.string.settings_import_export_subtitle)) { Chevron() }
                    RowDivider()
                    FormRow(FynovaIcons.Trash, stringResource(R.string.settings_reset), Modifier.clickable { resetDialog = true }.testTag("setting_reset"), subtitle = stringResource(R.string.settings_reset_subtitle)) { Chevron() }
                }

                SectionTitle(R.string.settings_section_about)
                FynovaCard {
                    FormRow(
                        FynovaIcons.Info, stringResource(R.string.settings_about_app),
                        Modifier.clickable { aboutDialog = true }.testTag("setting_about"),
                        subtitle = stringResource(R.string.settings_version, version),
                    ) { Chevron() }
                    RowDivider()
                    val termsUrl = stringResource(R.string.terms_url)
                    val privacyUrl = stringResource(R.string.privacy_policy_url)
                    val linkUnavailable = stringResource(R.string.link_unavailable)
                    FormRow(
                        FynovaIcons.Document, stringResource(R.string.settings_terms),
                        Modifier.clickable { if (!openUrl(context, termsUrl)) scope.launch { snackbar.showSnackbar(linkUnavailable) } }.testTag("setting_terms"),
                        subtitle = stringResource(R.string.settings_privacy_subtitle),
                    ) { Chevron() }
                    RowDivider()
                    FormRow(
                        FynovaIcons.Shield, stringResource(R.string.settings_privacy),
                        Modifier.clickable { if (!openUrl(context, privacyUrl)) scope.launch { snackbar.showSnackbar(linkUnavailable) } }.testTag("setting_privacy"),
                        subtitle = stringResource(R.string.settings_privacy_subtitle),
                    ) { Chevron() }
                    RowDivider()
                    FormRow(
                        FynovaIcons.Code, stringResource(R.string.licenses_title),
                        Modifier.clickable(onClick = onOpenLicenses).testTag("setting_licenses"),
                        subtitle = stringResource(R.string.licenses_subtitle),
                    ) { Chevron() }
                    RowDivider()
                    FormRow(
                        FynovaIcons.Star, stringResource(R.string.settings_rate),
                        Modifier.clickable { if (!openStore(context)) scope.launch { snackbar.showSnackbar(rateUnavailable) } }.testTag("setting_rate"),
                        subtitle = stringResource(R.string.settings_rate_subtitle),
                    ) { Chevron() }
                }
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(16.dp))
    }

    if (colorDialog && settings != null) {
        AlertDialog(
            onDismissRequest = { colorDialog = false },
            title = { Text(stringResource(R.string.settings_primary_color)) },
            text = { ColorGrid(settings.primaryColorArgb) { onColor(it); colorDialog = false } },
            confirmButton = { TextButton(onClick = { colorDialog = false }) { Text(stringResource(R.string.about_close)) } },
        )
    }
    if (resetDialog) {
        AlertDialog(
            onDismissRequest = { resetDialog = false },
            title = { Text(stringResource(R.string.reset_title)) },
            text = { Text(stringResource(R.string.reset_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        resetDialog = false
                        onResetData()
                        scope.launch { snackbar.showSnackbar(resetDone) }
                    },
                    modifier = Modifier.testTag("confirm_reset"),
                ) { Text(stringResource(R.string.reset_confirm), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { resetDialog = false }) { Text(stringResource(R.string.detail_delete_dismiss)) } },
        )
    }
    if (aboutDialog) {
        AlertDialog(
            onDismissRequest = { aboutDialog = false },
            title = { Text(stringResource(R.string.about_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.settings_version, version), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Text(stringResource(R.string.about_body), style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = { TextButton(onClick = { aboutDialog = false }) { Text(stringResource(R.string.about_close)) } },
            modifier = Modifier.testTag("about_dialog"),
        )
    }
}

@Composable
private fun SectionTitle(res: Int) {
    Text(stringResource(res), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 4.dp, top = 6.dp).semantics { heading() })
}

@Composable
private fun RowDivider() {
    HorizontalDivider(Modifier.padding(start = 56.dp), color = MaterialTheme.colorScheme.outline)
}

@Composable
private fun Chevron(icon: ImageVector = FynovaIcons.ChevronRight) {
    Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
}

fun themeLabel(mode: ThemeMode): Int = when (mode) {
    ThemeMode.SYSTEM -> R.string.theme_system
    ThemeMode.LIGHT -> R.string.theme_light
    ThemeMode.DARK -> R.string.theme_dark
}

/** Selector de color: 4 por fila, con una marca en el elegido. */
@Composable
fun ColorGrid(selected: Long?, onSelect: (Long?) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        ColorOptions.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                row.forEach { option ->
                    val isSelected = option.argb == selected
                    Column(
                        Modifier.clickable { onSelect(option.argb) }.testTag("color_${option.argb ?: "default"}").padding(horizontal = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Box(Modifier.size(48.dp).background(Color(option.preview), CircleShape), contentAlignment = Alignment.Center) {
                            if (isSelected) Icon(FynovaIcons.Check, null, tint = Color.White, modifier = Modifier.size(26.dp))
                        }
                        Text(stringResource(option.name), style = MaterialTheme.typography.labelSmall, color = FynovaTheme.colors.textSecondary, maxLines = 1)
                    }
                }
            }
        }
    }
}

private fun appVersion(context: Context): String =
    runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()

/** Abre la ficha de la app en Play Store (o su web si no hay tienda). Devuelve false si no pudo. */
private fun openUrl(context: Context, url: String): Boolean = try {
    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    true
} catch (_: ActivityNotFoundException) {
    false
}

private fun openStore(context: Context): Boolean {
    val pkg = context.packageName
    fun open(uri: String) = try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uri)))
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
    return open("market://details?id=$pkg") || open("https://play.google.com/store/apps/details?id=$pkg")
}
