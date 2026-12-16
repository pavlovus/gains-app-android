package com.pavlovus.gains.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SuggestionsTest {

    private val cableFly = ExerciseLibrary.find("cable-fly")!!

    @Test
    fun `pec deck to cable fly is a quarter per side, as in the Iteration 2 scenario`() {
        val ctx = FakeContext(mapOf("pec-deck" to sets(45 to 12, 45 to 11)))
        val normal = ctx.suggestion("cable-fly", Readiness.NORMAL)!!
        assertEquals("pec-deck", normal.source.id)
        assertEquals(11.25, normal.exactKg, 1e-9)
        assertEquals(12.5, normal.weightKg, 1e-9)
        assertEquals(12, normal.reps)
        assertEquals("¼", Suggestions.describeRatio(normal.ratio))
        assertFalse(normal.roundedDown)
    }

    @Test
    fun `a low-energy day rounds down instead of up`() {
        val ctx = FakeContext(mapOf("pec-deck" to sets(45 to 12)))
        val low = ctx.suggestion("cable-fly", Readiness.LOW)!!
        assertEquals(10.0, low.weightKg, 1e-9)
        assertTrue(low.roundedDown)
    }

    @Test
    fun `barbell to dumbbells keeps four fifths of the load, split between hands`() {
        val suggestion = FakeContext(mapOf("bench-press" to sets(60 to 8))).suggestion("db-bench-press", Readiness.NORMAL)!!
        assertEquals(24.0, suggestion.exactKg, 1e-9)
        assertEquals(25.0, suggestion.weightKg, 1e-9) // nearest 2.5 kg dumbbell step
    }

    @Test
    fun `the most recent exercise for the same muscle is the source`() {
        val ctx = FakeContext(mapOf("bench-press" to sets(60 to 8), "pec-deck" to sets(45 to 12)))
        assertEquals("pec-deck", ctx.suggestion("cable-fly", Readiness.NORMAL)!!.source.id)
    }

    @Test
    fun `the heaviest set of the source session is used`() {
        val ctx = FakeContext(mapOf("pec-deck" to sets(40 to 12, 50 to 8, 45 to 10)))
        assertEquals(SetValues(50.0, 8), ctx.suggestion("cable-fly", Readiness.NORMAL)!!.sourceSet)
    }

    @Test
    fun `no suggestion without history for the muscle or for bodyweight exercises`() {
        assertNull(FakeContext(mapOf("back-squat" to sets(100 to 5))).suggestion("cable-fly", Readiness.NORMAL))
        assertNull(FakeContext(mapOf("bench-press" to sets(60 to 8))).suggestion("dips", Readiness.NORMAL))
    }

    @Test
    fun `a tiny estimate still rounds up to one weight step`() {
        val ctx = FakeContext(mapOf("db-curl" to sets(2 to 12)))
        assertEquals(2.5, ctx.suggestion("cable-curl", Readiness.LOW)!!.weightKg, 1e-9)
    }

    @Test
    fun `rounding does not lose a step to floating point error`() {
        assertEquals(11.25, Suggestions.round(11.25, 1.25, down = true), 1e-9)
        assertEquals(cableFly.weightStep, Suggestions.round(0.1, cableFly.weightStep, down = true), 1e-9)
    }
}
