package com.trama.fynova.core.locale

import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.trama.fynova.R

/** Idiomas de la app. El nombre de cada idioma se muestra en ese mismo idioma (no se traduce). */
enum class AppLanguage(val tag: String?, @StringRes val nameRes: Int) {
    SYSTEM(null, R.string.lang_system),
    SPANISH("es", R.string.lang_es),
    ENGLISH("en", R.string.lang_en),
    FRENCH("fr", R.string.lang_fr),
    GERMAN("de", R.string.lang_de),
    ITALIAN("it", R.string.lang_it),
    PORTUGUESE("pt-PT", R.string.lang_pt);

    companion object {
        /** Idioma que tiene puesto la app ahora mismo. */
        fun current(): AppLanguage {
            val locales = AppCompatDelegate.getApplicationLocales()
            if (locales.isEmpty) return SYSTEM
            val language = locales[0]?.language
            return entries.firstOrNull { it.tag?.substringBefore('-') == language } ?: SYSTEM
        }

        /** Cambia el idioma: Android reinicia la pantalla actual y lo recuerda entre sesiones. */
        fun apply(language: AppLanguage) {
            AppCompatDelegate.setApplicationLocales(
                if (language.tag == null) LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.forLanguageTags(language.tag)
            )
        }
    }
}
