package com.trama.fynova.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.trama.fynova.data.prefs.DataStoreSettingsRepository
import com.trama.fynova.domain.model.AppSettings
import com.trama.fynova.domain.model.ThemeMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.DayOfWeek

class SettingsRepositoryTest {
    @get:Rule val tmp = TemporaryFolder()

    private fun repo(file: File) = DataStoreSettingsRepository(PreferenceDataStoreFactory.create { file })

    @Test fun defaultsOnFreshInstall() = runBlocking {
        assertEquals(AppSettings(), repo(File(tmp.root, "a.preferences_pb")).settings.first())
    }

    @Test fun valuesAreStoredAndReadBack() = runBlocking {
        val file = File(tmp.root, "b.preferences_pb")
        val first = repo(file)
        first.setThemeMode(ThemeMode.DARK)
        first.setPrimaryColor(0xFF112233)
        first.setCurrency("USD")
        first.setFirstDayOfWeek(DayOfWeek.SUNDAY)
        first.setRemindersEnabled(false)
        first.setDefaultReminderDays(3)

        val expected = AppSettings(ThemeMode.DARK, 0xFF112233, "USD", DayOfWeek.SUNDAY, false, 3)
        assertEquals(expected, first.settings.first())
        first.setPrimaryColor(null)
        assertEquals(expected.copy(primaryColorArgb = null), first.settings.first())
    }

    @Test fun upcomingWindowAndReminderTimeDefaultAndRoundTrip() = runBlocking {
        val r = repo(File(tmp.root, "c.preferences_pb"))
        assertEquals(15, r.settings.first().upcomingDays)
        assertEquals(9 * 60, r.settings.first().reminderMinutes)
        r.setUpcomingDays(30)
        r.setReminderMinutes(21 * 60 + 30)
        assertEquals(30, r.settings.first().upcomingDays)
        assertEquals(1290, r.settings.first().reminderMinutes)
        r.setReminderMinutes(5000) // fuera de rango: se limita a las 23:59
        assertEquals(1439, r.settings.first().reminderMinutes)
    }
}
