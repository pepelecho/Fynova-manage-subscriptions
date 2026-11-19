package com.trama.fynova.data.prefs

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.trama.fynova.domain.model.AppSettings
import com.trama.fynova.domain.model.ThemeMode
import com.trama.fynova.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.DayOfWeek

class DataStoreSettingsRepository(private val store: DataStore<Preferences>) : SettingsRepository {

    private object Keys {
        val themeMode = stringPreferencesKey("theme_mode")
        val primaryColor = longPreferencesKey("primary_color")
        val currency = stringPreferencesKey("currency")
        val firstDayOfWeek = intPreferencesKey("first_day_of_week")
        val remindersEnabled = booleanPreferencesKey("reminders_enabled")
        val defaultReminderDays = intPreferencesKey("default_reminder_days")
        val languageTag = stringPreferencesKey("language_tag")
    }

    override val settings: Flow<AppSettings> = store.data.map { p ->
        val defaults = AppSettings()
        AppSettings(
            themeMode = p[Keys.themeMode]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: defaults.themeMode,
            primaryColorArgb = p[Keys.primaryColor],
            currencyCode = p[Keys.currency] ?: defaults.currencyCode,
            firstDayOfWeek = p[Keys.firstDayOfWeek]?.let { runCatching { DayOfWeek.of(it) }.getOrNull() } ?: defaults.firstDayOfWeek,
            remindersEnabled = p[Keys.remindersEnabled] ?: defaults.remindersEnabled,
            defaultReminderDaysBefore = p[Keys.defaultReminderDays] ?: defaults.defaultReminderDaysBefore,
            languageTag = p[Keys.languageTag],
        )
    }

    override suspend fun setThemeMode(mode: ThemeMode) { store.edit { it[Keys.themeMode] = mode.name } }

    override suspend fun setPrimaryColor(argb: Long?) {
        store.edit { if (argb == null) it.remove(Keys.primaryColor) else it[Keys.primaryColor] = argb }
    }

    override suspend fun setCurrency(code: String) { store.edit { it[Keys.currency] = code } }

    override suspend fun setFirstDayOfWeek(day: DayOfWeek) { store.edit { it[Keys.firstDayOfWeek] = day.value } }

    override suspend fun setRemindersEnabled(enabled: Boolean) { store.edit { it[Keys.remindersEnabled] = enabled } }

    override suspend fun setDefaultReminderDays(days: Int) { store.edit { it[Keys.defaultReminderDays] = days } }

    override suspend fun setLanguageTag(tag: String?) {
        store.edit { if (tag == null) it.remove(Keys.languageTag) else it[Keys.languageTag] = tag }
    }
}
