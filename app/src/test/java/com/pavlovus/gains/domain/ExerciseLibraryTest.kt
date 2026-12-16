package com.pavlovus.gains.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExerciseLibraryTest {

    private val ids = ExerciseLibrary.all.map { it.id }

    @Test
    fun `ids and names are unique`() {
        assertEquals(ids.size, ids.toSet().size)
        val names = ExerciseLibrary.all.map { it.name.lowercase() }
        assertEquals(names.size, names.toSet().size)
    }

    @Test
    fun `ids already stored in plans and history still exist`() {
        // The 0.2.0 library; removing any of these would orphan saved plans and sessions.
        val shipped = listOf(
            "bench-press", "incline-bench-press", "db-bench-press", "incline-db-press", "smith-incline-press",
            "chest-press-machine", "incline-db-fly", "pec-deck", "cable-fly", "dips", "push-up", "deadlift",
            "barbell-row", "db-row", "lat-pulldown", "seated-cable-row", "machine-row", "pull-up", "overhead-press",
            "db-shoulder-press", "shoulder-press-machine", "lateral-raise", "cable-lateral-raise", "rear-delt-fly",
            "barbell-curl", "db-curl", "cable-curl", "hammer-curl", "triceps-pushdown", "overhead-cable-extension",
            "skull-crusher", "close-grip-bench", "back-squat", "hack-squat", "leg-press", "leg-extension",
            "bulgarian-split-squat", "romanian-deadlift", "leg-curl", "hip-thrust", "standing-calf-raise",
            "cable-crunch", "hanging-leg-raise",
        )
        assertEquals(emptyList<String>(), shipped.filterNot { it in ids })
    }

    @Test
    fun `every muscle group has enough choices to switch between`() {
        val perMuscle = ExerciseLibrary.all.groupingBy { it.muscle }.eachCount()
        MuscleGroup.entries.forEach { assertTrue("${it.label}: ${perMuscle[it]}", (perMuscle[it] ?: 0) >= 3) }
        assertTrue(ExerciseLibrary.all.size >= 120)
    }

    @Test
    fun `weighted exercises have a positive step and bodyweight ones never get a suggestion`() {
        ExerciseLibrary.all.forEach { assertTrue(it.id, it.weightStep > 0) }
        ExerciseLibrary.all.filter { it.equipment == Equipment.BODYWEIGHT }
            .forEach { assertEquals(it.id, null, Suggestions.capacity(it)) }
    }

    @Test
    fun `a leg press suggestion from a squat accounts for the heavier machine`() {
        val ctx = FakeContext(mapOf("back-squat" to sets(100 to 8)))
        assertEquals(200.0, ctx.suggestion("leg-press", Readiness.NORMAL)!!.weightKg, 1e-9)
    }
}
