package com.efenlbnt.fitnesslog.ui.progress

import android.app.Application
import androidx.annotation.StringRes
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.domain.model.ProgressRange
import com.efenlbnt.fitnesslog.domain.model.WeightUnit
import com.efenlbnt.fitnesslog.ui.components.LocalWeightUnit
import com.efenlbnt.fitnesslog.ui.theme.FitnessLogTheme
import java.time.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The stateless progress screen with edge-case data: empty states, and charts that are actually drawn (with native
 * graphics, so Vico measures and formats its labels) without crashing.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = Application::class, qualifiers = "w411dp-h891dp")
class ProgressScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val today = LocalDate.of(2026, 12, 4)

    /** A week with volume, a selected exercise and its records; the e1RM history is set per test. */
    private val withData = ProgressUiState(
        isLoading = false,
        workoutsThisWeek = 1,
        volumeThisWeekKg = 500.0,
        streakDaysThisWeek = 1,
        weeklyVolumes = (11L downTo 0L).map { DatedValue(today.minusWeeks(it), if (it == 0L) 500.0 else 0.0) },
        exercises = listOf(ExerciseOption(1, "Bench Press")),
        selectedExerciseId = 1,
        records = ExerciseRecords(
            heaviestWeight = DatedValue(today, 100.0),
            estimatedOneRepMax = DatedValue(today, 116.7),
            workoutVolume = DatedValue(today, 500.0),
        ),
    )

    private val oneRepMaxChart = hasContentDescription("Estimated 1RM of Bench Press", substring = true)

    /** [uiState] is read in composition, so a state it reads can change the screen later. */
    private fun setContent(unit: WeightUnit = WeightUnit.KG, uiState: () -> ProgressUiState) {
        composeRule.setContent {
            FitnessLogTheme(dynamicColor = false) {
                CompositionLocalProvider(LocalWeightUnit provides unit) {
                    Surface { ProgressScreen(uiState = uiState(), onEvent = {}) }
                }
            }
        }
    }

    private fun weight(number: String, unit: Int = R.string.weight_unit_kg) =
        string(R.string.weight_with_unit, number, string(unit))

    private fun string(@StringRes id: Int, vararg args: Any): String =
        ApplicationProvider.getApplicationContext<Application>().getString(id, *args)

    /** Scrolls the list to [matcher] and checks it is displayed. */
    private fun assertShown(matcher: SemanticsMatcher) {
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(matcher)
        composeRule.onNode(matcher).assertIsDisplayed()
    }

    /** Scrolls to the chart and draws it, so a crash in measuring or label formatting fails the test. */
    private fun assertChartDrawn(chart: SemanticsMatcher) {
        assertShown(chart)
        composeRule.onNode(chart).captureToImage()
    }

    @Test
    fun noData_showsTheEmptyStateInsteadOfCharts() {
        setContent { ProgressUiState(isLoading = false) }

        composeRule.onNode(hasText(string(R.string.progress_empty_title))).assertIsDisplayed()
    }

    @Test
    fun twelveWeeksWithoutVolume_showMessagesInsteadOfCharts() {
        setContent {
            ProgressUiState(
                isLoading = false,
                workoutsThisWeek = 1,
                weeklyVolumes = (11L downTo 0L).map { DatedValue(today.minusWeeks(it), 0.0) },
            )
        }

        assertShown(hasText(string(R.string.progress_volume_chart_empty)))
        assertShown(hasText(string(R.string.progress_one_rep_max_no_exercises)))
    }

    @Test
    fun singleOneRepMaxPoint_andSingleVolumeWeek_areDrawn() {
        setContent { withData.copy(oneRepMaxHistory = listOf(DatedValue(today, 116.7))) }

        assertChartDrawn(
            hasContentDescription(
                string(R.string.progress_volume_chart_description_with_unit, weight("500"), weight("500")),
            ),
        )
        assertChartDrawn(oneRepMaxChart)
    }

    @Test
    fun oneRepMaxPointsAcrossAYearBoundary_areDrawn() {
        val points = listOf(
            DatedValue(LocalDate.of(2025, 12, 20), 100.0),
            DatedValue(LocalDate.of(2026, 1, 10), 102.5),
            DatedValue(LocalDate.of(2026, 2, 1), 105.0),
        )
        setContent { withData.copy(range = ProgressRange.YEAR, oneRepMaxHistory = points) }

        assertChartDrawn(oneRepMaxChart)
    }

    @Test
    fun noPointsInTheSelectedRange_showsAMessageInsteadOfTheChart() {
        setContent { withData.copy(oneRepMaxHistory = emptyList()) }

        assertShown(hasText(string(R.string.progress_range_empty)))
        composeRule.onNode(oneRepMaxChart).assertDoesNotExist()
    }

    @Test
    fun streakDays_showProgressBelowTheTarget_andGoalReachedAtTheTarget() {
        var state by mutableStateOf(withData.copy(streakDaysThisWeek = 2))
        setContent { state }

        composeRule.onNode(hasText(string(R.string.progress_streak_days, 2, 4))).assertIsDisplayed()

        state = withData.copy(streakDaysThisWeek = 4)

        composeRule.onNode(hasText(string(R.string.progress_streak_days_reached, 4))).assertIsDisplayed()
        composeRule.onNode(hasText(string(R.string.progress_streak_days, 4, 4))).assertDoesNotExist()
    }

    @Test
    fun streak_usesTheTargetFromTheState() {
        setContent { withData.copy(streakDaysThisWeek = 2, streakTargetDays = 3) }

        composeRule.onNode(hasText(string(R.string.progress_streak_days, 2, 3))).assertIsDisplayed()
    }

    @Test
    fun inPounds_volumesAndRecordsAreConvertedFromKg() {
        setContent(WeightUnit.LB) { withData }

        // 500 kg = 1,102.31 lb, 100 kg = 220.46 lb, 116.7 kg = 257.28 lb.
        val lb = R.string.weight_unit_lb
        assertShown(hasText(weight("220.46", lb)))
        assertShown(hasText(weight("257.3", lb)))
        assertChartDrawn(
            hasContentDescription(
                string(R.string.progress_volume_chart_description_with_unit, weight("1,102", lb), weight("1,102", lb)),
            ),
        )
    }
}
