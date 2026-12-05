package com.efenlbnt.fitnesslog.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.efenlbnt.fitnesslog.domain.model.ReminderSettings
import com.efenlbnt.fitnesslog.domain.model.ThemeMode
import com.efenlbnt.fitnesslog.domain.model.UserSettings
import com.efenlbnt.fitnesslog.domain.model.WeightUnit
import java.io.File
import java.io.IOException
import java.time.DayOfWeek
import java.time.LocalTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** The real DataStore in a temporary file. */
class SettingsRepositoryImplTest {

    @get:Rule
    val folder = TemporaryFolder()

    private lateinit var dataStore: DataStore<Preferences>

    private fun TestScope.repository(): SettingsRepositoryImpl {
        dataStore = PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { File(folder.root, "test.preferences_pb") },
        )
        return SettingsRepositoryImpl(dataStore)
    }

    @Test
    fun withoutStoredValues_emitsDefaults() = runTest(UnconfinedTestDispatcher()) {
        assertEquals(UserSettings(), repository().settings.first())
    }

    @Test
    fun setters_areReadBack() = runTest(UnconfinedTestDispatcher()) {
        val repository = repository()
        val reminder = ReminderSettings(
            enabled = true,
            days = setOf(DayOfWeek.THURSDAY, DayOfWeek.MONDAY),
            time = LocalTime.of(7, 45),
        )

        repository.setWeightUnit(WeightUnit.LB)
        repository.setThemeMode(ThemeMode.DARK)
        repository.setDynamicColor(false)
        repository.setDefaultRestSec(120)
        repository.setWeeklyStreakTargetDays(3)
        repository.setReminder(reminder)

        assertEquals(
            UserSettings(
                weightUnit = WeightUnit.LB,
                themeMode = ThemeMode.DARK,
                dynamicColor = false,
                defaultRestSec = 120,
                weeklyStreakTargetDays = 3,
                reminder = reminder,
            ),
            repository.settings.first(),
        )
    }

    @Test
    fun numberSetters_coerceIntoTheirRanges() = runTest(UnconfinedTestDispatcher()) {
        val repository = repository()

        repository.setDefaultRestSec(-5)
        repository.setWeeklyStreakTargetDays(9)
        assertEquals(0, repository.settings.first().defaultRestSec)
        assertEquals(7, repository.settings.first().weeklyStreakTargetDays)

        repository.setDefaultRestSec(601)
        repository.setWeeklyStreakTargetDays(0)
        assertEquals(600, repository.settings.first().defaultRestSec)
        assertEquals(1, repository.settings.first().weeklyStreakTargetDays)
    }

    @Test
    fun invalidStoredValues_readAsDefaults() = runTest(UnconfinedTestDispatcher()) {
        val repository = repository()
        dataStore.edit {
            it[stringPreferencesKey("weight_unit")] = "STONE"
            it[stringPreferencesKey("dynamic_color")] = "yes" // wrong type
            it[intPreferencesKey("default_rest_sec")] = 9_999
            it[stringPreferencesKey("reminder_days")] = "MONDAY,FUNDAY"
            it[intPreferencesKey("reminder_time_minutes")] = 24 * 60
        }

        assertEquals(UserSettings(), repository.settings.first())
    }

    @Test
    fun everyEnumValue_andEveryDay_roundTrip() = runTest(UnconfinedTestDispatcher()) {
        val repository = repository()

        WeightUnit.entries.forEach {
            repository.setWeightUnit(it)
            assertEquals(it, repository.settings.first().weightUnit)
        }
        ThemeMode.entries.forEach {
            repository.setThemeMode(it)
            assertEquals(it, repository.settings.first().themeMode)
        }
        val allDays = ReminderSettings(enabled = true, days = DayOfWeek.entries.toSet(), time = LocalTime.of(23, 59))
        repository.setReminder(allDays)
        assertEquals(allDays, repository.settings.first().reminder)
    }

    @Test
    fun rangeBoundaries_areKept() = runTest(UnconfinedTestDispatcher()) {
        val repository = repository()

        repository.setDefaultRestSec(0)
        repository.setWeeklyStreakTargetDays(1)
        repository.setReminder(ReminderSettings(time = LocalTime.MIDNIGHT))
        assertEquals(0, repository.settings.first().defaultRestSec)
        assertEquals(1, repository.settings.first().weeklyStreakTargetDays)
        assertEquals(LocalTime.MIDNIGHT, repository.settings.first().reminder.time)

        repository.setDefaultRestSec(600)
        repository.setWeeklyStreakTargetDays(7)
        assertEquals(600, repository.settings.first().defaultRestSec)
        assertEquals(7, repository.settings.first().weeklyStreakTargetDays)
    }

    @Test
    fun reminderTime_dropsSecondsAndNanos() = runTest(UnconfinedTestDispatcher()) {
        val repository = repository()

        repository.setReminder(ReminderSettings(time = LocalTime.of(7, 45, 59, 999_999_999)))

        assertEquals(LocalTime.of(7, 45), repository.settings.first().reminder.time)
    }

    @Test
    fun emptyDays_areStoredAsEmpty_notReadAsTheDefault() = runTest(UnconfinedTestDispatcher()) {
        val repository = repository()
        repository.setReminder(ReminderSettings(enabled = true, days = setOf(DayOfWeek.MONDAY)))

        repository.setReminder(ReminderSettings(enabled = true, days = emptySet()))

        assertEquals(ReminderSettings(enabled = true, days = emptySet()), repository.settings.first().reminder)
    }

    @Test
    fun otherInvalidStoredValues_readAsDefaults() = runTest(UnconfinedTestDispatcher()) {
        val repository = repository()
        dataStore.edit {
            it[stringPreferencesKey("theme_mode")] = "dark" // names are case-sensitive
            it[intPreferencesKey("weekly_streak_target_days")] = 0
            it[intPreferencesKey("reminder_enabled")] = 1 // wrong type
            it[stringPreferencesKey("reminder_days")] = "MONDAY," // trailing separator
            it[intPreferencesKey("reminder_time_minutes")] = -1
        }
        assertEquals(UserSettings(), repository.settings.first())

        dataStore.edit {
            it[intPreferencesKey("default_rest_sec")] = -1
            it[intPreferencesKey("weekly_streak_target_days")] = 8
            it[stringPreferencesKey("reminder_days")] = "monday"
        }
        assertEquals(UserSettings(), repository.settings.first())
    }

    @Test
    fun oneInvalidValue_doesNotResetTheOthers() = runTest(UnconfinedTestDispatcher()) {
        val repository = repository()
        repository.setWeightUnit(WeightUnit.LB)
        repository.setDefaultRestSec(30)

        dataStore.edit { it[stringPreferencesKey("theme_mode")] = "PURPLE" }

        val settings = repository.settings.first()
        assertEquals(WeightUnit.LB, settings.weightUnit)
        assertEquals(30, settings.defaultRestSec)
        assertEquals(ThemeMode.SYSTEM, settings.themeMode)
    }

    @Test
    fun unreadableFile_emitsDefaults() = runTest(UnconfinedTestDispatcher()) {
        val repository = SettingsRepositoryImpl(FailingDataStore(IOException("disk error")))

        assertEquals(UserSettings(), repository.settings.first())
    }

    @Test(expected = IllegalStateException::class)
    fun otherReadErrors_areNotHidden() = runTest(UnconfinedTestDispatcher()) {
        SettingsRepositoryImpl(FailingDataStore(IllegalStateException("bug"))).settings.first()
    }

    /** A DataStore whose reads fail with [error], like a corrupt or unreadable file. */
    private class FailingDataStore(private val error: Throwable) : DataStore<Preferences> {
        override val data: Flow<Preferences> = flow { throw error }

        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences = throw error
    }

    @Test
    fun updateReminder_transformsTheStoredReminder_andKeepsOtherSettings() = runTest(UnconfinedTestDispatcher()) {
        val repository = repository()
        repository.setWeightUnit(WeightUnit.LB)
        repository.setReminder(ReminderSettings(enabled = true, days = setOf(DayOfWeek.MONDAY)))

        repository.updateReminder { it.copy(days = it.days + DayOfWeek.FRIDAY) }

        val settings = repository.settings.first()
        assertEquals(
            ReminderSettings(enabled = true, days = setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY)),
            settings.reminder,
        )
        assertEquals(WeightUnit.LB, settings.weightUnit)
    }

    @Test
    fun appLanguageTag_isReadBack_nullRemovesIt_andBlankReadsAsNull() = runTest(UnconfinedTestDispatcher()) {
        val repository = repository()

        repository.setAppLanguageTag("tr")
        assertEquals("tr", repository.settings.first().appLanguageTag)

        repository.setAppLanguageTag(null)
        assertNull(repository.settings.first().appLanguageTag)

        dataStore.edit { it[stringPreferencesKey("app_language_tag")] = "" }
        assertNull(repository.settings.first().appLanguageTag)
    }
}
