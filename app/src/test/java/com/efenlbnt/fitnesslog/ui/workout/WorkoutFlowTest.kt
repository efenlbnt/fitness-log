package com.efenlbnt.fitnesslog.ui.workout

import android.Manifest
import androidx.annotation.StringRes
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isOn
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.efenlbnt.fitnesslog.MainActivity
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.domain.model.Equipment
import com.efenlbnt.fitnesslog.domain.model.Exercise
import com.efenlbnt.fitnesslog.domain.model.ExerciseType
import com.efenlbnt.fitnesslog.domain.model.MuscleGroup
import com.efenlbnt.fitnesslog.domain.model.WorkoutSet
import com.efenlbnt.fitnesslog.domain.repository.ExerciseRepository
import com.efenlbnt.fitnesslog.domain.repository.WorkoutRepository
import com.efenlbnt.fitnesslog.testutil.GrantPermissionsRule
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The whole app (Hilt, navigation, Room) on Robolectric, with an empty in-memory database
 * (`TestDatabaseModule`). Room answers on background threads, so steps wait for the next screen to appear.
 */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class)
class WorkoutFlowTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val permissions = GrantPermissionsRule(Manifest.permission.POST_NOTIFICATIONS)

    @get:Rule(order = 2)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var exerciseRepository: ExerciseRepository

    @Inject
    lateinit var workoutRepository: WorkoutRepository

    @Before
    fun setUp() {
        hiltRule.inject()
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
    fun startAddExerciseLogSetAndFinish_savesTheWorkoutAndReturnsToStart() {
        click(hasText(string(R.string.workout_start)))

        click(hasText(string(R.string.workout_add_exercises)) and hasClickAction())
        click(hasText("Bench Press"))
        click(hasText(string(R.string.exercise_picker_add_count, 1)))

        val weightField = string(R.string.workout_field_weight_in_unit, 1, string(R.string.weight_unit_kg))
        input(hasContentDescription(weightField), "82,5")
        input(hasContentDescription(string(R.string.workout_field_reps, 1)), "8")
        val completeSet = hasContentDescription(string(R.string.workout_complete_set, 1))
        click(completeSet)
        composeRule.waitUntilExactlyOneExists(completeSet and isOn())

        click(hasText(string(R.string.workout_finish)))
        click(hasText(string(R.string.workout_finish)) and hasAnyAncestor(isDialog()))

        composeRule.waitUntilExactlyOneExists(hasText(string(R.string.workout_start)))
        val finished = runBlocking { workoutRepository.observeFinishedWorkouts().first() }.single()
        val exercise = finished.exercises.single()
        assertEquals("Bench Press", exercise.exercise.name)
        assertEquals(
            listOf(WorkoutSet(order = 0, weightKg = 82.5, reps = 8, completed = true)),
            exercise.sets.map { it.copy(id = 0) },
        )
    }

    private fun string(@StringRes id: Int, vararg args: Any): String = composeRule.activity.getString(id, *args)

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
