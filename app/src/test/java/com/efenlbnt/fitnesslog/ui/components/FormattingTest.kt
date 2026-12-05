package com.efenlbnt.fitnesslog.ui.components

import com.efenlbnt.fitnesslog.domain.model.RecordType
import com.efenlbnt.fitnesslog.domain.model.WeightUnit.KG
import com.efenlbnt.fitnesslog.domain.model.WeightUnit.LB
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class FormattingTest {

    private val turkish = Locale.forLanguageTag("tr-TR")

    @Test
    fun formatVolume_groupsThousandsWithTheLocalesSeparator() {
        assertEquals("4,250", formatVolume(4_250.0, KG, Locale.US))
        assertEquals("4.250", formatVolume(4_250.0, KG, turkish))
        assertEquals("1,234,567", formatVolume(1_234_567.0, KG, Locale.US))
        assertEquals("1.234.567", formatVolume(1_234_567.0, KG, turkish))
    }

    @Test
    fun formatVolume_roundsToWholeKilograms_withoutGroupingSmallValues() {
        assertEquals("248", formatVolume(247.5, KG, Locale.US))
        assertEquals("247", formatVolume(247.4, KG, turkish))
        assertEquals("0", formatVolume(0.0, KG, turkish))
    }

    @Test
    fun formatWeightKg_keepsUpToTwoDecimals_withTheLocalesSeparators() {
        assertEquals("101.25", formatWeightKg(101.25, KG, Locale.US))
        assertEquals("101,25", formatWeightKg(101.25, KG, turkish))
        assertEquals("80", formatWeightKg(80.0, KG, turkish))
        assertEquals("82.5", formatWeightKg(82.5, KG, Locale.US))
        assertEquals("1,101.25", formatWeightKg(1_101.25, KG, Locale.US))
        assertEquals("1.101,25", formatWeightKg(1_101.25, KG, turkish))
    }

    @Test
    fun formatWeightKg_roundsHalfUp() {
        // 0.125 is exact in binary, so this is a real tie: half-even would give 0.12.
        assertEquals("0.13", formatWeightKg(0.125, KG, Locale.US))
    }

    @Test
    fun formatEstimatedKg_keepsOneDecimal_roundingHalfUp() {
        assertEquals("107.7", formatEstimatedKg(107.666, KG, Locale.US))
        assertEquals("107,7", formatEstimatedKg(107.666, KG, turkish))
        // 101.25 is exact in binary: half-up gives 101.3 where the old half-even format gave 101.2.
        assertEquals("101.3", formatEstimatedKg(101.25, KG, Locale.US))
        assertEquals("100", formatEstimatedKg(100.0, KG, turkish))
    }

    @Test
    fun formatRecordValue_usesTheFormatOfTheType() {
        assertEquals("101,25", formatRecordValue(RecordType.HEAVIEST_WEIGHT, 101.25, KG, turkish))
        assertEquals("107,7", formatRecordValue(RecordType.ESTIMATED_ONE_REP_MAX, 107.666, KG, turkish))
        assertEquals("3.038", formatRecordValue(RecordType.WORKOUT_VOLUME, 3_037.5, KG, turkish))
    }

    @Test
    fun formats_convertKilogramsToPounds() {
        // 100 kg = 220.462... lb
        assertEquals("220.46", formatWeightKg(100.0, LB, Locale.US))
        assertEquals("220,5", formatEstimatedKg(100.0, LB, turkish))
        assertEquals("9.370", formatVolume(4_250.0, LB, turkish))
        assertEquals("220", formatRecordValue(RecordType.WORKOUT_VOLUME, 100.0, LB, Locale.US))
    }

    @Test
    fun formatWeightKg_inPounds_showsAWeightEnteredInPoundsAsTyped() {
        assertEquals("135", formatWeightKg(LB.toKg(135.0), LB, Locale.US))
        assertEquals("102.5", formatWeightKg(LB.toKg(102.5), LB, Locale.US))
    }

    @Test
    fun formatWholeNumber_roundsHalfUp_withGrouping() {
        assertEquals("4,251", formatWholeNumber(4_250.5, Locale.US))
        assertEquals("4.250", formatWholeNumber(4_250.4, turkish))
    }
}
