package com.efenlbnt.fitnesslog.ui.history

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class HistoryFormatTest {

    private val turkish = Locale.forLanguageTag("tr-TR")

    @Test
    fun formatVolume_groupsThousandsWithTheLocalesSeparator() {
        assertEquals("4,250", formatVolume(4_250.0, Locale.US))
        assertEquals("4.250", formatVolume(4_250.0, turkish))
        assertEquals("1,234,567", formatVolume(1_234_567.0, Locale.US))
        assertEquals("1.234.567", formatVolume(1_234_567.0, turkish))
    }

    @Test
    fun formatVolume_roundsToWholeKilograms_withoutGroupingSmallValues() {
        assertEquals("248", formatVolume(247.5, Locale.US))
        assertEquals("247", formatVolume(247.4, turkish))
        assertEquals("0", formatVolume(0.0, turkish))
    }
}
