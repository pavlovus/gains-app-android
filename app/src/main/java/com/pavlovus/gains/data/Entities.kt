package com.pavlovus.gains.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.pavlovus.gains.domain.Equipment
import com.pavlovus.gains.domain.Exercise
import com.pavlovus.gains.domain.Movement
import com.pavlovus.gains.domain.MuscleGroup
import com.pavlovus.gains.domain.Readiness
import com.pavlovus.gains.domain.Surface

@Entity(tableName = "custom_exercise")
data class CustomExerciseEntity(
    @PrimaryKey val id: String,
    val name: String,
    val muscle: MuscleGroup,
    val equipment: Equipment,
    val movement: Movement,
    val perSide: Boolean,
    val weightStep: Double,
) {
    fun toDomain() = Exercise(id, name, muscle, equipment, movement, perSide, weightStep, custom = true)
}

@Entity(tableName = "plan")
data class PlanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAtMillis: Long,
)

@Entity(
    tableName = "plan_item",
    foreignKeys = [ForeignKey(PlanEntity::class, ["id"], ["planId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("planId")],
)
data class PlanItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val planId: Long,
    val position: Int,
    val exerciseId: String,
    val sets: Int,
    val startWeightKg: Double?,
    val startReps: Int?,
)

data class PlanWithItems(
    @Embedded val plan: PlanEntity,
    @Relation(parentColumn = "id", entityColumn = "planId") val items: List<PlanItemEntity>,
)

@Entity(tableName = "session")
data class SessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val planId: Long?,
    val planName: String,
    val readiness: Readiness,
    val startedAtMillis: Long,
    val endedAtMillis: Long,
    /** Single Ease Question after the workout, 1 = very difficult … 7 = very easy. */
    val seq: Int? = null,
    val gotInTheWay: String? = null,
    val unclear: String? = null,
)

@Entity(
    tableName = "logged_set",
    foreignKeys = [ForeignKey(SessionEntity::class, ["id"], ["sessionId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("sessionId"), Index("exerciseId")],
)
data class SetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val exerciseId: String,
    /** Order of the set within its exercise in that session. */
    val position: Int,
    val weightKg: Double,
    val reps: Int,
    val rir: Int?,
    val atMillis: Long,
    val surface: Surface,
)

/** One interaction or system moment, logged for the field test (R1, R3, R4, PR7). */
@Entity(tableName = "event", indices = [Index("workoutStartedAtMillis")])
data class EventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val atMillis: Long,
    val type: String,
    val surface: Surface?,
    val locked: Boolean,
    val detail: String?,
    /** Links the event to the workout it happened in; the session row only exists once the workout ends. */
    val workoutStartedAtMillis: Long?,
)
