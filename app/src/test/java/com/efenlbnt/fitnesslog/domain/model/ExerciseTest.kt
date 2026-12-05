package com.efenlbnt.fitnesslog.domain.model

import com.efenlbnt.fitnesslog.domain.usecase.bench
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class ExerciseTest {

    private val turkish = Locale.forLanguageTag("tr-TR")

    @Test
    fun displayName_isTheTurkishNameInTurkish_andTheNameOtherwise() {
        val builtIn = bench.copy(name = "Bench Press", nameTr = "Bench Press TR")

        assertEquals("Bench Press TR", builtIn.displayName(turkish))
        assertEquals("Bench Press", builtIn.displayName(Locale.GERMAN))
    }

    @Test
    fun displayName_withoutTurkishName_isTheNameInEveryLanguage() {
        val custom = bench.copy(name = "My Press", nameTr = null)

        assertEquals("My Press", custom.displayName(turkish))
        assertEquals("My Press", custom.displayName(Locale.ENGLISH))
    }
}
