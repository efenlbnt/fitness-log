package com.efenlbnt.fitnesslog.data.export

import android.app.Application
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.efenlbnt.fitnesslog.domain.export.WORKOUT_CSV_HEADER
import com.efenlbnt.fitnesslog.domain.model.Equipment
import com.efenlbnt.fitnesslog.domain.model.Exercise
import com.efenlbnt.fitnesslog.domain.model.ExerciseType
import com.efenlbnt.fitnesslog.domain.model.MuscleGroup
import com.efenlbnt.fitnesslog.domain.model.Workout
import com.efenlbnt.fitnesslog.domain.model.WorkoutExercise
import com.efenlbnt.fitnesslog.domain.model.WorkoutSet
import com.efenlbnt.fitnesslog.fake.FakeWorkoutRepository
import java.time.Instant
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Writes through the real [android.content.ContentResolver] (Robolectric) to a `file://` URI. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class CsvWorkoutExporterTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val context = ApplicationProvider.getApplicationContext<Application>()

    private val custom = Exercise(
        id = 1,
        name = "Şınav ğüİı",
        muscleGroup = MuscleGroup.CHEST,
        equipment = Equipment.BODYWEIGHT,
        type = ExerciseType.BODYWEIGHT_REPS,
        isCustom = true,
    )

    private fun workout(id: Long, completed: Boolean = true) = Workout(
        id = id,
        startedAt = Instant.parse("2026-12-01T15:00:00Z").plusSeconds(id * 86_400),
        finishedAt = Instant.parse("2026-12-01T16:00:00Z").plusSeconds(id * 86_400),
        note = "Çok iyi",
        exercises = listOf(
            WorkoutExercise(
                exercise = custom,
                order = 0,
                sets = listOf(WorkoutSet(order = 0, reps = 12, completed = completed)),
            ),
        ),
    )

    private fun exporter(vararg workouts: Workout) =
        CsvWorkoutExporter(context, FakeWorkoutRepository(workouts = workouts.toList()))

    @Test
    fun writesUtf8WithBom_andReturnsTheNumberOfWrittenWorkouts() = runTest {
        val file = folder.newFile("export.csv")

        val count = exporter(workout(1), workout(2), workout(3, completed = false))
            .exportCsv(Uri.fromFile(file).toString())

        val bytes = file.readBytes()
        assertEquals(2, count)
        assertArrayEquals(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()), bytes.copyOfRange(0, 3))
        val text = bytes.toString(Charsets.UTF_8)
        assertTrue(text.startsWith("\uFEFFworkout_id,"))
        assertTrue(text.contains(",Çok iyi,Şınav ğüİı,BODYWEIGHT_REPS,1,,12,,\r\n"))
        assertEquals(3, text.split("\r\n").size - 1)
    }

    @Test
    fun existingLongerFile_isTruncated() = runTest {
        val file = folder.newFile("export.csv")
        file.writeText("x".repeat(10_000))

        val count = exporter().exportCsv(Uri.fromFile(file).toString())

        assertEquals(0, count)
        assertEquals(
            "\uFEFF" + WORKOUT_CSV_HEADER.joinToString(",") + "\r\n",
            file.readText(Charsets.UTF_8),
        )
    }
}
