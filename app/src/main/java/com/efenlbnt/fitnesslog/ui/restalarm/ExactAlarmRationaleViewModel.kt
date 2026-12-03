package com.efenlbnt.fitnesslog.ui.restalarm

import androidx.lifecycle.ViewModel
import com.efenlbnt.fitnesslog.domain.repository.ExactAlarmRationale
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/** Gives [ExactAlarmRationaleEffect] access to [ExactAlarmRationale]. */
@HiltViewModel
class ExactAlarmRationaleViewModel @Inject constructor(
    private val rationale: ExactAlarmRationale,
) : ViewModel() {

    /** See [ExactAlarmRationale.awaitFirstNeed]. */
    suspend fun awaitRationale() = rationale.awaitFirstNeed()

    /** See [ExactAlarmRationale.markShown]. */
    suspend fun markRationaleShown() = rationale.markShown()
}
