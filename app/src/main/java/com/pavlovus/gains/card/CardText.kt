package com.pavlovus.gains.card

import com.pavlovus.gains.domain.ActiveWorkout
import com.pavlovus.gains.domain.DraftOrigin
import com.pavlovus.gains.domain.Readiness
import com.pavlovus.gains.domain.SetValues
import com.pavlovus.gains.domain.Suggestions
import com.pavlovus.gains.domain.SwitchKind
import com.pavlovus.gains.domain.SwitchOption
import com.pavlovus.gains.domain.WorkoutContext
import com.pavlovus.gains.domain.formatKg
import com.pavlovus.gains.domain.label
import java.util.concurrent.TimeUnit

/**
 * The words on the workout card, shared by the lock-screen notification and the in-app screen so the two
 * always say the same thing. Pure, so the wording is unit-tested.
 */
object CardText {

    fun title(w: ActiveWorkout, ctx: WorkoutContext): String =
        if (w.isComplete) "Workout done ✓" else "${ctx.exercise(w.currentItem.exerciseId).name} · Set ${w.setNumber} of ${w.currentItem.plannedSets}"

    /**
     * Where the proposal comes from. Last time is a quiet reference line, never styled like today's sets:
     * in Iteration 2 a participant read it as his own log (PR1).
     */
    fun hint(w: ActiveWorkout, ctx: WorkoutContext, nowMillis: Long): String? {
        if (w.isComplete) return "${w.items.sumOf { it.logged.size }} sets logged"
        val id = w.currentItem.exerciseId
        return when (w.draftOrigin) {
            DraftOrigin.LAST_TIME, DraftOrigin.TODAY -> ctx.lastSession(id)?.let { last ->
                val low = if (last.readiness == Readiness.LOW) " · low-energy day" else ""
                "Last time, ${daysAgo(last.startedAtMillis, nowMillis)}$low · " + last.sets.joinToString(" · ") { it.label() }
            }
            DraftOrigin.SUGGESTION -> ctx.suggestion(id, w.readiness)?.let { s ->
                // Show the arithmetic: in Iteration 2 the drop from 45 to 10 kg looked wrong without it (PR2).
                val side = if (ctx.exercise(id).perSide) " per side" else ""
                val rounding = if (s.roundedDown) "low-energy day, rounded down" else "rounded"
                "New · ≈${Suggestions.describeRatio(s.ratio)} of your ${s.source.name.lowercase()} " +
                    "(${formatKg(s.sourceSet.weightKg)} kg)$side · ${formatKg(s.exactKg)} → ${formatKg(s.weightKg)} kg, $rounding. " +
                    "Start here, adjust after set 1."
            }
            DraftOrigin.PLAN -> "First time · start weight from your plan"
            DraftOrigin.NONE -> "First time · set the weight with − and +"
        }
    }

    /** Today's sets with a check mark, so the card itself confirms what was logged (PR4). */
    fun today(w: ActiveWorkout): String? =
        w.currentItem.logged.takeIf { it.isNotEmpty() }
            ?.joinToString("  ", prefix = "Today  ") { "✓ " + SetValues(it.weightKg, it.reps).label() }

    fun logButton(w: ActiveWorkout): String = "✓ Log ${w.draft.label()}"

    fun weight(w: ActiveWorkout): String = "${formatKg(w.draft.weightKg)} kg"

    fun reps(w: ActiveWorkout): String = "${w.draft.reps} reps"

    fun switchTitle(w: ActiveWorkout, ctx: WorkoutContext): String =
        "Switch from ${ctx.exercise(w.currentItem.exerciseId).name} to:"

    fun option(option: SwitchOption, w: ActiveWorkout, ctx: WorkoutContext): String {
        val name = ctx.exercise(option.exerciseId).name
        return when (option.kind) {
            SwitchKind.IN_PLAN -> "$name · in today's plan"
            SwitchKind.SUBSTITUTE -> ctx.lastSession(option.exerciseId)?.sets?.maxByOrNull { it.weightKg }
                ?.let { "$name · last ${it.label()}" } ?: name
            SwitchKind.NEW -> ctx.suggestion(option.exerciseId, w.readiness)
                ?.let { "$name · new, ≈${formatKg(it.weightKg)} kg" } ?: "$name · new"
        }
    }

    fun daysAgo(thenMillis: Long, nowMillis: Long): String {
        val days = TimeUnit.MILLISECONDS.toDays(startOfDay(nowMillis) - startOfDay(thenMillis))
        return when {
            days <= 0L -> "today"
            days == 1L -> "yesterday"
            else -> "$days days ago"
        }
    }

    private fun startOfDay(millis: Long): Long {
        val zone = java.util.TimeZone.getDefault()
        val local = millis + zone.getOffset(millis)
        return local - local % TimeUnit.DAYS.toMillis(1)
    }
}
