package com.pavlovus.gains.ui.workout

import com.pavlovus.gains.ui.staggered
import com.pavlovus.gains.ui.rememberStagger
import com.pavlovus.gains.ui.GainsCard
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.Alignment
import androidx.compose.runtime.key
import androidx.compose.material3.Icon
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.pavlovus.gains.AppContainer
import com.pavlovus.gains.card.CardText
import com.pavlovus.gains.domain.ActiveWorkout
import com.pavlovus.gains.domain.SetValues
import com.pavlovus.gains.domain.Surface
import com.pavlovus.gains.domain.SwitchKind
import com.pavlovus.gains.domain.SwitchOption
import com.pavlovus.gains.domain.WorkoutAction
import com.pavlovus.gains.domain.WorkoutContext
import com.pavlovus.gains.domain.formatKg
import com.pavlovus.gains.domain.label
import com.pavlovus.gains.ui.GainsColors
import com.pavlovus.gains.ui.GainsButton
import com.pavlovus.gains.ui.GainsTopBar
import com.pavlovus.gains.ui.rememberSelectionTick
import com.pavlovus.gains.ui.Motion
import com.pavlovus.gains.ui.SectionTitle
import com.pavlovus.gains.ui.Stepper
import com.pavlovus.gains.ui.plan.ExercisePicker
import kotlinx.coroutines.launch

/** The same card as on the lock screen, with room for what needs the keyboard: typed weights, the full list. */
@Composable
fun WorkoutScreen(container: AppContainer, openSwitch: Boolean, onBack: () -> Unit, onEnded: (Long?) -> Unit) {
    val workout by container.engine.state.collectAsState()
    val engine = container.engine
    val scope = rememberCoroutineScope()
    var confirmEnd by remember { mutableStateOf(false) }
    var editingWeight by remember { mutableStateOf(false) }
    var browsing by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val haptics = LocalHapticFeedback.current

    LaunchedEffect(openSwitch) {
        if (openSwitch && engine.state.value?.switchOptions == null) engine.openSwitch(Surface.APP)
    }

    var ending by remember { mutableStateOf(false) }
    val w = workout
    if (w == null) {
        // Ended from the lock screen while this screen was open. When ending from here, onEnded navigates.
        if (!ending) LaunchedEffect(Unit) { onBack() }
        return
    }
    fun dispatch(action: WorkoutAction) {
        val logged = (action as? WorkoutAction.Log)?.let { w.draft }
        engine.dispatch(action, Surface.APP)
        // The standard Material pattern for a reversible action: confirm it, offer Undo for a few seconds.
        if (logged != null) {
            scope.launch {
                snackbar.currentSnackbarData?.dismiss()
                val result = snackbar.showSnackbar("Logged ${logged.label()}", actionLabel = "Undo", duration = SnackbarDuration.Short)
                if (result == SnackbarResult.ActionPerformed) {
                    haptics.performHapticFeedback(HapticFeedbackType.Reject)
                    engine.dispatch(WorkoutAction.UndoLast, Surface.APP)
                }
            }
        }
    }

    Scaffold(
        topBar = {
            GainsTopBar(w.planName, onBack = onBack) {
                TextButton(onClick = { confirmEnd = true }) { Text("End") }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        WorkoutContent(
            w = w,
            ctx = engine.context,
            nowMillis = System.currentTimeMillis(),
            onAction = ::dispatch,
            onOpenSwitch = { engine.openSwitch(Surface.APP) },
            onEnd = { confirmEnd = true },
            onEditWeight = { editingWeight = true },
            modifier = Modifier.padding(padding),
        )
    }

    w.switchOptions?.let { options ->
        SwitchSheet(
            container = container,
            workout = w,
            options = options,
            onPick = { dispatch(WorkoutAction.SwitchTo(it)) },
            onBrowse = { browsing = true },
            onDismiss = { dispatch(WorkoutAction.CancelSwitch) },
        )
    }

    if (browsing) {
        val today = w.items.map { it.exerciseId }.toSet()
        ExercisePicker(
            container = container,
            title = "Switch to",
            initialMuscle = engine.context.exercise(w.currentItem.exerciseId).muscle,
            exclude = setOf(w.currentItem.exerciseId),
            caption = { ex ->
                when {
                    ex.id in today -> "in today's plan"
                    engine.context.lastSession(ex.id) != null -> "done before"
                    else -> engine.context.suggestion(ex.id, w.readiness)?.let { "new, ≈${formatKg(it.weightKg)} kg" } ?: "new"
                }
            },
            onDismiss = { browsing = false },
            onPick = { ex ->
                browsing = false
                val kind = when {
                    w.items.any { it.exerciseId == ex.id && !it.isDone } -> SwitchKind.IN_PLAN
                    engine.context.lastSession(ex.id) != null -> SwitchKind.SUBSTITUTE
                    else -> SwitchKind.NEW
                }
                val option = SwitchOption(ex.id, kind)
                // The reducer only switches to an offered option, so offer the one picked from the full list.
                if (w.switchOptions == null) dispatch(WorkoutAction.OpenSwitch(listOf(option)))
                dispatch(WorkoutAction.SwitchTo(option))
            },
        )
    }

    if (editingWeight) {
        WeightDialog(
            initial = w.draft.weightKg,
            onDismiss = { editingWeight = false },
            onSave = {
                dispatch(WorkoutAction.SetDraft(SetValues(it, w.draft.reps)))
                editingWeight = false
            },
        )
    }

    if (confirmEnd) {
        val logged = w.items.sumOf { it.logged.size }
        AlertDialog(
            onDismissRequest = { confirmEnd = false },
            title = { Text("End workout?") },
            text = { Text(if (logged == 0) "Nothing is logged yet, so nothing will be saved." else "$logged sets will be saved to history.") },
            confirmButton = {
                TextButton(onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    confirmEnd = false
                    ending = true
                    scope.launch { onEnded(engine.end(Surface.APP)) }
                }) { Text("End") }
            },
            dismissButton = { TextButton(onClick = { confirmEnd = false }) { Text("Keep going") } },
        )
    }
}

/** The workout card in the app, stateless so it can be previewed and screenshot-tested. */
@Composable
fun WorkoutContent(
    w: ActiveWorkout,
    ctx: WorkoutContext,
    nowMillis: Long,
    onAction: (WorkoutAction) -> Unit,
    onOpenSwitch: () -> Unit,
    onEnd: () -> Unit,
    onEditWeight: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.fillMaxSize().padding(horizontal = 20.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        WorkoutProgress(w)
        // Remember the last notice so it can fade out with its text instead of vanishing mid-animation.
        var lastNotice by remember { mutableStateOf(w.notice) }
        SideEffect { if (w.notice != null) lastNotice = w.notice }
        AnimatedVisibility(
            visible = w.notice != null,
            enter = expandVertically(Motion.enter(Motion.LONG)) + fadeIn(Motion.enter(Motion.LONG)),
            exit = shrinkVertically(Motion.exit(Motion.MEDIUM)) + fadeOut(Motion.exit()),
        ) {
            Text(w.notice ?: lastNotice.orEmpty(), color = GainsColors.Done, fontWeight = FontWeight.SemiBold)
        }
        AnimatedContent(
            targetState = CardText.title(w, ctx),
            transitionSpec = {
                (slideInHorizontally(Motion.enter(Motion.LONG)) { it / 4 } + fadeIn(Motion.enter(Motion.LONG, delayMs = 60))) togetherWith
                    (slideOutHorizontally(Motion.exit(Motion.MEDIUM)) { -it / 6 } + fadeOut(Motion.exit()))
            },
            label = "exercise title",
        ) { title ->
            Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        }
        AnimatedContent(
            targetState = CardText.hint(w, ctx, nowMillis),
            transitionSpec = {
                (fadeIn(Motion.enter(Motion.LONG, delayMs = 60)) togetherWith fadeOut(Motion.exit())).using(SizeTransform(clip = false))
            },
            label = "hint",
        ) { hint ->
            if (hint != null) {
                Text(hint, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        ConfirmCompletion(w.isComplete)
        if (w.isComplete) {
            WorkoutDone(onEnd)
        } else {
            TodaySets(w, onRir = { onAction(WorkoutAction.SetLastRir(it)) })
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                val perSide = ctx.exercise(w.currentItem.exerciseId).perSide
                Stepper(
                    value = formatKg(w.draft.weightKg),
                    unit = if (perSide) "kg per side · tap to type" else "kg · tap to type",
                    onMinus = { onAction(WorkoutAction.AdjustWeight(-1)) },
                    onPlus = { onAction(WorkoutAction.AdjustWeight(1)) },
                    decreaseLabel = "Less weight",
                    increaseLabel = "More weight",
                    onValueClick = onEditWeight,
                )
                HorizontalDivider(Modifier.padding(horizontal = 12.dp))
                Stepper(
                    value = w.draft.reps.toString(),
                    unit = "reps",
                    onMinus = { onAction(WorkoutAction.AdjustReps(-1)) },
                    onPlus = { onAction(WorkoutAction.AdjustReps(1)) },
                    decreaseLabel = "One rep less",
                    increaseLabel = "One rep more",
                )
            }
            LogButton(w, onLog = { onAction(WorkoutAction.Log(System.currentTimeMillis(), Surface.APP)) })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onOpenSwitch, modifier = Modifier.weight(1f)) { Text("Switch exercise") }
                OutlinedButton(
                    enabled = w.items.any { it.logged.isNotEmpty() },
                    onClick = { onAction(WorkoutAction.UndoLast) },
                    modifier = Modifier.weight(1f),
                ) { Text("Undo last set") }
            }
        }

        SectionTitle("Today's plan")
        PlanOverview(ctx, w)
        Text(
            "Lock the phone between sets: this card is on the lock screen too.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 24.dp),
        )
    }
}

/** Today's sets in the "done" colour, and an optional reps-in-reserve answer for the last one (R9). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TodaySets(w: ActiveWorkout, onRir: (Int?) -> Unit) {
    val logged = w.currentItem.logged
    // Sets already there when the screen opens just show; only the ones logged while watching pop in.
    val shownAtOpen = remember(w.current) { logged.size }
    if (logged.isEmpty()) return
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Today", color = GainsColors.Done, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 6.dp, end = 2.dp))
        logged.forEachIndexed { index, set ->
            key(index) { SetPill(SetValues(set.weightKg, set.reps).label(), animate = index >= shownAtOpen) }
        }
    }
    val last = logged.last()
    val tick = rememberSelectionTick()
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Reps left in the tank? (optional)", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 14.dp, end = 4.dp))
        listOf(0 to "0", 1 to "1", 2 to "2", 3 to "3+").forEach { (value, label) ->
            FilterChip(selected = last.rir == value, onClick = { tick(); onRir(if (last.rir == value) null else value) }, label = { Text(label) })
        }
    }
}

/** One set logged today, in the "done" colour. A new one pops in, so the log is confirmed at a glance (PR4). */
@Composable
private fun SetPill(label: String, animate: Boolean) {
    val scale = remember { Animatable(if (animate) 0.6f else 1f) }
    val alpha = remember { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(Unit) {
        launch { alpha.animateTo(1f, Motion.enter()) }
        scale.animateTo(1f, Motion.pop())
    }
    Text(
        "✓ $label",
        color = GainsColors.Done,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
                this.alpha = alpha.value
            }
            .background(GainsColors.Done.copy(alpha = 0.14f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 6.dp),
    )
}

/** The last set of the plan is a moment worth marking: one confirming haptic, only on the transition. */
@Composable
private fun ConfirmCompletion(complete: Boolean) {
    val haptics = LocalHapticFeedback.current
    var wasComplete by remember { mutableStateOf(complete) }
    LaunchedEffect(complete) {
        if (complete && !wasComplete) haptics.performHapticFeedback(HapticFeedbackType.Confirm)
        wasComplete = complete
    }
}

/** Shown once every planned set is logged: a check that pops in, and the one action left. */
@Composable
private fun WorkoutDone(onEnd: () -> Unit) {
    val pop = remember { Animatable(0f) }
    LaunchedEffect(Unit) { pop.animateTo(1f, Motion.pop()) }
    Column(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            Modifier
                .size(96.dp)
                .graphicsLayer {
                    scaleX = pop.value
                    scaleY = pop.value
                    alpha = pop.value.coerceIn(0f, 1f)
                }
                .background(GainsColors.Done.copy(alpha = 0.16f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.Check, contentDescription = null, tint = GainsColors.Done, modifier = Modifier.size(52.dp))
        }
        Text(
            "Ending saves the workout to history and asks three quick questions.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        GainsButton(onClick = onEnd, modifier = Modifier.fillMaxWidth().height(56.dp)) { Text("End workout") }
    }
}

/** Sets done out of sets planned, across the whole workout. */
@Composable
private fun WorkoutProgress(w: ActiveWorkout) {
    val done = w.items.sumOf { if (it.replacedBy != null) it.logged.size else minOf(it.logged.size, it.plannedSets) }
    val planned = w.items.sumOf { if (it.replacedBy != null) it.logged.size else it.plannedSets }.coerceAtLeast(1)
    val progress by animateFloatAsState(done.toFloat() / planned, Motion.move(Motion.LONG + Motion.SHORT), label = "workout progress")
    val color by animateColorAsState(if (w.isComplete) GainsColors.Done else GainsColors.Accent, Motion.move(Motion.LONG), label = "progress colour")
    Column(Modifier.padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            drawStopIndicator = {},
        )
        Row {
            // The count rolls up like the steppers, so each logged set visibly moves it.
            AnimatedContent(
                targetState = done,
                transitionSpec = {
                    val up = targetState > initialState
                    (slideInVertically(Motion.enter()) { if (up) it else -it } + fadeIn(Motion.enter())) togetherWith
                        (slideOutVertically(Motion.exit()) { if (up) -it else it } + fadeOut(Motion.exit()))
                },
                label = "sets done",
            ) { count ->
                Text("$count", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(" of $planned sets", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * The main action. It dips slightly while pressed and flashes the "done" colour when a set lands, so the
 * tap is confirmed even without reading the text (the confirmation gap behind PR4).
 */
@Composable
private fun LogButton(w: ActiveWorkout, onLog: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.97f else 1f, Motion.press(), label = "log press")
    val loggedCount = w.items.sumOf { it.logged.size }
    val flash = remember { Animatable(0f) }
    var previous by remember { mutableIntStateOf(loggedCount) }
    LaunchedEffect(loggedCount) {
        if (loggedCount > previous) {
            flash.snapTo(1f)
            flash.animateTo(0f, Motion.exit(Motion.LONG * 2))
        }
        previous = loggedCount
    }
    val haptics = LocalHapticFeedback.current
    Button(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onLog()
        },
        interactionSource = interaction,
        colors = ButtonDefaults.buttonColors(containerColor = lerp(GainsColors.Accent, GainsColors.Done, flash.value)),
        modifier = Modifier.fillMaxWidth().height(64.dp).graphicsLayer { scaleX = scale; scaleY = scale },
    ) {
        AnimatedContent(
            targetState = CardText.logButton(w),
            transitionSpec = { fadeIn(Motion.enter()) togetherWith fadeOut(Motion.exit()) },
            label = "log label",
        ) { label -> Text(label, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
    }
}

@Composable
private fun PlanOverview(ctx: WorkoutContext, w: ActiveWorkout) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(vertical = 4.dp)) {
            w.items.forEachIndexed { i, item ->
                val name = ctx.exercise(item.exerciseId).name
                val status = when {
                    item.replacedBy != null -> "replaced"
                    item.isDone -> "done ✓"
                    i == w.current -> "now · ${item.logged.size}/${item.plannedSets}"
                    else -> "${item.logged.size}/${item.plannedSets} sets"
                }
                val statusColor by animateColorAsState(
                    if (item.isDone) GainsColors.Done else MaterialTheme.colorScheme.onSurfaceVariant,
                    Motion.move(),
                    label = "status colour",
                )
                val rowColor by animateColorAsState(
                    if (i == w.current && !w.isComplete) GainsColors.Accent.copy(alpha = 0.12f) else Color.Transparent,
                    Motion.move(),
                    label = "current row",
                )
                Row(Modifier.fillMaxWidth().background(rowColor).padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text(name, modifier = Modifier.weight(1f), fontWeight = if (i == w.current) FontWeight.SemiBold else FontWeight.Normal)
                    Text(status, color = statusColor)
                }
                if (i < w.items.lastIndex) HorizontalDivider()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwitchSheet(
    container: AppContainer,
    workout: ActiveWorkout,
    options: List<SwitchOption>,
    onPick: (SwitchOption) -> Unit,
    onBrowse: () -> Unit,
    onDismiss: () -> Unit,
) {
    val stagger = rememberStagger()
    val haptics = LocalHapticFeedback.current
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(CardText.switchTitle(workout, container.engine.context), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            options.forEachIndexed { index, option ->
                GainsCard(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                        onPick(option)
                    },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                    modifier = Modifier.fillMaxWidth().staggered(stagger, index),
                ) {
                    Text(
                        CardText.option(option, workout, container.engine.context),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
            TextButton(onClick = onBrowse) { Text("All exercises…") }
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    }
}

@Composable
private fun WeightDialog(initial: Double, onDismiss: () -> Unit, onSave: (Double) -> Unit) {
    // Opens focused with the number selected, so typing replaces it straight away; Done on the keyboard saves.
    val start = formatKg(initial)
    var field by remember { mutableStateOf(TextFieldValue(start, TextRange(0, start.length))) }
    val value = field.text.replace(',', '.').toDoubleOrNull()
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Weight") },
        text = {
            OutlinedTextField(
                value = field,
                onValueChange = { v -> field = v.copy(text = v.text.filter { it.isDigit() || it == '.' || it == ',' }.take(6)) },
                suffix = { Text("kg") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { value?.let(onSave) }),
                modifier = Modifier.focusRequester(focus),
            )
        },
        confirmButton = { TextButton(enabled = value != null, onClick = { value?.let(onSave) }) { Text("Set") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
