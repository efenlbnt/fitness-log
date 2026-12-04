package com.efenlbnt.fitnesslog.domain.usecase

import com.efenlbnt.fitnesslog.domain.model.DEFAULT_REST_SEC
import com.efenlbnt.fitnesslog.domain.model.ExerciseType
import com.efenlbnt.fitnesslog.domain.model.WorkoutSet
import com.efenlbnt.fitnesslog.domain.repository.RestTimer
import com.efenlbnt.fitnesslog.domain.repository.WorkoutRepository
import javax.inject.Inject

/** A value of a set that the exercise type requires. */
enum class SetField {
    WEIGHT,
    REPS,
    DURATION,
}

sealed interface CompleteSetResult {
    /** [set] is the completed set with the values to save (including ones taken from the hint). */
    data class Completed(val set: WorkoutSet) : CompleteSetResult

    /** Nothing was saved because [fields] are empty and the hint could not fill them. */
    data class MissingValues(val fields: Set<SetField>) : CompleteSetResult
}

/**
 * Marks a set as completed and starts the rest timer.
 *
 * Empty fields used by the exercise type are taken from [invoke]'s `previous` hint, i.e. a completed set saves
 * exactly what the UI shows (typed values, otherwise the hint as placeholder). Required fields:
 * [ExerciseType.WEIGHT_REPS] weight + reps, [ExerciseType.BODYWEIGHT_REPS] reps (weight is optional added
 * weight), [ExerciseType.DURATION] duration. Fields not used by the type are left as they are.
 *
 * Un-completing a set has no rules: save it with `completed = false` through the repository.
 */
class CompleteSetUseCase @Inject constructor(
    private val repository: WorkoutRepository,
    private val restTimer: RestTimer,
) {
    /** [prepare]s the set and, if it is complete, [save]s it with [restSec]. */
    suspend operator fun invoke(
        set: WorkoutSet,
        type: ExerciseType,
        previous: WorkoutSet?,
        restSec: Int?,
    ): CompleteSetResult = prepare(set, type, previous).also { result ->
        if (result is CompleteSetResult.Completed) save(result.set, restSec)
    }

    /**
     * Fills the empty fields of [set] from [previous] and checks the required ones, without saving anything.
     * Lets a caller update its own state right away and [save] later.
     *
     * @param set The set with the values currently entered in the UI (may be newer than the stored ones).
     * @param type Type of the set's exercise.
     * @param previous Hint for this set, see [com.efenlbnt.fitnesslog.domain.model.ActiveWorkout.hintFor].
     */
    fun prepare(set: WorkoutSet, type: ExerciseType, previous: WorkoutSet?): CompleteSetResult {
        val filled = if (previous == null) set else set.fillFrom(previous, type)
        val missing = filled.missingFields(type)
        return if (missing.isEmpty()) {
            CompleteSetResult.Completed(filled.copy(completed = true))
        } else {
            CompleteSetResult.MissingValues(missing)
        }
    }

    /**
     * Saves [completed] (the set of a [CompleteSetResult.Completed] from [prepare]) and starts the rest timer.
     *
     * @param restSec Rest time of the set's exercise ([com.efenlbnt.fitnesslog.domain.model.WorkoutExercise.restSec]);
     * `null` uses [DEFAULT_REST_SEC]. `0` means no rest: a running timer is stopped instead.
     */
    suspend fun save(completed: WorkoutSet, restSec: Int?) {
        repository.updateSet(completed)
        val rest = restSec ?: DEFAULT_REST_SEC
        if (rest > 0) restTimer.start(rest) else restTimer.skip()
    }
}

private fun WorkoutSet.fillFrom(previous: WorkoutSet, type: ExerciseType): WorkoutSet = when (type) {
    ExerciseType.WEIGHT_REPS, ExerciseType.BODYWEIGHT_REPS ->
        copy(weightKg = weightKg ?: previous.weightKg, reps = reps ?: previous.reps)

    ExerciseType.DURATION -> copy(durationSec = durationSec ?: previous.durationSec)
}

private fun WorkoutSet.missingFields(type: ExerciseType): Set<SetField> = buildSet {
    when (type) {
        ExerciseType.WEIGHT_REPS -> {
            if (weightKg == null) add(SetField.WEIGHT)
            if (reps == null) add(SetField.REPS)
        }

        ExerciseType.BODYWEIGHT_REPS -> if (reps == null) add(SetField.REPS)

        ExerciseType.DURATION -> if (durationSec == null) add(SetField.DURATION)
    }
}
