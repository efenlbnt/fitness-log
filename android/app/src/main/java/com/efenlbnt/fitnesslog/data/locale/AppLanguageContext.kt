package com.efenlbnt.fitnesslog.data.locale

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import com.efenlbnt.fitnesslog.domain.model.UserSettings
import com.efenlbnt.fitnesslog.domain.repository.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

/**
 * Context for strings shown outside an activity (notifications, channel names) in the in-app language.
 *
 * Android 13+ applies the per-app language to the application context itself. Before that AppCompat only applies it
 * to its activities, so the application context stays in the system language; there the language is taken from
 * [UserSettings.appLanguageTag].
 */
class AppLanguageContext @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
) {
    /**
     * Before Android 13, blocks to read the setting: callers are not suspending, and DataStore keeps the file in
     * memory after the first read, so this is a small, one-off file read at most.
     */
    fun get(): Context {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return context
        val tag = runBlocking { settingsRepository.settings.first().appLanguageTag }
        return localizedContext(context, tag, Build.VERSION.SDK_INT)
    }
}

/**
 * [context] with its resources in [languageTag] if [sdkInt] is below Android 13 and [languageTag] is not `null`;
 * otherwise [context] itself.
 */
internal fun localizedContext(context: Context, languageTag: String?, sdkInt: Int): Context {
    if (sdkInt >= Build.VERSION_CODES.TIRAMISU || languageTag == null) return context
    val configuration = Configuration(context.resources.configuration)
    configuration.setLocale(Locale.forLanguageTag(languageTag))
    return context.createConfigurationContext(configuration)
}
