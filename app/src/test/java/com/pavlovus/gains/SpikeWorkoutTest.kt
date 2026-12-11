package com.pavlovus.gains

import com.pavlovus.gains.spike.SpikeAction
import com.pavlovus.gains.spike.SpikeWorkout
import com.pavlovus.gains.spike.formatKg
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpikeWorkoutTest {

    @Test
    fun `logging keeps today's sets on the card`() {
        val state = SpikeWorkout().reduce(SpikeAction.Log).reduce(SpikeAction.RepsUp).reduce(SpikeAction.Log)
        assertEquals(listOf("40 × 8", "40 × 9"), state.todaySets)
        assertEquals(3, state.setNumber)
    }

    @Test
    fun `finishing the planned sets announces the next exercise`() {
        var state = SpikeWorkout()
        repeat(3) { state = state.reduce(SpikeAction.Log) }
        assertEquals("Incline DB fly", state.exerciseName)
        assertTrue(state.todaySets.isEmpty())
        assertEquals("Incline barbell press done ✓ · Next: Incline DB fly", state.doneMessage)
    }

    @Test
    fun `a stepper tap clears the announcement`() {
        var state = SpikeWorkout()
        repeat(3) { state = state.reduce(SpikeAction.Log) }
        assertNull(state.reduce(SpikeAction.WeightUp).doneMessage)
    }

    @Test
    fun `steppers never go below zero kg or one rep`() {
        var state = SpikeWorkout(weightKg = 2.5, reps = 1)
        repeat(3) { state = state.reduce(SpikeAction.WeightDown).reduce(SpikeAction.RepsDown) }
        assertEquals(0.0, state.weightKg, 0.0)
        assertEquals(1, state.reps)
    }

    @Test
    fun `logging after the workout is finished changes nothing`() {
        var state = SpikeWorkout()
        repeat(6) { state = state.reduce(SpikeAction.Log) }
        assertTrue(state.isFinished)
        assertEquals(state, state.reduce(SpikeAction.Log))
    }

    @Test
    fun `weights print without trailing zeros`() {
        assertEquals("40", formatKg(40.0))
        assertEquals("12.5", formatKg(12.5))
    }
}
