package com.pavlovus.gains.domain

import kotlinx.serialization.Serializable

enum class MuscleGroup(val label: String) {
    CHEST("Chest"), BACK("Back"), SHOULDERS("Shoulders"), BICEPS("Biceps"), TRICEPS("Triceps"),
    QUADS("Quads"), HAMSTRINGS("Hamstrings"), GLUTES("Glutes"), CALVES("Calves"), CORE("Core"),
}

/**
 * How much weight a lifter typically moves on this kind of equipment, relative to a barbell.
 * Used only to estimate a starting weight for an exercise with no history; see [Suggestions].
 */
enum class Equipment(val label: String, val capacity: Double?) {
    BARBELL("Barbell", 1.0),
    SMITH("Smith machine", 1.0),
    MACHINE("Machine", 1.0),
    DUMBBELL("Dumbbells", 0.8),
    KETTLEBELL("Kettlebell", 0.8),
    CABLE("Cable", 0.5),
    BODYWEIGHT("Bodyweight", null),
}

enum class Movement(val label: String, val capacity: Double) {
    COMPOUND("Compound", 1.0),
    ISOLATION("Isolation", 0.5),
}

@Serializable
data class Exercise(
    val id: String,
    val name: String,
    val muscle: MuscleGroup,
    val equipment: Equipment,
    val movement: Movement,
    /** True when the weight entered is per hand or per side (dumbbells, cable flies). */
    val perSide: Boolean,
    val weightStep: Double,
    val custom: Boolean = false,
)

enum class Readiness { NORMAL, LOW }

/** Where an interaction came from: the workout card (lock screen or shade) or the app. Kept for the field test. */
enum class Surface { CARD, APP }

@Serializable
data class LoggedSet(
    val weightKg: Double,
    val reps: Int,
    val rir: Int? = null,
    val atMillis: Long,
    val surface: Surface,
)

@Serializable
data class SetValues(val weightKg: Double, val reps: Int)

/** One finished session of one exercise, as history sees it. */
data class ExerciseSession(
    val sessionId: Long,
    val startedAtMillis: Long,
    val readiness: Readiness,
    val sets: List<SetValues>,
)

data class Plan(val id: Long, val name: String, val items: List<PlanItem>)

data class PlanItem(val exerciseId: String, val sets: Int)
