package com.v4x1.tawba.ui

import android.app.LocaleManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.app.LocaleManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.os.LocaleListCompat
import java.util.Locale

/** The app is in Arabic, whatever the phone's language, until another one is chosen in the app. */
object AppLanguage {
    const val DEFAULT = "ar"

    /** The language code in use. Only right once an activity has been created. */
    val current: String
        get() = AppCompatDelegate.getApplicationLocales().toLanguageTags().substringBefore('-').ifEmpty { DEFAULT }

    fun choose(code: String) = AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(code))

    /** For an activity, after its super.onCreate: before that, older Android has not read the choice. */
    fun applyDefault() {
        if (AppCompatDelegate.getApplicationLocales().isEmpty) choose(DEFAULT)
    }

    /**
     * The context to take texts from outside an activity: widgets, reminders, the adhan. Older
     * Android keeps no choice until the app has been opened once, so the default is applied here.
     */
    fun context(context: Context): Context {
        if (!LocaleManagerCompat.getApplicationLocales(context).isEmpty) {
            return ContextCompat.getContextForLanguage(context)
        }
        val configuration = Configuration(context.resources.configuration)
        configuration.setLocale(Locale.forLanguageTag(DEFAULT))
        return context.createConfigurationContext(configuration)
    }

    /**
     * From Android 13 the choice can also be made with no activity, so that widgets and reminders
     * are in Arabic before the app is opened again after an update.
     */
    fun applyDefaultEarly(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val manager = context.getSystemService(LocaleManager::class.java) ?: return
        if (manager.applicationLocales.isEmpty) manager.applicationLocales = LocaleList.forLanguageTags(DEFAULT)
        keepFromBeingCleared(context)
    }

    /**
     * On its first screen AppCompat copies its own record of the language to the system, and on a
     * new install that record is empty: it can wipe the choice just made. It skips the copy once
     * this component is enabled, which is how it remembers having done it.
     */
    private fun keepFromBeingCleared(context: Context) {
        val holder = ComponentName(context, "androidx.appcompat.app.AppLocalesMetadataHolderService")
        val packages = context.packageManager
        if (packages.getComponentEnabledSetting(holder) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) return
        packages.setComponentEnabledSetting(
            holder,
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP,
        )
    }
}
