package com.pavlovus.gains.ui.workout

import com.pavlovus.gains.ui.staggered
import com.pavlovus.gains.ui.rememberStagger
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
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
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
import com.pavlovus.gains.ui.GainsButton
import com.pavlovus.gains.ui.GainsCard
import com.pavlovus.gains.ui.GainsTopBar
import com.pavlovus.gains.ui.Motion
import com.pavlovus.gains.ui.rememberSelectionTick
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
    val tick = rememberSelectionTick()
    val stagger = rememberStagger()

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
            Text(
                "How do you feel today?",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.staggered(stagger, 0),
            )
            Option(
                title = "Normal",
                body = "Weights are proposed as usual.",
                selected = readiness == Readiness.NORMAL,
                onClick = { tick(); readiness = Readiness.NORMAL },
                modifier = Modifier.staggered(stagger, 1),
            )
            Option(
                title = "Low energy",
                body = "Today is tagged \"low-energy day\" in history, so a dip makes sense later. " +
                    "Suggested weights for exercises you have never done round down, not up.",
                selected = readiness == Readiness.LOW,
                onClick = { tick(); readiness = Readiness.LOW },
                modifier = Modifier.staggered(stagger, 2),
            )
            GainsButton(
                enabled = readiness != null && !starting,
                haptic = HapticFeedbackType.Confirm,
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        start()
                    }
                },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp).staggered(stagger, 3),
            ) { Text("Start workout") }
            Text(
                "Then lock your phone: the current exercise stays on the lock screen until you end the workout.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.staggered(stagger, 4),
            )
        }
    }
}

/** A single-choice card: the border and tint fade in and a check pops in, so the choice is unmistakable. */
@Composable
private fun Option(title: String, body: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val border by animateColorAsState(if (selected) GainsColors.Accent else Color.Transparent, Motion.move(), label = "option border")
    val container by animateColorAsState(
        if (selected) GainsColors.Accent.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainerHighest,
        Motion.move(),
        label = "option fill",
    )
    val check by animateFloatAsState(if (selected) 1f else 0f, Motion.pop(), label = "option check")
    GainsCard(
        onClick = onClick,
        border = BorderStroke(2.dp, border),
        colors = CardDefaults.cardColors(containerColor = container),
        modifier = modifier.fillMaxWidth().semantics { this.selected = selected },
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(
                Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = GainsColors.Accent,
                modifier = Modifier
                    .padding(start = 12.dp)
                    .size(28.dp)
                    .graphicsLayer {
                        scaleX = check
                        scaleY = check
                        alpha = check.coerceIn(0f, 1f)
                    },
            )
        }
    }
}
