package com.efenlbnt.fitnesslog.domain.repository

/** Exports workout history to a file the user picked. */
interface WorkoutExporter {

    /**
     * Writes all finished workouts as CSV (see [com.efenlbnt.fitnesslog.domain.export.writeWorkoutCsv]) to
     * [destinationUri], replacing its content. Dates, times and exercise names use the device zone and app language
     * at the time of the call.
     *
     * @param destinationUri A writable content URI, e.g. from the Storage Access Framework's `CreateDocument`.
     * @return Number of workouts written; 0 writes only the header.
     * @throws Exception if the destination cannot be opened or written (the exception type is not specified).
     */
    suspend fun exportCsv(destinationUri: String): Int
}
