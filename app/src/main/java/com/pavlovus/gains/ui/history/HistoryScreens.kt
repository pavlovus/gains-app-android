package com.pavlovus.gains.ui.history

import androidx.compose.foundation.lazy.itemsIndexed
import com.pavlovus.gains.ui.staggered
import com.pavlovus.gains.ui.rememberStagger
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pavlovus.gains.AppContainer
import com.pavlovus.gains.card.CardText
import com.pavlovus.gains.data.History
import com.pavlovus.gains.domain.Progress
import com.pavlovus.gains.domain.Readiness
import com.pavlovus.gains.domain.label
import com.pavlovus.gains.ui.GainsTopBar
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(container: AppContainer, onBack: () -> Unit, onExercise: (String) -> Unit) {
    val rows by container.db.sessions().observeHistory().collectAsState(initial = emptyList())
    val history = remember(rows) { History.from(rows) }
    val exercises = history.byExercise.entries.sortedByDescending { it.value.last().startedAtMillis }
    val now = System.currentTimeMillis()
    val stagger = rememberStagger()

    Scaffold(topBar = { GainsTopBar("History", onBack = onBack) }) { padding ->
        if (exercises.isEmpty()) {
            Text("Nothing logged yet.", Modifier.padding(padding).padding(20.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            return@Scaffold
        }
        LazyColumn(Modifier.fillMaxSize().padding(padding)) {
            itemsIndexed(exercises, key = { _, it -> it.key }) { index, (id, sessions) ->
                val last = sessions.last()
                Column(Modifier.animateItem().staggered(stagger, index)) {
                    Column(Modifier.fillMaxWidth().clickable { onExercise(id) }.padding(horizontal = 20.dp, vertical = 14.dp)) {
                        Text(container.engine.context.exercise(id).name, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Last ${CardText.daysAgo(last.startedAtMillis, now)} · " + last.sets.joinToString(" · ") { it.label() },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}

/**
 * Raw sets per session, newest first, each with a change chip against the session before it (R6, R8).
 * A low-energy tag explains a dip instead of hiding it.
 */
@Composable
fun ExerciseHistoryScreen(container: AppContainer, exerciseId: String, onBack: () -> Unit) {
    val rows by container.db.sessions().observeHistory().collectAsState(initial = emptyList())
    val sessions = remember(rows) { History.from(rows).sessionsOf(exerciseId) }
    val date = remember { SimpleDateFormat("EEE d MMM", Locale.getDefault()) }
    val now = System.currentTimeMillis()
    val stagger = rememberStagger()

    Scaffold(topBar = { GainsTopBar(container.engine.context.exercise(exerciseId).name, onBack = onBack) }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(sessions.indices.reversed().toList()) { i ->
                val session = sessions[i]
                val previous = sessions.getOrNull(i - 1)
                Card(Modifier.fillMaxWidth().staggered(stagger, sessions.lastIndex - i)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "${date.format(Date(session.startedAtMillis))} · ${CardText.daysAgo(session.startedAtMillis, now)}",
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f),
                            )
                            if (session.readiness == Readiness.LOW) {
                                Text("low-energy day", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Text(session.sets.joinToString("  ·  ") { it.label() }, style = MaterialTheme.typography.titleMedium)
                        if (previous != null) {
                            AssistChip(
                                onClick = {},
                                label = { Text("vs ${date.format(Date(previous.startedAtMillis))}: ${Progress.describeChange(previous.sets, session.sets)}") },
                            )
                        } else {
                            Text("First time", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
