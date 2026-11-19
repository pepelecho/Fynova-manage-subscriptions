package com.trama.fynova.feature.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trama.fynova.data.backup.BackupFile
import com.trama.fynova.data.backup.BackupError
import com.trama.fynova.data.backup.BackupFormatException
import com.trama.fynova.data.backup.MergeResult
import com.trama.fynova.di.AppContainer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface DataMessage {
    data object BackupCreated : DataMessage
    data object CsvExported : DataMessage
    data object RestoreDone : DataMessage
    data class ImportDone(val result: MergeResult) : DataMessage
    data object Nothing : DataMessage
    data object Failed : DataMessage

    /** El archivo elegido no es una copia válida. */
    data class InvalidFile(val reason: BackupError) : DataMessage
}

data class PendingImport(val file: BackupFile, val result: MergeResult)

data class DataUiState(
    val busy: Boolean = false,
    val message: DataMessage? = null,
    val pendingRestore: BackupFile? = null,
    val pendingImport: PendingImport? = null,
)

/** Copia, restauración, exportación e importación. Los archivos se leen y validan antes de pedir confirmación. */
class DataViewModel(private val container: AppContainer) : ViewModel() {
    private val _state = MutableStateFlow(DataUiState())
    val uiState: StateFlow<DataUiState> = _state

    private fun run(block: suspend () -> Unit) {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            try {
                block()
            } catch (e: BackupFormatException) {
                post(DataMessage.InvalidFile(e.reason))
            } catch (e: Exception) {
                post(DataMessage.Failed)
            } finally {
                _state.update { it.copy(busy = false) }
            }
        }
    }

    private fun post(message: DataMessage) = _state.update { it.copy(message = message) }

    fun createBackup(uri: Uri) = run {
        container.backup.createBackup(uri)
        post(DataMessage.BackupCreated)
    }

    fun exportCsv(uri: Uri) = run {
        container.backup.exportCsv(uri)
        post(DataMessage.CsvExported)
    }

    fun prepareRestore(uri: Uri) = run {
        val file = container.backup.readBackup(uri)
        _state.update { it.copy(pendingRestore = file) }
    }

    fun confirmRestore() {
        val file = _state.value.pendingRestore ?: return
        _state.update { it.copy(pendingRestore = null) }
        run {
            container.backup.restore(file)
            post(DataMessage.RestoreDone)
        }
    }

    fun prepareImport(uri: Uri) = run {
        val file = container.backup.readBackup(uri)
        val result = container.backup.previewMerge(file)
        if (result.added == 0) post(DataMessage.Nothing) else _state.update { it.copy(pendingImport = PendingImport(file, result)) }
    }

    fun confirmImport() {
        val pending = _state.value.pendingImport ?: return
        _state.update { it.copy(pendingImport = null) }
        run { post(DataMessage.ImportDone(container.backup.mergeImport(pending.file))) }
    }

    fun cancelPending() = _state.update { it.copy(pendingRestore = null, pendingImport = null) }
    fun consumeMessage() = _state.update { it.copy(message = null) }
}
