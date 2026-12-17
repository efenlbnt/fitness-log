package com.efenlbnt.fitnesslog.data.lifecycle

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ProcessLifecycleOwner
import com.efenlbnt.fitnesslog.domain.repository.ForegroundReturns
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn

/**
 * Based on [ProcessLifecycleOwner]: every process `ON_START` counts as the app coming to the foreground, also the
 * first one (the process may have been started in the background, e.g. by a worker or an alarm). A collector that
 * subscribes while the app is already started gets that `ON_START` replayed at once; on a normal cold start this
 * makes the Health Connect sync run twice, which is accepted on purpose (if the first run succeeded, the second
 * finds nothing to write).
 */
class ProcessForegroundReturns @Inject constructor() : ForegroundReturns {

    // Observers of ProcessLifecycleOwner must be added and removed on the main thread.
    override val returns: Flow<Unit> = callbackFlow {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START) trySend(Unit)
        }
        val lifecycle = ProcessLifecycleOwner.get().lifecycle
        lifecycle.addObserver(observer)
        awaitClose { lifecycle.removeObserver(observer) }
    }.flowOn(Dispatchers.Main.immediate)
}
