package com.efenlbnt.fitnesslog.domain.model

/**
 * The in-progress [workout] together with "previous" hints for its exercises.
 *
 * @property previousSets Exercise id → completed sets of that exercise from the last finished workout that has
 * any, in set order (see [com.efenlbnt.fitnesslog.domain.repository.WorkoutRepository.observePreviousSets]).
 * Exercises without history are absent.
 */
data class ActiveWorkout(
    val workout: Workout,
    val previousSets: Map<Long, List<WorkoutSet>>,
) {
    /**
     * The previous workout's completed set at the same index as the set at [setIndex] (its index in
     * [WorkoutExercise.sets], starting at 0, not [WorkoutSet.order]) of an exercise with [exerciseId], or `null`.
     * Meant for a "previous" column; for placeholders and completing a set use [hintFor].
     */
    fun previousSet(exerciseId: Long, setIndex: Int): WorkoutSet? = previousSets[exerciseId]?.getOrNull(setIndex)

    /**
     * The hint for the set at [setIndex] of [workoutExercise]: shown as placeholder in its empty fields and
     * used to fill them when the set is completed. It is [previousSet] if there is one, otherwise the set right
     * above in this workout with the values entered there (completed or not, used as they are, even if empty).
     */
    fun hintFor(workoutExercise: WorkoutExercise, setIndex: Int): WorkoutSet? =
        previousSet(workoutExercise.exercise.id, setIndex) ?: workoutExercise.sets.getOrNull(setIndex - 1)
}
