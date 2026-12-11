package com.pavlovus.gains.spike

/**
 * Minimal workout state for the lock-screen spike. Pure and immutable, so it can be
 * unit-tested without Android; the full app replaces it with the real workout reducer.
 */
data class SpikeWorkout(
    val exercises: List<String> = listOf("Incline barbell press", "Incline DB fly"),
    val exerciseIndex: Int = 0,
    val plannedSets: Int = 3,
    val weightKg: Double = 40.0,
    val reps: Int = 8,
    val todaySets: List<String> = emptyList(),
    val lastTime: String = "40 × 8 · 40 × 8 · 40 × 7",
    val doneMessage: String? = null,
) {
    val exerciseName: String get() = exercises[exerciseIndex]
    val setNumber: Int get() = todaySets.size + 1
    val isFinished: Boolean get() = exerciseIndex == exercises.lastIndex && todaySets.size >= plannedSets
    val proposal: String get() = "${formatKg(weightKg)} × $reps"

    fun reduce(action: SpikeAction): SpikeWorkout = when (action) {
        SpikeAction.WeightDown -> copy(weightKg = (weightKg - WEIGHT_STEP).coerceAtLeast(0.0), doneMessage = null)
        SpikeAction.WeightUp -> copy(weightKg = weightKg + WEIGHT_STEP, doneMessage = null)
        SpikeAction.RepsDown -> copy(reps = (reps - 1).coerceAtLeast(1), doneMessage = null)
        SpikeAction.RepsUp -> copy(reps = reps + 1, doneMessage = null)
        SpikeAction.Log -> log()
    }

    private fun log(): SpikeWorkout {
        if (isFinished) return this
        val sets = todaySets + proposal
        if (sets.size < plannedSets) return copy(todaySets = sets, doneMessage = null)
        if (exerciseIndex == exercises.lastIndex) return copy(todaySets = sets, doneMessage = "Workout done ✓")
        // Moving on must be announced: in Iteration 2 the silent switch went unnoticed (PR3).
        val next = exerciseIndex + 1
        return copy(
            exerciseIndex = next,
            todaySets = emptyList(),
            weightKg = 12.0,
            reps = 10,
            lastTime = "12 × 10 · 12 × 10 · 12 × 9",
            doneMessage = "${exercises[exerciseIndex]} done ✓ · Next: ${exercises[next]}",
        )
    }

    companion object {
        const val WEIGHT_STEP = 2.5
    }
}

enum class SpikeAction { WeightDown, WeightUp, RepsDown, RepsUp, Log }

fun formatKg(kg: Double): String =
    if (kg % 1.0 == 0.0) kg.toInt().toString() else "%.1f".format(java.util.Locale.ROOT, kg).trimEnd('0').trimEnd('.')
