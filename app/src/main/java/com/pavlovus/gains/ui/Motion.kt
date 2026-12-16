package com.pavlovus.gains.ui

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

/**
 * One set of durations and easings for the whole app, after the Material 3 motion tokens, so every
 * transition belongs to the same family instead of each screen picking its own numbers.
 *
 * Entering things decelerate (they arrive fast and settle), leaving things accelerate (they get out of
 * the way), and anything that moves on screen uses the emphasized curve.
 */
object Motion {
    const val SHORT = 150
    const val MEDIUM = 300
    const val LONG = 450

    /** Screen-to-screen: long enough to read the direction, short enough not to hold up the next tap. */
    const val SCREEN = 500

    val Emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
    val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

    fun <T> enter(durationMs: Int = MEDIUM, delayMs: Int = 0): FiniteAnimationSpec<T> =
        tween(durationMs, delayMs, EmphasizedDecelerate)

    fun <T> exit(durationMs: Int = SHORT): FiniteAnimationSpec<T> = tween(durationMs, easing = EmphasizedAccelerate)

    fun <T> move(durationMs: Int = MEDIUM): FiniteAnimationSpec<T> = tween(durationMs, easing = Emphasized)

    /** Press feedback: a spring, so a quick tap and a long press both feel physical. */
    fun <T> press(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium)

    /** Something that pops in to confirm an action (a check, a selected option). */
    fun <T> pop(): FiniteAnimationSpec<T> = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
}

/**
 * Lets a screen's content rise into place item by item the first time the screen opens, so the eye is
 * led from the top down. Anything that appears after that first moment (rows scrolled into view, a
 * returning screen) shows at once: the effect is an entrance, not something to sit through twice.
 */
@Stable
class Stagger internal constructor(private val openedAtMillis: Long, private val enabled: Boolean) {
    internal fun delayFor(index: Int): Int? {
        if (!enabled || SystemClock.uptimeMillis() - openedAtMillis > WINDOW_MS) return null
        return index.coerceIn(0, MAX_STEPS) * STEP_MS
    }

    private companion object {
        const val WINDOW_MS = 700
        const val STEP_MS = 45
        const val MAX_STEPS = 8
    }
}

@Composable
fun rememberStagger(): Stagger {
    var played by rememberSaveable { mutableStateOf(false) }
    val stagger = remember { Stagger(SystemClock.uptimeMillis(), enabled = !played) }
    SideEffect { played = true }
    return stagger
}

/** Fades the element in while it rises a few dp, delayed by its [index] within the [stagger]. */
fun Modifier.staggered(stagger: Stagger, index: Int): Modifier = composed {
    val delayMs = remember { stagger.delayFor(index) }
    val progress = remember { Animatable(if (delayMs == null) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (delayMs != null) progress.animateTo(1f, Motion.enter(Motion.LONG, delayMs))
    }
    graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * RISE.toPx()
    }
}

private val RISE = 24.dp
