package com.pavlovus.gains.domain

import com.pavlovus.gains.domain.Equipment.BARBELL
import com.pavlovus.gains.domain.Equipment.BODYWEIGHT
import com.pavlovus.gains.domain.Equipment.CABLE
import com.pavlovus.gains.domain.Equipment.DUMBBELL
import com.pavlovus.gains.domain.Equipment.MACHINE
import com.pavlovus.gains.domain.Equipment.SMITH
import com.pavlovus.gains.domain.MuscleGroup.BACK
import com.pavlovus.gains.domain.MuscleGroup.BICEPS
import com.pavlovus.gains.domain.MuscleGroup.CALVES
import com.pavlovus.gains.domain.MuscleGroup.CHEST
import com.pavlovus.gains.domain.MuscleGroup.CORE
import com.pavlovus.gains.domain.MuscleGroup.GLUTES
import com.pavlovus.gains.domain.MuscleGroup.HAMSTRINGS
import com.pavlovus.gains.domain.MuscleGroup.QUADS
import com.pavlovus.gains.domain.MuscleGroup.SHOULDERS
import com.pavlovus.gains.domain.MuscleGroup.TRICEPS
import com.pavlovus.gains.domain.Movement.COMPOUND
import com.pavlovus.gains.domain.Movement.ISOLATION

/** Built-in exercises. Users add their own with the same fields, so suggestions work for those too. */
object ExerciseLibrary {

    val all: List<Exercise> = listOf(
        // Chest
        ex("bench-press", "Bench press", CHEST, BARBELL, COMPOUND),
        ex("incline-bench-press", "Incline barbell press", CHEST, BARBELL, COMPOUND),
        ex("db-bench-press", "Dumbbell bench press", CHEST, DUMBBELL, COMPOUND),
        ex("incline-db-press", "Incline dumbbell press", CHEST, DUMBBELL, COMPOUND),
        ex("smith-incline-press", "Smith incline press", CHEST, SMITH, COMPOUND),
        ex("chest-press-machine", "Chest press machine", CHEST, MACHINE, COMPOUND, step = 5.0),
        ex("incline-db-fly", "Incline dumbbell fly", CHEST, DUMBBELL, ISOLATION),
        ex("pec-deck", "Pec deck fly", CHEST, MACHINE, ISOLATION, step = 5.0),
        ex("cable-fly", "Cable fly", CHEST, CABLE, ISOLATION, perSide = true),
        ex("dips", "Dips", CHEST, BODYWEIGHT, COMPOUND),
        ex("push-up", "Push-up", CHEST, BODYWEIGHT, COMPOUND),
        // Back
        ex("deadlift", "Deadlift", BACK, BARBELL, COMPOUND, step = 5.0),
        ex("barbell-row", "Barbell row", BACK, BARBELL, COMPOUND),
        ex("db-row", "One-arm dumbbell row", BACK, DUMBBELL, COMPOUND),
        ex("lat-pulldown", "Lat pulldown", BACK, CABLE, COMPOUND, step = 5.0),
        ex("seated-cable-row", "Seated cable row", BACK, CABLE, COMPOUND, step = 5.0),
        ex("machine-row", "Machine row", BACK, MACHINE, COMPOUND, step = 5.0),
        ex("pull-up", "Pull-up", BACK, BODYWEIGHT, COMPOUND),
        // Shoulders
        ex("overhead-press", "Overhead press", SHOULDERS, BARBELL, COMPOUND),
        ex("db-shoulder-press", "Dumbbell shoulder press", SHOULDERS, DUMBBELL, COMPOUND),
        ex("shoulder-press-machine", "Shoulder press machine", SHOULDERS, MACHINE, COMPOUND, step = 5.0),
        ex("lateral-raise", "Dumbbell lateral raise", SHOULDERS, DUMBBELL, ISOLATION, step = 1.0),
        ex("cable-lateral-raise", "Cable lateral raise", SHOULDERS, CABLE, ISOLATION, perSide = true, step = 1.25),
        ex("rear-delt-fly", "Reverse pec deck", SHOULDERS, MACHINE, ISOLATION, step = 5.0),
        // Arms
        ex("barbell-curl", "Barbell curl", BICEPS, BARBELL, ISOLATION),
        ex("db-curl", "Dumbbell curl", BICEPS, DUMBBELL, ISOLATION, step = 1.0),
        ex("cable-curl", "Cable curl", BICEPS, CABLE, ISOLATION),
        ex("hammer-curl", "Hammer curl", BICEPS, DUMBBELL, ISOLATION, step = 1.0),
        ex("triceps-pushdown", "Triceps pushdown", TRICEPS, CABLE, ISOLATION),
        ex("overhead-cable-extension", "Overhead cable extension", TRICEPS, CABLE, ISOLATION),
        ex("skull-crusher", "Skull crusher", TRICEPS, BARBELL, ISOLATION),
        ex("close-grip-bench", "Close-grip bench press", TRICEPS, BARBELL, COMPOUND),
        // Legs
        ex("back-squat", "Back squat", QUADS, BARBELL, COMPOUND),
        ex("hack-squat", "Hack squat", QUADS, MACHINE, COMPOUND, step = 5.0),
        ex("leg-press", "Leg press", QUADS, MACHINE, COMPOUND, step = 5.0),
        ex("leg-extension", "Leg extension", QUADS, MACHINE, ISOLATION, step = 5.0),
        ex("bulgarian-split-squat", "Bulgarian split squat", QUADS, DUMBBELL, COMPOUND),
        ex("romanian-deadlift", "Romanian deadlift", HAMSTRINGS, BARBELL, COMPOUND),
        ex("leg-curl", "Leg curl", HAMSTRINGS, MACHINE, ISOLATION, step = 5.0),
        ex("hip-thrust", "Hip thrust", GLUTES, BARBELL, COMPOUND, step = 5.0),
        ex("standing-calf-raise", "Standing calf raise", CALVES, MACHINE, ISOLATION, step = 5.0),
        // Core
        ex("cable-crunch", "Cable crunch", CORE, CABLE, ISOLATION, step = 5.0),
        ex("hanging-leg-raise", "Hanging leg raise", CORE, BODYWEIGHT, ISOLATION),
    )

    private val byId = all.associateBy { it.id }

    fun find(id: String): Exercise? = byId[id]

    private fun ex(
        id: String,
        name: String,
        muscle: MuscleGroup,
        equipment: Equipment,
        movement: Movement,
        perSide: Boolean = equipment == DUMBBELL,
        step: Double = 2.5,
    ) = Exercise(id, name, muscle, equipment, movement, perSide, if (equipment == BODYWEIGHT) 1.0 else step)
}
