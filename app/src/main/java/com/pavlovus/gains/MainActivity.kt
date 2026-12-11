package com.pavlovus.gains

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.pavlovus.gains.spike.SpikeEvent
import com.pavlovus.gains.spike.SpikeLog
import com.pavlovus.gains.spike.WorkoutService
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Spike screen: start the lock-screen card, then share what happened on this phone. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                SpikeScreen()
            }
        }
    }
}

@Composable
private fun SpikeScreen() {
    val context = LocalContext.current
    val workout by SpikeLog.workout.collectAsState()
    val events by SpikeLog.events.collectAsState()
    var permissionAsked by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        permissionAsked = true
        // Start either way: if the permission was denied, the report shows "notifications OFF".
        WorkoutService.start(context)
    }
    val notificationsOn = NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun startWorkout() {
        val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (needsPermission && !permissionAsked) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            WorkoutService.start(context)
        }
    }

    Scaffold { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Gains · lock-screen check", style = MaterialTheme.typography.headlineSmall)
            Text(
                "1. Tap Start. 2. Lock the phone. 3. Wake the screen without unlocking and try −/+, " +
                    "✓ Log and the buttons under the card. 4. Unlock, come back here and tap Share report.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                "${Build.MANUFACTURER} ${Build.MODEL} · Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) · " +
                    "notifications ${if (notificationsOn) "on" else "OFF"}",
                style = MaterialTheme.typography.bodySmall,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (workout == null) {
                    Button(onClick = ::startWorkout) { Text("Start") }
                } else {
                    Button(onClick = { WorkoutService.end(context) }) { Text("End") }
                }
                OutlinedButton(onClick = { shareReport(context, events) }) { Text("Share report") }
            }
            OutlinedButton(onClick = {
                // Not every OEM ships this screen; fall back to the app's own settings page.
                runCatching { context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
                    .onFailure {
                        context.startActivity(
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
                        )
                    }
            }) { Text("Battery settings") }

            workout?.let {
                Text("Now: ${it.exerciseName} · set ${it.setNumber} · ${it.proposal}", style = MaterialTheme.typography.bodyMedium)
            }

            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                items(events.asReversed()) { event -> Text(describe(event), style = MaterialTheme.typography.bodySmall) }
            }
        }
    }
}

private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.ROOT)

private fun describe(e: SpikeEvent): String =
    "${timeFormat.format(Date(e.atMillis))}  ${e.surface.name.lowercase()}  ${e.what}${if (e.locked) "  (locked)" else ""}"

private fun shareReport(context: android.content.Context, events: List<SpikeEvent>) {
    val header = "Gains spike · ${Build.MANUFACTURER} ${Build.MODEL} · Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
    val body = (listOf(header) + events.map(::describe)).joinToString("\n")
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, body)
    context.startActivity(Intent.createChooser(send, "Share report"))
}
