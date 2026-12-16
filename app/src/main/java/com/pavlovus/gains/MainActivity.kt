package com.pavlovus.gains

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import com.pavlovus.gains.card.WorkoutCardService
import com.pavlovus.gains.ui.GainsNavHost
import com.pavlovus.gains.ui.GainsTheme

class MainActivity : ComponentActivity() {

    /** Where a notification asked to go; consumed by the nav host once. */
    private val openRequest = mutableStateOf<OpenRequest?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The UI is always dark, so the bars need light icons even when the phone itself uses a light theme.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        openRequest.value = OpenRequest.from(intent)
        val container = (application as GainsApp).container
        // A workout that survived a restart gets its lock-screen card back.
        if (container.engine.state.value != null) WorkoutCardService.start(this)
        setContent {
            GainsTheme {
                GainsNavHost(
                    container = container,
                    openRequest = openRequest.value,
                    onOpenHandled = { openRequest.value = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openRequest.value = OpenRequest.from(intent)
    }

    data class OpenRequest(val target: String, val sessionId: Long?) {
        companion object {
            fun from(intent: Intent?): OpenRequest? = intent?.getStringExtra(EXTRA_OPEN)?.let {
                OpenRequest(it, intent.getLongExtra(EXTRA_SESSION_ID, -1).takeIf { id -> id >= 0 })
            }
        }
    }

    companion object {
        const val EXTRA_OPEN = "open"
        const val EXTRA_SESSION_ID = "session_id"
        const val OPEN_WORKOUT = "workout"
        const val OPEN_SWITCH = "switch"
        const val OPEN_QUESTIONS = "questions"
    }
}
