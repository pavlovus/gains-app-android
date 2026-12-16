package com.pavlovus.gains.ui.plan

import com.pavlovus.gains.ui.rememberSelectionTick
import com.pavlovus.gains.ui.Motion
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.material3.AlertDialog
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.AnimatedContent
import com.pavlovus.gains.ui.staggered
import com.pavlovus.gains.ui.rememberStagger
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.pavlovus.gains.AppContainer
import com.pavlovus.gains.data.PlanEntity
import com.pavlovus.gains.data.PlanItemEntity
import com.pavlovus.gains.domain.Readiness
import com.pavlovus.gains.domain.Suggestions
import com.pavlovus.gains.domain.formatKg
import com.pavlovus.gains.domain.label
import com.pavlovus.gains.ui.GainsButton
import com.pavlovus.gains.ui.GainsTopBar
import kotlinx.coroutines.launch

private const val MAX_SETS = 10

private data class EditableItem(val exerciseId: String, val sets: Int = 3, val weight: String = "", val reps: String = "")

@Composable
fun PlanEditorScreen(container: AppContainer, planId: Long, onDone: () -> Unit) {
    var name by remember { mutableStateOf("") }
    val items = remember { mutableStateListOf<EditableItem>() }
    var picking by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val tick = rememberSelectionTick()
    var loaded by remember { mutableStateOf(planId == 0L) }
    var createdAt by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val scope = rememberCoroutineScope()
    val ctx = container.engine.context
    val stagger = rememberStagger()

    LaunchedEffect(planId) {
        container.engine.refresh()
        if (planId != 0L) {
            container.db.plans().get(planId)?.let { plan ->
                name = plan.plan.name
                createdAt = plan.plan.createdAtMillis
                items.clear()
                plan.items.sortedBy { it.position }.forEach {
                    items += EditableItem(it.exerciseId, it.sets, it.startWeightKg?.let(::formatKg).orEmpty(), it.startReps?.toString().orEmpty())
                }
            }
        }
        loaded = true
    }

    Scaffold(
        topBar = {
            GainsTopBar(if (planId == 0L) "New workout" else "Edit workout", onBack = onDone) {
                if (planId != 0L) {
                    TextButton(onClick = { confirmDelete = true }) { Text("Delete") }
                }
            }
        },
        bottomBar = {
            GainsButton(
                enabled = loaded && name.isNotBlank() && items.isNotEmpty(),
                haptic = HapticFeedbackType.Confirm,
                onClick = {
                    scope.launch {
                        val plan = PlanEntity(id = planId, name = name.trim(), createdAtMillis = createdAt)
                        val rows = items.map {
                            PlanItemEntity(
                                planId = planId, position = 0, exerciseId = it.exerciseId, sets = it.sets,
                                startWeightKg = it.weight.replace(',', '.').toDoubleOrNull(),
                                startReps = it.reps.toIntOrNull(),
                            )
                        }
                        container.db.plans().save(plan, rows)
                        container.events.log("plan_saved", detail = "${rows.size} exercises")
                        onDone()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                    .padding(20.dp)
                    .height(52.dp),
            ) { Text("Save") }
        },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name, e.g. Chest & triceps") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            // Keyed by exercise (unique within a plan), so moving or removing a row animates instead of jumping.
            itemsIndexed(items, key = { _, it -> it.exerciseId }) { index, item ->
                val exercise = ctx.exercise(item.exerciseId)
                val last = ctx.lastSession(item.exerciseId)
                val suggestion = if (last == null) ctx.suggestion(item.exerciseId, Readiness.NORMAL) else null
                // Tell the lifter what the card will start from, so an empty weight is a choice, not a gap.
                val hint = when {
                    last != null -> "Last time: " + last.sets.joinToString(" · ") { it.label() } + ". The card starts from this."
                    suggestion != null ->
                        "New: leave weight empty to start at ≈${formatKg(suggestion.weightKg)} kg × ${suggestion.reps} " +
                            "(${Suggestions.describeRatio(suggestion.ratio)} of your ${suggestion.source.name.lowercase()})."
                    else -> "First time: enter the weight you plan to start with."
                }
                Card(Modifier.fillMaxWidth().animateItem().staggered(stagger, index + 1)) {
                    Column(Modifier.padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(exercise.name, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            IconButton(enabled = index > 0, onClick = { items.add(index - 1, items.removeAt(index)) }) {
                                Icon(Icons.Filled.KeyboardArrowUp, "Move up")
                            }
                            IconButton(enabled = index < items.lastIndex, onClick = { items.add(index + 1, items.removeAt(index)) }) {
                                Icon(Icons.Filled.KeyboardArrowDown, "Move down")
                            }
                            IconButton(onClick = { items.removeAt(index) }) { Icon(Icons.Filled.Close, "Remove") }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                enabled = item.sets > 1,
                                onClick = { tick(); items[index] = item.copy(sets = item.sets - 1) },
                            ) { Text("−") }
                            AnimatedContent(
                                targetState = item.sets,
                                transitionSpec = {
                                    val up = targetState > initialState
                                    (slideInVertically(Motion.enter()) { if (up) it else -it } + fadeIn(Motion.enter())) togetherWith
                                        (slideOutVertically(Motion.exit()) { if (up) -it else it } + fadeOut(Motion.exit()))
                                },
                                label = "planned sets",
                            ) { sets -> Text("$sets sets", fontWeight = FontWeight.SemiBold) }
                            OutlinedButton(
                                enabled = item.sets < MAX_SETS,
                                onClick = { tick(); items[index] = item.copy(sets = item.sets + 1) },
                            ) { Text("+") }
                        }
                        Row(Modifier.padding(end = 12.dp, top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = item.weight,
                                onValueChange = { v -> items[index] = item.copy(weight = v.filter { it.isDigit() || it == '.' || it == ',' }.take(6)) },
                                label = { Text(if (exercise.perSide) "kg per side" else "kg") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.width(120.dp),
                            )
                            OutlinedTextField(
                                value = item.reps,
                                onValueChange = { v -> items[index] = item.copy(reps = v.filter(Char::isDigit).take(3)) },
                                label = { Text("reps") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.width(100.dp),
                            )
                        }
                        Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp, end = 12.dp))
                    }
                }
            }
            item {
                OutlinedButton(onClick = { picking = true }, modifier = Modifier.fillMaxWidth().animateItem()) { Text("+ Add exercise") }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete \"${name.ifBlank { "this workout" }}\"?") },
            text = { Text("The plan is removed. Sets you already logged stay in history.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    scope.launch {
                        container.db.plans().delete(planId)
                        onDone()
                    }
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Keep") } },
        )
    }

    if (picking) {
        ExercisePicker(
            container = container,
            title = "Add exercise",
            exclude = items.map { it.exerciseId }.toSet(),
            caption = { ex -> ctx.lastSession(ex.id)?.let { "done before" } },
            onDismiss = { picking = false },
            onPick = {
                items += EditableItem(it.id)
                picking = false
            },
        )
    }
}
