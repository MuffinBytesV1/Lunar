package com.example.data.voice

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

private const val REC_TAG = "VoiceNoteRecorder"

data class VoiceNoteRecordingState(
    val isRecording: Boolean = false,
    val elapsedSeconds: Int = 0,
    val amplitude: Float = 0f,
    val errorMessage: String? = null,
)

/**
 * Lightweight AAC (.m4a) voice note recorder storing clips inside app-private cache/files
 * so recordings stay compact (< 18 MB) and can be played back in chat AND sent directly
 * to Gemini via inlineData("audio/mp4") for genuine audio understanding.
 */
class VoiceNoteRecorder(private val context: Context) {
    private val handler = Handler(Looper.getMainLooper())
    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startedAtMs: Long = 0L

    private val _state = MutableStateFlow(VoiceNoteRecordingState())
    val state: StateFlow<VoiceNoteRecordingState> = _state.asStateFlow()

    private val ticker = object : Runnable {
        override fun run() {
            val r = recorder ?: return
            val elapsed = ((System.currentTimeMillis() - startedAtMs) / 1000L).toInt().coerceAtLeast(0)
            val amp = try {
                (r.maxAmplitude / 16000f).coerceIn(0f, 1f)
            } catch (_: Exception) {
                0f
            }
            _state.value = _state.value.copy(
                elapsedSeconds = elapsed,
                amplitude = amp,
            )
            handler.postDelayed(this, 120L)
        }
    }

    fun start(): Boolean {
        if (recorder != null) return true
        return try {
            val dir = File(context.filesDir, "voice_notes").apply { mkdirs() }
            val file = File(dir, "lunar_voice_${System.currentTimeMillis()}.m4a")
            val r = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioSamplingRate(16000)
            r.setAudioEncodingBitRate(48000) // ~360 KB/min — crisp voice, tiny payload for Gemini!
            r.setOutputFile(file.absolutePath)
            r.prepare()
            r.start()

            recorder = r
            outputFile = file
            startedAtMs = System.currentTimeMillis()
            _state.value = VoiceNoteRecordingState(isRecording = true, elapsedSeconds = 0, amplitude = 0.08f)
            handler.post(ticker)
            true
        } catch (e: Exception) {
            Log.e(REC_TAG, "Failed to start voice note recording", e)
            cleanupRecorder()
            _state.value = VoiceNoteRecordingState(
                isRecording = false,
                errorMessage = e.localizedMessage ?: "Couldn't start microphone recording.",
            )
            false
        }
    }

    /** Stops recording and returns a file:// URI string pointing to the saved .m4a clip. */
    fun stop(): String? {
        handler.removeCallbacks(ticker)
        val file = outputFile
        val ok = try {
            recorder?.stop()
            true
        } catch (e: Exception) {
            Log.w(REC_TAG, "Recording stopped too quickly or failed", e)
            false
        } finally {
            cleanupRecorder()
        }
        _state.value = VoiceNoteRecordingState(isRecording = false)
        return if (ok && file != null && file.exists() && file.length() > 512L) {
            Uri.fromFile(file).toString()
        } else {
            try {
                file?.delete()
            } catch (_: Exception) {
            }
            null
        }
    }

    fun cancel() {
        handler.removeCallbacks(ticker)
        val file = outputFile
        try {
            recorder?.stop()
        } catch (_: Exception) {
        }
        cleanupRecorder()
        try {
            file?.delete()
        } catch (_: Exception) {
        }
        _state.value = VoiceNoteRecordingState(isRecording = false)
    }

    private fun cleanupRecorder() {
        try {
            recorder?.release()
        } catch (_: Exception) {
        }
        recorder = null
        outputFile = null
    }

    fun release() {
        cancel()
    }
}

/** Shared lightweight audio player for voice note bubbles inside Chat. */
object VoiceNotePlayer {
    private var mediaPlayer: MediaPlayer? = null
    private val _playingUri = MutableStateFlow<String?>(null)
    val playingUri: StateFlow<String?> = _playingUri.asStateFlow()

    fun toggle(context: Context, uriString: String) {
        if (_playingUri.value == uriString) {
            stop()
            return
        }
        stop()
        try {
            val mp = MediaPlayer().apply {
                setDataSource(context, Uri.parse(uriString))
                setOnCompletionListener {
                    stop()
                }
                setOnErrorListener { _, _, _ ->
                    stop()
                    true
                }
                prepare()
                start()
            }
            mediaPlayer = mp
            _playingUri.value = uriString
        } catch (e: Exception) {
            Log.w(REC_TAG, "Failed to play voice note: $uriString", e)
            stop()
        }
    }

    fun stop() {
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
        _playingUri.value = null
    }
}
