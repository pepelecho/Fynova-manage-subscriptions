package com.trama.fynova.feature.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.trama.fynova.FynovaApp
import com.trama.fynova.R
import com.trama.fynova.core.designsystem.contentWidth
import com.trama.fynova.core.util.DateFormats
import com.trama.fynova.data.backup.BackupError
import com.trama.fynova.core.designsystem.FynovaTheme
import com.trama.fynova.core.designsystem.components.FynovaCard
import com.trama.fynova.core.designsystem.components.FynovaHeader
import com.trama.fynova.core.designsystem.components.HeaderIconButton
import com.trama.fynova.core.designsystem.icons.FynovaIcons
import java.time.LocalDate

@Composable
private fun rememberDataViewModel(): DataViewModel {
    val container = (LocalContext.current.applicationContext as FynovaApp).container
    return viewModel(factory = viewModelFactory { initializer { DataViewModel(container) } })
}

@Composable
private fun messageText(message: DataMessage): String = when (message) {
    DataMessage.BackupCreated -> stringResource(R.string.msg_backup_created)
    DataMessage.CsvExported -> stringResource(R.string.msg_csv_exported)
    DataMessage.RestoreDone -> stringResource(R.string.msg_restore_done)
    is DataMessage.ImportDone -> androidx.compose.ui.res.pluralStringResource(R.plurals.msg_import_done, message.result.added, message.result.added, message.result.skipped)
    DataMessage.Nothing -> stringResource(R.string.import_nothing)
    DataMessage.Failed -> stringResource(R.string.msg_error)
    is DataMessage.InvalidFile -> stringResource(backupErrorText(message.reason))
}

/** Cabecera, avisos y diálogos de confirmación comunes a las dos pantallas de datos. */
@Composable
private fun DataScaffold(title: String, state: DataUiState, vm: DataViewModel, onBack: () -> Unit, content: @Composable () -> Unit) {
    val snackbar = remember { SnackbarHostState() }
    val text = state.message?.let { messageText(it) }
    LaunchedEffect(text) {
        if (text != null) {
            snackbar.showSnackbar(text)
            vm.consumeMessage()
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            FynovaHeader(title = title, leading = { HeaderIconButton(FynovaIcons.Back, stringResource(R.string.cd_back), onClick = onBack) })
            Column(
                Modifier.weight(1f).contentWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) { content() }
        }
        if (state.busy) CircularProgressIndicator(Modifier.align(Alignment.Center).testTag("data_busy"))
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(16.dp))
    }

    state.pendingRestore?.let { file ->
        val date = file.exportedAt.toLocalDate()
        AlertDialog(
            onDismissRequest = vm::cancelPending,
            title = { Text(stringResource(R.string.restore_confirm_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.restore_confirm_body,
                        DateFormats.short(date),
                        pluralStringResource(R.plurals.subs_count, file.subscriptions.size, file.subscriptions.size),
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = vm::confirmRestore, modifier = Modifier.testTag("confirm_restore")) {
                    Text(stringResource(R.string.restore_confirm_button), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = vm::cancelPending) { Text(stringResource(R.string.detail_delete_dismiss)) } },
        )
    }
    state.pendingImport?.let { pending ->
        AlertDialog(
            onDismissRequest = vm::cancelPending,
            title = { Text(stringResource(R.string.import_confirm_title)) },
            text = { Text(androidx.compose.ui.res.pluralStringResource(R.plurals.import_confirm_body, pending.result.added, pending.result.added, pending.result.skipped)) },
            confirmButton = {
                TextButton(onClick = vm::confirmImport, modifier = Modifier.testTag("confirm_import")) { Text(stringResource(R.string.import_confirm_button)) }
            },
            dismissButton = { TextButton(onClick = vm::cancelPending) { Text(stringResource(R.string.detail_delete_dismiss)) } },
        )
    }
}

@Composable
private fun ActionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String,
    button: String,
    tag: String,
    enabled: Boolean,
    primary: Boolean = true,
    onClick: () -> Unit,
) {
    FynovaCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
                    Text(title, style = MaterialTheme.typography.titleMedium)
                }
                Text(body, style = MaterialTheme.typography.bodyMedium, color = FynovaTheme.colors.textSecondary)
            }
            val shape = RoundedCornerShape(26.dp)
            val modifier = Modifier.fillMaxWidth().height(50.dp).testTag(tag)
            if (primary) Button(onClick, modifier, enabled = enabled, shape = shape) { Text(button) }
            else OutlinedButton(onClick, modifier, enabled = enabled, shape = shape) { Text(button) }
        }
    }
}

@Composable
fun BackupRoute(onBack: () -> Unit) {
    val vm = rememberDataViewModel()
    val state by vm.uiState.collectAsState()
    val create = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri -> uri?.let(vm::createBackup) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let(vm::prepareRestore) }

    DataScaffold(stringResource(R.string.backup_title), state, vm, onBack) {
        ActionCard(
            FynovaIcons.CloudUp, stringResource(R.string.backup_create_title), stringResource(R.string.backup_create_body),
            stringResource(R.string.backup_create_button), "backup_create", !state.busy,
        ) { create.launch("fynova-copia-${LocalDate.now()}.json") }
        ActionCard(
            FynovaIcons.Download, stringResource(R.string.backup_restore_title), stringResource(R.string.backup_restore_body),
            stringResource(R.string.backup_restore_button), "backup_restore", !state.busy, primary = false,
        ) { pick.launch(arrayOf("*/*")) }
    }
}

@Composable
fun ImportExportRoute(onBack: () -> Unit) {
    val vm = rememberDataViewModel()
    val state by vm.uiState.collectAsState()
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri -> uri?.let(vm::exportCsv) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let(vm::prepareImport) }

    DataScaffold(stringResource(R.string.import_export_title), state, vm, onBack) {
        ActionCard(
            FynovaIcons.Download, stringResource(R.string.export_csv_title), stringResource(R.string.export_csv_body),
            stringResource(R.string.export_csv_button), "export_csv", !state.busy,
        ) { export.launch("fynova-suscripciones-${LocalDate.now()}.csv") }
        ActionCard(
            FynovaIcons.CloudUp, stringResource(R.string.import_title), stringResource(R.string.import_body),
            stringResource(R.string.import_button), "import_file", !state.busy, primary = false,
        ) { pick.launch(arrayOf("*/*")) }
    }
}

private fun backupErrorText(reason: BackupError): Int = when (reason) {
    BackupError.NOT_A_BACKUP -> R.string.backup_error_not_a_backup
    BackupError.NEWER_VERSION -> R.string.backup_error_newer_version
    BackupError.INVALID_VERSION -> R.string.backup_error_invalid_version
    BackupError.DAMAGED -> R.string.backup_error_damaged
    BackupError.DUPLICATE_IDS -> R.string.backup_error_duplicate_ids
    BackupError.INVALID_PRICE -> R.string.backup_error_invalid_price
    BackupError.MISSING_NAME -> R.string.backup_error_missing_name
    BackupError.TOO_LARGE -> R.string.backup_error_too_large
    BackupError.CANNOT_OPEN -> R.string.backup_error_cannot_open
}
