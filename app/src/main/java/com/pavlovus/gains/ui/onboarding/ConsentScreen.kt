package com.pavlovus.gains.ui.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import com.pavlovus.gains.ui.GainsButton
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.pavlovus.gains.AppContainer

private val CODE = Regex("^P\\d{1,2}$")

@Composable
fun ConsentScreen(container: AppContainer, onDone: () -> Unit) {
    var code by rememberSaveable { mutableStateOf("") }
    var agreed by rememberSaveable { mutableStateOf(false) }
    val valid = CODE.matches(code.trim().uppercase())
    val haptics = LocalHapticFeedback.current

    Scaffold { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding().padding(24.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Gains", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
            Text("Field test, University of Helsinki HCI course", style = MaterialTheme.typography.titleMedium)
            Text(
                "You will log two of your normal gym workouts with this app. It keeps the current exercise on your " +
                    "lock screen, so you can log a set without unlocking the phone.",
            )
            Text("What the app records", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(
                "• Your plans and the sets you log (weight, reps).\n" +
                    "• When you tap the card or the app, and when the screen turns on and off.\n" +
                    "• Your answers to three short questions after each workout.\n" +
                    "• Phone model and Android version.",
            )
            Text(
                "It records no name, no location and no health data. Everything stays on this phone until you tap " +
                    "\"Send results\" yourself. You can stop at any time, and ask for your data to be deleted.",
            )
            OutlinedTextField(
                value = code,
                onValueChange = { code = it.take(3) },
                label = { Text("Participant code (e.g. P4)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                isError = code.isNotEmpty() && !valid,
                supportingText = { Text("Use the code you were given, not your name.") },
                modifier = Modifier.fillMaxWidth(),
            )
            // The whole row toggles, not only the 40 dp box: a bigger target and the standard Material pattern.
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .toggleable(value = agreed, role = Role.Checkbox) {
                        haptics.performHapticFeedback(if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                        agreed = it
                    }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(checked = agreed, onCheckedChange = null)
                Text("I agree to take part and to the recording described above.", Modifier.padding(start = 8.dp))
            }
            GainsButton(
                haptic = HapticFeedbackType.Confirm,
                onClick = {
                    container.participant.consent(code.trim().uppercase(), System.currentTimeMillis())
                    container.events.log("consent", detail = code.trim().uppercase())
                    onDone()
                },
                enabled = valid && agreed,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Continue") }
        }
    }
}
