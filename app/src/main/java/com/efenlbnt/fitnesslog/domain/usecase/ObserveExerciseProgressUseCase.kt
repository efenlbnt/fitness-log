package com.efenlbnt.fitnesslog.domain.usecase

import com.efenlbnt.fitnesslog.domain.model.OneRepMaxPoint
import com.efenlbnt.fitnesslog.domain.model.PersonalRecords
import com.efenlbnt.fitnesslog.domain.model.ProgressRange
import com.efenlbnt.fitnesslog.domain.model.inRange
import com.efenlbnt.fitnesslog.domain.model.oneRepMaxHistory
import com.efenlbnt.fitnesslog.domain.model.personalRecords
import com.efenlbnt.fitnesslog.domain.repository.WorkoutRepository
import java.time.Clock
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Progress of one exercise.
 *
 * @property oneRepMaxHistory e1RM per workout within the requested range, oldest first; empty if none.
 * @property records All-time records (not limited to the range); `null` if the exercise has no scoring set.
 */
data class ExerciseProgress(
    val oneRepMaxHistory: List<OneRepMaxPoint>,
    val records: PersonalRecords?,
)

/**
 * Observes the [ExerciseProgress] of one exercise, recomputed whenever finished workouts change.
 *
 * Computed in memory from all finished workouts, like [ObserveProgressOverviewUseCase] (cheap at personal scale).
 */
class ObserveExerciseProgressUseCase @Inject constructor(
    private val repository: WorkoutRepository,
    private val clock: Clock,
) {
    /** @param zone Zone in which the range starts at midnight, e.g. `ZoneId.systemDefault()`. */
    operator fun invoke(exerciseId: Long, range: ProgressRange, zone: ZoneId): Flow<ExerciseProgress> =
        repository.observeFinishedWorkouts().map { workouts ->
            val today = clock.instant().atZone(zone).toLocalDate()
            ExerciseProgress(
                oneRepMaxHistory = oneRepMaxHistory(workouts, exerciseId).inRange(range, today, zone),
                records = personalRecords(workouts)[exerciseId],
            )
        }
}
