package com.pavlovus.gains.data

import android.util.AtomicFile
import android.util.Log
import com.pavlovus.gains.domain.ActiveWorkout
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Keeps the running workout on disk after every change, so a set logged from the lock screen survives
 * the system killing the app between sets. Finished workouts move to the database.
 */
class ActiveWorkoutStore(dir: File) : ActiveWorkoutPersistence {

    private val file = AtomicFile(File(dir, "active_workout.json"))
    private val json = Json { ignoreUnknownKeys = true }

    override fun load(): ActiveWorkout? = runCatching {
        if (!file.baseFile.exists()) return null
        json.decodeFromString<ActiveWorkout>(file.readFully().decodeToString())
    }.onFailure {
        // A corrupt or outdated file must not lock the user out of the app; start clean instead.
        Log.w(TAG, "Discarding unreadable active workout", it)
        file.delete()
    }.getOrNull()

    override fun save(workout: ActiveWorkout) {
        val out = file.startWrite()
        try {
            out.write(json.encodeToString(ActiveWorkout.serializer(), workout).encodeToByteArray())
            file.finishWrite(out)
        } catch (e: Exception) {
            file.failWrite(out)
            throw e
        }
    }

    override fun clear() = file.delete()

    private companion object {
        const val TAG = "ActiveWorkoutStore"
    }
}
