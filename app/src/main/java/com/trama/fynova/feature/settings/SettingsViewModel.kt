package com.trama.fynova.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trama.fynova.di.AppContainer
import com.trama.fynova.domain.model.AppSettings
import com.trama.fynova.domain.model.ThemeMode
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek

/** Ajustes: cada cambio se guarda en DataStore y el resto de la app reacciona solo. */
class SettingsViewModel(private val container: AppContainer) : ViewModel() {
    /** null hasta que se leen los ajustes guardados. */
    val settings: StateFlow<AppSettings?> =
        container.settings.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val repo get() = container.settings

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { repo.setThemeMode(mode) }
    fun setPrimaryColor(argb: Long?) = viewModelScope.launch { repo.setPrimaryColor(argb) }
    fun setCurrency(code: String) = viewModelScope.launch { repo.setCurrency(code) }
    fun setFirstDay(day: DayOfWeek) = viewModelScope.launch { repo.setFirstDayOfWeek(day) }
    fun setRemindersEnabled(enabled: Boolean) = viewModelScope.launch { repo.setRemindersEnabled(enabled) }
    fun setDefaultReminderDays(days: Int) = viewModelScope.launch { repo.setDefaultReminderDays(days) }
    fun resetData() = viewModelScope.launch { container.backup.resetSubscriptions() }
    fun setLanguageTag(tag: String?) = viewModelScope.launch { repo.setLanguageTag(tag) }
}
