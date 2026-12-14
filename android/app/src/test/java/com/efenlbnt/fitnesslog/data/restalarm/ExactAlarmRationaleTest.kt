package com.efenlbnt.fitnesslog.data.restalarm

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.efenlbnt.fitnesslog.data.repository.RestTimerImpl
import com.efenlbnt.fitnesslog.testutil.MutableClock
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class ExactAlarmRationaleTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val timer = RestTimerImpl(MutableClock())
    private val scheduler = FakeRestAlarmScheduler(canScheduleExactAlarms = false)

    private fun TestScope.rationale(): DataStoreExactAlarmRationale {
        val file = File(folder.root, "test.preferences_pb")
        return DataStoreExactAlarmRationale(timer, scheduler, dataStore(backgroundScope, file))
    }

    private fun dataStore(scope: CoroutineScope, file: File) =
        PreferenceDataStoreFactory.create(scope = scope, produceFile = { file })

    @Test
    fun returnsWhenTimerStartsWithoutExactAlarms() = runTest(UnconfinedTestDispatcher()) {
        val awaiting = async { rationale().awaitFirstNeed() }
        advanceUntilIdle()
        assertFalse(awaiting.isCompleted)

        timer.start(90)
        advanceUntilIdle()

        assertTrue(awaiting.isCompleted)
    }

    @Test
    fun neverReturnsWhileExactAlarmsAreAllowed() = runTest(UnconfinedTestDispatcher()) {
        scheduler.canScheduleExactAlarms = true
        val awaiting = async { rationale().awaitFirstNeed() }

        timer.start(90)
        advanceUntilIdle()

        assertFalse(awaiting.isCompleted)
        awaiting.cancel()
    }

    @Test
    fun returnsAgainUntilMarkedShown() = runTest(UnconfinedTestDispatcher()) {
        val rationale = rationale()
        timer.start(90)
        rationale.awaitFirstNeed()

        val again = async { rationale.awaitFirstNeed() }
        advanceUntilIdle()

        assertTrue(again.isCompleted)
    }

    @Test
    fun neverReturnsAgainOnceMarkedShown() = runTest(UnconfinedTestDispatcher()) {
        val rationale = rationale()
        timer.start(90)
        rationale.awaitFirstNeed()
        rationale.markShown()

        val again = async { rationale.awaitFirstNeed() }
        advanceUntilIdle()

        assertFalse(again.isCompleted)
        again.cancel()
    }
}
