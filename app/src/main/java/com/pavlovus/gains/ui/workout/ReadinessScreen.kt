package com.pavlovus.gains.ui.workout

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pavlovus.gains.AppContainer
import com.pavlovus.gains.card.WorkoutCardService
import com.pavlovus.gains.domain.Readiness
import com.pavlovus.gains.ui.GainsColors
import com.pavlovus.gains.ui.GainsTopBar
import kotlinx.coroutines.launch

/**
 * Asked once, at the start. Each option says what it will change, in the words used where the change
 * shows up later (the history tag, the rounded-down suggestion): in Iteration 2 both lifters misread it (PR6).
 */
@Composable
fun ReadinessScreen(container: AppContainer, planId: Long, onBack: () -> Unit, onStarted: () -> Unit) {
    var readiness by rememberSaveable { mutableStateOf<Readiness?>(null) }
    var starting by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    fun start() {
        val chosen = readiness ?: return
        starting = true
        scope.launch {
            container.engine.start(planId, chosen)
            WorkoutCardService.start(context)
            onStarted()
        }
    }

    // Without notification permission the card cannot appear, so ask right before it is needed.
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { start() }

    Scaffold(topBar = { GainsTopBar("Before you start", onBack = onBack) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("How do you feel today?", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            Option(
                title = "Normal",
                body = "Weights are proposed as usual.",
                selected = readiness == Readiness.NORMAL,
                onClick = { readiness = Readiness.NORMAL },
            )
            Option(
                title = "Low energy",
                body = "Today is tagged \"low-energy day\" in history, so a dip makes sense later. " +
                    "Suggested weights for exercises you have never done round down, not up.",
                selected = readiness == Readiness.LOW,
                onClick = { readiness = Readiness.LOW },
            )
            Button(
                enabled = readiness != null && !starting,
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        start()
                    }
                },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            ) { Text("Start workout") }
            Text(
                "Then lock your phone: the current exercise stays on the lock screen until you end the workout.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Option(title: String, body: String, selected: Boolean, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        border = if (selected) BorderStroke(2.dp, GainsColors.Accent) else null,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
