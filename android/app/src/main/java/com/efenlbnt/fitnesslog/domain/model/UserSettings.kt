package com.efenlbnt.fitnesslog.domain.model

/** User preferences. The defaults are the values before the user changes anything. */
data class UserSettings(
    val weightUnit: WeightUnit = WeightUnit.KG,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** Android 12+ wallpaper colors; ignored on older versions. */
    val dynamicColor: Boolean = true,
    /** Rest after a completed set when the exercise has no rest of its own; `0` means no rest timer. */
    val defaultRestSec: Int = DEFAULT_REST_SEC,
    /** Days with a workout a week needs to count towards the weekly streak. */
    val weeklyStreakTargetDays: Int = WEEKLY_STREAK_TARGET_DAYS,
    val reminder: ReminderSettings = ReminderSettings(),
    /**
     * BCP 47 tag of the language chosen in the app (`null` = system). The platform stores the per-app language;
     * this copy is only for code that runs without an activity before Android 13, where the app language is not
     * applied to the application context (e.g. notification texts).
     */
    val appLanguageTag: String? = null,
) {
    companion object {
        val DEFAULT_REST_SEC_RANGE = 0..600
        val WEEKLY_STREAK_TARGET_RANGE = 1..7
    }
}
