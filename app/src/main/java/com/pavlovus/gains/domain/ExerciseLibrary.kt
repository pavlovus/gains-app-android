package com.pavlovus.gains.domain

import com.pavlovus.gains.domain.Equipment.BARBELL
import com.pavlovus.gains.domain.Equipment.BODYWEIGHT
import com.pavlovus.gains.domain.Equipment.CABLE
import com.pavlovus.gains.domain.Equipment.DUMBBELL
import com.pavlovus.gains.domain.Equipment.KETTLEBELL
import com.pavlovus.gains.domain.Equipment.MACHINE
import com.pavlovus.gains.domain.Equipment.SMITH
import com.pavlovus.gains.domain.MuscleGroup.ADDUCTORS
import com.pavlovus.gains.domain.MuscleGroup.BACK
import com.pavlovus.gains.domain.MuscleGroup.BICEPS
import com.pavlovus.gains.domain.MuscleGroup.CALVES
import com.pavlovus.gains.domain.MuscleGroup.CHEST
import com.pavlovus.gains.domain.MuscleGroup.CORE
import com.pavlovus.gains.domain.MuscleGroup.FOREARMS
import com.pavlovus.gains.domain.MuscleGroup.GLUTES
import com.pavlovus.gains.domain.MuscleGroup.HAMSTRINGS
import com.pavlovus.gains.domain.MuscleGroup.QUADS
import com.pavlovus.gains.domain.MuscleGroup.SHOULDERS
import com.pavlovus.gains.domain.MuscleGroup.TRAPS
import com.pavlovus.gains.domain.MuscleGroup.TRICEPS
import com.pavlovus.gains.domain.Movement.COMPOUND
import com.pavlovus.gains.domain.Movement.ISOLATION

/**
 * Built-in exercises. Users add their own with the same fields, so suggestions work for those too.
 *
 * Ids are stored in plans and history: never change or reuse one, only add.
 */
object ExerciseLibrary {

    val all: List<Exercise> = listOf(
        // Chest
        ex("bench-press", "Bench press", CHEST, BARBELL, COMPOUND),
        ex("incline-bench-press", "Incline barbell press", CHEST, BARBELL, COMPOUND),
        ex("decline-bench-press", "Decline bench press", CHEST, BARBELL, COMPOUND),
        ex("smith-bench-press", "Smith bench press", CHEST, SMITH, COMPOUND),
        ex("smith-incline-press", "Smith incline press", CHEST, SMITH, COMPOUND),
        ex("db-bench-press", "Dumbbell bench press", CHEST, DUMBBELL, COMPOUND),
        ex("incline-db-press", "Incline dumbbell press", CHEST, DUMBBELL, COMPOUND),
        ex("decline-db-press", "Decline dumbbell press", CHEST, DUMBBELL, COMPOUND),
        ex("chest-press-machine", "Chest press machine", CHEST, MACHINE, COMPOUND, step = 5.0),
        ex("incline-chest-press-machine", "Incline chest press machine", CHEST, MACHINE, COMPOUND, step = 5.0),
        ex("plate-loaded-chest-press", "Plate-loaded chest press", CHEST, MACHINE, COMPOUND, perSide = true),
        ex("db-fly", "Dumbbell fly", CHEST, DUMBBELL, ISOLATION),
        ex("incline-db-fly", "Incline dumbbell fly", CHEST, DUMBBELL, ISOLATION),
        ex("pec-deck", "Pec deck fly", CHEST, MACHINE, ISOLATION, step = 5.0),
        ex("cable-fly", "Cable fly", CHEST, CABLE, ISOLATION, perSide = true),
        ex("low-to-high-cable-fly", "Low-to-high cable fly", CHEST, CABLE, ISOLATION, perSide = true, step = 1.25),
        ex("high-to-low-cable-fly", "High-to-low cable fly", CHEST, CABLE, ISOLATION, perSide = true),
        ex("dips", "Dips", CHEST, BODYWEIGHT, COMPOUND),
        ex("push-up", "Push-up", CHEST, BODYWEIGHT, COMPOUND),

        // Back
        ex("deadlift", "Deadlift", BACK, BARBELL, COMPOUND, step = 5.0),
        ex("rack-pull", "Rack pull", BACK, BARBELL, COMPOUND, step = 5.0, capacity = 1.2),
        ex("barbell-row", "Barbell row", BACK, BARBELL, COMPOUND),
        ex("pendlay-row", "Pendlay row", BACK, BARBELL, COMPOUND),
        ex("t-bar-row", "T-bar row", BACK, BARBELL, COMPOUND),
        ex("db-row", "One-arm dumbbell row", BACK, DUMBBELL, COMPOUND),
        ex("chest-supported-db-row", "Chest-supported dumbbell row", BACK, DUMBBELL, COMPOUND),
        ex("lat-pulldown", "Lat pulldown", BACK, CABLE, COMPOUND, step = 5.0),
        ex("close-grip-pulldown", "Close-grip lat pulldown", BACK, CABLE, COMPOUND, step = 5.0),
        ex("single-arm-pulldown", "Single-arm lat pulldown", BACK, CABLE, COMPOUND, perSide = true),
        ex("lat-pulldown-machine", "Lat pulldown machine", BACK, MACHINE, COMPOUND, step = 5.0),
        ex("seated-cable-row", "Seated cable row", BACK, CABLE, COMPOUND, step = 5.0),
        ex("machine-row", "Machine row", BACK, MACHINE, COMPOUND, step = 5.0),
        ex("high-row-machine", "High row machine", BACK, MACHINE, COMPOUND, step = 5.0),
        ex("straight-arm-pulldown", "Straight-arm pulldown", BACK, CABLE, ISOLATION),
        ex("cable-pullover", "Cable pullover", BACK, CABLE, ISOLATION),
        ex("pull-up", "Pull-up", BACK, BODYWEIGHT, COMPOUND),
        ex("chin-up", "Chin-up", BACK, BODYWEIGHT, COMPOUND),
        ex("inverted-row", "Inverted row", BACK, BODYWEIGHT, COMPOUND),
        ex("back-extension", "Back extension", BACK, BODYWEIGHT, ISOLATION),

        // Traps
        ex("barbell-shrug", "Barbell shrug", TRAPS, BARBELL, ISOLATION, step = 5.0, capacity = 1.0),
        ex("db-shrug", "Dumbbell shrug", TRAPS, DUMBBELL, ISOLATION, capacity = 0.8),
        ex("upright-row", "Upright row", TRAPS, BARBELL, COMPOUND, capacity = 0.5),
        ex("farmers-carry", "Farmer's carry", TRAPS, DUMBBELL, COMPOUND),

        // Shoulders
        ex("overhead-press", "Overhead press", SHOULDERS, BARBELL, COMPOUND),
        ex("push-press", "Push press", SHOULDERS, BARBELL, COMPOUND),
        ex("smith-shoulder-press", "Smith shoulder press", SHOULDERS, SMITH, COMPOUND),
        ex("db-shoulder-press", "Dumbbell shoulder press", SHOULDERS, DUMBBELL, COMPOUND),
        ex("arnold-press", "Arnold press", SHOULDERS, DUMBBELL, COMPOUND),
        ex("shoulder-press-machine", "Shoulder press machine", SHOULDERS, MACHINE, COMPOUND, step = 5.0),
        ex("landmine-press", "Landmine press", SHOULDERS, BARBELL, COMPOUND),
        ex("lateral-raise", "Dumbbell lateral raise", SHOULDERS, DUMBBELL, ISOLATION, step = 1.0),
        ex("cable-lateral-raise", "Cable lateral raise", SHOULDERS, CABLE, ISOLATION, perSide = true, step = 1.25),
        ex("machine-lateral-raise", "Lateral raise machine", SHOULDERS, MACHINE, ISOLATION, step = 5.0),
        ex("db-front-raise", "Dumbbell front raise", SHOULDERS, DUMBBELL, ISOLATION, step = 1.0),
        ex("cable-front-raise", "Cable front raise", SHOULDERS, CABLE, ISOLATION),
        ex("rear-delt-fly", "Reverse pec deck", SHOULDERS, MACHINE, ISOLATION, step = 5.0),
        ex("db-rear-delt-fly", "Dumbbell rear delt fly", SHOULDERS, DUMBBELL, ISOLATION, step = 1.0),
        ex("cable-rear-delt-fly", "Cable rear delt fly", SHOULDERS, CABLE, ISOLATION, perSide = true, step = 1.25),
        ex("face-pull", "Face pull", SHOULDERS, CABLE, ISOLATION),

        // Biceps
        ex("barbell-curl", "Barbell curl", BICEPS, BARBELL, ISOLATION),
        ex("ez-bar-curl", "EZ-bar curl", BICEPS, BARBELL, ISOLATION),
        ex("preacher-curl", "EZ-bar preacher curl", BICEPS, BARBELL, ISOLATION),
        ex("preacher-curl-machine", "Preacher curl machine", BICEPS, MACHINE, ISOLATION, step = 5.0),
        ex("db-curl", "Dumbbell curl", BICEPS, DUMBBELL, ISOLATION, step = 1.0),
        ex("incline-db-curl", "Incline dumbbell curl", BICEPS, DUMBBELL, ISOLATION, step = 1.0),
        ex("hammer-curl", "Hammer curl", BICEPS, DUMBBELL, ISOLATION, step = 1.0),
        ex("concentration-curl", "Concentration curl", BICEPS, DUMBBELL, ISOLATION, step = 1.0),
        ex("cable-curl", "Cable curl", BICEPS, CABLE, ISOLATION),
        ex("bayesian-cable-curl", "Bayesian cable curl", BICEPS, CABLE, ISOLATION, perSide = true, step = 1.25),
        ex("rope-hammer-curl", "Rope hammer curl", BICEPS, CABLE, ISOLATION),

        // Triceps
        ex("triceps-pushdown", "Triceps pushdown", TRICEPS, CABLE, ISOLATION),
        ex("rope-pushdown", "Rope pushdown", TRICEPS, CABLE, ISOLATION),
        ex("single-arm-pushdown", "Single-arm pushdown", TRICEPS, CABLE, ISOLATION, perSide = true, step = 1.25),
        ex("overhead-cable-extension", "Overhead cable extension", TRICEPS, CABLE, ISOLATION),
        ex("db-overhead-extension", "Dumbbell overhead extension", TRICEPS, DUMBBELL, ISOLATION, perSide = false),
        ex("skull-crusher", "Skull crusher", TRICEPS, BARBELL, ISOLATION),
        ex("db-kickback", "Dumbbell kickback", TRICEPS, DUMBBELL, ISOLATION, step = 1.0),
        ex("triceps-dip-machine", "Triceps dip machine", TRICEPS, MACHINE, COMPOUND, step = 5.0),
        ex("close-grip-bench", "Close-grip bench press", TRICEPS, BARBELL, COMPOUND),
        ex("bench-dip", "Bench dip", TRICEPS, BODYWEIGHT, COMPOUND),

        // Forearms
        ex("wrist-curl", "Dumbbell wrist curl", FOREARMS, DUMBBELL, ISOLATION, step = 1.0),
        ex("reverse-curl", "Reverse barbell curl", FOREARMS, BARBELL, ISOLATION),
        ex("cable-wrist-curl", "Cable wrist curl", FOREARMS, CABLE, ISOLATION),

        // Quads
        ex("back-squat", "Back squat", QUADS, BARBELL, COMPOUND),
        ex("front-squat", "Front squat", QUADS, BARBELL, COMPOUND),
        ex("smith-squat", "Smith squat", QUADS, SMITH, COMPOUND),
        ex("hack-squat", "Hack squat", QUADS, MACHINE, COMPOUND, step = 5.0),
        ex("pendulum-squat", "Pendulum squat", QUADS, MACHINE, COMPOUND, step = 5.0),
        ex("belt-squat", "Belt squat", QUADS, MACHINE, COMPOUND, step = 5.0),
        ex("leg-press", "Leg press", QUADS, MACHINE, COMPOUND, step = 5.0, capacity = 2.0),
        ex("leg-extension", "Leg extension", QUADS, MACHINE, ISOLATION, step = 5.0),
        ex("goblet-squat", "Goblet squat", QUADS, DUMBBELL, COMPOUND, perSide = false),
        ex("bulgarian-split-squat", "Bulgarian split squat", QUADS, DUMBBELL, COMPOUND),
        ex("walking-lunge", "Walking lunge", QUADS, DUMBBELL, COMPOUND),
        ex("step-up", "Dumbbell step-up", QUADS, DUMBBELL, COMPOUND),
        ex("kettlebell-goblet-squat", "Kettlebell goblet squat", QUADS, KETTLEBELL, COMPOUND, perSide = false, step = 4.0),

        // Hamstrings
        ex("romanian-deadlift", "Romanian deadlift", HAMSTRINGS, BARBELL, COMPOUND),
        ex("db-romanian-deadlift", "Dumbbell Romanian deadlift", HAMSTRINGS, DUMBBELL, COMPOUND),
        ex("stiff-leg-deadlift", "Stiff-leg deadlift", HAMSTRINGS, BARBELL, COMPOUND),
        ex("good-morning", "Good morning", HAMSTRINGS, BARBELL, COMPOUND),
        ex("leg-curl", "Leg curl", HAMSTRINGS, MACHINE, ISOLATION, step = 5.0),
        ex("seated-leg-curl", "Seated leg curl", HAMSTRINGS, MACHINE, ISOLATION, step = 5.0),
        ex("lying-leg-curl", "Lying leg curl", HAMSTRINGS, MACHINE, ISOLATION, step = 5.0),
        ex("kettlebell-swing", "Kettlebell swing", HAMSTRINGS, KETTLEBELL, COMPOUND, perSide = false, step = 4.0),
        ex("nordic-curl", "Nordic curl", HAMSTRINGS, BODYWEIGHT, ISOLATION),
        ex("glute-ham-raise", "Glute-ham raise", HAMSTRINGS, BODYWEIGHT, COMPOUND),

        // Glutes
        ex("hip-thrust", "Hip thrust", GLUTES, BARBELL, COMPOUND, step = 5.0, capacity = 1.5),
        ex("hip-thrust-machine", "Hip thrust machine", GLUTES, MACHINE, COMPOUND, step = 5.0, capacity = 1.5),
        ex("glute-bridge", "Barbell glute bridge", GLUTES, BARBELL, COMPOUND, step = 5.0, capacity = 1.5),
        ex("sumo-deadlift", "Sumo deadlift", GLUTES, BARBELL, COMPOUND, step = 5.0),
        ex("cable-kickback", "Cable glute kickback", GLUTES, CABLE, ISOLATION, perSide = true, step = 1.25),
        ex("hip-abduction-machine", "Hip abduction machine", GLUTES, MACHINE, ISOLATION, step = 5.0),

        // Adductors
        ex("hip-adduction-machine", "Hip adduction machine", ADDUCTORS, MACHINE, ISOLATION, step = 5.0),
        ex("cable-hip-adduction", "Cable hip adduction", ADDUCTORS, CABLE, ISOLATION, perSide = true, step = 1.25),
        ex("copenhagen-plank", "Copenhagen plank", ADDUCTORS, BODYWEIGHT, ISOLATION),

        // Calves
        ex("standing-calf-raise", "Standing calf raise", CALVES, MACHINE, ISOLATION, step = 5.0, capacity = 1.0),
        ex("seated-calf-raise", "Seated calf raise", CALVES, MACHINE, ISOLATION, step = 5.0),
        ex("leg-press-calf-raise", "Calf press on leg press", CALVES, MACHINE, ISOLATION, step = 5.0, capacity = 1.5),
        ex("smith-calf-raise", "Smith calf raise", CALVES, SMITH, ISOLATION, capacity = 1.0),
        ex("db-calf-raise", "Single-leg dumbbell calf raise", CALVES, DUMBBELL, ISOLATION, perSide = false),

        // Core
        ex("cable-crunch", "Cable crunch", CORE, CABLE, ISOLATION, step = 5.0),
        ex("crunch-machine", "Crunch machine", CORE, MACHINE, ISOLATION, step = 5.0),
        ex("pallof-press", "Pallof press", CORE, CABLE, ISOLATION, perSide = true, step = 1.25),
        ex("cable-woodchop", "Cable woodchop", CORE, CABLE, ISOLATION, perSide = true, step = 1.25),
        ex("hanging-leg-raise", "Hanging leg raise", CORE, BODYWEIGHT, ISOLATION),
        ex("lying-leg-raise", "Lying leg raise", CORE, BODYWEIGHT, ISOLATION),
        ex("ab-wheel", "Ab wheel rollout", CORE, BODYWEIGHT, ISOLATION),
        ex("decline-crunch", "Decline crunch", CORE, BODYWEIGHT, ISOLATION),
        ex("russian-twist", "Russian twist", CORE, BODYWEIGHT, ISOLATION),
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
        capacity: Double? = null,
    ) = Exercise(
        id = id,
        name = name,
        muscle = muscle,
        equipment = equipment,
        movement = movement,
        perSide = perSide,
        weightStep = if (equipment == BODYWEIGHT) 1.0 else step,
        capacityOverride = capacity,
    )
}
