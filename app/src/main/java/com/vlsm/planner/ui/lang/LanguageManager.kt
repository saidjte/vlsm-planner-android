package com.vlsm.planner.ui.lang

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import java.util.Locale

/**
 * Gestion de la langue de l'application.
 *
 * Implémente la fonctionnalité « langue par application » :
 * - Android 13+ : natif (Settings > Apps > VLSM Planner > Language),
 * - Android 8-12 : backport via AppCompatDelegate, persisté
 *   automatiquement dans les préférences de l'app.
 *
 * Une liste vide = langue du système (valeur par défaut).
 */
object LanguageManager {

    /** Langues supportées, dans l'ordre d'affichage du sélecteur. */
    val SUPPORTED: List<Locale> = listOf(
        Locale.FRENCH,   // fr
        Locale.ENGLISH,  // en
        Locale("ar"),    // ar (RTL)
        Locale("es"),    // es
        Locale.ITALIAN,  // it
        Locale.JAPANESE  // ja
    )

    /** Codes des langues supportées (fr, en, ar, es, it, ja). */
    private val CODES = SUPPORTED.map { it.language }.toSet()

    /**
     * Langue courante de l'application.
     * Retourne null si l'app suit la langue du système.
     */
    fun currentLanguage(): Locale? {
        val locales = AppCompatDelegate.getApplicationLocales()
        return if (locales.isEmpty) null else locales.get(0)
    }

    /**
     * Applique une langue. `null` ou un code absent de [SUPPORTED]
     * ramène l'application à la langue du système.
     */
    fun apply(languageCode: String?) {
        if (languageCode == null || languageCode !in CODES) {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.getEmptyLocaleList())
        } else {
            AppCompatDelegate.setApplicationLocales(
                LocaleListCompat.forLanguageTags(languageCode)
            )
        }
    }

    /** Libellé natif affiché dans le sélecteur (ex. « العربية », « 日本語 »). */
    fun displayName(locale: Locale): String {
        val nativeName = locale.getDisplayName(locale)
        return nativeName.replaceFirstChar { it.uppercase(locale) }
    }

    /** Pour les logs/debug : code courant ou « system ». */
    fun describe(): String =
        currentLanguage()?.language ?: "system"
}
