package com.pavlovus.gains.domain

import kotlin.math.abs

/**
 * The change chip shown next to a session in history ("+2 reps", "+2.5 kg, +1 set").
 * Raw weight × reps stays the primary display (R6); the chip only summarises the difference.
 */
object Progress {

    fun describeChange(previous: List<SetValues>, current: List<SetValues>): String {
        if (previous.isEmpty() || current.isEmpty()) return "first time"
        val parts = mutableListOf<String>()

        val weightDelta = current.maxOf { it.weightKg } - previous.maxOf { it.weightKg }
        if (abs(weightDelta) > 1e-9) {
            parts += signed(weightDelta, formatKg(abs(weightDelta)) + " kg")
        } else {
            // Same top weight: compare reps set by set over the sets both sessions have.
            val shared = minOf(previous.size, current.size)
            val repsDelta = (0 until shared).sumOf { current[it].reps - previous[it].reps }
            if (repsDelta != 0) parts += signed(repsDelta.toDouble(), plural(abs(repsDelta), "rep"))
        }

        val setsDelta = current.size - previous.size
        if (setsDelta != 0) parts += signed(setsDelta.toDouble(), plural(abs(setsDelta), "set"))

        return if (parts.isEmpty()) "same as before" else parts.joinToString(", ")
    }

    private fun signed(delta: Double, magnitude: String) = (if (delta > 0) "+" else "−") + magnitude

    private fun plural(n: Int, word: String) = "$n $word" + if (n == 1) "" else "s"
}
