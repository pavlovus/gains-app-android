package com.pavlovus.gains.data

import android.os.Build
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Everything the field test needs, as one JSON file the participant shares himself. */
class Exporter(
    private val db: GainsDatabase,
    private val participant: ParticipantStore,
    private val appVersion: String,
) {
    private val json = Json { prettyPrint = true; encodeDefaults = true }

    suspend fun export(nowMillis: Long): String {
        val sets = db.sessions().sets().groupBy { it.sessionId }
        val report = Report(
            participant = participant.participantId.value,
            consentedAtMillis = participant.consentedAtMillis,
            exportedAtMillis = nowMillis,
            appVersion = appVersion,
            device = "${Build.MANUFACTURER} ${Build.MODEL}",
            android = "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            plans = db.plans().all().map { p ->
                ReportPlan(p.plan.name, p.items.sortedBy { it.position }.map { ReportPlanItem(it.exerciseId, it.sets, it.startWeightKg, it.startReps) })
            },
            customExercises = db.exercises().custom().map {
                ReportExercise(it.id, it.name, it.muscle.name, it.equipment.name, it.movement.name, it.perSide)
            },
            sessions = db.sessions().sessions().map { s ->
                ReportSession(
                    id = s.id, plan = s.planName, readiness = s.readiness.name,
                    startedAtMillis = s.startedAtMillis, endedAtMillis = s.endedAtMillis,
                    seq = s.seq, gotInTheWay = s.gotInTheWay, unclear = s.unclear,
                    sets = sets[s.id].orEmpty().map {
                        ReportSet(it.exerciseId, it.position, it.weightKg, it.reps, it.rir, it.atMillis, it.surface.name)
                    },
                )
            },
            events = db.events().all().map {
                ReportEvent(it.atMillis, it.type, it.surface?.name, it.locked, it.detail, it.workoutStartedAtMillis)
            },
        )
        return json.encodeToString(Report.serializer(), report)
    }

    @Serializable
    data class Report(
        val participant: String?,
        val consentedAtMillis: Long?,
        val exportedAtMillis: Long,
        val appVersion: String,
        val device: String,
        val android: String,
        val plans: List<ReportPlan>,
        val customExercises: List<ReportExercise>,
        val sessions: List<ReportSession>,
        val events: List<ReportEvent>,
    )

    @Serializable data class ReportPlan(val name: String, val items: List<ReportPlanItem>)

    @Serializable data class ReportPlanItem(val exerciseId: String, val sets: Int, val startWeightKg: Double?, val startReps: Int?)

    @Serializable
    data class ReportExercise(val id: String, val name: String, val muscle: String, val equipment: String, val movement: String, val perSide: Boolean)

    @Serializable
    data class ReportSession(
        val id: Long,
        val plan: String,
        val readiness: String,
        val startedAtMillis: Long,
        val endedAtMillis: Long,
        val seq: Int?,
        val gotInTheWay: String?,
        val unclear: String?,
        val sets: List<ReportSet>,
    )

    @Serializable
    data class ReportSet(
        val exerciseId: String,
        val position: Int,
        val weightKg: Double,
        val reps: Int,
        val rir: Int?,
        val atMillis: Long,
        val surface: String,
    )

    @Serializable
    data class ReportEvent(
        val atMillis: Long,
        val type: String,
        val surface: String?,
        val locked: Boolean,
        val detail: String?,
        val workoutStartedAtMillis: Long?,
    )
}
