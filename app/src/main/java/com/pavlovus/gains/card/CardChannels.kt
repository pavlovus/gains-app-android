package com.pavlovus.gains.card

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import com.pavlovus.gains.R

object CardChannels {
    const val WORKOUT = "workout"
    const val DONE = "workout_done"

    fun create(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        // Default importance without sound: low-importance notifications are hidden on many lock screens.
        val workout = NotificationChannel(WORKOUT, context.getString(R.string.channel_workout), NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = context.getString(R.string.channel_workout_description)
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        val done = NotificationChannel(DONE, context.getString(R.string.channel_done), NotificationManager.IMPORTANCE_DEFAULT).apply {
            setSound(null, null)
            enableVibration(false)
        }
        manager.createNotificationChannels(listOf(workout, done))
    }
}
