package com.trama.fynova

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import com.trama.fynova.notifications.NOTIFICATION_PERMISSION
import com.trama.fynova.notifications.notificationPermissionMissing
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.graphics.Color
import com.trama.fynova.core.designsystem.FynovaTheme
import com.trama.fynova.core.navigation.FynovaRoot
import com.trama.fynova.domain.model.AppSettings
import com.trama.fynova.domain.model.ThemeMode
import com.trama.fynova.notifications.ReminderNotifier

class MainActivity : AppCompatActivity() {
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    /**
     * Los recordatorios vienen activados de serie, así que el permiso se pide en el primer arranque
     * (una sola vez; si se rechaza, Ajustes ofrece volver a activarlo).
     */
    private fun askForNotificationsOnce() {
        val prefs = getSharedPreferences("fynova_onboarding", MODE_PRIVATE)
        if (prefs.getBoolean("notifications_asked", false)) return
        prefs.edit().putBoolean("notifications_asked", true).apply()
        if (notificationPermissionMissing(this)) notificationPermission.launch(NOTIFICATION_PERMISSION)
    }

    override fun onResume() {
        super.onResume()
        (application as FynovaApp).container.refreshToday()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Las cabeceras son siempre azules oscuras: iconos de la barra de estado claros en ambos temas.
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT))
        // El canal de notificaciones se vuelve a crear con el idioma actual para que su nombre se traduzca.
        ReminderNotifier.createChannel(this)
        askForNotificationsOnce()
        val settingsRepository = (application as FynovaApp).container.settings
        setContent {
            val settings by settingsRepository.settings.collectAsState(initial = AppSettings())
            val darkTheme = when (settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            // La barra de navegación del sistema sigue el tema de la app (no el del móvil).
            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
                    navigationBarStyle = if (darkTheme) SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    else SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
                )
                onDispose { }
            }
            FynovaTheme(darkTheme = darkTheme, primary = settings.primaryColorArgb?.let { Color(it) }) {
                FynovaRoot()
            }
        }
    }
}
