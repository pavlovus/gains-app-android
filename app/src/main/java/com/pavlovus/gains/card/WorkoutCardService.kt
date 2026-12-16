package com.pavlovus.gains.card

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.pavlovus.gains.GainsApp
import com.pavlovus.gains.MainActivity
import com.pavlovus.gains.R
import com.pavlovus.gains.domain.ActiveWorkout
import com.pavlovus.gains.domain.Surface
import com.pavlovus.gains.domain.WorkoutAction
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Keeps the workout card on the lock screen for as long as a workout runs, and turns taps on it into
 * workout actions. It owns no state: everything goes through the shared [com.pavlovus.gains.data.WorkoutEngine].
 */
class WorkoutCardService : LifecycleService() {

    private val container by lazy { (application as GainsApp).container }
    private val renderer by lazy { CardRenderer(this) }
    private var observing = false
    private val ready: Deferred<Unit> by lazy { lifecycleScope.async { container.engine.refresh() } }

    /** Screen-on and unlock moments let the analysis time R1 (glance) and R3 (log) from the card. */
    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val type = when (intent.action) {
                Intent.ACTION_SCREEN_ON -> "screen_on"
                Intent.ACTION_SCREEN_OFF -> "screen_off"
                Intent.ACTION_USER_PRESENT -> "unlocked"
                else -> return
            }
            container.events.log(type, workoutStartedAtMillis = container.engine.state.value?.startedAtMillis)
        }
    }

    override fun onCreate() {
        super.onCreate()
        CardChannels.create(this)
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        // Screen broadcasts are system-protected, so a non-exported receiver still gets them.
        ContextCompat.registerReceiver(this, screenReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    override fun onDestroy() {
        unregisterReceiver(screenReceiver)
        super.onDestroy()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        val workout = container.engine.state.value
        // Started with startForegroundService (card taps too), so we must go foreground every time, even to stop.
        goForeground(workout)
        if (workout == null) {
            stop()
            return START_NOT_STICKY
        }
        val command = CardCommand.parse(intent?.action)
        // After a restart the catalogue and history load first, or the first tap would see an empty history.
        lifecycleScope.launch {
            ready.await()
            command?.let(::handle)
        }
        if (!observing) {
            observing = true
            lifecycleScope.launch {
                ready.await()
                container.engine.state.collectLatest { state -> if (state == null) stop() else show(state) }
            }
        }
        return START_STICKY
    }

    private fun handle(command: CardCommand) {
        val engine = container.engine
        when (command) {
            CardCommand.Log -> engine.dispatch(WorkoutAction.Log(System.currentTimeMillis(), Surface.CARD), Surface.CARD)
            CardCommand.WeightDown -> engine.dispatch(WorkoutAction.AdjustWeight(-1), Surface.CARD)
            CardCommand.WeightUp -> engine.dispatch(WorkoutAction.AdjustWeight(1), Surface.CARD)
            CardCommand.RepsDown -> engine.dispatch(WorkoutAction.AdjustReps(-1), Surface.CARD)
            CardCommand.RepsUp -> engine.dispatch(WorkoutAction.AdjustReps(1), Surface.CARD)
            CardCommand.OpenSwitch -> engine.openSwitch(Surface.CARD)
            CardCommand.CancelSwitch -> engine.dispatch(WorkoutAction.CancelSwitch, Surface.CARD)
            is CardCommand.Pick -> engine.state.value?.switchOptions?.getOrNull(command.index)
                ?.let { engine.dispatch(WorkoutAction.SwitchTo(it), Surface.CARD) }
            // App scope, not lifecycleScope: ending stops this service, which would cancel its own scope.
            CardCommand.End -> container.scope.launch {
                val sessionId = engine.end(Surface.CARD)
                if (sessionId != null) askForAnswers(applicationContext, sessionId)
            }
        }
    }

    private fun goForeground(workout: ActiveWorkout?) {
        val notification = workout?.let { renderer.render(it, container.engine.context, System.currentTimeMillis()) }
            ?: NotificationCompat.Builder(this, CardChannels.WORKOUT)
                .setSmallIcon(R.drawable.ic_stat_gains)
                .setContentTitle(getString(R.string.app_name))
                .build()
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, type)
    }

    private fun show(workout: ActiveWorkout) {
        getSystemService(NotificationManager::class.java)
            .notify(NOTIFICATION_ID, renderer.render(workout, container.engine.context, System.currentTimeMillis()))
    }

    private fun stop() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    /** A workout ended from the lock screen still owes the three questions; this leads back to them. */
    private fun askForAnswers(context: Context, sessionId: Long) {
        val open = PendingIntent.getActivity(
            context,
            sessionId.toInt(),
            Intent(context, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_OPEN, MainActivity.OPEN_QUESTIONS)
                .putExtra(MainActivity.EXTRA_SESSION_ID, sessionId),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(context, CardChannels.DONE)
            .setSmallIcon(R.drawable.ic_stat_gains)
            .setContentTitle("Workout saved ✓")
            .setContentText("Three quick questions about this workout")
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        context.getSystemService(NotificationManager::class.java).notify(QUESTIONS_NOTIFICATION_ID, notification)
    }

    companion object {
        private const val NOTIFICATION_ID = 1
        private const val QUESTIONS_NOTIFICATION_ID = 2

        fun start(context: Context) {
            ContextCompat.startForegroundService(context, Intent(context, WorkoutCardService::class.java))
        }
    }
}
