package io.github.xprss.periodcalenda.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import android.os.LocaleList
import io.github.xprss.periodcalenda.data.PeriodRepository
import java.util.Locale

/** The language chosen in the app's settings, or the phone's own when none is chosen. */
object AppLocale {

    /** Choices offered in the settings: "" is the phone language. */
    val CHOICES = listOf("", "it", "en")

    private fun localeFor(language: String): Locale =
        if (language.isBlank()) Resources.getSystem().configuration.locales.get(0) else Locale.forLanguageTag(language)

    /**
     * A context whose resources use [language]. Also sets the default locale, which dates,
     * weekday names and month names follow.
     */
    fun wrap(base: Context, language: String): Context {
        val locale = localeFor(language)
        Locale.setDefault(locale)
        if (language.isBlank()) return base
        val config = Configuration(base.resources.configuration)
        config.setLocales(LocaleList(locale))
        return base.createConfigurationContext(config)
    }

    /** [context] in the language chosen in the settings (for the widget, notifications and toasts). */
    fun localized(context: Context): Context = wrap(context, PeriodRepository.get(context).current.language)

    fun findActivity(context: Context): Activity? {
        var current: Context? = context
        while (current is ContextWrapper) {
            if (current is Activity) return current
            current = current.baseContext
        }
        return null
    }
}
