package com.pavlovus.gains.data

import com.pavlovus.gains.domain.ActiveWorkout
import com.pavlovus.gains.domain.Equipment
import com.pavlovus.gains.domain.Exercise
import com.pavlovus.gains.domain.ExerciseLibrary
import com.pavlovus.gains.domain.ExerciseSession
import com.pavlovus.gains.domain.Movement
import com.pavlovus.gains.domain.MuscleGroup
import com.pavlovus.gains.domain.Readiness
import com.pavlovus.gains.domain.Suggestion
import com.pavlovus.gains.domain.Suggestions
import com.pavlovus.gains.domain.Surface
import com.pavlovus.gains.domain.WorkoutAction
import com.pavlovus.gains.domain.WorkoutContext
import com.pavlovus.gains.domain.WorkoutItem
import com.pavlovus.gains.domain.WorkoutReducer
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * The one place a workout changes. The lock-screen service and the app screens both call [dispatch],
 * every change is saved to disk at once, and both observe [state].
 */
class WorkoutEngine(
    private val storage: WorkoutStorage,
    private val store: ActiveWorkoutPersistence,
    private val events: EventSink,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val lock = Any()
    private val _state = MutableStateFlow(store.load())
    val state: StateFlow<ActiveWorkout?> = _state.asStateFlow()

    @Volatile private var catalogue: Map<String, Exercise> = ExerciseLibrary.all.associateBy { it.id }
    @Volatile private var history: History = History.EMPTY

    val context: WorkoutContext = object : WorkoutContext {
        override fun exercise(id: String): Exercise = catalogue[id] ?: unknown(id)
        override fun lastSession(exerciseId: String): ExerciseSession? = history.lastSessions[exerciseId]
        override fun suggestion(exerciseId: String, readiness: Readiness): Suggestion? =
            Suggestions.suggest(exercise(exerciseId), catalogue.values, history.lastSessions, readiness)
    }

    fun exercises(): List<Exercise> = catalogue.values.sortedBy { it.name }

    /** Reloads custom exercises and history; call before anything that reads them after a change. */
    suspend fun refresh() {
        catalogue = (ExerciseLibrary.all + storage.customExercises()).associateBy { it.id }
        history = History.from(storage.historyRows())
    }

    suspend fun start(planId: Long, readiness: Readiness): ActiveWorkout {
        refresh()
        val plan = requireNotNull(storage.plan(planId)) { "No plan $planId" }
        val items = plan.items.sortedBy { it.position }.map {
            WorkoutItem(it.exerciseId, it.sets, it.startWeightKg, it.startReps)
        }
        val workout = WorkoutReducer.start(plan.plan.id, plan.plan.name, readiness, items, clock(), context)
        synchronized(lock) {
            store.save(workout)
            _state.value = workout
        }
        events.log("workout_start", Surface.APP, "${plan.plan.name}; readiness=$readiness", workout.startedAtMillis)
        return workout
    }

    fun dispatch(action: WorkoutAction, surface: Surface) {
        val started = synchronized(lock) {
            val current = _state.value ?: return
            val next = WorkoutReducer.reduce(current, action, context)
            if (next != current) {
                store.save(next)
                _state.value = next
            }
            current.startedAtMillis
        }
        events.log(eventType(action), surface, eventDetail(action), started)
    }

    fun openSwitch(surface: Surface) {
        val current = _state.value ?: return
        dispatch(WorkoutAction.OpenSwitch(WorkoutReducer.switchOptions(current, exercises(), context)), surface)
    }

    /**
     * Saves the workout as a session. Returns its id, or null when nothing was logged.
     *
     * Runs to the end even if the caller is cancelled. Both callers are torn down by the very change this
     * makes: the workout screen leaves when the state turns null, and the card service stops itself. A
     * cancelled save used to land in the failure branch and put the workout back, so it never ended.
     */
    suspend fun end(surface: Surface): Long? = withContext(NonCancellable) {
        // Freeze the workout first so a late tap on the card cannot add a set that would not be saved.
        val workout = synchronized(lock) {
            val current = _state.value ?: return@withContext null
            _state.value = null
            current
        }
        events.log("workout_end", surface, null, workout.startedAtMillis)
        val id = try {
            persist(workout)
        } catch (e: Exception) {
            // A real failure, such as a full disk: put the workout back rather than lose its sets.
            synchronized(lock) { _state.value = workout }
            throw e
        }
        store.clear()
        id
    }

    private suspend fun persist(workout: ActiveWorkout): Long? {
        val sets = workout.items.flatMap { item ->
            item.logged.mapIndexed { i, set ->
                SetEntity(
                    sessionId = 0, exerciseId = item.exerciseId, position = i, weightKg = set.weightKg,
                    reps = set.reps, rir = set.rir, atMillis = set.atMillis, surface = set.surface,
                )
            }
        }
        if (sets.isEmpty()) return null
        val session = SessionEntity(
            planId = workout.planId,
            planName = workout.planName,
            readiness = workout.readiness,
            startedAtMillis = workout.startedAtMillis,
            endedAtMillis = clock(),
        )
        val id = storage.saveSession(session, sets)
        refresh()
        return id
    }

    private fun eventType(action: WorkoutAction): String = when (action) {
        is WorkoutAction.Log -> "log"
        is WorkoutAction.AdjustWeight -> "adjust_weight"
        is WorkoutAction.AdjustReps -> "adjust_reps"
        is WorkoutAction.SetDraft -> "set_draft"
        is WorkoutAction.SetLastRir -> "set_rir"
        is WorkoutAction.OpenSwitch -> "switch_open"
        WorkoutAction.CancelSwitch -> "switch_cancel"
        is WorkoutAction.SwitchTo -> "switch_to"
        WorkoutAction.UndoLast -> "undo"
    }

    private fun eventDetail(action: WorkoutAction): String? = when (action) {
        is WorkoutAction.AdjustWeight -> action.steps.toString()
        is WorkoutAction.AdjustReps -> action.delta.toString()
        is WorkoutAction.SetDraft -> "${action.values.weightKg}x${action.values.reps}"
        is WorkoutAction.SetLastRir -> action.rir?.toString()
        is WorkoutAction.OpenSwitch -> action.options.joinToString { "${it.exerciseId}:${it.kind}" }
        is WorkoutAction.SwitchTo -> "${action.option.exerciseId}:${action.option.kind}"
        else -> null
    }

    private fun unknown(id: String) =
        Exercise(id, id, MuscleGroup.CORE, Equipment.BODYWEIGHT, Movement.ISOLATION, perSide = false, weightStep = 1.0)
}
