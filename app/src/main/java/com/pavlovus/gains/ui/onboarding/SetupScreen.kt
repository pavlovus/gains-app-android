package com.pavlovus.gains.ui.onboarding

import com.pavlovus.gains.ui.staggered
import com.pavlovus.gains.ui.rememberStagger
import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.pavlovus.gains.ui.GainsButton
import com.pavlovus.gains.ui.GainsColors
import com.pavlovus.gains.ui.GainsTopBar

/** The phone settings the card needs; checked live because the user changes them in system screens. */
@Composable
fun SetupScreen(onDone: () -> Unit) {
    val context = LocalContext.current
    var refresh by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        refresh++
        onPauseOrDispose { }
    }
    val notificationsOn = remember(refresh) { NotificationManagerCompat.from(context).areNotificationsEnabled() }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { refresh++ }
    val samsung = Build.MANUFACTURER.equals("samsung", ignoreCase = true)
    val stagger = rememberStagger()

    Scaffold(topBar = { GainsTopBar("Lock-screen setup") }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Three settings make the workout card show and respond on the lock screen.", Modifier.staggered(stagger, 0))
            Step(
                modifier = Modifier.staggered(stagger, 1),
                number = 1,
                title = "Allow notifications",
                done = notificationsOn,
                body = "The card is a notification. Without this permission it never appears.",
            ) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationsOn) {
                    Button(onClick = { permission.launch(Manifest.permission.POST_NOTIFICATIONS) }) { Text("Allow") }
                } else if (!notificationsOn) {
                    OutlinedButton(onClick = { openAppSettings(context) }) { Text("Open settings") }
                }
            }
            Step(
                modifier = Modifier.staggered(stagger, 2),
                number = 2,
                title = "Show notification content on the lock screen",
                done = null,
                body = if (samsung) {
                    "Settings → Notifications → Lock screen notifications: choose Cards (not Icons) and Show content, " +
                        "and keep Gains switched on in the list of apps."
                } else {
                    "Settings → Notifications → Notifications on lock screen: show all notifications, " +
                        "including sensitive content."
                },
            ) {
                OutlinedButton(onClick = { context.startActivity(Intent(Settings.ACTION_SETTINGS)) }) { Text("Open settings") }
            }
            Step(
                modifier = Modifier.staggered(stagger, 3),
                number = 3,
                title = "Let Gains run during the workout",
                done = null,
                body = if (samsung) {
                    "Settings → Apps → Gains → Battery → Unrestricted. Samsung otherwise may stop the card between sets."
                } else {
                    "Battery → Unrestricted for Gains, so the phone does not stop the card between sets."
                },
            ) {
                OutlinedButton(onClick = { openAppSettings(context) }) { Text("Open app settings") }
            }
            Text(
                "Check: start a workout, lock the phone, wake the screen and tap + on the card without unlocking.",
                modifier = Modifier.staggered(stagger, 4),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            GainsButton(onClick = onDone, modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp).staggered(stagger, 5)) { Text("Done") }
        }
    }
}

@Composable
private fun Step(
    number: Int,
    title: String,
    done: Boolean?,
    body: String,
    modifier: Modifier = Modifier,
    action: @Composable () -> Unit,
) {
    Card(modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val status = when (done) {
                true -> "  ✓"
                false -> "  — not yet"
                null -> ""
            }
            Text(
                "$number. $title$status",
                fontWeight = FontWeight.SemiBold,
                color = if (done == true) GainsColors.Done else MaterialTheme.colorScheme.onSurface,
            )
            Text(body, style = MaterialTheme.typography.bodyMedium)
            action()
        }
    }
}

private fun openAppSettings(context: Context) {
    context.startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
    )
}
