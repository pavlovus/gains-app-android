package com.pavlovus.gains.ui.plan

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pavlovus.gains.ui.rememberSelectionTick
import com.pavlovus.gains.AppContainer
import com.pavlovus.gains.data.CustomExerciseEntity
import com.pavlovus.gains.domain.Equipment
import com.pavlovus.gains.domain.Exercise
import com.pavlovus.gains.domain.Movement
import com.pavlovus.gains.domain.MuscleGroup
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Library plus the lifter's own exercises, filtered by muscle or by name. [caption] lets the caller add
 * context per exercise, e.g. "last 40 × 8" or "new, ≈10 kg".
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExercisePicker(
    container: AppContainer,
    title: String,
    initialMuscle: MuscleGroup? = null,
    exclude: Set<String> = emptySet(),
    caption: (Exercise) -> String? = { null },
    onDismiss: () -> Unit,
    onPick: (Exercise) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var muscle by rememberSaveable { mutableStateOf(initialMuscle) }
    var creating by remember { mutableStateOf(false) }
    var version by remember { mutableIntStateOf(0) }
    val exercises = remember(version) { container.engine.exercises() }
    val tick = rememberSelectionTick()
    val shown = exercises.filter {
        it.id !in exclude && (muscle == null || it.muscle == muscle) && it.name.contains(query.trim(), ignoreCase = true)
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxHeight(0.9f).padding(horizontal = 20.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = muscle == null, onClick = { tick(); muscle = null }, label = { Text("All") })
                MuscleGroup.entries.forEach { m ->
                    FilterChip(selected = muscle == m, onClick = { tick(); muscle = if (muscle == m) null else m }, label = { Text(m.label) })
                }
            }
            TextButton(onClick = { creating = true }) { Text("+ Create your own exercise") }
            LazyColumn(Modifier.fillMaxWidth()) {
                items(shown, key = { it.id }) { exercise ->
                    // animateItem: filtering by muscle or name slides the remaining rows into place.
                    Column(Modifier.animateItem()) {
                        Column(
                            Modifier.fillMaxWidth().clickable { onPick(exercise) }.padding(vertical = 12.dp),
                        ) {
                            Text(exercise.name, fontWeight = FontWeight.Medium)
                            val details = listOfNotNull(
                                exercise.muscle.label,
                                exercise.equipment.label + if (exercise.perSide) ", per side" else "",
                                caption(exercise),
                            )
                            Text(details.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        HorizontalDivider()
                    }
                }
            }
        }
    }

    if (creating) {
        CreateExerciseDialog(
            container = container,
            initialName = query.trim(),
            initialMuscle = muscle ?: MuscleGroup.CHEST,
            onDismiss = { creating = false },
            onCreated = { created ->
                creating = false
                version++
                onPick(created)
            },
        )
    }
}

/** Custom exercises carry the same fields as built-in ones, so suggestions work for them too. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateExerciseDialog(
    container: AppContainer,
    initialName: String,
    initialMuscle: MuscleGroup,
    onDismiss: () -> Unit,
    onCreated: (Exercise) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(initialName) }
    var muscle by rememberSaveable { mutableStateOf(initialMuscle) }
    var equipment by rememberSaveable { mutableStateOf(Equipment.MACHINE) }
    var movement by rememberSaveable { mutableStateOf(Movement.ISOLATION) }
    var perSide by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New exercise") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true)
                Text("Muscle", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MuscleGroup.entries.forEach { FilterChip(muscle == it, { muscle = it }, { Text(it.label) }) }
                }
                Text("Equipment", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Equipment.entries.forEach { FilterChip(equipment == it, { equipment = it }, { Text(it.label) }) }
                }
                Text("Movement", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Movement.entries.forEach { FilterChip(movement == it, { movement = it }, { Text(it.label) }) }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Weight is per hand / per side", Modifier.weight(1f))
                    Switch(checked = perSide, onCheckedChange = { perSide = it })
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = {
                    val entity = CustomExerciseEntity(
                        id = "custom-" + UUID.randomUUID().toString().take(8),
                        name = name.trim(),
                        muscle = muscle,
                        equipment = equipment,
                        movement = movement,
                        perSide = perSide,
                        weightStep = when (equipment) {
                            Equipment.MACHINE -> 5.0
                            Equipment.BODYWEIGHT -> 1.0
                            else -> 2.5
                        },
                    )
                    scope.launch {
                        container.db.exercises().insert(entity)
                        container.engine.refresh()
                        container.events.log("custom_exercise", detail = "${entity.muscle}/${entity.equipment}/${entity.movement}")
                        onCreated(entity.toDomain())
                    }
                },
            ) { Text("Create") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
