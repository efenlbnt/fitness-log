package com.efenlbnt.fitnesslog.data.local.seed

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Inserts the built-in exercise library when the database file is first created.
 *
 * Room calls [onCreate] only once per database file, so the library is never inserted twice.
 */
class ExerciseSeedCallback(private val context: Context) : RoomDatabase.Callback() {

    override fun onCreate(db: SupportSQLiteDatabase) {
        val exercises = loadSeedExercises(context)
        db.beginTransaction()
        try {
            exercises.forEach { db.insert("exercise", SQLiteDatabase.CONFLICT_ABORT, it.toContentValues()) }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    private fun SeedExercise.toContentValues() = ContentValues().apply {
        put("name", name)
        put("name_tr", nameTr)
        put("muscle_group", muscleGroup.name)
        put("equipment", equipment.name)
        put("type", type.name)
        put("is_custom", 0)
        put("is_archived", 0)
    }
}
