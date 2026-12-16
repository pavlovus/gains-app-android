package com.pavlovus.gains.domain

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToLong

/**
 * A starting weight for an exercise the lifter has never done, worked out from a similar one he has.
 *
 * The estimate is a heuristic, stated openly in the UI: the total load of the source set is scaled by
 * the ratio of the two exercises' typical capacity (equipment × movement), then converted to per side
 * if needed and rounded to the target's weight step. On a low-energy day it is rounded down, never up.
 */
data class Suggestion(
    val source: Exercise,
    val sourceSession: ExerciseSession,
    val sourceSet: SetValues,
    /** Target weight before rounding, in the target's own unit (per side when the target is per side). */
    val exactKg: Double,
    val weightKg: Double,
    val reps: Int,
    val roundedDown: Boolean,
) {
    /** Target weight as a share of the source weight, e.g. 0.25 for "≈ ¼ of your pec deck". */
    val ratio: Double get() = exactKg / sourceSet.weightKg
}

object Suggestions {

    fun capacity(exercise: Exercise): Double? =
        exercise.capacityOverride ?: exercise.equipment.capacity?.let { it * exercise.movement.capacity }

    /**
     * @param history the last session of every exercise the lifter has done, keyed by exercise id.
     */
    fun suggest(
        target: Exercise,
        exercises: Collection<Exercise>,
        history: Map<String, ExerciseSession>,
        readiness: Readiness,
    ): Suggestion? {
        val targetCapacity = capacity(target) ?: return null
        val source = exercises
            .asSequence()
            .filter { it.id != target.id && it.muscle == target.muscle && capacity(it) != null }
            .mapNotNull { ex -> history[ex.id]?.let { ex to it } }
            .filter { (_, session) -> session.sets.any { it.weightKg > 0.0 } }
            // Most recent first; on the same day prefer the same equipment, it converts most reliably.
            .sortedWith(
                compareByDescending<Pair<Exercise, ExerciseSession>> { it.second.startedAtMillis }
                    .thenByDescending { it.first.equipment == target.equipment },
            )
            .firstOrNull() ?: return null

        val (sourceExercise, session) = source
        val sourceSet = session.sets.filter { it.weightKg > 0.0 }
            .maxWith(compareBy<SetValues> { it.weightKg }.thenBy { it.reps })
        val sourceTotal = sourceSet.weightKg * sides(sourceExercise)
        val targetTotal = sourceTotal * targetCapacity / capacity(sourceExercise)!!
        val exact = targetTotal / sides(target)
        val weight = round(exact, target.weightStep, down = readiness == Readiness.LOW)
        return Suggestion(
            source = sourceExercise,
            sourceSession = session,
            sourceSet = sourceSet,
            exactKg = exact,
            weightKg = weight,
            reps = sourceSet.reps,
            roundedDown = readiness == Readiness.LOW && weight < round(exact, target.weightStep, down = false),
        )
    }

    private fun sides(exercise: Exercise) = if (exercise.perSide) 2 else 1

    internal fun round(kg: Double, step: Double, down: Boolean): Double {
        val steps = kg / step
        // The epsilon keeps 11.25 / 1.25 = 8.999… from flooring to 8.
        val whole = if (down) floor(steps + 1e-9) else (steps + 1e-9).roundToLong().toDouble()
        return (whole * step).coerceAtLeast(step)
    }

    /** "¼", "½", "×1.6": how the ratio is shown to the lifter. */
    fun describeRatio(ratio: Double): String {
        val fractions = listOf(0.25 to "¼", 1.0 / 3 to "⅓", 0.4 to "⅖", 0.5 to "½", 0.6 to "⅗", 2.0 / 3 to "⅔", 0.75 to "¾", 1.0 to "the same as")
        fractions.firstOrNull { abs(it.first - ratio) < 0.02 }?.let { return it.second }
        return "×" + formatNumber(ratio)
    }
}

fun formatKg(kg: Double): String = formatNumber(kg)

private fun formatNumber(value: Double): String {
    val rounded = (value * 100).roundToLong() / 100.0
    return if (rounded % 1.0 == 0.0) rounded.toLong().toString() else rounded.toString().trimEnd('0').trimEnd('.')
}

fun SetValues.label(): String = "${formatKg(weightKg)} × $reps"
