package com.efenlbnt.fitnesslog.ui.settings

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.os.LocaleListCompat

/*
 * Activity work of the settings screen, done by the connected SettingsScreen when the ViewModel asks for it.
 */

private const val HEALTH_CONNECT_PACKAGE = "com.google.android.apps.healthdata"
private const val PLAY_STORE_PACKAGE = "com.android.vending"
private const val HEALTH_CONNECT_MARKET_URI =
    "market://details?id=$HEALTH_CONNECT_PACKAGE&url=healthconnect%3A%2F%2Fonboarding"
private const val HEALTH_CONNECT_WEB_URI = "https://play.google.com/store/apps/details?id=$HEALTH_CONNECT_PACKAGE"
private const val GITHUB_URI = "https://github.com/efenlbnt/fitness-log"

/**
 * The in-app language. A language set elsewhere (e.g. in the system settings on Android 13+) that the app does not
 * offer counts as [AppLanguage.SYSTEM].
 */
internal fun currentAppLanguage(): AppLanguage {
    val language = AppCompatDelegate.getApplicationLocales()[0]?.language ?: return AppLanguage.SYSTEM
    return AppLanguage.entries.firstOrNull { it.tag == language } ?: AppLanguage.SYSTEM
}

/** Must run on the main thread; the activity is recreated in the new language. */
internal fun applyAppLanguage(language: AppLanguage) {
    AppCompatDelegate.setApplicationLocales(
        language.tag?.let(LocaleListCompat::forLanguageTags) ?: LocaleListCompat.getEmptyLocaleList(),
    )
}

/** How notifications can be allowed for the reminder. */
internal enum class NotificationAccess {
    /** Notifications are shown. */
    ALLOWED,

    /** Android 13+ without the permission: the system may still ask (it answers "denied" itself when it won't). */
    ASK,

    /** Turned off in the system settings (or the permission is granted but notifications are blocked). */
    BLOCKED,
}

internal fun Context.notificationAccess(): NotificationAccess = when {
    NotificationManagerCompat.from(this).areNotificationsEnabled() -> NotificationAccess.ALLOWED

    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
        PackageManager.PERMISSION_GRANTED -> NotificationAccess.ASK

    else -> NotificationAccess.BLOCKED
}

internal fun Context.appVersionName(): String {
    val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
    } else {
        @Suppress("DEPRECATION")
        packageManager.getPackageInfo(packageName, 0)
    }
    return info.versionName.orEmpty()
}

internal fun Context.openNotificationSettings() {
    tryStartActivity(
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName),
    )
}

/** Does nothing if there is no browser. */
internal fun Context.openGitHub() {
    tryStartActivity(Intent(Intent.ACTION_VIEW, Uri.parse(GITHUB_URI)))
}

/**
 * Opens Health Connect in the Play Store app, or on the Play Store website if the app is missing. Does nothing if
 * there is no browser either.
 */
internal fun Context.openHealthConnectInPlayStore() {
    val playStore = Intent(Intent.ACTION_VIEW, Uri.parse(HEALTH_CONNECT_MARKET_URI))
        .setPackage(PLAY_STORE_PACKAGE)
        .putExtra("overlay", true)
        .putExtra("callerId", packageName)
    if (!tryStartActivity(playStore)) {
        tryStartActivity(Intent(Intent.ACTION_VIEW, Uri.parse(HEALTH_CONNECT_WEB_URI)))
    }
}

/** Returns `false` if no installed app can handle [intent]. */
private fun Context.tryStartActivity(intent: Intent): Boolean = try {
    startActivity(intent)
    true
} catch (ignored: ActivityNotFoundException) {
    false
}
