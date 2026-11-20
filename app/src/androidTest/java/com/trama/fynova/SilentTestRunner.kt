package com.trama.fynova

import android.os.Bundle
import androidx.test.runner.AndroidJUnitRunner
import com.trama.fynova.notifications.ReminderNotifier

/**
 * Lanzador de las pruebas en el móvil. Antes de que arranque la app activa el modo silencioso de los avisos: las pruebas
 * crean suscripciones con cobros inmediatos y ReminderChecker publicaría notificaciones reales con sonido en el teléfono.
 */
class SilentTestRunner : AndroidJUnitRunner() {
    override fun onCreate(arguments: Bundle?) {
        ReminderNotifier.silentForTests = true
        super.onCreate(arguments)
    }
}
