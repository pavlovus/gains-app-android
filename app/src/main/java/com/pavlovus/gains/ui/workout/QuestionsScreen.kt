package com.pavlovus.gains.ui.workout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pavlovus.gains.AppContainer
import com.pavlovus.gains.ui.GainsButton
import com.pavlovus.gains.ui.GainsTopBar
import com.pavlovus.gains.ui.rememberSelectionTick
import kotlinx.coroutines.launch

/** The three post-workout questions of the field test: SEQ plus two open ones. */
@Composable
fun QuestionsScreen(container: AppContainer, sessionId: Long, onDone: () -> Unit) {
    var seq by rememberSaveable { mutableStateOf<Int?>(null) }
    var gotInTheWay by rememberSaveable { mutableStateOf("") }
    var unclear by rememberSaveable { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val tick = rememberSelectionTick()

    Scaffold(topBar = { GainsTopBar("Workout saved ✓") }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding().padding(20.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Three quick questions about logging this workout.", style = MaterialTheme.typography.titleMedium)

            Text("1. Overall, how easy or difficult was logging this workout?", fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                (1..7).forEach { n ->
                    FilterChip(selected = seq == n, onClick = { tick(); seq = n }, label = { Text("$n") }, modifier = Modifier.weight(1f))
                }
            }
            Row(Modifier.fillMaxWidth()) {
                Text("1 = very difficult", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                Text("7 = very easy", style = MaterialTheme.typography.bodySmall)
            }

            Text("2. What, if anything, got in your way?", fontWeight = FontWeight.SemiBold)
            OutlinedTextField(gotInTheWay, { gotInTheWay = it }, Modifier.fillMaxWidth(), minLines = 2)

            Text("3. Was anything on the card or in the app unclear?", fontWeight = FontWeight.SemiBold)
            OutlinedTextField(unclear, { unclear = it }, Modifier.fillMaxWidth(), minLines = 2)

            GainsButton(
                enabled = seq != null,
                haptic = HapticFeedbackType.Confirm,
                onClick = {
                    scope.launch {
                        container.db.sessions().saveAnswers(sessionId, seq, gotInTheWay.trim().ifEmpty { null }, unclear.trim().ifEmpty { null })
                        container.events.log("answers", detail = "seq=$seq")
                        onDone()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Save answers") }
            TextButton(onClick = onDone, modifier = Modifier.fillMaxWidth()) { Text("Later") }
        }
    }
}
