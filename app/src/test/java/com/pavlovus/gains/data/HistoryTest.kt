package com.pavlovus.gains.data

import com.pavlovus.gains.domain.Readiness
import com.pavlovus.gains.domain.SetValues
import org.junit.Assert.assertEquals
import org.junit.Test

class HistoryTest {

    private fun row(session: Long, at: Long, exercise: String, position: Int, kg: Double, reps: Int, readiness: Readiness = Readiness.NORMAL) =
        HistoryRow(session, at, readiness, exercise, position, kg, reps)

    @Test
    fun `rows group into sessions per exercise, oldest first, sets in order`() {
        val history = History.from(
            listOf(
                row(2, 200, "press", 1, 40.0, 9, Readiness.LOW),
                row(1, 100, "press", 0, 40.0, 8),
                row(2, 200, "press", 0, 40.0, 8, Readiness.LOW),
                row(2, 200, "fly", 0, 12.0, 10, Readiness.LOW),
            ),
        )
        val press = history.sessionsOf("press")
        assertEquals(listOf(1L, 2L), press.map { it.sessionId })
        assertEquals(listOf(SetValues(40.0, 8), SetValues(40.0, 9)), press[1].sets)
        assertEquals(Readiness.LOW, history.lastSessions.getValue("press").readiness)
        assertEquals(1, history.sessionsOf("fly").size)
        assertEquals(emptyList<Any>(), history.sessionsOf("squat"))
    }
}
