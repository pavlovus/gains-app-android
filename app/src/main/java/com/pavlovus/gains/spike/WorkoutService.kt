package com.pavlovus.gains.spike

import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.view.View
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.pavlovus.gains.MainActivity
import com.pavlovus.gains.R

/**
 * Spike: a foreground service that keeps a workout card on the lock screen. It shows the same
 * controls twice, as a custom layout and as standard action buttons, because the point of the
 * spike is to learn which of the two still respond on each phone while it is locked.
 */
class WorkoutService : Service() {

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val what = when (intent.action) {
                Intent.ACTION_SCREEN_ON -> "screen on"
                Intent.ACTION_USER_PRESENT -> "unlocked"
                else -> return
            }
            SpikeLog.record(Surface.SYSTEM, what, isLocked())
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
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
        val action = intent?.action
        val surface = intent?.getStringExtra(EXTRA_SURFACE)?.let(Surface::valueOf) ?: Surface.APP

        when (action) {
            ACTION_START -> {
                SpikeLog.start()
                SpikeLog.record(Surface.APP, "start", isLocked())
                goForeground()
                return START_NOT_STICKY
            }
            ACTION_END -> {
                SpikeLog.record(surface, "end", isLocked())
                SpikeLog.end()
                ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
        }

        val spikeAction = action?.let { name -> SpikeAction.entries.firstOrNull { it.name == name } }
        if (spikeAction != null) {
            SpikeLog.apply(spikeAction)
            SpikeLog.record(surface, spikeAction.name, isLocked())
            notifyCard()
        }
        return START_NOT_STICKY
    }

    private fun goForeground() {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, buildCard(), type)
    }

    private fun notifyCard() {
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, buildCard())
    }

    private fun buildCard(): Notification {
        val workout = SpikeLog.workout.value ?: SpikeWorkout()
        val small = RemoteViews(packageName, R.layout.notification_card_small).apply {
            setTextViewText(R.id.title, "${workout.exerciseName} · ${workout.setNumber}/${workout.plannedSets}")
            setTextViewText(R.id.log, "✓ ${workout.proposal}")
            setOnClickPendingIntent(R.id.log, pending(SpikeAction.Log.name, Surface.CARD))
        }
        val big = RemoteViews(packageName, R.layout.notification_card_big).apply {
            setTextViewText(R.id.title, "${workout.exerciseName} · Set ${workout.setNumber} of ${workout.plannedSets}")
            setTextViewText(R.id.last_time, "Last time · ${workout.lastTime}")
            val today = workout.todaySets.joinToString("  ") { "✓ $it" }
            setTextViewText(R.id.today, if (today.isEmpty()) "Today · nothing logged yet" else "Today  $today")
            setTextViewText(R.id.done, workout.doneMessage.orEmpty())
            setViewVisibility(R.id.done, if (workout.doneMessage == null) View.GONE else View.VISIBLE)
            setTextViewText(R.id.weight, "${formatKg(workout.weightKg)} kg")
            setTextViewText(R.id.reps, "${workout.reps} reps")
            setTextViewText(R.id.log, "✓ Log ${workout.proposal}")
            setOnClickPendingIntent(R.id.weight_down, pending(SpikeAction.WeightDown.name, Surface.CARD))
            setOnClickPendingIntent(R.id.weight_up, pending(SpikeAction.WeightUp.name, Surface.CARD))
            setOnClickPendingIntent(R.id.reps_down, pending(SpikeAction.RepsDown.name, Surface.CARD))
            setOnClickPendingIntent(R.id.reps_up, pending(SpikeAction.RepsUp.name, Surface.CARD))
            setOnClickPendingIntent(R.id.log, pending(SpikeAction.Log.name, Surface.CARD))
            setOnClickPendingIntent(R.id.end, pending(ACTION_END, Surface.CARD))
        }

        val openApp = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_gains)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(small)
            .setCustomBigContentView(big)
            .setContentIntent(openApp)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .addAction(standardAction("✓ Log", SpikeAction.Log.name))
            .addAction(standardAction("+1 rep", SpikeAction.RepsUp.name))
            .addAction(standardAction("End", ACTION_END))
            .build()
    }

    private fun standardAction(label: String, action: String): NotificationCompat.Action =
        NotificationCompat.Action.Builder(0, label, pending(action, Surface.ACTION_BUTTON))
            .setAuthenticationRequired(false)
            .build()

    private fun pending(action: String, surface: Surface): PendingIntent {
        val intent = Intent(this, WorkoutService::class.java)
            .setAction(action)
            .putExtra(EXTRA_SURFACE, surface.name)
        // A distinct request code per action and surface keeps the PendingIntents from replacing each other.
        val requestCode = action.hashCode() * 31 + surface.ordinal
        return PendingIntent.getService(
            this, requestCode, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private fun createChannel() {
        // Default importance without sound: low-importance notifications are hidden on many lock screens.
        val channel = NotificationChannel(CHANNEL_ID, getString(R.string.channel_workout), NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = getString(R.string.channel_workout_description)
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun isLocked(): Boolean = getSystemService(KeyguardManager::class.java).isKeyguardLocked

    companion object {
        const val ACTION_START = "start"
        const val ACTION_END = "end"
        private const val EXTRA_SURFACE = "surface"
        private const val CHANNEL_ID = "workout"
        private const val NOTIFICATION_ID = 1

        fun start(context: Context) {
            val intent = Intent(context, WorkoutService::class.java).setAction(ACTION_START)
            ContextCompat.startForegroundService(context, intent)
        }

        fun end(context: Context) {
            context.startService(Intent(context, WorkoutService::class.java).setAction(ACTION_END))
        }
    }
}
