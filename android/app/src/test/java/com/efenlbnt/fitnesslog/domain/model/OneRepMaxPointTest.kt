package com.efenlbnt.fitnesslog.domain.model

import com.efenlbnt.fitnesslog.domain.usecase.bench
import com.efenlbnt.fitnesslog.domain.usecase.pullUp
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class OneRepMaxPointTest {

    @Test
    fun history_hasOnePointPerWorkoutWithItsBestSet_oldestFirst() {
        val older = finishedWorkout(1, at("2026-11-02"), performed(bench, workoutSet(90.0, 3)))
        val newer = finishedWorkout(
            2,
            at("2026-11-04"),
            // e1RM 100 × (1 + 5/30) ≈ 116.67 beats the single at 110.
            performed(bench, workoutSet(100.0, 5), workoutSet(110.0, 1)),
        )
        val withoutBench = finishedWorkout(3, at("2026-11-06"), performed(squat, workoutSet(140.0, 5)))

        val history = oneRepMaxHistory(listOf(withoutBench, newer, older), bench.id)

        assertEquals(listOf(1L, 2L), history.map { it.workoutId })
        assertEquals(at("2026-11-02"), history[0].startedAt)
        // 90 × (1 + 3/30)
        assertEquals(99.0, history[0].oneRepMaxKg, 1e-9)
        assertEquals(116.667, history[1].oneRepMaxKg, 1e-3)
    }

    @Test
    fun history_isEmptyWithoutScoringWeightRepsSets() {
        val workout = finishedWorkout(1, at("2026-11-02"), performed(pullUp, workoutSet(20.0, 10)))

        assertEquals(emptyList<OneRepMaxPoint>(), oneRepMaxHistory(emptyList(), bench.id))
        assertEquals(emptyList<OneRepMaxPoint>(), oneRepMaxHistory(listOf(workout), pullUp.id))
        assertEquals(
            emptyList<OneRepMaxPoint>(),
            emptyList<OneRepMaxPoint>().inRange(ProgressRange.MONTH, LocalDate.of(2026, 12, 4), ZoneId.of("UTC")),
        )
    }

    @Test
    fun inRange_startsAtLocalMidnightOfTheRangeStartDay_inclusive() {
        val istanbul = ZoneId.of("Europe/Istanbul")
        val today = LocalDate.of(2026, 12, 4)
        val points = listOf(
            "2025-12-03T23:59",
            "2025-12-04T00:00",
            "2026-09-03T23:59",
            "2026-09-04T00:00",
            "2026-11-03T23:59",
            "2026-11-04T00:00",
            "2026-12-04T10:00",
        ).mapIndexed { index, localTime ->
            OneRepMaxPoint(index.toLong(), LocalDateTime.parse(localTime).atZone(istanbul).toInstant(), 100.0)
        }

        fun idsIn(range: ProgressRange) = points.inRange(range, today, istanbul).map { it.workoutId }

        assertEquals(listOf(5L, 6L), idsIn(ProgressRange.MONTH))
        assertEquals(listOf(3L, 4L, 5L, 6L), idsIn(ProgressRange.THREE_MONTHS))
        assertEquals((1L..6L).toList(), idsIn(ProgressRange.YEAR))
        assertEquals((0L..6L).toList(), idsIn(ProgressRange.ALL))
    }
}
