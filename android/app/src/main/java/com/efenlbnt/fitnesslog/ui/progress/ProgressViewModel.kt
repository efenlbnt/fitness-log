package com.efenlbnt.fitnesslog.ui.progress

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.efenlbnt.fitnesslog.domain.model.PersonalRecords
import com.efenlbnt.fitnesslog.domain.model.ProgressRange
import com.efenlbnt.fitnesslog.domain.model.RecordValue
import com.efenlbnt.fitnesslog.domain.model.displayName
import com.efenlbnt.fitnesslog.domain.repository.ForegroundReturns
import com.efenlbnt.fitnesslog.domain.usecase.ExerciseProgress
import com.efenlbnt.fitnesslog.domain.usecase.ObserveExerciseProgressUseCase
import com.efenlbnt.fitnesslog.domain.usecase.ObserveProgressOverviewUseCase
import com.efenlbnt.fitnesslog.domain.usecase.ProgressOverview
import com.efenlbnt.fitnesslog.ui.components.AppLocale
import com.efenlbnt.fitnesslog.ui.progress.ProgressUiEvent.ExerciseSelected
import com.efenlbnt.fitnesslog.ui.progress.ProgressUiEvent.RangeSelected
import dagger.hilt.android.lifecycle.HiltViewModel
import java.text.Collator
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.WeekFields
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/**
 * The progress tab: weekly summary and volume chart, and the e1RM chart and records of a selected exercise.
 *
 * Until the user picks one, the selected exercise is the most recently performed one; if the picked exercise
 * disappears (e.g. its workouts were deleted), the selection falls back to that default again.
 *
 * @param zone Time zone for day and week boundaries, read whenever the flows are (re)started or the state is rebuilt.
 * [clock] gives "today": everything that depends on it is recomputed when the day changes (at midnight while the
 * screen is open, and when the app returns to the foreground, see [foregroundReturns]), not only when the data
 * changes. [locale] is the app language: the displayed exercise names, their order and, through [weekFields], the
 * first day of the week; everything is recomputed when it changes. Tests pass their own values through this internal
 * constructor.
 */
// Injected collaborators plus the time and locale sources tests replace.
@Suppress("LongParameterList")
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ProgressViewModel internal constructor(
    observeOverview: ObserveProgressOverviewUseCase,
    private val observeExerciseProgress: ObserveExerciseProgressUseCase,
    private val clock: Clock,
    foregroundReturns: ForegroundReturns,
    private val zone: () -> ZoneId,
    weekFields: (Locale) -> WeekFields,
    locale: Flow<Locale>,
) : ViewModel() {

    @Inject
    constructor(
        observeOverview: ObserveProgressOverviewUseCase,
        observeExerciseProgress: ObserveExerciseProgressUseCase,
        clock: Clock,
        foregroundReturns: ForegroundReturns,
        appLocale: AppLocale,
    ) : this(
        observeOverview,
        observeExerciseProgress,
        clock,
        foregroundReturns,
        { ZoneId.systemDefault() },
        WeekFields::of,
        appLocale.locale,
    )

    /** `exerciseId == null` means the default exercise. */
    private val selection = MutableStateFlow(ChartSelection(exerciseId = null, range = ProgressRange.THREE_MONTHS))

    /** Today's date: emits when it has changed, checked at midnight and whenever the app returns to the foreground. */
    private val today: Flow<LocalDate> = merge(
        flow {
            while (true) {
                emit(Unit)
                delay(untilNextDay().toMillis())
            }
        },
        foregroundReturns.returns,
    ).map { clock.instant().atZone(zone()).toLocalDate() }.distinctUntilChanged()

    private fun untilNextDay(): Duration {
        val now = clock.instant().atZone(zone())
        return Duration.between(now, now.toLocalDate().plusDays(1).atStartOfDay(now.zone))
    }

    /** The overview together with the locale it was computed for. */
    private val overview: Flow<Pair<ProgressOverview, Locale>> = locale.flatMapLatest { locale ->
        observeOverview(zone(), weekFields(locale)).map { it to locale }
    }

    /**
     * The exercise progress is loaded inside [flatMapLatest], so a new selection (or overview) replaces the previous
     * state only once its progress has loaded: the chart and records never show another exercise's data and the
     * screen does not briefly shrink while loading.
     */
    val uiState: StateFlow<ProgressUiState> = today
        .flatMapLatest { combine(overview, selection, ::Pair) }
        .flatMapLatest { (localized, selection) ->
            val (overview, locale) = localized
            val exerciseId = selection.exerciseId?.takeIf { id -> overview.exercises.any { it.id == id } }
                ?: overview.exercises.firstOrNull()?.id
            val resolved = selection.copy(exerciseId = exerciseId)
            if (exerciseId == null) {
                flowOf(overview.toUiState(resolved, progress = null, locale))
            } else {
                observeExerciseProgress(exerciseId, resolved.range, zone()).map {
                    overview.toUiState(resolved, it, locale)
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ProgressUiState())

    fun onEvent(event: ProgressUiEvent) {
        when (event) {
            is ExerciseSelected -> selection.update { it.copy(exerciseId = event.exerciseId) }
            is RangeSelected -> selection.update { it.copy(range = event.range) }
        }
    }

    /** [progress] is that of [selection]; `null` only if there is no exercise to chart. */
    private fun ProgressOverview.toUiState(
        selection: ChartSelection,
        progress: ExerciseProgress?,
        locale: Locale,
    ): ProgressUiState {
        val zone = zone()
        val collator = Collator.getInstance(locale)
        return ProgressUiState(
            isLoading = false,
            workoutsThisWeek = workoutsThisWeek,
            volumeThisWeekKg = volumeThisWeekKg,
            streakWeeks = streak.weeks,
            streakDaysThisWeek = streak.daysThisWeek,
            streakTargetDays = streak.targetDays,
            weeklyVolumes = weeklyVolumes.map { DatedValue(it.weekStart, it.volumeKg) },
            exercises = exercises.map { ExerciseOption(it.id, it.displayName(locale)) }
                .sortedWith(compareBy(collator) { it.displayName }),
            selectedExerciseId = selection.exerciseId,
            range = selection.range,
            oneRepMaxHistory = progress?.oneRepMaxHistory?.map { it.startedAt.dated(it.oneRepMaxKg, zone) }.orEmpty(),
            records = progress?.records?.toUi(zone),
        )
    }

    private data class ChartSelection(val exerciseId: Long?, val range: ProgressRange)

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}

private fun Instant.dated(valueKg: Double, zone: ZoneId) = DatedValue(atZone(zone).toLocalDate(), valueKg)

private fun RecordValue.toUi(zone: ZoneId) = achievedAt.dated(valueKg, zone)

private fun PersonalRecords.toUi(zone: ZoneId) = ExerciseRecords(
    heaviestWeight = heaviestWeight.toUi(zone),
    estimatedOneRepMax = estimatedOneRepMax.toUi(zone),
    workoutVolume = workoutVolume.toUi(zone),
)
