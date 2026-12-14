package com.efenlbnt.fitnesslog.data.local.seed

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.efenlbnt.fitnesslog.domain.model.MuscleGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SeedExerciseTest {

    private val exercises = loadSeedExercises(ApplicationProvider.getApplicationContext<Context>())

    @Test
    fun hasBetween50And70Exercises() {
        assertTrue("count = ${exercises.size}", exercises.size in 50..70)
    }

    @Test
    fun englishNamesAreUnique() {
        val duplicates = exercises.groupBy { it.name }.filterValues { it.size > 1 }.keys
        assertEquals(emptySet<String>(), duplicates)
    }

    @Test
    fun everyExerciseHasTurkishName() {
        assertEquals(emptyList<String>(), exercises.filter { it.nameTr.isBlank() }.map { it.name })
    }

    @Test
    fun coversEveryMuscleGroup() {
        assertEquals(MuscleGroup.entries.toSet(), exercises.map { it.muscleGroup }.toSet())
    }
}
