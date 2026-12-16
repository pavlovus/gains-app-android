package com.pavlovus.gains.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface ExerciseDao {
    @Query("SELECT * FROM custom_exercise ORDER BY name")
    fun observeCustom(): Flow<List<CustomExerciseEntity>>

    @Query("SELECT * FROM custom_exercise")
    suspend fun custom(): List<CustomExerciseEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(exercise: CustomExerciseEntity)
}

@Dao
interface PlanDao {
    @Transaction
    @Query("SELECT * FROM plan ORDER BY createdAtMillis")
    fun observeAll(): Flow<List<PlanWithItems>>

    @Transaction
    @Query("SELECT * FROM plan WHERE id = :id")
    suspend fun get(id: Long): PlanWithItems?

    @Transaction
    @Query("SELECT * FROM plan ORDER BY createdAtMillis")
    suspend fun all(): List<PlanWithItems>

    @Upsert
    suspend fun upsert(plan: PlanEntity): Long

    @Insert
    suspend fun insertItems(items: List<PlanItemEntity>)

    @Query("DELETE FROM plan_item WHERE planId = :planId")
    suspend fun deleteItems(planId: Long)

    @Query("DELETE FROM plan WHERE id = :id")
    suspend fun delete(id: Long)

    /** Replaces a plan and its items in one go, so a half-saved plan can never be started. */
    @Transaction
    suspend fun save(plan: PlanEntity, items: List<PlanItemEntity>): Long {
        val id = if (plan.id == 0L) upsert(plan) else plan.id.also { upsert(plan) }
        deleteItems(id)
        insertItems(items.mapIndexed { i, item -> item.copy(id = 0, planId = id, position = i) })
        return id
    }
}

data class HistoryRow(
    val sessionId: Long,
    val startedAtMillis: Long,
    val readiness: com.pavlovus.gains.domain.Readiness,
    val exerciseId: String,
    val position: Int,
    val weightKg: Double,
    val reps: Int,
)

@Dao
interface SessionDao {
    @Insert
    suspend fun insert(session: SessionEntity): Long

    @Insert
    suspend fun insertSets(sets: List<SetEntity>)

    @Transaction
    suspend fun save(session: SessionEntity, sets: List<SetEntity>): Long {
        val id = insert(session)
        insertSets(sets.map { it.copy(sessionId = id) })
        return id
    }

    @Query("UPDATE session SET seq = :seq, gotInTheWay = :gotInTheWay, unclear = :unclear WHERE id = :id")
    suspend fun saveAnswers(id: Long, seq: Int?, gotInTheWay: String?, unclear: String?)

    @Query(
        """
        SELECT s.id AS sessionId, s.startedAtMillis, s.readiness, l.exerciseId, l.position, l.weightKg, l.reps
        FROM logged_set l JOIN session s ON s.id = l.sessionId
        ORDER BY s.startedAtMillis, l.exerciseId, l.position
        """,
    )
    fun observeHistory(): Flow<List<HistoryRow>>

    @Query(
        """
        SELECT s.id AS sessionId, s.startedAtMillis, s.readiness, l.exerciseId, l.position, l.weightKg, l.reps
        FROM logged_set l JOIN session s ON s.id = l.sessionId
        ORDER BY s.startedAtMillis, l.exerciseId, l.position
        """,
    )
    suspend fun history(): List<HistoryRow>

    @Query("SELECT * FROM session ORDER BY startedAtMillis")
    suspend fun sessions(): List<SessionEntity>

    @Query("SELECT * FROM session ORDER BY startedAtMillis DESC LIMIT 1")
    fun observeLatest(): Flow<SessionEntity?>

    @Query("SELECT * FROM logged_set ORDER BY sessionId, exerciseId, position")
    suspend fun sets(): List<SetEntity>
}

@Dao
interface EventDao {
    @Insert
    suspend fun insert(event: EventEntity)

    @Query("SELECT * FROM event ORDER BY atMillis")
    suspend fun all(): List<EventEntity>
}
