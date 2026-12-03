package com.efenlbnt.fitnesslog.data.local.dao

import com.efenlbnt.fitnesslog.data.local.FitnessLogDatabase
import com.efenlbnt.fitnesslog.data.local.count
import com.efenlbnt.fitnesslog.data.local.entity.RoutineEntity
import com.efenlbnt.fitnesslog.data.local.exerciseEntity
import com.efenlbnt.fitnesslog.data.local.inMemoryDatabase
import com.efenlbnt.fitnesslog.data.local.routineExerciseEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RoutineDaoTest {

    private lateinit var db: FitnessLogDatabase
    private lateinit var dao: RoutineDao
    private var benchId = 0L
    private var squatId = 0L
    private var rowId = 0L

    @Before
    fun setUp() = runTest {
        db = inMemoryDatabase()
        dao = db.routineDao()
        benchId = db.exerciseDao().insert(exerciseEntity("Bench Press"))
        squatId = db.exerciseDao().insert(exerciseEntity("Squat"))
        rowId = db.exerciseDao().insert(exerciseEntity("Row"))
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun saveRoutine_newRoutine_insertsRoutineAndExercises() = runTest {
        val id = dao.saveRoutine(
            RoutineEntity(name = "Push", note = "heavy"),
            listOf(
                routineExerciseEntity(exerciseId = benchId, order = 0, targetSets = 5),
                routineExerciseEntity(exerciseId = squatId, order = 1, targetSets = 3),
            ),
        )

        val saved = dao.observeById(id).first()!!
        assertEquals("Push", saved.routine.name)
        assertEquals("heavy", saved.routine.note)
        assertEquals(
            listOf(Triple(0, "Bench Press", 5), Triple(1, "Squat", 3)),
            saved.exercises.sortedBy { it.routineExercise.order }
                .map { Triple(it.routineExercise.order, it.exercise.name, it.routineExercise.targetSets) },
        )
    }

    @Test
    fun saveRoutine_existingRoutine_updatesRoutineAndReplacesExercises() = runTest {
        val id = dao.saveRoutine(
            RoutineEntity(name = "Push", note = null),
            listOf(
                routineExerciseEntity(exerciseId = benchId, order = 0),
                routineExerciseEntity(exerciseId = squatId, order = 1),
            ),
        )

        val returnedId = dao.saveRoutine(
            RoutineEntity(id = id, name = "Pull", note = "v2"),
            listOf(routineExerciseEntity(exerciseId = rowId, order = 0)),
        )

        assertEquals(id, returnedId)
        val saved = dao.observeById(id).first()!!
        assertEquals("Pull", saved.routine.name)
        assertEquals("v2", saved.routine.note)
        assertEquals(listOf("Row"), saved.exercises.map { it.exercise.name })
        assertEquals(1, db.count("routine"))
        assertEquals(1, db.count("routine_exercise"))
    }

    @Test
    fun observeAll_isSortedByNameIgnoringCase() = runTest {
        dao.saveRoutine(RoutineEntity(name = "push", note = null), emptyList())
        dao.saveRoutine(RoutineEntity(name = "Legs", note = null), emptyList())
        dao.saveRoutine(RoutineEntity(name = "Arms", note = null), emptyList())

        assertEquals(listOf("Arms", "Legs", "push"), dao.observeAll().first().map { it.routine.name })
    }

    @Test
    fun deleteById_cascadesToRoutineExercises_butKeepsExercises() = runTest {
        val deleted = dao.saveRoutine(
            RoutineEntity(name = "Push", note = null),
            listOf(
                routineExerciseEntity(exerciseId = benchId, order = 0),
                routineExerciseEntity(exerciseId = squatId, order = 1),
            ),
        )
        val kept = dao.saveRoutine(
            RoutineEntity(name = "Pull", note = null),
            listOf(routineExerciseEntity(exerciseId = rowId, order = 0)),
        )

        dao.deleteById(deleted)

        assertNull(dao.observeById(deleted).first())
        assertEquals(0, db.count("routine_exercise", "routine_id = $deleted"))
        assertEquals(1, db.count("routine_exercise", "routine_id = $kept"))
        assertEquals(3, db.count("exercise"))
    }
}
