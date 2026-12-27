package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import com.example.data.diagnostics.LunarCrashGuard
import com.example.data.voice.EXTRA_WAKE_PROMPT
import com.example.data.voice.EXTRA_WAKE_TRIGGER
import com.example.ui.NexisApp

class MainActivity : ComponentActivity() {
    private val wakeTriggerEvent = mutableStateOf<Pair<Long, String?>?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Install lightweight crash & diagnostics guard
        LunarCrashGuard.install(this)

        // STEP 1: Configure Firebase App Check with launch intent before any UI or ViewModels.
        configureAppCheck(this, intent)

        handleWakeIntent(intent)

        // STEP 2: Full-bleed dark OLED edge-to-edge system bars.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(0xFF0C0A08.toInt()),
            navigationBarStyle = SystemBarStyle.dark(0xFF0C0A08.toInt()),
        )

        setContent {
            NexisApp(
                wakeEvent = wakeTriggerEvent.value,
                onWakeEventConsumed = { wakeTriggerEvent.value = null },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleWakeIntent(intent)
    }

    private fun handleWakeIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(EXTRA_WAKE_TRIGGER, false) == true) {
            val prompt = intent.getStringExtra(EXTRA_WAKE_PROMPT)
            wakeTriggerEvent.value = System.currentTimeMillis() to prompt
            intent.removeExtra(EXTRA_WAKE_TRIGGER)
            intent.removeExtra(EXTRA_WAKE_PROMPT)
        }
    }
}
