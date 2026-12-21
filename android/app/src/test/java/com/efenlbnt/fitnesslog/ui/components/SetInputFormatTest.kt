package com.efenlbnt.fitnesslog.ui.components

import com.efenlbnt.fitnesslog.domain.model.WeightUnit.KG
import com.efenlbnt.fitnesslog.domain.model.WeightUnit.LB
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SetInputFormatTest {

    private val tr = Locale.forLanguageTag("tr")
    private val en = Locale.forLanguageTag("en")

    @Test
    fun parseWeightKg_acceptsCommaAndDot_withAtMostTwoDecimals() {
        assertEquals(80.0, parseWeightKg("80", KG)!!, 0.0)
        assertEquals(82.5, parseWeightKg("82,5", KG)!!, 0.0)
        assertEquals(82.25, parseWeightKg(" 82.25 ", KG)!!, 0.0)
        // A trailing separator is what the field holds while typing "82,5".
        assertEquals(82.0, parseWeightKg("82,", KG)!!, 0.0)
    }

    @Test
    fun parseWeightKg_invalidText_isNull() {
        listOf("", "abc", "82,555", "1.2.3", "-5", ",5", "82 kg").forEach { text ->
            assertNull("'$text'", parseWeightKg(text, KG))
        }
    }

    @Test
    fun parseWeightKg_inPounds_convertsToKilograms() {
        assertEquals(61.23496995, parseWeightKg("135", LB)!!, 1e-9)
        assertEquals(LB.toKg(82.5), parseWeightKg("82,5", LB)!!, 0.0)
        assertNull(parseWeightKg("82,555", LB))
    }

    @Test
    fun parseReps_acceptsPositiveWholeNumbersOnly() {
        assertEquals(8, parseReps(" 8 "))
        listOf("", "0", "-1", "8.5", "x").forEach { text -> assertNull("'$text'", parseReps(text)) }
    }

    @Test
    fun parseDurationSec_addsMinutesAndSeconds_anEmptyFieldCountsAsZero() {
        assertEquals(90, parseDurationSec("1", "30"))
        assertEquals(60, parseDurationSec("1", ""))
        assertEquals(45, parseDurationSec("", "45"))
        // Seconds above 59 are added as they are.
        assertEquals(90, parseDurationSec("", "90"))
        assertEquals(150, parseDurationSec("1", "90"))
        assertEquals(999 * 60 + 999, parseDurationSec("999", "999"))
    }

    @Test
    fun parseDurationSec_bothEmptyOrZeroInTotal_isNull() {
        assertNull(parseDurationSec("", ""))
        assertNull(parseDurationSec("0", "0"))
        assertNull(parseDurationSec("0", ""))
        assertNull(parseDurationSec("", "00"))
    }

    @Test
    fun parseDurationSec_textTheFieldsDoNotTake_isNull() {
        listOf("1:30", "1,5", "-1", "abc", "99999999999").forEach { text ->
            assertNull("'$text'", parseDurationSec(text, "30"))
            assertNull("'$text'", parseDurationSec("1", text))
        }
    }

    @Test
    fun parseDurationSec_takesMoreDigitsThanCanBeTyped_soALongStoredDurationStaysEditable() {
        assertEquals(60_030, parseDurationSec("1000", "30"))
    }

    @Test
    fun isDurationPartText_isAtMostThreeDigits() {
        listOf("", "0", "59", "090", "999").forEach { text -> assertTrue("'$text'", isDurationPartText(text)) }
        listOf("1000", "1:3", "1.5", "-1", " 1", "a").forEach { text ->
            assertFalse("'$text'", isDurationPartText(text))
        }
    }

    @Test
    fun splitDuration_normalizesSeconds_minutesAreEmptyBelowOneMinute() {
        assertEquals(DurationParts(minutes = "1", seconds = "30"), splitDuration(90))
        assertEquals(DurationParts(minutes = "", seconds = "45"), splitDuration(45))
        assertEquals(DurationParts(minutes = "2", seconds = "0"), splitDuration(120))
        assertEquals(DurationParts(minutes = "10", seconds = "5"), splitDuration(605))
    }

    @Test
    fun durationPlaceholders_splitTheHint_onlyWhileBothFieldsAreEmpty() {
        assertEquals(DurationParts(minutes = "1", seconds = "30"), SetInput().durationPlaceholders(90))
        assertEquals(DurationParts(minutes = "", seconds = "45"), SetInput().durationPlaceholders(45))
        assertNull(SetInput().durationPlaceholders(null))
        assertNull(SetInput(durationMinutes = "2").durationPlaceholders(90))
        assertNull(SetInput(durationSeconds = "0").durationPlaceholders(90))
    }

    @Test
    fun formatWeight_usesLocaleSeparator_withoutNeedlessDecimals() {
        assertEquals("80", formatWeight(80.0, KG, tr))
        assertEquals("82,5", formatWeight(82.5, KG, tr))
        assertEquals("82.5", formatWeight(82.5, KG, en))
        assertEquals("82.25", formatWeight(82.25, KG, en))
    }

    @Test
    fun formatWeight_convertsToTheUnit() {
        assertEquals("135", formatWeight(parseWeightKg("135", LB)!!, LB, en))
        assertEquals("132,28", formatWeight(60.0, LB, tr))
        assertEquals("61.23", formatWeight(parseWeightKg("135", LB)!!, KG, en))
    }

    @Test
    fun formatDuration_isMinutesColonSeconds() {
        assertEquals("1:30", formatDuration(90))
        assertEquals("0:45", formatDuration(45))
    }
}
