package com.efenlbnt.fitnesslog.data.lifecycle

import com.efenlbnt.fitnesslog.domain.repository.ForegroundReturns
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow

/** [ForegroundReturns] that tests trigger with [returnToForeground]. */
class FakeForegroundReturns : ForegroundReturns {

    private val signals = MutableSharedFlow<Unit>(extraBufferCapacity = 16)
    override val returns: Flow<Unit> = signals

    fun returnToForeground() {
        check(signals.tryEmit(Unit))
    }
}
