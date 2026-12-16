package com.pavlovus.gains.data

import com.pavlovus.gains.domain.ActiveWorkout
import com.pavlovus.gains.domain.Exercise
import com.pavlovus.gains.domain.Surface

/** What [WorkoutEngine] reads and writes, kept behind an interface so the engine can be tested on the JVM. */
interface WorkoutStorage {
    suspend fun customExercises(): List<Exercise>
    suspend fun historyRows(): List<HistoryRow>
    suspend fun plan(id: Long): PlanWithItems?
    suspend fun saveSession(session: SessionEntity, sets: List<SetEntity>): Long
}

class RoomWorkoutStorage(private val db: GainsDatabase) : WorkoutStorage {
    override suspend fun customExercises() = db.exercises().custom().map { it.toDomain() }
    override suspend fun historyRows() = db.sessions().history()
    override suspend fun plan(id: Long) = db.plans().get(id)
    override suspend fun saveSession(session: SessionEntity, sets: List<SetEntity>) = db.sessions().save(session, sets)
}

/** The running workout on disk; see [ActiveWorkoutStore]. */
interface ActiveWorkoutPersistence {
    fun load(): ActiveWorkout?
    fun save(workout: ActiveWorkout)
    fun clear()
}

interface EventSink {
    fun log(type: String, surface: Surface? = null, detail: String? = null, workoutStartedAtMillis: Long? = null)
}
