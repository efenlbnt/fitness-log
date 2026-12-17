package com.efenlbnt.fitnesslog.data.lifecycle

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ProcessLifecycleOwner
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn

/** Signals that the user comes back to the app after it had been in the background. */
interface ForegroundReturns {
    /** Emits once per return to the foreground; the first start of the process is not a return. */
    val returns: Flow<Unit>
}

/**
 * Based on [ProcessLifecycleOwner]: a return is a process `ON_START` after an `ON_STOP`. The first start is not
 * emitted: the work done when the app starts (e.g. the Health Connect sync at app start) already covers it.
 */
class ProcessForegroundReturns @Inject constructor() : ForegroundReturns {

    // Observers of ProcessLifecycleOwner must be added and removed on the main thread.
    override val returns: Flow<Unit> = callbackFlow {
        var stopped = false
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> stopped = true

                Lifecycle.Event.ON_START -> if (stopped) {
                    stopped = false
                    trySend(Unit)
                }

                else -> Unit
            }
        }
        val lifecycle = ProcessLifecycleOwner.get().lifecycle
        lifecycle.addObserver(observer)
        awaitClose { lifecycle.removeObserver(observer) }
    }.flowOn(Dispatchers.Main.immediate)
}
