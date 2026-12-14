package com.efenlbnt.fitnesslog.domain.usecase

import com.efenlbnt.fitnesslog.domain.model.Workout
import com.efenlbnt.fitnesslog.domain.model.WorkoutExercise
import com.efenlbnt.fitnesslog.domain.model.missingFields
import com.efenlbnt.fitnesslog.domain.repository.WorkoutRepository
import javax.inject.Inject

enum class SaveEditedWorkoutResult {
    /** The edited workout was saved. */
    SAVED,

    /** Nothing was saved: no exercise has a set left. The UI can offer to delete the workout instead. */
    NO_SETS,

    /** Nothing was saved: a set lacks a value its exercise type requires (see [missingFields]). */
    MISSING_VALUES,
}

/** Saves the edits of a finished workout (name, note, sets and exercises) at once. */
class SaveEditedWorkoutUseCase @Inject constructor(
    private val repository: WorkoutRepository,
) {
    /**
     * Trims the name and note (blank becomes `null`), drops exercises without sets, renumbers exercises and sets
     * from 0 in list order and marks every set as completed (a finished workout only has completed sets), then
     * saves [workout] with [WorkoutRepository.updateFinishedWorkout].
     */
    suspend operator fun invoke(workout: Workout): SaveEditedWorkoutResult {
        val exercises = workout.exercises.filter { it.sets.isNotEmpty() }
        return when {
            exercises.isEmpty() -> SaveEditedWorkoutResult.NO_SETS

            exercises.any { it.hasMissingValues() } -> SaveEditedWorkoutResult.MISSING_VALUES

            else -> {
                val renumbered = exercises.mapIndexed { exerciseIndex, exercise ->
                    exercise.copy(
                        order = exerciseIndex,
                        sets = exercise.sets.mapIndexed { setIndex, set ->
                            set.copy(order = setIndex, completed = true)
                        },
                    )
                }
                repository.updateFinishedWorkout(
                    workout.copy(
                        name = workout.name.normalized(),
                        note = workout.note.normalized(),
                        exercises = renumbered,
                    ),
                )
                SaveEditedWorkoutResult.SAVED
            }
        }
    }
}

private fun String?.normalized(): String? = this?.trim()?.ifEmpty { null }

private fun WorkoutExercise.hasMissingValues(): Boolean = sets.any { it.missingFields(exercise.type).isNotEmpty() }
