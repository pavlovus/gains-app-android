package com.pavlovus.gains.domain

import kotlinx.serialization.Serializable

@Serializable
data class WorkoutItem(
    val exerciseId: String,
    val plannedSets: Int,
    val startWeightKg: Double? = null,
    val startReps: Int? = null,
    val logged: List<LoggedSet> = emptyList(),
    /** Set when the lifter swapped this exercise for another one today; the rest of its sets moved there. */
    val replacedBy: String? = null,
) {
    val isDone: Boolean get() = replacedBy != null || logged.size >= plannedSets
}

/** Where the weight and reps on the card came from, so the card can say so. */
enum class DraftOrigin { TODAY, LAST_TIME, PLAN, SUGGESTION, NONE }

enum class SwitchKind { IN_PLAN, SUBSTITUTE, NEW }

@Serializable
data class SwitchOption(val exerciseId: String, val kind: SwitchKind)

@Serializable
data class ActiveWorkout(
    val planId: Long?,
    val planName: String,
    val readiness: Readiness,
    val startedAtMillis: Long,
    val items: List<WorkoutItem>,
    val current: Int = 0,
    val draft: SetValues = SetValues(0.0, 10),
    val draftOrigin: DraftOrigin = DraftOrigin.NONE,
    /** Non-null while the card shows the switch choices instead of the set controls. */
    val switchOptions: List<SwitchOption>? = null,
    /** A one-off message on the card: "Incline press done ✓ · Next: Cable fly", "Undone: 40 × 8". */
    val notice: String? = null,
) {
    val currentItem: WorkoutItem get() = items[current]
    val isComplete: Boolean get() = items.all { it.isDone }
    val setNumber: Int get() = currentItem.logged.size + 1
}

/** What the reducer needs to know about the lifter's history and the exercise catalogue. */
interface WorkoutContext {
    fun exercise(id: String): Exercise
    fun lastSession(exerciseId: String): ExerciseSession?
    fun suggestion(exerciseId: String, readiness: Readiness): Suggestion?
}

sealed interface WorkoutAction {
    data class Log(val atMillis: Long, val surface: Surface) : WorkoutAction
    data class AdjustWeight(val steps: Int) : WorkoutAction
    data class AdjustReps(val delta: Int) : WorkoutAction
    data class SetDraft(val values: SetValues) : WorkoutAction
    data class SetLastRir(val rir: Int?) : WorkoutAction
    data class OpenSwitch(val options: List<SwitchOption>) : WorkoutAction
    data object CancelSwitch : WorkoutAction
    data class SwitchTo(val option: SwitchOption) : WorkoutAction
    data object UndoLast : WorkoutAction
}

/**
 * The workout as a pure state machine. The lock-screen card and the app screen both dispatch the same
 * actions, so they can never disagree about which set is next.
 */
object WorkoutReducer {

    fun start(
        planId: Long?,
        planName: String,
        readiness: Readiness,
        items: List<WorkoutItem>,
        nowMillis: Long,
        ctx: WorkoutContext,
    ): ActiveWorkout {
        require(items.isNotEmpty()) { "A workout needs at least one exercise" }
        return withDraft(ActiveWorkout(planId, planName, readiness, nowMillis, items), ctx)
    }

    fun reduce(state: ActiveWorkout, action: WorkoutAction, ctx: WorkoutContext): ActiveWorkout = when (action) {
        is WorkoutAction.Log -> log(state, action, ctx)
        is WorkoutAction.AdjustWeight -> {
            val step = ctx.exercise(state.currentItem.exerciseId).weightStep
            val weight = (state.draft.weightKg + action.steps * step).coerceAtLeast(0.0)
            state.copy(draft = state.draft.copy(weightKg = weight), notice = null)
        }
        is WorkoutAction.AdjustReps ->
            state.copy(draft = state.draft.copy(reps = (state.draft.reps + action.delta).coerceAtLeast(1)), notice = null)
        is WorkoutAction.SetDraft ->
            state.copy(draft = SetValues(action.values.weightKg.coerceAtLeast(0.0), action.values.reps.coerceAtLeast(1)), notice = null)
        is WorkoutAction.SetLastRir -> setLastRir(state, action.rir)
        is WorkoutAction.OpenSwitch ->
            if (action.options.isEmpty() || state.isComplete) state else state.copy(switchOptions = action.options, notice = null)
        WorkoutAction.CancelSwitch -> state.copy(switchOptions = null)
        is WorkoutAction.SwitchTo -> switchTo(state, action.option, ctx)
        WorkoutAction.UndoLast -> undoLast(state, ctx)
    }

    private fun log(state: ActiveWorkout, action: WorkoutAction.Log, ctx: WorkoutContext): ActiveWorkout {
        if (state.isComplete || state.switchOptions != null) return state
        val set = LoggedSet(state.draft.weightKg, state.draft.reps, atMillis = action.atMillis, surface = action.surface)
        val item = state.currentItem.copy(logged = state.currentItem.logged + set)
        val items = state.items.toMutableList().also { it[state.current] = item }
        val logged = state.copy(items = items, notice = null)
        if (!item.isDone) return withDraft(logged, ctx)

        val doneName = ctx.exercise(item.exerciseId).name
        val next = nextOpen(items, state.current)
            ?: return logged.copy(notice = "Workout done ✓ · End when you're ready")
        // Announce the move: in Iteration 2 a silent switch to the next exercise went unnoticed (PR3).
        val nextName = ctx.exercise(items[next].exerciseId).name
        return withDraft(logged.copy(current = next, notice = "$doneName done ✓ · Next: $nextName"), ctx)
    }

    private fun switchTo(state: ActiveWorkout, option: SwitchOption, ctx: WorkoutContext): ActiveWorkout {
        if (state.switchOptions == null) return state
        val closed = state.copy(switchOptions = null, notice = null)
        return when (option.kind) {
            SwitchKind.IN_PLAN -> {
                // Same plan, different order: the current exercise keeps its remaining sets for later.
                val index = state.items.indexOfFirst { it.exerciseId == option.exerciseId && !it.isDone }
                if (index < 0) closed else withDraft(closed.copy(current = index), ctx)
            }
            SwitchKind.SUBSTITUTE, SwitchKind.NEW -> {
                // A replacement takes over the remaining sets for today only; the plan itself is unchanged.
                val from = state.currentItem
                val remaining = (from.plannedSets - from.logged.size).coerceAtLeast(1)
                val replacement = WorkoutItem(option.exerciseId, plannedSets = remaining)
                val items = state.items.toMutableList()
                items[state.current] = from.copy(replacedBy = option.exerciseId)
                items.add(state.current + 1, replacement)
                withDraft(closed.copy(items = items, current = state.current + 1), ctx)
            }
        }
    }

    private fun undoLast(state: ActiveWorkout, ctx: WorkoutContext): ActiveWorkout {
        val index = state.items.indices
            .filter { state.items[it].logged.isNotEmpty() }
            .maxByOrNull { state.items[it].logged.last().atMillis } ?: return state
        val item = state.items[index]
        val removed = item.logged.last()
        val items = state.items.toMutableList().also { it[index] = item.copy(logged = item.logged.dropLast(1)) }
        val values = SetValues(removed.weightKg, removed.reps)
        return state.copy(
            items = items,
            current = index,
            draft = values,
            draftOrigin = DraftOrigin.TODAY,
            switchOptions = null,
            notice = "Undone: ${values.label()}",
        )
    }

    private fun setLastRir(state: ActiveWorkout, rir: Int?): ActiveWorkout {
        val index = state.items.indices
            .filter { state.items[it].logged.isNotEmpty() }
            .maxByOrNull { state.items[it].logged.last().atMillis } ?: return state
        val item = state.items[index]
        val updated = item.copy(logged = item.logged.dropLast(1) + item.logged.last().copy(rir = rir))
        return state.copy(items = state.items.toMutableList().also { it[index] = updated })
    }

    /** The next exercise still to do, in plan order, starting after [from] and wrapping round. */
    private fun nextOpen(items: List<WorkoutItem>, from: Int): Int? =
        (1..items.size).map { (from + it) % items.size }.firstOrNull { !items[it].isDone }

    private fun withDraft(state: ActiveWorkout, ctx: WorkoutContext): ActiveWorkout {
        val (values, origin) = proposal(state.currentItem, state.readiness, ctx)
        return state.copy(draft = values, draftOrigin = origin)
    }

    /**
     * Proposal for the next set. Weight follows today's last set once the lifter has started, because a
     * change made today is deliberate; reps follow the same set last time, which is the target to beat.
     */
    fun proposal(item: WorkoutItem, readiness: Readiness, ctx: WorkoutContext): Pair<SetValues, DraftOrigin> {
        val setIndex = item.logged.size
        val last = ctx.lastSession(item.exerciseId)
        val lastSet = last?.sets?.let { it.getOrNull(setIndex) ?: it.lastOrNull() }
        item.logged.lastOrNull()?.let { today ->
            return SetValues(today.weightKg, lastSet?.reps ?: today.reps) to DraftOrigin.TODAY
        }
        if (lastSet != null) return lastSet to DraftOrigin.LAST_TIME
        if (item.startWeightKg != null) return SetValues(item.startWeightKg, item.startReps ?: 10) to DraftOrigin.PLAN
        ctx.suggestion(item.exerciseId, readiness)?.let { return SetValues(it.weightKg, it.reps) to DraftOrigin.SUGGESTION }
        return SetValues(0.0, item.startReps ?: 10) to DraftOrigin.NONE
    }

    /**
     * The choices behind "Switch", best first: exercises still to do in today's plan, then ones the lifter
     * has done before for the same muscle, then new ones for it. The card has room for three.
     */
    fun switchOptions(
        state: ActiveWorkout,
        catalogue: List<Exercise>,
        ctx: WorkoutContext,
        limit: Int = 3,
    ): List<SwitchOption> {
        if (state.isComplete) return emptyList()
        val currentId = state.currentItem.exerciseId
        val muscle = ctx.exercise(currentId).muscle
        val today = state.items.map { it.exerciseId }.toSet()

        val inPlan = state.items.withIndex()
            .filter { (i, item) -> i != state.current && !item.isDone && item.exerciseId != currentId }
            .map { SwitchOption(it.value.exerciseId, SwitchKind.IN_PLAN) }
            .distinctBy { it.exerciseId }
        val sameMuscle = catalogue.filter { it.muscle == muscle && it.id !in today }
        val substitutes = sameMuscle
            .mapNotNull { ex -> ctx.lastSession(ex.id)?.let { ex to it } }
            .sortedByDescending { it.second.startedAtMillis }
            .map { SwitchOption(it.first.id, SwitchKind.SUBSTITUTE) }
        val new = sameMuscle
            .filter { ctx.lastSession(it.id) == null }
            // New exercises we can suggest a weight for come first: that is the point of offering them.
            .sortedByDescending { ctx.suggestion(it.id, state.readiness) != null }
            .map { SwitchOption(it.id, SwitchKind.NEW) }

        return (inPlan + substitutes + new).take(limit)
    }
}
