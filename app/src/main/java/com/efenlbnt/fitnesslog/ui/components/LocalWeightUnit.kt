package com.efenlbnt.fitnesslog.ui.components

import androidx.compose.runtime.staticCompositionLocalOf
import com.efenlbnt.fitnesslog.domain.model.WeightUnit

/** The unit weights are shown in, provided at the app root from the user's settings. Previews get kg. */
val LocalWeightUnit = staticCompositionLocalOf { WeightUnit.KG }
