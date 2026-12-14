package com.efenlbnt.fitnesslog.domain.model

/** Unit weights are shown and entered in. Weights are always stored in kg; only the UI converts. */
enum class WeightUnit {
    KG,
    LB,
    ;

    /** [kg] expressed in this unit, unrounded. */
    fun fromKg(kg: Double): Double = when (this) {
        KG -> kg
        LB -> kg / KG_PER_LB
    }

    /** [value] in this unit expressed in kg, unrounded. */
    fun toKg(value: Double): Double = when (this) {
        KG -> value
        LB -> value * KG_PER_LB
    }

    companion object {
        /** Exact, by definition of the international avoirdupois pound. */
        const val KG_PER_LB = 0.45359237
    }
}
