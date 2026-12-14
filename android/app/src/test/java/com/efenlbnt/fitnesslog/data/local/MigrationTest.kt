package com.efenlbnt.fitnesslog.data.local

import android.content.Context
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import java.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), FitnessLogDatabase::class.java)

    @Test
    fun migrate1To2_keepsData_andNewColumnsAreNull() {
        helper.createDatabase(TEST_DB, 1).use(::insertV1Data)

        val db = helper.runMigrationsAndValidate(TEST_DB, 2, true)

        db.query("SELECT started_at, finished_at, note, name FROM workout").use { cursor ->
            cursor.moveToFirst()
            assertEquals(1_000L, cursor.getLong(0))
            assertEquals(2_000L, cursor.getLong(1))
            assertEquals("heavy", cursor.getString(2))
            assertNull(cursor.getString(3))
        }
        db.query("SELECT exercise_id, position, target_reps, rest_sec FROM workout_exercise").use { cursor ->
            cursor.moveToFirst()
            assertEquals(1L, cursor.getLong(0))
            assertEquals(0, cursor.getInt(1))
            assertEquals(true, cursor.isNull(2))
            assertEquals(true, cursor.isNull(3))
        }
        db.query("SELECT weight_kg, reps, completed FROM workout_set").use { cursor ->
            cursor.moveToFirst()
            assertEquals(60.0, cursor.getDouble(0), 0.0)
            assertEquals(8, cursor.getInt(1))
            assertEquals(1, cursor.getInt(2))
        }
        db.query("SELECT r.name, re.target_sets, re.target_reps, re.rest_sec FROM routine r JOIN routine_exercise re")
            .use { cursor ->
                cursor.moveToFirst()
                assertEquals("Push", cursor.getString(0))
                assertEquals(3, cursor.getInt(1))
                assertEquals(10, cursor.getInt(2))
                assertEquals(90, cursor.getInt(3))
            }
        db.close()
    }

    @Test
    fun migrate2To3_keepsData_andHealthSyncQueueIsEmpty() {
        helper.createDatabase(TEST_DB, 2).use(::insertV2Data)

        val db = helper.runMigrationsAndValidate(TEST_DB, 3, true)

        db.query("SELECT started_at, finished_at, note, name FROM workout").use { cursor ->
            cursor.moveToFirst()
            assertEquals(1_000L, cursor.getLong(0))
            assertEquals(2_000L, cursor.getLong(1))
            assertEquals("heavy", cursor.getString(2))
            assertEquals("Push", cursor.getString(3))
        }
        db.query("SELECT target_reps, rest_sec FROM workout_exercise").use { cursor ->
            cursor.moveToFirst()
            assertEquals(8, cursor.getInt(0))
            assertEquals(120, cursor.getInt(1))
        }
        assertEquals(1, db.count("workout_set"))
        assertEquals(1, db.count("routine_exercise"))
        assertEquals(0, db.count("health_sync_queue"))
        db.close()
    }

    @Test
    fun migrate1To3_runsBothMigrations_keepsData_andHealthSyncQueueIsEmpty() {
        helper.createDatabase(TEST_DB, 1).use(::insertV1Data)

        val db = helper.runMigrationsAndValidate(TEST_DB, 3, true)

        db.query("SELECT finished_at, note, name FROM workout").use { cursor ->
            cursor.moveToFirst()
            assertEquals(2_000L, cursor.getLong(0))
            assertEquals("heavy", cursor.getString(1))
            assertNull(cursor.getString(2))
        }
        assertEquals(1, db.count("workout_set"))
        assertEquals(1, db.count("routine_exercise"))
        assertEquals(0, db.count("health_sync_queue"))
        db.close()
    }

    /** Opens a v1 file with the real database class, so Room runs the registered migration itself. */
    @Test
    fun openingV1DatabaseWithRoom_migratesAndReadsThroughDaos() = runTest {
        helper.createDatabase(TEST_DB, 1).use(::insertV1Data)

        val database = Room
            .databaseBuilder(
                ApplicationProvider.getApplicationContext<Context>(),
                FitnessLogDatabase::class.java,
                TEST_DB,
            )
            .allowMainThreadQueries()
            .build()
        try {
            val workout = database.workoutDao().observeFinished().first().single()
            assertEquals(Instant.ofEpochMilli(2_000), workout.workout.finishedAt)
            assertNull(workout.workout.name)
            val workoutExercise = workout.exercises.single()
            assertEquals("Bench Press", workoutExercise.exercise.name)
            assertNull(workoutExercise.workoutExercise.targetReps)
            assertNull(workoutExercise.workoutExercise.restSec)
            assertEquals(listOf(60.0), workoutExercise.sets.map { it.weightKg })
            val routine = database.routineDao().observeAll().first().single()
            assertEquals("Push", routine.routine.name)
            assertEquals(listOf(3), routine.exercises.map { it.routineExercise.targetSets })
        } finally {
            database.close()
        }
    }

    /** Inserts one row per table with raw SQL matching the v1 schema (`schemas/.../1.json`). */
    private fun insertV1Data(db: SupportSQLiteDatabase) {
        db.execSQL(
            "INSERT INTO exercise (id, name, name_tr, muscle_group, equipment, type, is_custom, is_archived) " +
                "VALUES (1, 'Bench Press', 'Bench Press TR', 'CHEST', 'BARBELL', 'WEIGHT_REPS', 0, 0)",
        )
        db.execSQL("INSERT INTO workout (id, started_at, finished_at, note) VALUES (1, 1000, 2000, 'heavy')")
        db.execSQL("INSERT INTO workout_exercise (id, workout_id, exercise_id, position) VALUES (1, 1, 1, 0)")
        db.execSQL(
            "INSERT INTO workout_set " +
                "(id, workout_exercise_id, position, weight_kg, reps, duration_sec, rpe, completed) " +
                "VALUES (1, 1, 0, 60.0, 8, NULL, NULL, 1)",
        )
        db.execSQL("INSERT INTO routine (id, name, note) VALUES (1, 'Push', NULL)")
        db.execSQL(
            "INSERT INTO routine_exercise " +
                "(id, routine_id, exercise_id, position, target_sets, target_reps, rest_sec) " +
                "VALUES (1, 1, 1, 0, 3, 10, 90)",
        )
    }

    /** Inserts one row per table with raw SQL matching the v2 schema (`schemas/.../2.json`). */
    private fun insertV2Data(db: SupportSQLiteDatabase) {
        db.execSQL(
            "INSERT INTO exercise (id, name, name_tr, muscle_group, equipment, type, is_custom, is_archived) " +
                "VALUES (1, 'Bench Press', 'Bench Press TR', 'CHEST', 'BARBELL', 'WEIGHT_REPS', 0, 0)",
        )
        db.execSQL(
            "INSERT INTO workout (id, started_at, finished_at, note, name) VALUES (1, 1000, 2000, 'heavy', 'Push')",
        )
        db.execSQL(
            "INSERT INTO workout_exercise (id, workout_id, exercise_id, position, target_reps, rest_sec) " +
                "VALUES (1, 1, 1, 0, 8, 120)",
        )
        db.execSQL(
            "INSERT INTO workout_set " +
                "(id, workout_exercise_id, position, weight_kg, reps, duration_sec, rpe, completed) " +
                "VALUES (1, 1, 0, 60.0, 8, NULL, NULL, 1)",
        )
        db.execSQL("INSERT INTO routine (id, name, note) VALUES (1, 'Push', NULL)")
        db.execSQL(
            "INSERT INTO routine_exercise " +
                "(id, routine_id, exercise_id, position, target_sets, target_reps, rest_sec) " +
                "VALUES (1, 1, 1, 0, 3, 10, 90)",
        )
    }

    private fun SupportSQLiteDatabase.count(table: String): Int = query("SELECT COUNT(*) FROM $table").use { cursor ->
        cursor.moveToFirst()
        cursor.getInt(0)
    }

    private companion object {
        const val TEST_DB = "migration-test.db"
    }
}
