package com.efenlbnt.fitnesslog.data.repository

import com.efenlbnt.fitnesslog.domain.model.RestTimerState
import com.efenlbnt.fitnesslog.domain.repository.RestTimer
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class RestTimerImpl @Inject constructor(
    private val clock: Clock,
) : RestTimer {

    private val mutableState = MutableStateFlow<RestTimerState?>(null)
    override val state: StateFlow<RestTimerState?> = mutableState.asStateFlow()

    override fun start(durationSec: Int) {
        mutableState.value = RestTimerState(
            endsAt = clock.instant().plusSeconds(durationSec.toLong()),
            totalSec = durationSec,
        )
    }

    override fun adjust(deltaSec: Int) {
        mutableState.update { current ->
            val now = clock.instant()
            if (current == null || current.isFinished(now)) return@update current
            RestTimerState(
                endsAt = maxOf(current.endsAt.plusSeconds(deltaSec.toLong()), now),
                totalSec = (current.totalSec + deltaSec).coerceAtLeast(0),
            )
        }
    }

    override fun skip() {
        mutableState.value = null
    }
}
