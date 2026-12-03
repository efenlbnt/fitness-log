package com.efenlbnt.fitnesslog.data.local.seed

import android.content.Context
import com.efenlbnt.fitnesslog.domain.model.Equipment
import com.efenlbnt.fitnesslog.domain.model.ExerciseType
import com.efenlbnt.fitnesslog.domain.model.MuscleGroup
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Asset holding the built-in exercise library. */
const val EXERCISES_ASSET = "exercises.json"

/** One built-in exercise as stored in [EXERCISES_ASSET]. Enum values are serialized by name. */
@Serializable
data class SeedExercise(
    val name: String,
    val nameTr: String,
    val muscleGroup: MuscleGroup,
    val equipment: Equipment,
    val type: ExerciseType,
)

/** Reads and parses the built-in exercise library from the app assets. */
fun loadSeedExercises(context: Context): List<SeedExercise> =
    context.assets.open(EXERCISES_ASSET).bufferedReader().use { reader ->
        Json.decodeFromString(reader.readText())
    }
