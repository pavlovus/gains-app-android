package com.pavlovus.gains.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ripple
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import com.pavlovus.gains.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GainsTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    actions: @Composable () -> Unit = {},
) {
    TopAppBar(
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                leading?.invoke()
                Text(title, fontWeight = FontWeight.SemiBold)
            }
        },
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
            }
        },
        actions = { actions() },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
    )
}

/**
 * − value + as one full-width row. Rows stack, so the controls never compete for width: two side-by-side
 * steppers overflowed on 360 dp phones. The buttons stay 56 dp, well above the 48 dp touch minimum,
 * because they are used between sets, often with sweaty hands.
 */
@Composable
fun Stepper(
    value: String,
    unit: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    decreaseLabel: String,
    increaseLabel: String,
    modifier: Modifier = Modifier,
    onValueClick: (() -> Unit)? = null,
) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 72.dp).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RepeatButton(onStep = onMinus, label = decreaseLabel) { Text("−", fontSize = 26.sp) }
        Column(
            Modifier
                .weight(1f)
                .padding(horizontal = 8.dp)
                .clip(RoundedCornerShape(12.dp))
                .then(if (onValueClick != null) Modifier.clickable(onClickLabel = "Type a value", onClick = onValueClick) else Modifier)
                .padding(vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Rolls up when the number grows and down when it shrinks, so the direction of a tap is visible.
            AnimatedContent(
                targetState = value,
                transitionSpec = {
                    val up = (targetState.toDoubleOrNull() ?: 0.0) >= (initialState.toDoubleOrNull() ?: 0.0)
                    val enter = slideInVertically(Motion.enter(Motion.MEDIUM)) { if (up) it / 2 else -it / 2 } + fadeIn(Motion.enter(Motion.MEDIUM))
                    val exit = slideOutVertically(Motion.exit(Motion.MEDIUM)) { if (up) -it / 2 else it / 2 } + fadeOut(Motion.exit())
                    (enter togetherWith exit).using(SizeTransform(clip = false))
                },
                label = "stepper value",
            ) { shown ->
                Text(shown, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, maxLines = 1)
            }
            Text(unit, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
        RepeatButton(onStep = onPlus, label = increaseLabel) { Text("+", fontSize = 26.sp) }
    }
}

/**
 * A round step button that repeats while held: one tap = one step with a light tick, holding runs
 * through a weight range, speeding up after a few steps. TalkBack still gets a plain button with a label.
 */
@Composable
fun RepeatButton(onStep: () -> Unit, label: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val haptics = LocalHapticFeedback.current
    val step by rememberUpdatedState(onStep)
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .indication(interaction, ripple())
            .semantics {
                contentDescription = label
                role = Role.Button
                onClick { step(); true }
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = { offset ->
                        val press = PressInteraction.Press(offset)
                        interaction.emit(press)
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        step()
                        coroutineScope {
                            val repeating = launch {
                                delay(HOLD_START_MS)
                                var count = 0
                                while (true) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    step()
                                    count++
                                    delay(if (count < 8) HOLD_SLOW_MS else HOLD_FAST_MS)
                                }
                            }
                            val released = tryAwaitRelease()
                            repeating.cancel()
                            interaction.emit(if (released) PressInteraction.Release(press) else PressInteraction.Cancel(press))
                        }
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) { content() }
}

private const val HOLD_START_MS = 400L
private const val HOLD_SLOW_MS = 140L
private const val HOLD_FAST_MS = 60L

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        modifier = modifier.padding(top = 20.dp, bottom = 8.dp),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        letterSpacing = 1.sp,
    )
}

/**
 * Shrinks the element slightly while [interaction] is pressed and springs back on release, the way
 * system surfaces respond to touch. Pass the same interaction source to the clickable it wraps.
 */
fun Modifier.pressScale(interaction: InteractionSource, pressedScale: Float = 0.97f): Modifier = composed {
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) pressedScale else 1f, Motion.press(), label = "press scale")
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/** A tappable Material card with press feedback. */
@Composable
fun GainsCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    colors: CardColors = CardDefaults.cardColors(),
    border: BorderStroke? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Card(
        onClick = onClick,
        modifier = modifier.pressScale(interaction, pressedScale = 0.98f),
        colors = colors,
        border = border,
        interactionSource = interaction,
        content = content,
    )
}

/**
 * The filled button with press feedback. [haptic] marks the moments that commit something (start a
 * workout, save), so they can be felt as well as seen; ordinary taps stay silent.
 */
@Composable
fun GainsButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    haptic: HapticFeedbackType? = null,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    content: @Composable RowScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current
    Button(
        onClick = {
            haptic?.let(haptics::performHapticFeedback)
            onClick()
        },
        modifier = modifier.pressScale(interaction),
        enabled = enabled,
        colors = colors,
        interactionSource = interaction,
        content = content,
    )
}

/** A light tick for picking one option out of several (chips, scales, segments). */
@Composable
fun rememberSelectionTick(): () -> Unit {
    val haptics = LocalHapticFeedback.current
    return remember(haptics) { { haptics.performHapticFeedback(HapticFeedbackType.SegmentTick) } }
}

/** The app mark: the dumbbell from the launcher icon on the accent colour. */
@Composable
fun GainsLogo(modifier: Modifier = Modifier, size: Dp = 32.dp) {
    Box(
        modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.28f))
            .background(GainsColors.Accent),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_stat_gains),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(size * 0.7f),
        )
    }
}
