package com.efenlbnt.fitnesslog.ui

import android.Manifest
import androidx.annotation.StringRes
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isOn
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.efenlbnt.fitnesslog.MainActivity
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.domain.model.Equipment
import com.efenlbnt.fitnesslog.domain.model.Exercise
import com.efenlbnt.fitnesslog.domain.model.ExerciseType
import com.efenlbnt.fitnesslog.domain.model.MuscleGroup
import com.efenlbnt.fitnesslog.domain.repository.ExerciseRepository
import com.efenlbnt.fitnesslog.testutil.GrantPermissionsRule
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import javax.inject.Inject
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager

/**
 * The app's critical path, driven only through the UI (visible texts and content descriptions): start a workout,
 * add an exercise, log a set, finish, then find the workout in the history and see the set in its detail.
 *
 * Runs the whole app (Hilt, navigation, Room) on Robolectric with an empty in-memory database
 * (`TestDatabaseModule`); only the exercise is inserted directly. The workout starts now, so it is in the month the
 * history opens on. Room answers on background threads, so every step waits for its node to appear.
 */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class)
class CriticalPathFlowTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val permissions = GrantPermissionsRule(Manifest.permission.POST_NOTIFICATIONS)

    @get:Rule(order = 2)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var exerciseRepository: ExerciseRepository

    @Before
    fun setUp() {
        hiltRule.inject()
        // Otherwise the rest timer's "allow alarms" snackbar comes first and the "workout saved" one waits behind it.
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        runBlocking {
            exerciseRepository.addExercise(
                Exercise(
                    name = "Bench Press",
                    muscleGroup = MuscleGroup.CHEST,
                    equipment = Equipment.BARBELL,
                    type = ExerciseType.WEIGHT_REPS,
                    isCustom = false,
                ),
            )
        }
    }

    @Test
    fun loggedWorkout_showsUpInHistoryWithItsSet() {
        click(hasText(string(R.string.workout_start)))
        click(hasText(string(R.string.workout_add_exercises)) and hasClickAction())
        click(hasText("Bench Press"))
        click(hasText(string(R.string.exercise_picker_add_count, 1)))

        val weightField = string(R.string.workout_field_weight_in_unit, 1, string(R.string.weight_unit_kg))
        input(hasContentDescription(weightField), "82.5")
        input(hasContentDescription(string(R.string.workout_field_reps, 1)), "8")
        val completeSet = hasContentDescription(string(R.string.workout_complete_set, 1))
        click(completeSet)
        composeRule.waitUntilExactlyOneExists(completeSet and isOn())

        click(hasText(string(R.string.workout_finish)))
        click(hasText(string(R.string.workout_finish)) and hasAnyAncestor(isDialog()))
        // Finishing writes to the database and detects records on background threads: allow more than the default 1 s.
        composeRule.waitUntilExactlyOneExists(
            hasText(string(R.string.workout_start)),
            timeoutMillis = FINISH_TIMEOUT_MS,
        )
        // Delivered by the active workout to the start screen through the route's bridge between the two ViewModels.
        composeRule.waitUntilExactlyOneExists(
            hasText(string(R.string.workout_message_saved)),
            timeoutMillis = FINISH_TIMEOUT_MS,
        )

        click(hasText(string(R.string.nav_history)) and hasClickAction())
        // The finished workout has no name; the exercise count tells its card apart from the "Workout" tab.
        val card = hasText(string(R.string.history_workout_default_name)) and
            hasText(exerciseCount(1), substring = true) and
            hasClickAction()
        composeRule.waitUntilExactlyOneExists(
            hasContentDescription(string(R.string.history_day_has_workout), substring = true),
        )
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(card)
        click(card)

        // Set row of the detail: number, weight in the app locale's format and reps (one merged node).
        val setRow = hasText("1") and hasText(weightText(82.5)) and hasText("8")
        composeRule.waitUntilExactlyOneExists(hasText("Bench Press"))
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(setRow)
        composeRule.waitUntilExactlyOneExists(setRow)
    }

    private fun string(@StringRes id: Int, vararg args: Any): String = composeRule.activity.getString(id, *args)

    private fun exerciseCount(count: Int): String =
        composeRule.activity.resources.getQuantityString(R.plurals.history_exercise_count, count, count)

    /** [kg] as the set table shows it in kg: no needless decimals, the locale's decimal separator. */
    private fun weightText(kg: Double): String {
        val locale = composeRule.activity.resources.configuration.locales[0]
        return DecimalFormat("0.##", DecimalFormatSymbols.getInstance(locale)).format(kg)
    }

    /** Waits for the single node matching [matcher] (screens load asynchronously), then clicks it. */
    private fun click(matcher: SemanticsMatcher) {
        composeRule.waitUntilExactlyOneExists(matcher)
        composeRule.onNode(matcher).performClick()
    }

    private fun input(matcher: SemanticsMatcher, text: String) {
        composeRule.waitUntilExactlyOneExists(matcher)
        composeRule.onNode(matcher).performTextInput(text)
    }
}

private const val FINISH_TIMEOUT_MS = 5_000L
