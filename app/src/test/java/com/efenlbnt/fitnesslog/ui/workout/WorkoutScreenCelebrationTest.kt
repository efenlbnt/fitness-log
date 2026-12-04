package com.efenlbnt.fitnesslog.ui.workout

import android.app.Application
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.domain.model.RecordType
import com.efenlbnt.fitnesslog.ui.records.RecordBadgeUi
import com.efenlbnt.fitnesslog.ui.records.RecordCelebration
import com.efenlbnt.fitnesslog.ui.theme.FitnessLogTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * After finishing a workout that broke a record, the stateless workout screen shows the celebration first and the
 * "workout saved" snackbar only once the celebration is closed. The ViewModel is stood in for by a state that
 * handles [WorkoutUiEvent.RecordCelebrationDismissed] like it does.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class WorkoutScreenCelebrationTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun string(@StringRes id: Int): String =
        ApplicationProvider.getApplicationContext<Application>().getString(id)

    @Test
    fun snackbarWaitsUntilTheCelebrationIsClosed() {
        var uiState: WorkoutUiState by mutableStateOf(
            WorkoutUiState.NoActiveWorkout(
                userMessage = WorkoutMessage.WORKOUT_SAVED,
                celebration = RecordCelebration(
                    listOf(RecordBadgeUi("Bench Press", RecordType.ESTIMATED_ONE_REP_MAX, 120.0, 116.7)),
                ),
            ),
        )
        composeRule.setContent {
            FitnessLogTheme(dynamicColor = false) {
                WorkoutScreen(
                    uiState = uiState,
                    setInputs = emptyMap(),
                    routineName = "",
                    onEvent = { event ->
                        val state = uiState
                        if (event == WorkoutUiEvent.RecordCelebrationDismissed &&
                            state is WorkoutUiState.NoActiveWorkout
                        ) {
                            uiState = state.copy(celebration = null)
                        }
                    },
                    onAddExercisesClick = {},
                    onNewRoutineClick = {},
                    onEditRoutineClick = {},
                )
            }
        }
        val snackbar = hasText(string(R.string.workout_message_saved))

        composeRule.onNode(hasText(string(R.string.records_celebration_title))).assertIsDisplayed()
        composeRule.onNode(snackbar).assertDoesNotExist()

        composeRule.onNode(hasText(string(R.string.records_celebration_dismiss)) and hasClickAction()).performClick()

        composeRule.waitUntilExactlyOneExists(snackbar)
        composeRule.onNode(hasText(string(R.string.records_celebration_title))).assertDoesNotExist()
    }
}
