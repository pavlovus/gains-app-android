package com.pavlovus.gains.card

import android.app.PendingIntent
import android.content.Context
import android.content.Intent

/** A tap on the card, carried to [WorkoutCardService] in an Intent. */
sealed class CardCommand(val action: String) {
    data object Log : CardCommand("log")
    data object WeightDown : CardCommand("weight_down")
    data object WeightUp : CardCommand("weight_up")
    data object RepsDown : CardCommand("reps_down")
    data object RepsUp : CardCommand("reps_up")
    data object OpenSwitch : CardCommand("switch_open")
    data object CancelSwitch : CardCommand("switch_cancel")
    data class Pick(val index: Int) : CardCommand("switch_pick_$index")
    data object End : CardCommand("end")

    fun pendingIntent(context: Context): PendingIntent = PendingIntent.getForegroundService(
        context,
        // One request code per command, or the PendingIntents would overwrite each other.
        action.hashCode(),
        Intent(context, WorkoutCardService::class.java).setAction(action),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    companion object {
        // Lazy: the subclasses are not initialised yet while this companion of their parent is.
        private val fixed by lazy { listOf(Log, WeightDown, WeightUp, RepsDown, RepsUp, OpenSwitch, CancelSwitch, End) }

        fun parse(action: String?): CardCommand? {
            if (action == null) return null
            fixed.firstOrNull { it.action == action }?.let { return it }
            return action.removePrefix("switch_pick_").takeIf { it != action }?.toIntOrNull()?.let(::Pick)
        }
    }
}
