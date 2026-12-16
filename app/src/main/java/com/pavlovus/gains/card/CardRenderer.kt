package com.pavlovus.gains.card

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import com.pavlovus.gains.MainActivity
import com.pavlovus.gains.R
import com.pavlovus.gains.domain.ActiveWorkout
import com.pavlovus.gains.domain.WorkoutContext
import com.pavlovus.gains.domain.label

/**
 * Turns the workout state into the lock-screen notification. Only custom-layout buttons: the spike
 * showed they respond on a locked Pixel and Samsung, and they look calmer than standard action buttons.
 */
class CardRenderer(private val context: Context) {

    fun render(w: ActiveWorkout, ctx: WorkoutContext, nowMillis: Long): Notification {
        val options = w.switchOptions
        val (small, big) = when {
            options != null -> switchSmall(w) to switchBig(w, ctx)
            w.isComplete -> completeSmall() to completeBig(w, ctx, nowMillis)
            else -> cardSmall(w, ctx) to cardBig(w, ctx, nowMillis)
        }
        return NotificationCompat.Builder(context, CardChannels.WORKOUT)
            .setSmallIcon(R.drawable.ic_stat_gains)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(small)
            .setCustomBigContentView(big)
            .setContentIntent(openApp(MainActivity.OPEN_WORKOUT))
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    private fun cardSmall(w: ActiveWorkout, ctx: WorkoutContext) = views(R.layout.card_small) {
        setTextViewText(R.id.title, CardText.title(w, ctx))
        setTextViewText(R.id.primary, "✓ ${w.draft.label()}")
        click(R.id.primary, CardCommand.Log)
    }

    private fun cardBig(w: ActiveWorkout, ctx: WorkoutContext, now: Long) = views(R.layout.card_big) {
        text(R.id.notice, w.notice)
        setTextViewText(R.id.title, CardText.title(w, ctx))
        text(R.id.hint, CardText.hint(w, ctx, now))
        text(R.id.today, CardText.today(w))
        setTextViewText(R.id.weight, CardText.weight(w))
        setTextViewText(R.id.reps, CardText.reps(w))
        setTextViewText(R.id.primary, CardText.logButton(w))
        click(R.id.weight_down, CardCommand.WeightDown)
        click(R.id.weight_up, CardCommand.WeightUp)
        click(R.id.reps_down, CardCommand.RepsDown)
        click(R.id.reps_up, CardCommand.RepsUp)
        click(R.id.primary, CardCommand.Log)
        click(R.id.switch_exercise, CardCommand.OpenSwitch)
        click(R.id.end, CardCommand.End)
    }

    private fun completeSmall() = views(R.layout.card_small) {
        setTextViewText(R.id.title, "Workout done ✓")
        setTextViewText(R.id.primary, context.getString(R.string.end))
        click(R.id.primary, CardCommand.End)
    }

    private fun completeBig(w: ActiveWorkout, ctx: WorkoutContext, now: Long) = views(R.layout.card_big) {
        text(R.id.notice, null)
        setTextViewText(R.id.title, CardText.title(w, ctx))
        text(R.id.hint, CardText.hint(w, ctx, now))
        text(R.id.today, null)
        setViewVisibility(R.id.steppers, View.GONE)
        setViewVisibility(R.id.switch_exercise, View.GONE)
        setViewVisibility(R.id.end, View.GONE)
        setTextViewText(R.id.primary, "End workout")
        click(R.id.primary, CardCommand.End)
    }

    private fun switchSmall(w: ActiveWorkout) = views(R.layout.card_small) {
        setTextViewText(R.id.title, "Switch exercise · expand to choose")
        setTextViewText(R.id.primary, context.getString(R.string.cancel))
        click(R.id.primary, CardCommand.CancelSwitch)
    }

    private fun switchBig(w: ActiveWorkout, ctx: WorkoutContext) = views(R.layout.card_switch) {
        setTextViewText(R.id.title, CardText.switchTitle(w, ctx))
        val options = w.switchOptions.orEmpty()
        OPTION_IDS.forEachIndexed { i, id ->
            val option = options.getOrNull(i)
            if (option == null) {
                setViewVisibility(id, View.GONE)
            } else {
                setTextViewText(id, CardText.option(option, w, ctx))
                click(id, CardCommand.Pick(i))
            }
        }
        // The full list and new exercises need the keyboard, which only the app has; this one asks to unlock.
        setOnClickPendingIntent(R.id.more, openApp(MainActivity.OPEN_SWITCH))
        click(R.id.cancel, CardCommand.CancelSwitch)
    }

    private inline fun views(layout: Int, block: RemoteViews.() -> Unit) =
        RemoteViews(context.packageName, layout).apply(block)

    private fun RemoteViews.text(id: Int, value: String?) {
        setViewVisibility(id, if (value.isNullOrEmpty()) View.GONE else View.VISIBLE)
        setTextViewText(id, value.orEmpty())
    }

    private fun RemoteViews.click(id: Int, command: CardCommand) =
        setOnClickPendingIntent(id, command.pendingIntent(context))

    private fun openApp(target: String): PendingIntent = PendingIntent.getActivity(
        context,
        target.hashCode(),
        Intent(context, MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_OPEN, target)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private companion object {
        val OPTION_IDS = listOf(R.id.option_0, R.id.option_1, R.id.option_2)
    }
}
