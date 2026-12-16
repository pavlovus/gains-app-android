package com.pavlovus.gains.ui.home

import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.animation.togetherWith
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.lazy.itemsIndexed
import com.pavlovus.gains.ui.staggered
import com.pavlovus.gains.ui.rememberStagger
import android.content.Context
import android.content.Intent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.pavlovus.gains.AppContainer
import com.pavlovus.gains.data.PlanWithItems
import com.pavlovus.gains.ui.GainsButton
import com.pavlovus.gains.ui.GainsCard
import com.pavlovus.gains.ui.GainsColors
import com.pavlovus.gains.ui.GainsLogo
import com.pavlovus.gains.ui.GainsTopBar
import com.pavlovus.gains.ui.Motion
import com.pavlovus.gains.ui.SectionTitle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    container: AppContainer,
    onEditPlan: (Long) -> Unit,
    onStartPlan: (Long) -> Unit,
    onOpenWorkout: () -> Unit,
    onAnswer: (Long) -> Unit,
    onHistory: () -> Unit,
    onSetup: () -> Unit,
) {
    val plans by container.db.plans().observeAll().collectAsState(initial = emptyList())
    val active by container.engine.state.collectAsState()
    val latest by container.db.sessions().observeLatest().collectAsState(initial = null)
    val participant by container.participant.participantId.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var exporting by remember { mutableStateOf(false) }
    val stagger = rememberStagger()

    Scaffold(
        topBar = {
            GainsTopBar("Gains", leading = { GainsLogo() }) {
                Text(participant.orEmpty(), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(end = 16.dp))
            }
        },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp)) {
            active?.let { workout ->
                item {
                    GainsCard(
                        onClick = onOpenWorkout,
                        colors = CardDefaults.cardColors(containerColor = GainsColors.Accent),
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp).staggered(stagger, 0),
                    ) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            LiveDot()
                            Column(Modifier.padding(start = 12.dp)) {
                                Text("Workout in progress", fontWeight = FontWeight.SemiBold)
                                Text("${workout.planName} · the card is on your lock screen")
                            }
                        }
                    }
                }
            }
            latest?.takeIf { it.seq == null && active == null }?.let { session ->
                item {
                    GainsCard(onClick = { onAnswer(session.id) }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp).staggered(stagger, 1)) {
                        Column(Modifier.padding(16.dp)) {
                            Text("Three quick questions", fontWeight = FontWeight.SemiBold)
                            Text("About your last workout, ${session.planName}. Takes a minute.")
                        }
                    }
                }
            }

            item { SectionTitle("Your workouts", Modifier.staggered(stagger, 2)) }
            if (plans.isEmpty()) {
                item {
                    Text(
                        "No workouts yet. Add the exercises you will do in your next session; " +
                            "the app remembers the weights from then on.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            itemsIndexed(plans, key = { _, it -> it.plan.id }) { index, plan ->
                PlanRow(
                    container, plan, canStart = active == null,
                    onEdit = { onEditPlan(plan.plan.id) }, onStart = { onStartPlan(plan.plan.id) },
                    modifier = Modifier.animateItem().staggered(stagger, 3 + index),
                )
            }
            item {
                OutlinedButton(onClick = { onEditPlan(0) }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp).staggered(stagger, 3 + plans.size)) {
                    Text("+ New workout")
                }
            }

            item { SectionTitle("More", Modifier.staggered(stagger, 4 + plans.size)) }
            item {
                Column(Modifier.staggered(stagger, 5 + plans.size)) {
                    TextButton(onClick = onHistory) { Text("History") }
                    TextButton(onClick = onSetup) { Text("Lock-screen setup") }
                    TextButton(
                        enabled = !exporting,
                        onClick = {
                            exporting = true
                            scope.launch {
                                runCatching { share(context, container, participant) }
                                exporting = false
                            }
                        },
                    ) {
                        AnimatedContent(
                            targetState = exporting,
                            transitionSpec = { fadeIn(Motion.enter()) togetherWith fadeOut(Motion.exit()) },
                            label = "export state",
                        ) { busy ->
                            if (busy) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Text("Preparing…", Modifier.padding(start = 8.dp))
                                }
                            } else {
                                Text("Send results")
                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun PlanRow(
    container: AppContainer,
    plan: PlanWithItems,
    canStart: Boolean,
    onEdit: () -> Unit,
    onStart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val names = plan.items.sortedBy { it.position }.joinToString(" · ") { container.engine.context.exercise(it.exerciseId).name }
    val sets = plan.items.sumOf { it.sets }
    GainsCard(onClick = onEdit, modifier = modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(plan.plan.name, fontWeight = FontWeight.SemiBold)
                Text(
                    "${plan.items.size} exercises · $sets sets",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(names, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            GainsButton(onClick = onStart, enabled = canStart && plan.items.isNotEmpty()) { Text("Start") }
        }
    }
}

private const val LIVE_PULSE_MS = 1100

/** A softly pulsing dot: the workout is live on the lock screen. */
@Composable
private fun LiveDot() {
    val pulse = rememberInfiniteTransition(label = "live")
    val alpha by pulse.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(LIVE_PULSE_MS, easing = Motion.Emphasized), RepeatMode.Reverse),
        label = "live alpha",
    )
    Box(Modifier.size(10.dp).graphicsLayer { this.alpha = alpha }.background(Color.White, CircleShape))
}

/** Writes the export to the cache and hands it to the share sheet; nothing is uploaded by the app itself. */
private suspend fun share(context: Context, container: AppContainer, participant: String?) {
    val now = System.currentTimeMillis()
    val file = withContext(Dispatchers.IO) {
        val json = container.exporter.export(now)
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.ROOT).format(Date(now))
        File(dir, "gains-${participant ?: "unknown"}-$stamp.json").apply { writeText(json) }
    }
    container.events.log("export")
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.exports", file)
    val send = Intent(Intent.ACTION_SEND)
        .setType("application/json")
        .putExtra(Intent.EXTRA_STREAM, uri)
        .putExtra(Intent.EXTRA_SUBJECT, "Gains field test results ${participant.orEmpty()}")
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    context.startActivity(Intent.createChooser(send, "Send results"))
}
