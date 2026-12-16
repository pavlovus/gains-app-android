package com.pavlovus.gains.domain

/** History is given as exercise id → sets of the last session, with a fixed date per exercise. */
class FakeContext(
    lastSets: Map<String, List<SetValues>> = emptyMap(),
    private val catalogue: List<Exercise> = ExerciseLibrary.all,
    lastReadiness: Readiness = Readiness.NORMAL,
) : WorkoutContext {

    val history: Map<String, ExerciseSession> = lastSets.entries.mapIndexed { i, (id, sets) ->
        id to ExerciseSession(sessionId = i.toLong(), startedAtMillis = 1_000L * (i + 1), readiness = lastReadiness, sets = sets)
    }.toMap()

    override fun exercise(id: String): Exercise = catalogue.first { it.id == id }

    override fun lastSession(exerciseId: String): ExerciseSession? = history[exerciseId]

    override fun suggestion(exerciseId: String, readiness: Readiness): Suggestion? =
        Suggestions.suggest(exercise(exerciseId), catalogue, history, readiness)
}

fun sets(vararg pairs: Pair<Number, Int>): List<SetValues> = pairs.map { SetValues(it.first.toDouble(), it.second) }
