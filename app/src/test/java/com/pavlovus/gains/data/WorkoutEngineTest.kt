package com.pavlovus.gains.data

import com.pavlovus.gains.domain.ActiveWorkout
import com.pavlovus.gains.domain.Exercise
import com.pavlovus.gains.domain.Readiness
import com.pavlovus.gains.domain.Surface
import com.pavlovus.gains.domain.WorkoutAction
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WorkoutEngineTest {

    private class FakeStorage : WorkoutStorage {
        val saved = mutableListOf<Pair<SessionEntity, List<SetEntity>>>()
        /** When set, saving waits for it, so a test can cancel the caller mid-save. */
        var gate: CompletableDeferred<Unit>? = null
        var failWith: Exception? = null

        override suspend fun customExercises(): List<Exercise> = emptyList()
        override suspend fun historyRows(): List<HistoryRow> = emptyList()
        override suspend fun plan(id: Long) = PlanWithItems(
            PlanEntity(id, "Back day", 0),
            listOf(PlanItemEntity(1, id, 0, "lat-pulldown", 3, 75.0, 12)),
        )

        override suspend fun saveSession(session: SessionEntity, sets: List<SetEntity>): Long {
            gate?.await()
            failWith?.let { throw it }
            saved += session to sets
            return saved.size.toLong()
        }
    }

    private class MemoryStore : ActiveWorkoutPersistence {
        var value: ActiveWorkout? = null
        override fun load() = value
        override fun save(workout: ActiveWorkout) { value = workout }
        override fun clear() { value = null }
    }

    private val storage = FakeStorage()
    private val store = MemoryStore()
    private val events = mutableListOf<String>()
    private val sink = object : EventSink {
        override fun log(type: String, surface: Surface?, detail: String?, workoutStartedAtMillis: Long?) {
            events += type
        }
    }
    private val engine = WorkoutEngine(storage, store, sink, clock = { 1_000L })

    private suspend fun startAndLog() {
        engine.start(planId = 7, readiness = Readiness.NORMAL)
        engine.dispatch(WorkoutAction.Log(1_000L, Surface.CARD), Surface.CARD)
    }

    @Test
    fun `ending saves the session and clears the workout`() = runTest {
        startAndLog()
        val id = engine.end(Surface.APP)

        assertEquals(1L, id)
        assertNull(engine.state.value)
        assertNull(store.value)
        val (session, sets) = storage.saved.single()
        assertEquals("Back day", session.planName)
        assertEquals(listOf(75.0 to 12), sets.map { it.weightKg to it.reps })
        assertEquals(listOf("workout_start", "log", "workout_end"), events)
    }

    @Test
    fun `ending finishes even when the caller is cancelled mid-save`() = runTest {
        startAndLog()
        storage.gate = CompletableDeferred()

        // The workout screen and the card service are both torn down by the end they started.
        val caller = launch { engine.end(Surface.CARD) }
        advanceUntilIdle()
        caller.cancel()
        storage.gate!!.complete(Unit)
        advanceUntilIdle()

        assertEquals(1, storage.saved.size)
        assertNull("the workout must not come back", engine.state.value)
        assertNull(store.value)
    }

    @Test
    fun `ending with nothing logged saves nothing and still ends`() = runTest {
        engine.start(planId = 7, readiness = Readiness.LOW)
        assertNull(engine.end(Surface.APP))
        assertTrue(storage.saved.isEmpty())
        assertNull(engine.state.value)
    }

    @Test
    fun `a failed save puts the workout back`() = runTest {
        startAndLog()
        storage.failWith = IllegalStateException("disk full")

        val error = runCatching { engine.end(Surface.APP) }.exceptionOrNull()

        assertTrue(error is IllegalStateException)
        assertNotNull(engine.state.value)
        assertNotNull("the file keeps the sets", store.value)
    }
}
