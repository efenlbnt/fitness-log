package com.efenlbnt.fitnesslog.ui.workout

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SetInputFormatTest {

    private val tr = Locale.forLanguageTag("tr")
    private val en = Locale.forLanguageTag("en")

    @Test
    fun parseWeightKg_acceptsCommaAndDot_withAtMostTwoDecimals() {
        assertEquals(80.0, parseWeightKg("80")!!, 0.0)
        assertEquals(82.5, parseWeightKg("82,5")!!, 0.0)
        assertEquals(82.25, parseWeightKg(" 82.25 ")!!, 0.0)
        // A trailing separator is what the field holds while typing "82,5".
        assertEquals(82.0, parseWeightKg("82,")!!, 0.0)
    }

    @Test
    fun parseWeightKg_invalidText_isNull() {
        listOf("", "abc", "82,555", "1.2.3", "-5", ",5", "82 kg").forEach { text ->
            assertNull("'$text'", parseWeightKg(text))
        }
    }

    @Test
    fun parseReps_acceptsPositiveWholeNumbersOnly() {
        assertEquals(8, parseReps(" 8 "))
        listOf("", "0", "-1", "8.5", "x").forEach { text -> assertNull("'$text'", parseReps(text)) }
    }

    @Test
    fun parseDurationSec_acceptsSecondsOrMinutesColonSeconds() {
        assertEquals(90, parseDurationSec("90"))
        assertEquals(90, parseDurationSec("1:30"))
        assertEquals(45, parseDurationSec("0:45"))
        listOf("", "0", "0:00", "1:60", "1:5", "1:30:00", "abc").forEach { text ->
            assertNull("'$text'", parseDurationSec(text))
        }
    }

    @Test
    fun formatWeight_usesLocaleSeparator_withoutNeedlessDecimals() {
        assertEquals("80", formatWeight(80.0, tr))
        assertEquals("82,5", formatWeight(82.5, tr))
        assertEquals("82.5", formatWeight(82.5, en))
        assertEquals("82.25", formatWeight(82.25, en))
    }

    @Test
    fun formatDuration_isMinutesColonSeconds() {
        assertEquals("1:30", formatDuration(90))
        assertEquals("0:45", formatDuration(45))
    }
}
