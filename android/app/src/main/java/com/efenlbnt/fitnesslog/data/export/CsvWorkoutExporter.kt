package com.efenlbnt.fitnesslog.data.export

import android.content.Context
import androidx.core.net.toUri
import com.efenlbnt.fitnesslog.domain.export.writeWorkoutCsv
import com.efenlbnt.fitnesslog.domain.repository.WorkoutExporter
import com.efenlbnt.fitnesslog.domain.repository.WorkoutRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.FileNotFoundException
import java.time.ZoneId
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/** Writes the CSV through the [android.content.ContentResolver], so any Storage Access Framework URI works. */
class CsvWorkoutExporter @Inject constructor(
    @ApplicationContext private val context: Context,
    private val workoutRepository: WorkoutRepository,
) : WorkoutExporter {

    override suspend fun exportCsv(destinationUri: String): Int {
        val workouts = workoutRepository.observeFinishedWorkouts().first()
        val zone = ZoneId.systemDefault()
        val locale = Locale.getDefault()
        return withContext(Dispatchers.IO) {
            // "wt": truncate, so overwriting an existing, longer file leaves no old bytes at the end.
            val stream = context.contentResolver.openOutputStream(destinationUri.toUri(), "wt")
                ?: throw FileNotFoundException("Cannot open $destinationUri")
            stream.bufferedWriter(Charsets.UTF_8).use { writeWorkoutCsv(workouts, zone, locale, it) }
        }
    }
}
