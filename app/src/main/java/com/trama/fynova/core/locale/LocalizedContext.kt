package com.trama.fynova.core.locale

import android.content.Context
import android.content.res.Configuration
import androidx.appcompat.app.AppCompatDelegate
import java.util.Locale

/**
 * Contexto que usa el idioma elegido en la app. Las pantallas ya lo tienen; esto sirve para código que
 * no vive en una pantalla (notificaciones, exportaciones) y debe hablar el mismo idioma.
 */
object LocalizedContext {
    /**
     * @param languageTag idioma guardado por la app (p. ej. "fr"); si es null se usa el que tenga puesto AppCompat.
     * Sin ninguno de los dos, devuelve el contexto tal cual (idioma del sistema).
     */
    fun wrap(context: Context, languageTag: String? = null): Context {
        val locale: Locale = languageTag?.takeIf { it.isNotBlank() }?.let { Locale.forLanguageTag(it) }
            ?: AppCompatDelegate.getApplicationLocales().takeIf { !it.isEmpty }?.get(0)
            ?: return context
        val config = Configuration(context.resources.configuration).apply { setLocale(locale) }
        return context.createConfigurationContext(config)
    }
}
