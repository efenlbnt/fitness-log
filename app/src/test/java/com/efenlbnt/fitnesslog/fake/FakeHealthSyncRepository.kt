package com.efenlbnt.fitnesslog.fake

import com.efenlbnt.fitnesslog.domain.model.PendingHealthSync
import com.efenlbnt.fitnesslog.domain.repository.HealthSyncRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * In-memory [HealthSyncRepository] for unit tests. [enqueue] stands in for the workout repository queueing a
 * workout. Unlike the real one, [setEnabled] does not queue the finished workouts (the fake has no workouts); it
 * records the call in [setEnabledCalls].
 */
class FakeHealthSyncRepository(enabled: Boolean = false) : HealthSyncRepository {

    private val enabledState = MutableStateFlow(enabled)
    private val queue = MutableStateFlow<List<PendingHealthSync>>(emptyList())
    private var lastVersion = 0L

    val setEnabledCalls = mutableListOf<Boolean>()

    override val isEnabled: StateFlow<Boolean> = enabledState.asStateFlow()

    override suspend fun setEnabled(enabled: Boolean) {
        setEnabledCalls += enabled
        enabledState.value = enabled
    }

    override val pending: Flow<List<PendingHealthSync>> = queue.asStateFlow()

    /** Current queue, oldest first. */
    val queued: List<PendingHealthSync> get() = queue.value

    /** Adds the workout, or gives it a new, higher version if it is queued already; returns the entry. */
    fun enqueue(workoutId: Long): PendingHealthSync {
        val entry = PendingHealthSync(workoutId, ++lastVersion)
        queue.update { list -> list.filterNot { it.workoutId == workoutId } + entry }
        return entry
    }

    override suspend fun markSynced(entry: PendingHealthSync) {
        queue.update { it - entry }
    }
}
