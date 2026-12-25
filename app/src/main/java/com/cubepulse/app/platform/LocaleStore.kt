package com.cubepulse.app.platform

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import com.cubepulse.app.domain.AppLanguage
import java.util.Locale

/**
 * Resolves and persists the app language outside of Compose so that
 * [android.content.Context.attachBaseContext] can wrap the Activity before the
 * first view is created. Arabic resources automatically drive RTL layout.
 */
object LocaleStore {
    private const val PREFS_NAME = "cube_pulse_locale"
    private const val KEY_LANGUAGE = "selected_language"

    fun savedLanguage(context: Context): AppLanguage? {
        val value = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LANGUAGE, null)
        return AppLanguage.matchOrNull(value)
    }

    fun currentLanguage(context: Context): AppLanguage {
        savedLanguage(context)?.let { return it }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val localeManager = context.getSystemService(LocaleManager::class.java)
            val systemAppLocale = localeManager?.applicationLocales?.get(0)
            AppLanguage.matchOrNull(systemAppLocale?.language)?.let { return it }
        }

        AppLanguage.matchOrNull(Locale.getDefault().language)?.let { return it }
        return AppLanguage.ENGLISH
    }

    fun saveLanguage(context: Context, language: AppLanguage) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANGUAGE, language.tag)
            .apply()
    }

    /**
     * Wraps the base context with the selected locale and layout direction.
     * Arabic therefore switches the entire Compose tree to RTL.
     */
    fun wrapContext(base: Context): Context {
        val language = currentLanguage(base)
        val locale = Locale.forLanguageTag(language.tag)
        Locale.setDefault(locale)

        val configuration = Configuration(base.resources.configuration)
        configuration.setLocale(locale)
        configuration.setLayoutDirection(locale)
        configuration.setLocales(LocaleList(locale))
        return base.createConfigurationContext(configuration)
    }
}
