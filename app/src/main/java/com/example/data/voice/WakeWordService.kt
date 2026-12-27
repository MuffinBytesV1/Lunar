package com.example.data.voice

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val WAKE_TAG = "LunarWakeService"
private const val WAKE_CHANNEL_ID = "lunar_wake_word_channel"
private const val WAKE_NOTIFICATION_ID = 4202
private const val ACTION_START_WAKE = "com.example.lunar.ACTION_START_WAKE"
private const val ACTION_STOP_WAKE = "com.example.lunar.ACTION_STOP_WAKE"
const val EXTRA_WAKE_TRIGGER = "extra_lunar_wake_trigger"
const val EXTRA_WAKE_PROMPT = "extra_lunar_wake_prompt"

data class WakeWordState(
    val isActive: Boolean = false,
    val statusText: String = "Off",
    val lastHeard: String = "",
    val lastTriggeredAt: Long = 0L,
    val pendingPrompt: String? = null,
)

object WakeWordHolder {
    private val _state = MutableStateFlow(WakeWordState())
    val state: StateFlow<WakeWordState> = _state.asStateFlow()

    fun update(transform: (WakeWordState) -> WakeWordState) {
        _state.value = transform(_state.value)
    }

    fun consumePendingPrompt(): String? {
        val prompt = _state.value.pendingPrompt
        if (prompt != null) {
            _state.value = _state.value.copy(pendingPrompt = null)
        }
        return prompt
    }
}

/**
 * Optional foreground microphone service enabling "Hey Lunar" / "Lunar" wake listening
 * while the screen is on or while using other apps. Requires explicit RECORD_AUDIO permission
 * and displays an ongoing system notification per Android & Google Play policy.
 */
class WakeWordService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var running = false
    private var restartDelayMs = 450L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_WAKE -> {
                stopWakeLoop()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START_WAKE -> {
                if (!hasMicPermission()) {
                    Log.w(WAKE_TAG, "Cannot start WakeWordService without RECORD_AUDIO")
                    WakeWordHolder.update {
                        it.copy(isActive = false, statusText = "Mic permission required")
                    }
                    stopSelf()
                    return START_NOT_STICKY
                }
                startForegroundSafe()
                if (!running) {
                    running = true
                    WakeWordHolder.update {
                        it.copy(isActive = true, statusText = "Listening for \"Hey Lunar\"...")
                    }
                    startListeningCycle()
                }
            }
        }
        return START_STICKY
    }

    private fun hasMicPermission(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    private fun startForegroundSafe() {
        createChannel()
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                WAKE_NOTIFICATION_ID,
                notification,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                } else {
                    0
                },
            )
        } else {
            startForeground(WAKE_NOTIFICATION_ID, notification)
        }
    }

    private fun startListeningCycle() {
        if (!running || !hasMicPermission()) return
        handler.post {
            try {
                if (!SpeechRecognizer.isRecognitionAvailable(this)) {
                    WakeWordHolder.update {
                        it.copy(isActive = false, statusText = "Speech service unavailable")
                    }
                    stopSelf()
                    return@post
                }
                destroyRecognizer()
                val sr = SpeechRecognizer.createSpeechRecognizer(applicationContext)
                recognizer = sr
                sr.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        restartDelayMs = 450L
                    }

                    override fun onBeginningOfSpeech() = Unit
                    override fun onRmsChanged(rmsdB: Float) = Unit
                    override fun onBufferReceived(buffer: ByteArray?) = Unit
                    override fun onEndOfSpeech() = Unit

                    override fun onError(error: Int) {
                        if (!running) return
                        restartDelayMs = when (error) {
                            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> 1400L
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                                stopWakeLoop()
                                stopSelf()
                                return
                            }
                            else -> 650L
                        }
                        scheduleRestart()
                    }

                    override fun onResults(results: Bundle?) {
                        if (!running) return
                        val heard = results
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            ?.trim()
                            .orEmpty()
                        handleTranscript(heard)
                        scheduleRestart()
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val partial = partialResults
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            ?.trim()
                            .orEmpty()
                        if (partial.isNotEmpty() && containsWakeWord(partial)) {
                            val afterWake = partial
                                .replace(Regex("(?i)^.*?(hey\\s+lunar|ok\\s+lunar|hi\\s+lunar|lunar)[,\\s.:!?-]*"), "")
                                .trim()
                            if (afterWake.length >= 12) {
                                handleTranscript(partial)
                            } else {
                                WakeWordHolder.update { it.copy(lastHeard = partial) }
                            }
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) = Unit
                })

                val recIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(
                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
                    )
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                }
                sr.startListening(recIntent)
            } catch (e: Exception) {
                Log.w(WAKE_TAG, "Wake cycle error", e)
                scheduleRestart()
            }
        }
    }

    private fun containsWakeWord(text: String): Boolean {
        val lower = text.lowercase()
        return Regex("\\b(hey\\s+lunar|ok\\s+lunar|lunar)\\b").containsMatchIn(lower)
    }

    private var lastTriggerMillis = 0L

    private fun handleTranscript(raw: String) {
        if (raw.isBlank()) return
        WakeWordHolder.update { it.copy(lastHeard = raw) }
        if (!containsWakeWord(raw)) return

        val now = System.currentTimeMillis()
        if (now - lastTriggerMillis < 2500L) return
        lastTriggerMillis = now

        val extractedPrompt = raw
            .replace(Regex("(?i)^.*?(hey\\s+lunar|ok\\s+lunar|lunar)[,\\s]*"), "")
            .trim()
            .ifBlank { null }

        WakeWordHolder.update {
            it.copy(
                lastTriggeredAt = now,
                pendingPrompt = extractedPrompt,
                statusText = "Heard \"Lunar\" — opening Voice...",
            )
        }

        val launch = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
            putExtra(EXTRA_WAKE_TRIGGER, true)
            if (extractedPrompt != null) {
                putExtra(EXTRA_WAKE_PROMPT, extractedPrompt)
            }
        }
        try {
            startActivity(launch)
        } catch (e: Exception) {
            Log.w(WAKE_TAG, "Could not foreground app on wake word", e)
        }
    }

    private fun scheduleRestart() {
        handler.removeCallbacksAndMessages(null)
        if (!running) return
        handler.postDelayed({ startListeningCycle() }, restartDelayMs)
    }

    private fun stopWakeLoop() {
        running = false
        handler.removeCallbacksAndMessages(null)
        destroyRecognizer()
        WakeWordHolder.update {
            it.copy(isActive = false, statusText = "Off")
        }
    }

    private fun destroyRecognizer() {
        try {
            recognizer?.cancel()
            recognizer?.destroy()
        } catch (_: Exception) {
        }
        recognizer = null
    }

    override fun onDestroy() {
        stopWakeLoop()
        super.onDestroy()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                WAKE_CHANNEL_ID,
                "Hey Lunar Wake Listening",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Active while Lunar listens for \"Hey Lunar\" in the foreground."
            }
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val stopIntent = Intent(this, WakeWordService::class.java).apply {
            action = ACTION_STOP_WAKE
        }
        val stopPending = PendingIntent.getService(
            this,
            10,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val openPending = PendingIntent.getActivity(
            this,
            11,
            Intent(this, MainActivity::class.java).apply {
                putExtra(EXTRA_WAKE_TRIGGER, true)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, WAKE_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Hey Lunar is listening")
            .setContentText("Say \"Hey Lunar\" or tap to talk. Tap Stop anytime.")
            .setOngoing(true)
            .setContentIntent(openPending)
            .addAction(0, "Stop", stopPending)
            .build()
    }

    companion object {
        fun start(context: Context) {
            val intent = Intent(context, WakeWordService::class.java).apply {
                action = ACTION_START_WAKE
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, WakeWordService::class.java).apply {
                action = ACTION_STOP_WAKE
            }
            try {
                context.startService(intent)
            } catch (_: Exception) {
                context.stopService(Intent(context, WakeWordService::class.java))
            }
        }
    }
}
