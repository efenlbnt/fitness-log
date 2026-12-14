package com.efenlbnt.fitnesslog.data.local.seed

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.efenlbnt.fitnesslog.data.local.FitnessLogDatabase
import com.efenlbnt.fitnesslog.data.local.count
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ExerciseSeedCallbackTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val seedCount = loadSeedExercises(context).size

    @Before
    fun setUp() {
        context.deleteDatabase(DB_NAME)
    }

    @After
    fun tearDown() {
        context.deleteDatabase(DB_NAME)
    }

    private fun openDatabase(): FitnessLogDatabase = Room
        .databaseBuilder(context, FitnessLogDatabase::class.java, DB_NAME)
        .addCallback(ExerciseSeedCallback(context))
        .allowMainThreadQueries()
        .build()

    @Test
    fun firstOpen_insertsAllSeedExercisesAsBuiltIn() {
        val db = openDatabase()

        assertEquals(seedCount, db.count("exercise"))
        assertEquals(seedCount, db.count("exercise", "is_custom = 0 AND is_archived = 0"))
        db.close()
    }

    @Test
    fun reopeningSameFile_doesNotInsertAgain() {
        openDatabase().apply {
            assertEquals(seedCount, count("exercise"))
            close()
        }

        val reopened = openDatabase()

        assertEquals(seedCount, reopened.count("exercise"))
        reopened.close()
    }

    private companion object {
        const val DB_NAME = "seed-test.db"
    }
}
