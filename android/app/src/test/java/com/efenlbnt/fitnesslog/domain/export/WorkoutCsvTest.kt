package com.efenlbnt.fitnesslog.domain.export

import com.efenlbnt.fitnesslog.domain.model.Exercise
import com.efenlbnt.fitnesslog.domain.model.Workout
import com.efenlbnt.fitnesslog.domain.model.WorkoutExercise
import com.efenlbnt.fitnesslog.domain.model.WorkoutSet
import com.efenlbnt.fitnesslog.domain.usecase.bench
import com.efenlbnt.fitnesslog.domain.usecase.plank
import com.efenlbnt.fitnesslog.domain.usecase.pullUp
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutCsvTest {

    private val istanbul = ZoneId.of("Europe/Istanbul")
    private val header = WORKOUT_CSV_HEADER.joinToString(",")

    private fun csv(workouts: List<Workout>, locale: Locale = Locale.ENGLISH): Pair<String, Int> {
        val out = StringBuilder()
        val count = writeWorkoutCsv(workouts, istanbul, locale, out)
        return out.toString() to count
    }

    @Test
    fun writesBomHeaderAndOneCrlfRowPerCompletedSet_oldestWorkoutFirst() {
        val older = Workout(
            id = 7,
            startedAt = Instant.parse("2026-12-01T15:00:00Z"),
            finishedAt = Instant.parse("2026-12-01T16:05:30Z"),
            name = "Push, heavy",
            note = "=1+1 \"fast\"",
            exercises = listOf(
                WorkoutExercise(
                    exercise = bench.copy(nameTr = "Bench Press TR"),
                    order = 0,
                    sets = listOf(
                        WorkoutSet(order = 0, weightKg = 82.5, reps = 5, rpe = 8.0, completed = true),
                        WorkoutSet(order = 1, weightKg = 85.0, reps = 3, completed = false),
                        WorkoutSet(order = 2, weightKg = 1.23456, reps = 1, completed = true),
                    ),
                ),
                WorkoutExercise(
                    exercise = plank,
                    order = 1,
                    sets = listOf(WorkoutSet(order = 0, durationSec = 60, completed = true)),
                ),
            ),
        )
        val newer = Workout(
            id = 9,
            startedAt = Instant.parse("2026-12-03T05:00:00Z"),
            finishedAt = Instant.parse("2026-12-03T05:30:00Z"),
            exercises = listOf(
                WorkoutExercise(
                    exercise = bench,
                    order = 0,
                    sets = listOf(WorkoutSet(order = 0, weightKg = 100.0, reps = 1, completed = true)),
                ),
            ),
        )
        val inProgress = newer.copy(id = 10, finishedAt = null)

        val (text, count) = csv(listOf(newer, inProgress, older), Locale.forLanguageTag("tr-TR"))

        // Name quoted for the comma; note guarded against formulas, then quoted with doubled quotes.
        val olderCells = "7,2026-12-01,18:00,19:05,65,\"Push, heavy\",\"'=1+1 \"\"fast\"\"\""
        assertEquals(
            "\uFEFF$header\r\n" +
                "$olderCells,Bench Press TR,WEIGHT_REPS,1,82.5,5,,8\r\n" +
                "$olderCells,Bench Press TR,WEIGHT_REPS,2,1.235,1,,\r\n" +
                "$olderCells,Plank,DURATION,1,,,60,\r\n" +
                "9,2026-12-03,08:00,08:30,30,,,Bench Press,WEIGHT_REPS,1,100,1,,\r\n",
            text,
        )
        assertEquals(2, count)
    }

    @Test
    fun nonTurkishLocale_usesTheEnglishName_andMinusOrAtIsGuarded() {
        val workout = Workout(
            id = 1,
            startedAt = Instant.parse("2026-12-01T15:00:00Z"),
            finishedAt = Instant.parse("2026-12-01T16:00:00Z"),
            note = "-tired\nbut ok",
            name = "@home",
            exercises = listOf(
                WorkoutExercise(
                    exercise = bench.copy(nameTr = "Bench Press TR"),
                    order = 0,
                    sets = listOf(WorkoutSet(order = 0, weightKg = 0.0, reps = 10, completed = true)),
                ),
            ),
        )

        val row = csv(listOf(workout)).first.split("\r\n")[1]

        assertEquals("1,2026-12-01,18:00,19:00,60,'@home,\"'-tired\nbut ok\",Bench Press,WEIGHT_REPS,1,0,10,,", row)
    }

    @Test
    fun withoutWorkouts_writesOnlyTheHeader() {
        assertEquals("\uFEFF$header\r\n" to 0, csv(emptyList()))
    }

    // Helpers for the tests below: one finished workout on 2026-12-01, 18:00–19:00 in Istanbul.

    private val start = Instant.parse("2026-12-01T15:00:00Z")

    private fun finished(
        id: Long = 1,
        name: String? = null,
        startedAt: Instant = start,
        finishedAt: Instant = startedAt.plusSeconds(3_600),
        exercises: List<WorkoutExercise> = listOf(performed(set(weightKg = 50.0, reps = 5))),
    ) = Workout(id, startedAt, finishedAt, name = name, exercises = exercises)

    private fun performed(vararg sets: WorkoutSet, exercise: Exercise = bench) =
        WorkoutExercise(exercise = exercise, order = 0, sets = sets.toList())

    private fun set(weightKg: Double? = null, reps: Int? = null, rpe: Double? = null, completed: Boolean = true) =
        WorkoutSet(order = 0, weightKg = weightKg, reps = reps, rpe = rpe, completed = completed)

    private fun rows(vararg workouts: Workout, locale: Locale = Locale.ENGLISH): List<String> =
        csv(workouts.toList(), locale).first.removeSuffix("\r\n").split("\r\n").drop(1)

    /** The single data row's cells after the shared workout cells (exercise … rpe), split naively. */
    private fun setCells(weightKg: Double? = null, rpe: Double? = null): String =
        rows(finished(exercises = listOf(performed(set(weightKg = weightKg, reps = 1, rpe = rpe))))).single()
            .substringAfter(",Bench Press,WEIGHT_REPS,1,")

    @Test
    fun header_isExactlyTheDocumentedColumns() {
        val text = csv(emptyList()).first

        assertEquals(
            "\uFEFFworkout_id,date,start_time,end_time,duration_min,workout_name,workout_note,exercise,exercise_type," +
                "set_number,weight_kg,reps,duration_sec,rpe\r\n",
            text,
        )
    }

    @Test
    fun everyLineEndsWithCrlf_andThereIsNoBareLf() {
        val text = csv(listOf(finished(id = 1), finished(id = 2, startedAt = start.plusSeconds(86_400)))).first

        assertTrue(text.endsWith("\r\n"))
        assertEquals(3, text.split("\r\n").size - 1)
        assertFalse(text.replace("\r\n", "").contains('\n'))
        assertFalse(text.replace("\r\n", "").contains('\r'))
    }

    @Test
    fun textStartingWithFormulaCharacters_isGuarded() {
        val guarded = listOf("=SUM(A1)" to "'=SUM(A1)", "+1" to "'+1", "-1" to "'-1", "@x" to "'@x", "\tx" to "'\tx")

        guarded.forEach { (name, expected) ->
            assertEquals(name, expected, rows(finished(name = name)).single().split(',')[5])
        }
        // CR is both guarded and, being a line break character, quoted.
        assertEquals("\"'\rx\"", rows(finished(name = "\rx")).single().split(',')[5])
    }

    @Test
    fun formulaCharactersInsideText_andEmptyText_areNotGuarded() {
        assertEquals("a=b-c+d@e", rows(finished(name = "a=b-c+d@e")).single().split(',')[5])
        assertEquals(" =1", rows(finished(name = " =1")).single().split(',')[5])
        assertEquals("", rows(finished(name = "")).single().split(',')[5])
    }

    @Test
    fun exerciseName_isGuardedAndQuotedLikeOtherText() {
        val custom = bench.copy(id = 50, name = "-Curl, \"EZ\" bar", nameTr = null, isCustom = true)

        val row = rows(finished(exercises = listOf(performed(set(weightKg = 20.0, reps = 10), exercise = custom))))

        assertEquals(
            "1,2026-12-01,18:00,19:00,60,,,\"'-Curl, \"\"EZ\"\" bar\",WEIGHT_REPS,1,20,10,,",
            row.single(),
        )
    }

    @Test
    fun numberCells_areNeverGuarded() {
        // Only text cells get the guard; a negative number stays a number for the spreadsheet.
        assertEquals("-2.5,1,,-1", setCells(weightKg = -2.5, rpe = -1.0))
    }

    @Test
    fun quotesAreDoubled_andCommaOrLineBreaksAreQuoted() {
        val cases = listOf(
            "say \"hi\"" to "\"say \"\"hi\"\"\"",
            "a,b" to "\"a,b\"",
            "line1\nline2" to "\"line1\nline2\"",
            "line1\r\nline2" to "\"line1\r\nline2\"",
            "plain text" to "plain text",
        )

        cases.forEach { (note, expected) ->
            val text = csv(listOf(finished().copy(note = note))).first
            assertTrue(note, text.contains(",,$expected,Bench Press,"))
        }
    }

    @Test
    fun decimals_roundHalfUpToThreePlaces_withoutTrailingZeros() {
        assertEquals("2.001,1,,", setCells(weightKg = 2.0005))
        assertEquals("2,1,,", setCells(weightKg = 2.0004))
        assertEquals("0.001,1,,", setCells(weightKg = 0.0005))
        assertEquals("0,1,,", setCells(weightKg = 0.0004))
        assertEquals("82.5,1,,7.5", setCells(weightKg = 82.50, rpe = 7.5))
        assertEquals("20,1,,10", setCells(weightKg = 20.0, rpe = 10.0))
    }

    @Test
    fun largeAndTinyNumbers_haveNoGroupingAndNoExponent() {
        assertEquals("1234.5,1,,", setCells(weightKg = 1234.5))
        assertEquals("1000,1,,", setCells(weightKg = 1000.0))
        assertEquals("10000000,1,,", setCells(weightKg = 1e7))
        assertEquals("0,1,,", setCells(weightKg = 0.0001))
    }

    @Test
    fun workoutOverMidnight_keepsItsStartDate_andEndTimeAndDurationAreCorrect() {
        val startedAt = Instant.parse("2026-12-01T20:30:00Z") // 23:30 in Istanbul
        val workout = finished(startedAt = startedAt, finishedAt = startedAt.plusSeconds(75 * 60))

        assertTrue(rows(workout).single().startsWith("1,2026-12-01,23:30,00:45,75,"))
    }

    @Test
    fun durationIsWholeMinutes_roundedDown() {
        val workout = finished(finishedAt = start.plusSeconds(59 * 60 + 59))

        assertTrue(rows(workout).single().startsWith("1,2026-12-01,18:00,18:59,59,"))
    }

    @Test
    fun workoutsWithTheSameStart_areOrderedById_whateverTheInputOrder() {
        val first = finished(id = 3, name = "A")
        val second = finished(id = 5, name = "B")

        val expected = rows(first, second)

        assertEquals(listOf("3", "5"), expected.map { it.substringBefore(',') })
        assertEquals(expected, rows(second, first))
    }

    @Test
    fun finishedWorkoutWithoutCompletedSets_isNotCountedAndWritesNoRow() {
        val onlyIncomplete =
            finished(id = 1, exercises = listOf(performed(set(weightKg = 50.0, reps = 5, completed = false))))
        val noExercises = finished(id = 2, exercises = emptyList())
        val counted = finished(id = 3)

        val (text, count) = csv(listOf(onlyIncomplete, noExercises, counted))

        assertEquals(1, count)
        assertEquals(listOf("3"), text.removeSuffix("\r\n").split("\r\n").drop(1).map { it.substringBefore(',') })
    }

    @Test
    fun setNumber_countsOnlyCompletedSets() {
        val workout = finished(
            exercises = listOf(
                performed(
                    set(weightKg = 40.0, reps = 5, completed = false),
                    set(weightKg = 50.0, reps = 5),
                    set(weightKg = 55.0, reps = 5, completed = false),
                    set(weightKg = 60.0, reps = 5),
                ),
            ),
        )

        val setNumbersAndWeights = rows(workout).map { it.split(',').subList(9, 11).joinToString(",") }

        assertEquals(listOf("1,50", "2,60"), setNumbersAndWeights)
    }

    @Test
    fun exerciseName_turkishUsesNameTrOrFallsBackToName_otherLanguagesUseName() {
        val withTr = bench.copy(nameTr = "Göğüs Presi")
        val customWithoutTr = bench.copy(id = 60, name = "My Press", nameTr = null, isCustom = true)
        val workout = finished(
            exercises = listOf(
                performed(set(weightKg = 50.0, reps = 5), exercise = withTr),
                performed(set(weightKg = 50.0, reps = 5), exercise = customWithoutTr),
            ),
        )
        fun names(locale: Locale) = rows(workout, locale = locale).map { it.split(',')[7] }

        assertEquals(listOf("Göğüs Presi", "My Press"), names(Locale.forLanguageTag("tr-TR")))
        assertEquals(listOf("Göğüs Presi", "My Press"), names(Locale.forLanguageTag("tr")))
        assertEquals(listOf("Bench Press", "My Press"), names(Locale.forLanguageTag("en-US")))
        assertEquals(listOf("Bench Press", "My Press"), names(Locale.forLanguageTag("de-DE")))
    }

    @Test
    fun missingValues_areEmptyCells() {
        val workout = finished(
            exercises = listOf(performed(set(reps = 8), exercise = pullUp)),
        )

        assertEquals("1,2026-12-01,18:00,19:00,60,,,Pull-up,BODYWEIGHT_REPS,1,,8,,", rows(workout).single())
        assertEquals(WORKOUT_CSV_HEADER.size, rows(workout).single().split(',').size)
    }

    @Test
    fun fileName_containsTheDate() {
        assertEquals("fitness-log-2026-12-05.csv", workoutCsvFileName(LocalDate.of(2026, 12, 5)))
    }
}
