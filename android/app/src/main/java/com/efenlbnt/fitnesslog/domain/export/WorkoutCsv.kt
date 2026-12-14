package com.efenlbnt.fitnesslog.domain.export

import com.efenlbnt.fitnesslog.domain.model.Workout
import com.efenlbnt.fitnesslog.domain.model.displayName
import com.efenlbnt.fitnesslog.domain.model.duration
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/*
 * Workout export as CSV that opens correctly in Excel and Google Sheets: UTF-8 with BOM, "," separator, CRLF line
 * endings, RFC 4180 quoting. One row per completed set of a finished workout. Weights are always kg.
 */

/** MIME type of the file written by [writeWorkoutCsv]. */
const val WORKOUT_CSV_MIME_TYPE = "text/csv"

/** Fixed English header; columns never depend on the app language. */
val WORKOUT_CSV_HEADER = listOf(
    "workout_id",
    "date",
    "start_time",
    "end_time",
    "duration_min",
    "workout_name",
    "workout_note",
    "exercise",
    "exercise_type",
    "set_number",
    "weight_kg",
    "reps",
    "duration_sec",
    "rpe",
)

/** Suggested file name for an export made on [date], e.g. `fitness-log-2026-12-05.csv`. */
fun workoutCsvFileName(date: LocalDate): String = "fitness-log-$date.csv"

/**
 * Writes the CSV of [workouts] to [out], starting with the BOM (`U+FEFF`) and the [WORKOUT_CSV_HEADER] row; encode
 * [out] as UTF-8. Only finished workouts and their completed sets are written, workouts oldest [Workout.startedAt]
 * first, then in exercise and set order.
 *
 * - `date`, `start_time`, `end_time` are local in [zone] (`yyyy-MM-dd`, `HH:mm`); `duration_min` is whole minutes.
 * - `exercise` is the [com.efenlbnt.fitnesslog.domain.model.displayName] in the app language [locale].
 * - `set_number` counts the completed sets of the exercise from 1.
 * - Numbers use `.` as decimal separator without grouping; weights and RPE have at most 3 decimals, without trailing
 *   zeros. Missing values are empty cells.
 * - Text cells starting with `=`, `+`, `-`, `@`, tab or CR get a leading `'` so spreadsheets do not run them as
 *   formulas.
 *
 * @return Number of workouts written (finished workouts with at least one completed set).
 */
fun writeWorkoutCsv(workouts: List<Workout>, zone: ZoneId, locale: Locale, out: Appendable): Int {
    out.append(BOM)
    out.appendRow(WORKOUT_CSV_HEADER)
    var written = 0
    // Ties on the start are broken by id, so the output does not depend on the input order.
    val ordered = workouts.filter { it.finishedAt != null }.sortedWith(compareBy({ it.startedAt }, { it.id }))
    ordered.forEach { workout ->
        val workoutCells = workout.cells(zone)
        var hasRows = false
        workout.exercises.forEach { workoutExercise ->
            val exerciseCells = listOf(
                textCell(workoutExercise.exercise.displayName(locale)),
                textCell(workoutExercise.exercise.type.name),
            )
            workoutExercise.sets.filter { it.completed }.forEachIndexed { index, set ->
                val setCells = listOf(
                    (index + 1).toString(),
                    set.weightKg?.let(::decimalCell).orEmpty(),
                    set.reps?.toString().orEmpty(),
                    set.durationSec?.toString().orEmpty(),
                    set.rpe?.let(::decimalCell).orEmpty(),
                )
                out.appendRow(workoutCells + exerciseCells + setCells)
                hasRows = true
            }
        }
        if (hasRows) written++
    }
    return written
}

private const val BOM = '\uFEFF'
private const val LINE_END = "\r\n"
private const val MAX_DECIMALS = 3
private val DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.ROOT)
private val TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)
private val FORMULA_STARTS = charArrayOf('=', '+', '-', '@', '\t', '\r')
private val QUOTE_TRIGGERS = charArrayOf(',', '"', '\r', '\n')

private fun Appendable.appendRow(cells: List<String>) {
    cells.forEachIndexed { index, cell ->
        if (index > 0) append(',')
        append(cell)
    }
    append(LINE_END)
}

/** Cells shared by every row of a finished workout. */
private fun Workout.cells(zone: ZoneId): List<String> {
    val start = startedAt.atZone(zone)
    return listOf(
        id.toString(),
        DATE_FORMAT.format(start),
        TIME_FORMAT.format(start),
        finishedAt?.let { TIME_FORMAT.format(it.atZone(zone)) }.orEmpty(),
        duration?.toMinutes()?.coerceAtLeast(0)?.toString().orEmpty(),
        name?.let(::textCell).orEmpty(),
        note?.let(::textCell).orEmpty(),
    )
}

/** Text cell: formula guard, then RFC 4180 quoting (quoted if it contains `,`, `"`, CR or LF; quotes doubled). */
private fun textCell(value: String): String {
    val guarded = if (value.isNotEmpty() && value[0] in FORMULA_STARTS) "'$value" else value
    return if (guarded.indexOfAny(QUOTE_TRIGGERS) >= 0) "\"${guarded.replace("\"", "\"\"")}\"" else guarded
}

/** At most [MAX_DECIMALS] decimals (half up), no trailing zeros, `.` separator, no exponent. */
private fun decimalCell(value: Double): String =
    BigDecimal.valueOf(value).setScale(MAX_DECIMALS, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
