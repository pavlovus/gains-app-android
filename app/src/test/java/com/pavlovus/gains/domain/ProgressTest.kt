package com.pavlovus.gains.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ProgressTest {

    @Test
    fun `answers the Iteration 2 history questions`() {
        val nov18 = sets(40 to 8, 40 to 7)
        val nov24 = sets(40 to 9, 40 to 8)
        val nov29 = sets(40 to 8, 40 to 8)
        val today = sets(40 to 8, 40 to 9)
        assertEquals("+2 reps", Progress.describeChange(nov18, nov24))
        assertEquals("−1 rep", Progress.describeChange(nov24, nov29))
        assertEquals("+1 rep", Progress.describeChange(nov29, today))
    }

    @Test
    fun `a heavier top set is reported as weight, with any change in sets`() {
        assertEquals("+2.5 kg, +1 set", Progress.describeChange(sets(40 to 8, 40 to 8), sets(42.5 to 8, 42.5 to 7, 40 to 8)))
        assertEquals("−5 kg", Progress.describeChange(sets(50 to 5), sets(45 to 5)))
    }

    @Test
    fun `identical sessions and first sessions`() {
        assertEquals("same as before", Progress.describeChange(sets(40 to 8), sets(40 to 8)))
        assertEquals("first time", Progress.describeChange(emptyList(), sets(40 to 8)))
    }
}
