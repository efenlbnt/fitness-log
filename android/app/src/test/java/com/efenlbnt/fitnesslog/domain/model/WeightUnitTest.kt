package com.efenlbnt.fitnesslog.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class WeightUnitTest {

    @Test
    fun lb_usesTheExactDefinition() {
        assertEquals(0.45359237, WeightUnit.LB.toKg(1.0), 0.0)
        assertEquals(1.0, WeightUnit.LB.fromKg(0.45359237), 1e-12)
        assertEquals(100.0, WeightUnit.LB.toKg(220.46226218487757), 1e-9)
        assertEquals(220.46226218487757, WeightUnit.LB.fromKg(100.0), 1e-9)
    }

    @Test
    fun kg_isTheIdentity() {
        listOf(0.0, 1.0, 82.5, 1234.567).forEach {
            assertEquals(it, WeightUnit.KG.toKg(it), 0.0)
            assertEquals(it, WeightUnit.KG.fromKg(it), 0.0)
        }
    }

    @Test
    fun roundTrip_keepsTheEnteredValue() {
        // Stored in kg, shown again in lb: the user sees what they typed.
        listOf(0.0, 2.5, 45.0, 135.0, 225.0, 1000.0).forEach { lb ->
            assertEquals(lb, WeightUnit.LB.fromKg(WeightUnit.LB.toKg(lb)), 1e-9)
        }
        assertEquals(61.235, WeightUnit.LB.toKg(135.0), 1e-3)
    }
}
