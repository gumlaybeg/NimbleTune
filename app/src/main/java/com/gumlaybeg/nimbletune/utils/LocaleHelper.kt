package com.gumlaybeg.nimbletune.utils

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import androidx.datastore.preferences.core.edit
import com.gumlaybeg.nimbletune.constants.AppLanguageKey
import com.gumlaybeg.nimbletune.constants.SYSTEM_DEFAULT
import com.zionhuang.kugou.KuGou
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Locale

data class AppLanguageOption(
    val tag: String,
    val nativeName: String,
    val englishName: String,
    val regionHint: String? = null,
)

object LocaleHelper {
    private const val PREFS_NAME = "nimbletune_locale_prefs"
    private const val KEY_APP_LANGUAGE = "app_language"

    val supportedLanguages: List<AppLanguageOption> = listOf(
        AppLanguageOption(
            tag = SYSTEM_DEFAULT,
            nativeName = "System Default",
            englishName = "Follow device language",
        ),
        AppLanguageOption(
            tag = "en",
            nativeName = "English",
            englishName = "English",
        ),
        AppLanguageOption(
            tag = "zh-CN",
            nativeName = "简体中文",
            englishName = "Chinese (Simplified)",
            regionHint = "CN",
        ),
        AppLanguageOption(
            tag = "zh-TW",
            nativeName = "繁體中文",
            englishName = "Chinese (Traditional)",
            regionHint = "TW",
        ),
        AppLanguageOption(
            tag = "es",
            nativeName = "Español",
            englishName = "Spanish",
        ),
        AppLanguageOption(
            tag = "fr",
            nativeName = "Français",
            englishName = "French",
        ),
        AppLanguageOption(
            tag = "de",
            nativeName = "Deutsch",
            englishName = "German",
        ),
    )

    fun normalizeTag(rawTag: String?): String {
        if (rawTag.isNullOrBlank() || rawTag == SYSTEM_DEFAULT || rawTag.equals("system", ignoreCase = true)) {
            return SYSTEM_DEFAULT
        }
        val clean = rawTag.trim().replace('_', '-')
        return when {
            clean.equals("en", ignoreCase = true) || clean.startsWith("en-", ignoreCase = true) -> "en"
            clean.equals("zh-CN", ignoreCase = true) || clean.equals("zh-Hans", ignoreCase = true) || clean.equals("zh", ignoreCase = true) -> "zh-CN"
            clean.equals("zh-TW", ignoreCase = true) || clean.equals("zh-Hant", ignoreCase = true) || clean.equals("zh-HK", ignoreCase = true) -> "zh-TW"
            clean.equals("es", ignoreCase = true) || clean.startsWith("es-", ignoreCase = true) -> "es"
            clean.equals("fr", ignoreCase = true) || clean.startsWith("fr-", ignoreCase = true) -> "fr"
            clean.equals("de", ignoreCase = true) || clean.startsWith("de-", ignoreCase = true) -> "de"
            else -> supportedLanguages.find { it.tag.equals(clean, ignoreCase = true) }?.tag ?: SYSTEM_DEFAULT
        }
    }

    fun getSavedLanguageTag(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val stored = prefs.getString(KEY_APP_LANGUAGE, null)
        if (!stored.isNullOrBlank()) {
            return normalizeTag(stored)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val sysLocales = runCatching {
                context.getSystemService(LocaleManager::class.java)?.applicationLocales
            }.getOrNull()
            if (sysLocales != null && !sysLocales.isEmpty) {
                return normalizeTag(sysLocales[0]?.toLanguageTag())
            }
        }
        return SYSTEM_DEFAULT
    }

    fun findOption(tag: String?): AppLanguageOption {
        val normalized = normalizeTag(tag)
        return supportedLanguages.find { it.tag == normalized } ?: supportedLanguages.first()
    }

    fun wrapBaseContext(base: Context): Context {
        val tag = getSavedLanguageTag(base)
        if (tag == SYSTEM_DEFAULT) {
            syncKugouForLocale(Locale.getDefault())
            return base
        }
        val locale = Locale.forLanguageTag(tag)
        Locale.setDefault(locale)
        syncKugouForLocale(locale)

        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLocales(LocaleList(locale))
        config.setLayoutDirection(locale)
        return base.createConfigurationContext(config)
    }

    fun setAppLanguage(
        context: Context,
        tag: String,
        recreateActivity: Boolean = true,
    ) {
        val normalized = normalizeTag(tag)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_APP_LANGUAGE, normalized)
            .commit()

        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                context.applicationContext.dataStore.edit { settings ->
                    settings[AppLanguageKey] = normalized
                }
            }
        }

        if (normalized == SYSTEM_DEFAULT) {
            val systemLocale = LocaleList.getDefault().takeIf { !it.isEmpty }?.get(0) ?: Locale.getDefault()
            Locale.setDefault(systemLocale)
            syncKugouForLocale(systemLocale)
        } else {
            val targetLocale = Locale.forLanguageTag(normalized)
            Locale.setDefault(targetLocale)
            syncKugouForLocale(targetLocale)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching {
                val lm = context.getSystemService(LocaleManager::class.java)
                lm?.applicationLocales = if (normalized == SYSTEM_DEFAULT) {
                    LocaleList.getEmptyLocaleList()
                } else {
                    LocaleList.forLanguageTags(normalized)
                }
            }
        }

        if (recreateActivity) {
            (context as? Activity)?.recreate()
        }
    }

    private fun syncKugouForLocale(locale: Locale) {
        val tag = locale.toLanguageTag().replace("-Hant", "")
        KuGou.useTraditionalChinese = tag.equals("zh-TW", ignoreCase = true) || tag.equals("zh-HK", ignoreCase = true)
    }
}
