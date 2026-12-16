package com.pavlovus.gains.domain

import com.pavlovus.gains.domain.WorkoutAction.AdjustReps
import com.pavlovus.gains.domain.WorkoutAction.AdjustWeight
import com.pavlovus.gains.domain.WorkoutAction.Log
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutReducerTest {

    private var clock = 0L
    private fun log(surface: Surface = Surface.LOCK_SCREEN) = Log(++clock, surface)

    private val history = FakeContext(
        mapOf(
            "incline-bench-press" to sets(40 to 8, 40 to 8),
            "incline-db-fly" to sets(12 to 10, 12 to 10, 12 to 9),
            "pec-deck" to sets(45 to 12, 45 to 11),
        ),
    )

    private fun chestDay(readiness: Readiness = Readiness.NORMAL, ctx: WorkoutContext = history) = WorkoutReducer.start(
        planId = 1,
        planName = "Chest",
        readiness = readiness,
        items = listOf(WorkoutItem("incline-bench-press", 2), WorkoutItem("incline-db-fly", 3), WorkoutItem("triceps-pushdown", 2)),
        nowMillis = 0,
        ctx = ctx,
    )

    private fun ActiveWorkout.then(vararg actions: WorkoutAction, ctx: WorkoutContext = history) =
        actions.fold(this) { s, a -> WorkoutReducer.reduce(s, a, ctx) }

    @Test
    fun `the first proposal is last time's first set`() {
        val s = chestDay()
        assertEquals(SetValues(40.0, 8), s.draft)
        assertEquals(DraftOrigin.LAST_TIME, s.draftOrigin)
    }

    @Test
    fun `task 2 and 3 - log as shown, then one more rep`() {
        val s = chestDay().then(log(), AdjustReps(1), log())
        val press = s.items[0]
        assertEquals(listOf(40.0 to 8, 40.0 to 9), press.logged.map { it.weightKg to it.reps })
        assertEquals(1, s.current)
        assertEquals("Incline barbell press done ✓ · Next: Incline dumbbell fly", s.notice)
        assertEquals(SetValues(12.0, 10), s.draft)
    }

    @Test
    fun `weight changed today carries to the next set, reps come from last time`() {
        val s = chestDay().then(AdjustWeight(1), log())
        assertEquals(SetValues(42.5, 8), s.draft)
        assertEquals(DraftOrigin.TODAY, s.draftOrigin)
    }

    @Test
    fun `steppers stay above zero kg and one rep`() {
        val s = chestDay().then(*Array(30) { AdjustWeight(-1) }, *Array(20) { AdjustReps(-1) })
        assertEquals(SetValues(0.0, 1), s.draft)
    }

    @Test
    fun `switching inside the plan keeps the skipped exercise for later`() {
        val start = chestDay()
        val options = WorkoutReducer.switchOptions(start, ExerciseLibrary.all, history)
        assertEquals(SwitchOption("incline-db-fly", SwitchKind.IN_PLAN), options.first())

        val s = start.then(WorkoutAction.OpenSwitch(options), WorkoutAction.SwitchTo(options.first()))
        assertEquals("incline-db-fly", s.currentItem.exerciseId)
        assertNull(s.switchOptions)
        val done = s.then(log(), log(), log())
        assertEquals("Incline dumbbell fly done ✓ · Next: Triceps pushdown", done.notice)
    }

    @Test
    fun `task 4 - replacing with a new exercise uses the low-energy suggestion`() {
        val s = chestDay(Readiness.LOW).then(log())
        val option = SwitchOption("cable-fly", SwitchKind.NEW)
        val switched = s.then(WorkoutAction.OpenSwitch(listOf(option)), WorkoutAction.SwitchTo(option))

        assertEquals("cable-fly", switched.currentItem.exerciseId)
        assertEquals(1, switched.currentItem.plannedSets)
        assertEquals("cable-fly", switched.items[0].replacedBy)
        assertEquals(SetValues(10.0, 12), switched.draft)
        assertEquals(DraftOrigin.SUGGESTION, switched.draftOrigin)
    }

    @Test
    fun `switch options list today's other exercises first`() {
        val options = WorkoutReducer.switchOptions(chestDay(), ExerciseLibrary.all, history)
        assertEquals(
            listOf("incline-db-fly" to SwitchKind.IN_PLAN, "triceps-pushdown" to SwitchKind.IN_PLAN, "pec-deck" to SwitchKind.SUBSTITUTE),
            options.map { it.exerciseId to it.kind },
        )
    }

    @Test
    fun `with nothing else planned, substitutes come before new exercises`() {
        val single = WorkoutReducer.start(1, "Press", Readiness.NORMAL, listOf(WorkoutItem("incline-bench-press", 3)), 0, history)
        val options = WorkoutReducer.switchOptions(single, ExerciseLibrary.all, history)
        // Most recently done substitute first; the fake history dates pec deck after the fly.
        assertEquals(
            listOf("pec-deck" to SwitchKind.SUBSTITUTE, "incline-db-fly" to SwitchKind.SUBSTITUTE),
            options.take(2).map { it.exerciseId to it.kind },
        )
        assertEquals(SwitchKind.NEW, options[2].kind)
    }

    @Test
    fun `logging is ignored while the switch choices are open`() {
        val s = chestDay()
        val opened = s.then(WorkoutAction.OpenSwitch(listOf(SwitchOption("incline-db-fly", SwitchKind.IN_PLAN))))
        assertEquals(opened, opened.then(log()))
        assertEquals(s.copy(switchOptions = null), opened.then(WorkoutAction.CancelSwitch))
    }

    @Test
    fun `undo brings back the last set, even after the card moved on`() {
        val s = chestDay().then(log(), log(), WorkoutAction.UndoLast)
        assertEquals(0, s.current)
        assertEquals(1, s.items[0].logged.size)
        assertEquals(SetValues(40.0, 8), s.draft)
        assertEquals("Undone: 40 × 8", s.notice)
    }

    @Test
    fun `finishing every exercise completes the workout`() {
        val s = chestDay().then(*Array(7) { log() })
        assertTrue(s.isComplete)
        assertEquals("Workout done ✓ · End when you're ready", s.notice)
        assertEquals(s, s.then(log()))
    }

    @Test
    fun `without history the plan's start values come first, then nothing`() {
        val empty = FakeContext()
        val s = WorkoutReducer.start(
            null, "First", Readiness.NORMAL,
            listOf(WorkoutItem("bench-press", 3, startWeightKg = 50.0, startReps = 8), WorkoutItem("lat-pulldown", 3)),
            0, empty,
        )
        assertEquals(SetValues(50.0, 8) to DraftOrigin.PLAN, s.draft to s.draftOrigin)
        assertEquals(
            SetValues(0.0, 10) to DraftOrigin.NONE,
            WorkoutReducer.proposal(s.items[1], Readiness.NORMAL, empty),
        )
    }

    @Test
    fun `reps in reserve attach to the last logged set`() {
        val s = chestDay().then(log(), WorkoutAction.SetLastRir(1))
        assertEquals(1, s.items[0].logged.last().rir)
    }
}
