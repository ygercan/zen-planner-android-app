package com.example.util

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.model.AppCurrency
import com.example.model.AppLanguage
import java.util.Locale

class LocalizedContextWrapper(
    base: Context,
    private val localizedResources: Resources
) : ContextWrapper(base) {
    override fun getResources(): Resources = localizedResources
}

val LocalAppLocale = staticCompositionLocalOf { Locale.getDefault() }
val LocalAppCurrency = staticCompositionLocalOf { AppCurrency.defaultForLocale(Locale.getDefault()) }

fun systemPreferredLocale(context: Context): Locale {
    val sysConfig = Resources.getSystem().configuration
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        if (!sysConfig.locales.isEmpty) sysConfig.locales[0] else Locale.getDefault()
    } else {
        @Suppress("DEPRECATION")
        sysConfig.locale ?: context.resources.configuration.let {
            @Suppress("DEPRECATION")
            it.locale
        } ?: Locale.getDefault()
    }
}

fun AppLanguage.resolveLocale(systemLocale: Locale = Locale.getDefault()): Locale = when (this) {
    AppLanguage.SYSTEM -> systemLocale
    AppLanguage.EN -> Locale.ENGLISH
    AppLanguage.TR -> Locale.forLanguageTag("tr-TR")
}

fun Context.withAppLocale(
    language: AppLanguage,
    systemLocale: Locale
): Pair<Context, Configuration> {
    val targetLocale = language.resolveLocale(systemLocale)
    val config = Configuration(resources.configuration).apply {
        setLocale(targetLocale)
        setLayoutDirection(targetLocale)
    }
    val localizedRes = createConfigurationContext(config).resources
    return LocalizedContextWrapper(this, localizedRes) to config
}

fun Context.forAppLanguage(language: AppLanguage): Context {
    if (language == AppLanguage.SYSTEM) return this
    val targetLocale = language.resolveLocale(systemPreferredLocale(this))
    val config = Configuration(resources.configuration).apply {
        setLocale(targetLocale)
        setLayoutDirection(targetLocale)
    }
    return createConfigurationContext(config)
}
