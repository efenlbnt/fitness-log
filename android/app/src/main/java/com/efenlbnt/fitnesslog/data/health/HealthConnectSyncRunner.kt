package com.efenlbnt.fitnesslog.data.health

import android.util.Log
import com.efenlbnt.fitnesslog.domain.model.PendingHealthSync
import com.efenlbnt.fitnesslog.domain.repository.ForegroundReturns
import com.efenlbnt.fitnesslog.domain.repository.HealthSyncRepository
import com.efenlbnt.fitnesslog.domain.usecase.SyncHealthConnectUseCase
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.scan

/** Runs [SyncHealthConnectUseCase] whenever there may be something new to write. */
@Singleton
class HealthConnectSyncRunner @Inject constructor(
    private val healthSync: HealthSyncRepository,
    private val syncHealthConnect: SyncHealthConnectUseCase,
    private val foregroundReturns: ForegroundReturns,
) {
    /**
     * Until cancelled: syncs when started with sync on (app start), when sync is turned on, when a workout is
     * queued (again) while sync is on, and when the app returns to the foreground with sync on.
     * Runs never overlap; triggers during a run lead to one more run after it.
     *
     * Removing entries from the queue is no trigger: otherwise every synced entry
     * ([HealthSyncRepository.markSynced]) would start another run, retrying the failed entries right away. Failed
     * entries wait for the next trigger.
     *
     * Never fails: a failing run is logged, and if reading the setting or the queue fails, that is logged and
     * retried after [READ_RETRY_DELAY].
     */
    suspend fun run() {
        var previous = State(enabled = false, pending = emptySet(), returns = 0)
        val returns = foregroundReturns.returns.scan(0) { count, _ -> count + 1 }
        combine(healthSync.isEnabled, healthSync.pending, returns) { enabled, pending, count ->
            State(enabled, pending.toSet(), count)
        }
            .retryWhen { cause, _ ->
                Log.w(TAG, "Could not read the Health Connect sync state", cause)
                delay(READ_RETRY_DELAY)
                true
            }
            .filter { current ->
                val trigger = current.enabled && (
                    !previous.enabled ||
                        !previous.pending.containsAll(current.pending) ||
                        current.returns > previous.returns
                    )
                previous = current
                trigger
            }
            .conflate()
            .collect { syncLoggingFailure() }
    }

    /** A failure (e.g. reading the queue fails) must not end [run]; only the caller's cancellation does. */
    @Suppress("TooGenericExceptionCaught")
    private suspend fun syncLoggingFailure() {
        try {
            syncHealthConnect()
        } catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Health Connect sync failed", e)
        }
    }

    private data class State(val enabled: Boolean, val pending: Set<PendingHealthSync>, val returns: Int)

    private companion object {
        const val TAG = "HealthConnectSync"
        val READ_RETRY_DELAY = 1.minutes
    }
}
