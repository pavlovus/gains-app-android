package com.pavlovus.gains.data

import com.pavlovus.gains.domain.ExerciseSession
import com.pavlovus.gains.domain.SetValues

/** Every exercise's sessions, oldest first. Built from flat rows so one query serves history and suggestions. */
class History(val byExercise: Map<String, List<ExerciseSession>>) {

    val lastSessions: Map<String, ExerciseSession> = byExercise.mapValues { it.value.last() }

    fun sessionsOf(exerciseId: String): List<ExerciseSession> = byExercise[exerciseId].orEmpty()

    companion object {
        val EMPTY = History(emptyMap())

        fun from(rows: List<HistoryRow>): History = History(
            rows.groupBy { it.exerciseId }.mapValues { (_, exerciseRows) ->
                exerciseRows.groupBy { it.sessionId }.values
                    .map { session ->
                        val first = session.first()
                        ExerciseSession(
                            sessionId = first.sessionId,
                            startedAtMillis = first.startedAtMillis,
                            readiness = first.readiness,
                            sets = session.sortedBy { it.position }.map { SetValues(it.weightKg, it.reps) },
                        )
                    }
                    .sortedBy { it.startedAtMillis }
            },
        )
    }
}
