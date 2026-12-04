package com.efenlbnt.fitnesslog.fake

import com.efenlbnt.fitnesslog.domain.model.PendingHealthSync
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Same contract as `HealthSyncQueueDaoTest` and `HealthSyncRepositoryImplTest`, so the fake stays faithful. */
class FakeHealthSyncRepositoryTest {

    private val repository = FakeHealthSyncRepository()

    @Test
    fun isEnabled_isFalseByDefault_andFollowsSetEnabled() = runTest {
        assertFalse(repository.isEnabled.first())

        repository.setEnabled(true)

        assertTrue(repository.isEnabled.first())
    }

    @Test
    fun enqueueAgain_givesTheWorkoutAHigherVersion_andMovesItLast() = runTest {
        val first = repository.enqueue(1)
        repository.enqueue(2)

        val again = repository.enqueue(1)

        assertTrue(again.version > first.version)
        assertEquals(listOf(2L, 1L), repository.pending.first().map { it.workoutId })
    }

    @Test
    fun markSynced_removesTheEntry_onlyIfTheWorkoutWasNotQueuedAgainSince() = runTest {
        val synced = repository.enqueue(7)
        val requeued = repository.enqueue(7)

        repository.markSynced(synced)
        assertEquals(listOf(requeued), repository.pending.first())

        repository.markSynced(requeued)
        assertEquals(emptyList<PendingHealthSync>(), repository.pending.first())
    }
}
