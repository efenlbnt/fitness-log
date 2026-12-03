package com.efenlbnt.fitnesslog.ui.exercises

import com.efenlbnt.fitnesslog.domain.model.Exercise
import com.efenlbnt.fitnesslog.domain.model.MuscleGroup
import java.text.Collator
import java.util.Locale

private const val TURKISH = "tr"

/**
 * Normalizes text for search and duplicate-name checks: trims, folds case and treats the Turkish
 * `İ`/`ı` and the Latin `I`/`i` as the same letter, so e.g. "incline" matches "İncline" and "ıs" matches "Is"
 * regardless of the device language.
 */
internal fun String.normalizeForSearch(): String = trim()
    .replace('İ', 'i')
    .replace('I', 'i')
    .replace('ı', 'i')
    .lowercase(Locale.ROOT)

/** Name shown in the app language: Turkish shows `nameTr ?: name`, any other language shows `name`. */
internal fun Exercise.displayName(locale: Locale): String = if (locale.language == TURKISH) nameTr ?: name else name

/**
 * Filters by [muscleGroup] (all if `null`) AND [query], then groups in [MuscleGroup] order. Within a group,
 * exercises are sorted by [displayName] with a [Collator] for [locale].
 */
internal fun List<Exercise>.toGroups(query: String, muscleGroup: MuscleGroup?, locale: Locale): List<ExerciseGroup> {
    val normalizedQuery = query.normalizeForSearch()
    val collator = Collator.getInstance(locale)
    val byMuscleGroup = filter { muscleGroup == null || it.muscleGroup == muscleGroup }
        .filter { it.matches(normalizedQuery) }
        .groupBy { it.muscleGroup }
    return MuscleGroup.entries.mapNotNull { group ->
        byMuscleGroup[group]?.let { exercises ->
            ExerciseGroup(
                muscleGroup = group,
                exercises = exercises
                    .map { it.toListItem(locale) }
                    .sortedWith(compareBy(collator) { it.displayName }),
            )
        }
    }
}

/** Searches both names; [normalizedQuery] must already be normalized. An empty query matches everything. */
private fun Exercise.matches(normalizedQuery: String): Boolean = normalizedQuery.isEmpty() ||
    name.normalizeForSearch().contains(normalizedQuery) ||
    nameTr?.normalizeForSearch()?.contains(normalizedQuery) == true

private fun Exercise.toListItem(locale: Locale) = ExerciseListItem(
    id = id,
    displayName = displayName(locale),
    equipment = equipment,
    isCustom = isCustom,
)
