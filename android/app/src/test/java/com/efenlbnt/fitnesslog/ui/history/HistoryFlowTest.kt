package com.efenlbnt.fitnesslog.ui.history

import android.Manifest
import androidx.annotation.StringRes
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.efenlbnt.fitnesslog.MainActivity
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.domain.model.Equipment
import com.efenlbnt.fitnesslog.domain.model.Exercise
import com.efenlbnt.fitnesslog.domain.model.ExerciseType
import com.efenlbnt.fitnesslog.domain.model.MuscleGroup
import com.efenlbnt.fitnesslog.domain.model.Workout
import com.efenlbnt.fitnesslog.domain.model.WorkoutExercise
import com.efenlbnt.fitnesslog.domain.model.WorkoutSet
import com.efenlbnt.fitnesslog.domain.repository.ExerciseRepository
import com.efenlbnt.fitnesslog.domain.repository.WorkoutRepository
import com.efenlbnt.fitnesslog.testutil.GrantPermissionsRule
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Deleting a workout from its detail screen and undoing it from the history's snackbar, through the whole app
 * (Hilt, navigation, Room) on Robolectric with an empty in-memory database (`TestDatabaseModule`). The workout
 * starts at today's local midnight, so it is in the month the history opens on without replacing the clock.
 * On Robolectric's default screen the list starts below the calendar, so the card is scrolled to.
 */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class)
class HistoryFlowTest {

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

    private lateinit var workout: Workout

    @Before
    fun setUp() {
        hiltRule.inject()
        runBlocking {
            val exerciseId = exerciseRepository.addExercise(
                Exercise(
                    name = "Bench Press",
                    muscleGroup = MuscleGroup.CHEST,
                    equipment = Equipment.BARBELL,
                    type = ExerciseType.WEIGHT_REPS,
                    isCustom = false,
                ),
            )
            val exercise = exerciseRepository.observeExercises().first().single { it.id == exerciseId }
            val startedAt = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant()
            // Written with fixed ids, so the restored copy can be compared with it as is.
            workoutRepository.restoreWorkout(
                Workout(
                    id = 7,
                    startedAt = startedAt,
                    finishedAt = startedAt + Duration.ofMinutes(45),
                    name = "Push Day",
                    note = "Felt strong",
                    exercises = listOf(
                        WorkoutExercise(
                            id = 3,
                            exercise = exercise,
                            order = 0,
                            sets = listOf(
                                WorkoutSet(id = 11, order = 0, weightKg = 60.0, reps = 10, completed = true),
                                WorkoutSet(id = 12, order = 1, weightKg = 62.5, reps = 8, completed = true),
                            ),
                            restSec = 120,
                        ),
                    ),
                ),
            )
            workout = requireNotNull(workoutRepository.observeWorkout(7).first())
        }
    }

    @Test
    fun deleteFromDetail_thenUndoFromHistory_restoresTheWorkout() {
        click(hasText(string(R.string.nav_history)) and hasClickAction())
        scrollToCard()
        click(card)

        click(hasContentDescription(string(R.string.workout_more_options)))
        click(hasText(string(R.string.workout_detail_delete)))

        composeRule.waitUntilExactlyOneExists(hasText(string(R.string.history_workout_deleted)))
        composeRule.waitUntilDoesNotExist(workoutDay)
        assertNull(runBlocking { workoutRepository.observeWorkout(7).first() })

        click(hasText(string(R.string.history_undo)) and hasClickAction())

        scrollToCard()
        composeRule.waitUntilExactlyOneExists(card)
        assertEquals(workout, runBlocking { workoutRepository.observeWorkout(7).first() })
    }

    private val card = hasText("Push Day") and hasClickAction()

    /** The calendar day marked as having a workout; it appears once the month's workouts have loaded. */
    private val workoutDay
        get() = hasContentDescription(string(R.string.history_day_has_workout), substring = true)

    /** Waits until the workouts have loaded, then scrolls the history list to the card. */
    private fun scrollToCard() {
        composeRule.waitUntilExactlyOneExists(workoutDay)
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(card)
    }

    private fun string(@StringRes id: Int): String = composeRule.activity.getString(id)

    /** Waits for the single node matching [matcher] (screens load asynchronously), then clicks it. */
    private fun click(matcher: SemanticsMatcher) {
        composeRule.waitUntilExactlyOneExists(matcher)
        composeRule.onNode(matcher).performClick()
    }
}
