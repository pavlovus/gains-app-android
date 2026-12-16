package com.pavlovus.gains.ui

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween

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
