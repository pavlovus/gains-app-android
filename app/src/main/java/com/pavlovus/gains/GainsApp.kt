package com.pavlovus.gains

import android.app.Application
import android.app.KeyguardManager
import com.pavlovus.gains.data.ActiveWorkoutStore
import com.pavlovus.gains.data.EventLogger
import com.pavlovus.gains.data.Exporter
import com.pavlovus.gains.data.GainsDatabase
import com.pavlovus.gains.data.ParticipantStore
import com.pavlovus.gains.data.RoomWorkoutStorage
import com.pavlovus.gains.data.WorkoutEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Manual dependency container: the app is small enough that a DI framework would cost more than it saves. */
class AppContainer(app: Application) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val db = GainsDatabase.create(app)
    val participant = ParticipantStore(app)
    private val keyguard = app.getSystemService(KeyguardManager::class.java)
    val events = EventLogger(db.events(), scope, isLocked = { keyguard.isKeyguardLocked })
    val engine = WorkoutEngine(RoomWorkoutStorage(db), ActiveWorkoutStore(app.filesDir), events)
    val exporter = Exporter(db, participant, BuildConfig.VERSION_NAME)
}

class GainsApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.scope.launch { container.engine.refresh() }
    }
}
